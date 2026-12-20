package cofh.thermaldynamics.util;

import cpw.mods.fml.common.registry.GameData;
import net.minecraft.block.Block;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.lang.reflect.Field;
import java.net.URL;
import java.security.CodeSource;
import java.util.Set;

/**
 * Optional Thermal Mods additions to CoFHCore's EventConfig are accessed
 * reflectively so ThermalDynamics remains binary-compatible with older
 * CoFHCore builds that do not expose them.
 */
public final class EventConfigCompat
{
	private static final String EVENT_CONFIG_CLASS = "com.gamerforea.cofh.EventConfig";
	private static final Logger LOGGER = LogManager.getLogger("ThermalDynamics");
	private static final Class<?> EVENT_CONFIG = findEventConfigClass();
	private static final Field FAST_DUCT_CHUNK_UNLOAD_CHECK_FIELD = findField("useFastDuctChunkUnloadCheck");
	private static final Field PIPE_BLACKLIST_FIELD = findField("pipeBlackList");
	private static final Field SKIP_DUCT_TICKS_AMOUNT_FIELD = findField("skipDuctTicksAmount");

	static
	{
		logEventConfigOrigin();
	}

	private EventConfigCompat()
	{
	}

	private static Class<?> findEventConfigClass()
	{
		try
		{
			return Class.forName(EVENT_CONFIG_CLASS, false, EventConfigCompat.class.getClassLoader());
		}
		catch (Exception ignored)
		{
			return null;
		}
		catch (LinkageError ignored)
		{
			return null;
		}
	}

	private static void logEventConfigOrigin()
	{
		if (EVENT_CONFIG == null)
		{
			LOGGER.warn("[ThermalDynamics] Could not resolve " + EVENT_CONFIG_CLASS + "; optional EventConfig settings will use safe defaults.");
			return;
		}

		String origin = "<unknown>";
		try
		{
			CodeSource codeSource = EVENT_CONFIG.getProtectionDomain().getCodeSource();
			if (codeSource != null && codeSource.getLocation() != null)
				origin = codeSource.getLocation().toExternalForm();
		}
		catch (Exception ignored)
		{
		}
		catch (LinkageError ignored)
		{
		}

		if ("<unknown>".equals(origin))
			try
			{
				URL resource = EVENT_CONFIG.getResource("/com/gamerforea/cofh/EventConfig.class");
				if (resource != null)
					origin = resource.toExternalForm();
			}
			catch (Exception ignored)
			{
			}
			catch (LinkageError ignored)
			{
			}

		LOGGER.info("[ThermalDynamics] Runtime EventConfig resolved from " + origin + " (pipeBlackList=" + (PIPE_BLACKLIST_FIELD != null) + ", skipDuctTicksAmount=" + (SKIP_DUCT_TICKS_AMOUNT_FIELD != null) + ", useFastDuctChunkUnloadCheck=" + (FAST_DUCT_CHUNK_UNLOAD_CHECK_FIELD != null) + ").");
	}

	private static Field findField(String name)
	{
		if (EVENT_CONFIG == null)
			return null;
		try
		{
			Field field = EVENT_CONFIG.getDeclaredField(name);
			field.setAccessible(true);
			return field;
		}
		catch (Exception ignored)
		{
			return null;
		}
		catch (LinkageError ignored)
		{
			return null;
		}
	}

	private static Object readStaticField(Field field)
	{
		if (field == null)
			return null;
		try
		{
			return field.get(null);
		}
		catch (Exception ignored)
		{
			return null;
		}
		catch (LinkageError ignored)
		{
			return null;
		}
	}

	public static boolean isFastDuctChunkUnloadCheckEnabled()
	{
		Object value = readStaticField(FAST_DUCT_CHUNK_UNLOAD_CHECK_FIELD);
		return value instanceof Boolean && ((Boolean) value).booleanValue();
	}

	public static boolean isPipeBlacklisted(Block block, int metadata)
	{
		if (block == null)
			return false;
		Object value = readStaticField(PIPE_BLACKLIST_FIELD);
		if (!(value instanceof Set))
			return false;

		Set<?> blacklist = (Set<?>) value;
		if (blacklist.isEmpty())
			return false;

		try
		{
			String blockId = GameData.getBlockRegistry().getNameForObject(block);
			return blockId != null && (blacklist.contains(blockId) || blacklist.contains(blockId + ':' + metadata));
		}
		catch (RuntimeException ignored)
		{
			return false;
		}
		catch (LinkageError ignored)
		{
			return false;
		}
	}

	public static int getSkipDuctTicksAmount()
	{
		Object value = readStaticField(SKIP_DUCT_TICKS_AMOUNT_FIELD);
		return value instanceof Number ? Math.max(0, ((Number) value).intValue()) : 0;
	}
}
