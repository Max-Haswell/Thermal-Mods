package cofh.asm;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.relauncher.FMLLaunchHandler;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.launchwrapper.Launch;
import org.apache.logging.log4j.Level;

import java.lang.reflect.Field;
import java.util.Iterator;
import java.util.List;

/**
 * Avoids CodeChickenCore's interactive MCP workspace setup on production
 * dedicated servers. CodeChickenCore 1.5.3-GTNH can enqueue CCCDeobfPlugin
 * when ccc.dev.deobfuscate is enabled; that plugin opens an MCP mapping chooser
 * during injection before checking whether the runtime is a production server.
 */
public final class CodeChickenCoreCompatibility
{
	private static final String COREMOD_MANAGER = "cpw.mods.fml.relauncher.CoreModManager";
	private static final String DEOBF_PLUGIN_NAME = "CCCDeobfPlugin";
	private static final String OVERRIDE_PROPERTY = "cofh.enableCodeChickenMcpRemapper";

	private CodeChickenCoreCompatibility()
	{
	}

	public static void suppressMcpPluginOnProductionServer()
	{
		if (Boolean.getBoolean(OVERRIDE_PROPERTY) || FMLLaunchHandler.side() != Side.SERVER)
			return;

		try
		{
			Class<?> managerClass = Class.forName(COREMOD_MANAGER, false, CodeChickenCoreCompatibility.class.getClassLoader());
			if (isDeobfuscatedEnvironment(managerClass))
				return;

			Field pluginsField = managerClass.getDeclaredField("loadPlugins");
			pluginsField.setAccessible(true);
			Object pluginsObject = pluginsField.get(null);
			if (!(pluginsObject instanceof List))
				return;

			Field nameField = null;
			int removed = 0;
			Iterator<?> plugins = ((List<?>) pluginsObject).iterator();
			while (plugins.hasNext())
			{
				Object plugin = plugins.next();
				if (plugin == null)
					continue;
				if (nameField == null || !nameField.getDeclaringClass().isInstance(plugin))
				{
					nameField = plugin.getClass().getDeclaredField("name");
					nameField.setAccessible(true);
				}
				if (DEOBF_PLUGIN_NAME.equals(nameField.get(plugin)))
				{
					plugins.remove();
					removed++;
				}
			}

			if (removed > 0)
				FMLLog.log(Level.INFO, "[CoFHCore] Skipped CodeChickenCore's MCP workspace remapper on a production dedicated server. Set -D" + OVERRIDE_PROPERTY + "=true to opt in.", new Object[0]);
		}
		catch (Exception error)
		{
			FMLLog.log(Level.WARN, "[CoFHCore] Could not inspect CodeChickenCore's injected MCP plugin: " + error, new Object[0]);
		}
	}

	private static boolean isDeobfuscatedEnvironment(Class<?> managerClass) throws Exception
	{
		Object blackboardFlag = Launch.blackboard == null ? null : Launch.blackboard.get("fml.deobfuscatedEnvironment");
		if (blackboardFlag instanceof Boolean)
			return ((Boolean) blackboardFlag).booleanValue();

		Field environmentField = managerClass.getDeclaredField("deobfuscatedEnvironment");
		environmentField.setAccessible(true);
		return environmentField.getBoolean(null);
	}
}
