package cofh.asm;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.relauncher.FMLLaunchHandler;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.launchwrapper.LaunchClassLoader;
import org.apache.logging.log4j.Level;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.AbstractList;
import java.util.AbstractSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Prevents CodeChickenCore's optional MCP workspace setup on a dedicated
 * server. CCC has both a queued CCCDeobfPlugin and a separate static
 * ObfMapping initializer; both paths need independent guards.
 */
public final class CodeChickenCoreCompatibility
{
	private static final String COREMOD_MANAGER = "cpw.mods.fml.relauncher.CoreModManager";
	private static final String DEOBF_PLUGIN_NAME = "CCCDeobfPlugin";
	private static final String CCC_DEOBF_PROPERTY = "ccc.dev.deobfuscate";
	private static final String OVERRIDE_PROPERTY = "cofh.enableCodeChickenMcpRemapper";
	private static final String CCC_ASM_TRANSFORMER_EXCLUSION = "codechicken.lib.asm";
	private static volatile TransformerExclusionFilter transformerExclusionFilter;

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

			installCodeChickenMcpRemapperGuard();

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

	private static void installCodeChickenMcpRemapperGuard()
	{
		boolean exclusionFilterInstalled = false;
		try
		{
			transformerExclusionFilter = installTransformerExclusionFilter(Launch.classLoader);
			exclusionFilterInstalled = true;
		}
		catch (Throwable error)
		{
			FMLLog.log(Level.WARN, "[CoFHCore] Could not temporarily open CodeChickenCore's ASM package to guard its MCP remapper: " + error, new Object[0]);
		}

		try
		{
			Launch.classLoader.registerTransformer(CodeChickenMcpRemapperTransformer.class.getName());
			FMLLog.log(Level.INFO, "[CoFHCore] Installed the early CodeChickenCore ObfMapping guard" + (exclusionFilterInstalled ? " and temporary transformer-exclusion filter." : "."), new Object[0]);
		}
		catch (Throwable error)
		{
			FMLLog.log(Level.WARN, "[CoFHCore] Could not register the early CodeChickenCore ObfMapping guard: " + error, new Object[0]);
		}
	}

	private static TransformerExclusionFilter installTransformerExclusionFilter(LaunchClassLoader classLoader) throws Exception
	{
		if (classLoader == null)
			throw new IllegalStateException("Launch.classLoader is not initialized");

		Field exclusionField = findTransformerExclusionField(classLoader.getClass());
		if (exclusionField == null)
			throw new NoSuchFieldException("LaunchClassLoader transformer exclusion set");
			exclusionField.setAccessible(true);
		Object currentSet = exclusionField.get(classLoader);
		if (!(currentSet instanceof Set))
			throw new IllegalStateException(exclusionField.getName() + " is not a Set");

		TransformerExclusionFilter filter;
		Set<?> originalSet;
		if (currentSet instanceof TransformerExclusionFilter)
		{
			filter = (TransformerExclusionFilter) currentSet;
			originalSet = filter.delegate;
		}
		else
		{
			originalSet = (Set<?>) currentSet;
			filter = new TransformerExclusionFilter((Set<String>) originalSet);
		}

		int replacedFields = 0;
		for (Class<?> type = classLoader.getClass(); type != null; type = type.getSuperclass())
		{
			for (Field field : type.getDeclaredFields())
			{
				if (!isTransformerExclusionField(field))
					continue;
				field.setAccessible(true);
				Object value = field.get(classLoader);
				if (value == originalSet || value == filter)
				{
					if (value != filter)
						field.set(classLoader, filter);
					replacedFields++;
				}
			}
		}
		if (replacedFields == 0)
			throw new IllegalStateException("Could not replace the LaunchClassLoader transformer exclusion set");

		filter.removeCodeChickenLibExclusions();
		return filter;
	}

	private static Field findTransformerExclusionField(Class<?> type)
	{
		for (Class<?> current = type; current != null; current = current.getSuperclass())
		{
			for (Field field : current.getDeclaredFields())
			{
				if (isTransformerExclusionField(field))
					return field;
			}
		}
		return null;
	}

	private static boolean isTransformerExclusionField(Field field)
	{
		String name = field.getName().toLowerCase(Locale.ENGLISH);
		return !Modifier.isStatic(field.getModifiers())
				&& Set.class.isAssignableFrom(field.getType())
				&& name.contains("transformer")
				&& (name.contains("exception") || name.contains("exclusion"));
	}

	public static void restoreCodeChickenLibTransformerExclusion()
	{
		TransformerExclusionFilter filter = transformerExclusionFilter;
		if (filter != null)
		{
			filter.allowCodeChickenLibExclusion();
			return;
		}

		try
		{
			if (Launch.classLoader != null)
				Launch.classLoader.addTransformerExclusion(CCC_ASM_TRANSFORMER_EXCLUSION);
		}
		catch (Throwable ignored)
		{
		}
	}

	public static void initializeCodeChickenMcpMappingsIfAllowed()
	{
		if (!shouldInitializeCoFHMcpMappings())
		{
			FMLLog.log(Level.INFO, "[CoFHCore] Skipping CodeChickenCore's own MCP mapping initialization on the dedicated server.", new Object[0]);
			return;
		}

		try
		{
			Class<?> mappingClass = Class.forName("codechicken.lib.asm.ObfMapping", false, Launch.classLoader);
			Method loadRemapper = mappingClass.getDeclaredMethod("loadMCPRemapper");
			loadRemapper.setAccessible(true);
			loadRemapper.invoke(null);
		}
		catch (InvocationTargetException error)
		{
			Throwable cause = error.getCause();
			if (cause instanceof RuntimeException)
				throw (RuntimeException) cause;
			if (cause instanceof Error)
				throw (Error) cause;
			throw new RuntimeException("CodeChickenCore MCP mapping initialization failed", cause);
		}
		catch (Exception error)
		{
			throw new RuntimeException("Could not initialize CodeChickenCore MCP mappings", error);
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

	private static final class TransformerExclusionFilter extends AbstractSet<String>
	{
		private final Set<String> delegate;
		private volatile boolean allowCodeChickenExclusion;

		private TransformerExclusionFilter(Set<String> delegate)
		{
			this.delegate = delegate;
		}

		@Override
		public Iterator<String> iterator()
		{
			return delegate.iterator();
		}

		@Override
		public int size()
		{
			return delegate.size();
		}

		@Override
		public boolean add(String prefix)
		{
			if (!allowCodeChickenExclusion && isCodeChickenLibExclusion(prefix))
				return false;
			return delegate.add(prefix);
		}

		private void removeCodeChickenLibExclusions()
		{
			Iterator<String> exclusions = delegate.iterator();
			while (exclusions.hasNext())
			{
				if (isCodeChickenLibExclusion(exclusions.next()))
					exclusions.remove();
			}
		}

		private void allowCodeChickenLibExclusion()
		{
			allowCodeChickenExclusion = true;
			delegate.add(CCC_ASM_TRANSFORMER_EXCLUSION);
		}

		private static boolean isCodeChickenLibExclusion(String prefix)
		{
			return CCC_ASM_TRANSFORMER_EXCLUSION.equals(prefix)
					|| (CCC_ASM_TRANSFORMER_EXCLUSION + ".").equals(prefix)
					|| (CCC_ASM_TRANSFORMER_EXCLUSION + ".ObfMapping").equals(prefix);
		}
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
