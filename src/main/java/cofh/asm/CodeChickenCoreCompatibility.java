package cofh.asm;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.relauncher.FMLLaunchHandler;
import cpw.mods.fml.relauncher.Side;
import org.apache.logging.log4j.Level;

import java.lang.reflect.Field;
import java.util.AbstractList;
import java.util.Iterator;
import java.util.List;

/**
 * Prevents CodeChickenCore's optional MCP workspace setup from being queued on
 * a dedicated server. CodeChickenCore adds CCCDeobfPlugin from its own plugin
 * constructor, so a one-time queue scan alone can run too early.
 */
public final class CodeChickenCoreCompatibility
{
	private static final String COREMOD_MANAGER = "cpw.mods.fml.relauncher.CoreModManager";
	private static final String DEOBF_PLUGIN_NAME = "CCCDeobfPlugin";
	private static final String CCC_DEOBF_PROPERTY = "ccc.dev.deobfuscate";
	private static final String OVERRIDE_PROPERTY = "cofh.enableCodeChickenMcpRemapper";

	private CodeChickenCoreCompatibility()
	{
	}

	public static boolean isMcpRemapperOverrideEnabled()
	{
		return Boolean.getBoolean(OVERRIDE_PROPERTY);
	}

	public static boolean shouldInitializeCoFHMcpMappings()
	{
		return FMLLaunchHandler.side() != Side.SERVER || isMcpRemapperOverrideEnabled();
	}

	public static void suppressMcpPluginOnDedicatedServer()
	{
		if (isMcpRemapperOverrideEnabled() || FMLLaunchHandler.side() != Side.SERVER)
			return;

		try
		{
			// CodeChickenCore checks this property when its plugin is constructed.
			// Set it before that can happen, then guard against a later queue insertion too.
			try
			{
				System.setProperty(CCC_DEOBF_PROPERTY, "false");
			}
			catch (SecurityException error)
			{
				FMLLog.log(Level.WARN, "[CoFHCore] Could not disable " + CCC_DEOBF_PROPERTY + ": " + error, new Object[0]);
			}

			Class<?> managerClass = Class.forName(COREMOD_MANAGER, false, CodeChickenCoreCompatibility.class.getClassLoader());
			Field pluginsField = findField(managerClass, "loadPlugins");
			if (pluginsField == null)
				throw new NoSuchFieldException(COREMOD_MANAGER + ".loadPlugins");
			pluginsField.setAccessible(true);
			Object pluginsObject = pluginsField.get(null);
			if (!(pluginsObject instanceof List))
				throw new IllegalStateException(COREMOD_MANAGER + ".loadPlugins is not initialized");

			List pluginsList = (List) pluginsObject;
			int removed = 0;
			Iterator<?> plugins = pluginsList.iterator();
			while (plugins.hasNext())
			{
				if (isMcpPlugin(plugins.next()))
				{
					plugins.remove();
					removed++;
				}
			}

			if (!(pluginsList instanceof McpPluginQueue))
				pluginsField.set(null, new McpPluginQueue(pluginsList));

			FMLLog.log(Level.INFO, "[CoFHCore] Dedicated-server policy set " + CCC_DEOBF_PROPERTY + "=false, removed " + removed + " queued CodeChickenCore remapper(s), and installed a late-insertion filter. Set -D" + OVERRIDE_PROPERTY + "=true to opt in.", new Object[0]);
		}
		catch (Exception error)
		{
			FMLLog.log(Level.WARN, "[CoFHCore] Could not guard CodeChickenCore's MCP plugin queue: " + error, new Object[0]);
		}
	}

	private static boolean isMcpPlugin(Object plugin)
	{
		if (plugin == null)
			return false;
		try
		{
			Field nameField = findField(plugin.getClass(), "name");
			if (nameField == null)
				return false;
			nameField.setAccessible(true);
			return DEOBF_PLUGIN_NAME.equals(nameField.get(plugin));
		}
		catch (Exception ignored)
		{
			return false;
		}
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

	private static final class McpPluginQueue extends AbstractList<Object>
	{
		private final List delegate;

		private McpPluginQueue(List delegate)
		{
			this.delegate = delegate;
		}

		@Override
		public Object get(int index)
		{
			return delegate.get(index);
		}

		@Override
		public int size()
		{
			return delegate.size();
		}

		@Override
		public void add(int index, Object element)
		{
			if (isMcpPlugin(element))
			{
				FMLLog.log(Level.INFO, "[CoFHCore] Blocked a late CodeChickenCore MCP plugin insertion on the dedicated server.", new Object[0]);
				return;
			}
			delegate.add(index, element);
			modCount++;
		}

		@Override
		public Object set(int index, Object element)
		{
			if (isMcpPlugin(element))
			{
				FMLLog.log(Level.INFO, "[CoFHCore] Blocked a late CodeChickenCore MCP plugin insertion on the dedicated server.", new Object[0]);
				return delegate.get(index);
			}
			return delegate.set(index, element);
		}

		@Override
		public Object remove(int index)
		{
			Object removed = delegate.remove(index);
			modCount++;
			return removed;
		}
	}
}
