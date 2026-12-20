package cofh.asm;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.relauncher.FMLLaunchHandler;
import cpw.mods.fml.relauncher.Side;
import org.apache.logging.log4j.Level;

import java.lang.reflect.Field;
import java.util.Iterator;
import java.util.List;

/**
 * Avoids CodeChickenCore's interactive MCP workspace setup on dedicated
 * servers. Its queued CCCDeobfPlugin can open the mapping chooser before it
 * determines whether it is running in a production environment.
 */
public final class CodeChickenCoreCompatibility
{
	private static final String COREMOD_MANAGER = "cpw.mods.fml.relauncher.CoreModManager";
	private static final String DEOBF_PLUGIN_NAME = "CCCDeobfPlugin";
	private static final String OVERRIDE_PROPERTY = "cofh.enableCodeChickenMcpRemapper";

	private CodeChickenCoreCompatibility()
	{
	}

	public static boolean isMcpRemapperOverrideEnabled()
	{
		return Boolean.getBoolean(OVERRIDE_PROPERTY);
	}

	public static void suppressMcpPluginOnDedicatedServer()
	{
		if (isMcpRemapperOverrideEnabled() || FMLLaunchHandler.side() != Side.SERVER)
			return;

		try
		{
			Class<?> managerClass = Class.forName(COREMOD_MANAGER, false, CodeChickenCoreCompatibility.class.getClassLoader());
			Field pluginsField = findField(managerClass, "loadPlugins");
			if (pluginsField == null)
				throw new NoSuchFieldException(COREMOD_MANAGER + ".loadPlugins");
			pluginsField.setAccessible(true);
			Object pluginsObject = pluginsField.get(null);
			if (!(pluginsObject instanceof List))
				return;

			int removed = 0;
			Iterator<?> plugins = ((List<?>) pluginsObject).iterator();
			while (plugins.hasNext())
			{
				Object plugin = plugins.next();
				if (plugin != null && DEOBF_PLUGIN_NAME.equals(readPluginName(plugin)))
				{
					plugins.remove();
					removed++;
				}
			}

			FMLLog.log(Level.INFO, "[CoFHCore] Dedicated-server MCP queue guard removed " + removed + " pending CodeChickenCore remapper(s). Set -D" + OVERRIDE_PROPERTY + "=true to opt in.", new Object[0]);
		}
		catch (Exception error)
		{
			FMLLog.log(Level.WARN, "[CoFHCore] Could not inspect CodeChickenCore's pending MCP plugin: " + error, new Object[0]);
		}
	}

	private static String readPluginName(Object plugin) throws IllegalAccessException
	{
		Field nameField = findField(plugin.getClass(), "name");
		if (nameField == null)
			return null;
		nameField.setAccessible(true);
		Object name = nameField.get(plugin);
		return name instanceof String ? (String) name : null;
	}

	private static Field findField(Class<?> type, String name)
	{
		for (Class<?> current = type; current != null; current = current.getSuperclass())
		{
			try
			{
				return current.getDeclaredField(name);
			}
			catch (NoSuchFieldException ignored)
			{
			}
		}
		return null;
	}
}
