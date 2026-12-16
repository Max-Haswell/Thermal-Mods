package com.gamerforea.cofh;

import com.google.common.collect.Sets;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameData;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.config.Configuration;

import java.io.File;
import java.util.Set;

import static net.minecraftforge.common.config.Configuration.CATEGORY_GENERAL;

public final class EventConfig
{
	private static final String CATEGORY_PERFORMANCE = "performance";

	public static boolean activatorEvent = true;
	public static boolean activatorEventCache = false;
	public static boolean activatorNoContinuousUsing = true;
	public static boolean clearInvOnBreak = true;
	public static boolean tankCreativeNoChangeFluid = false;
	public static boolean fixMaxStackSize = false;
	public static boolean fixMaxDamage = true;

	public static boolean useFastEntityAABBCheck = false;
	public static boolean useFastDuctChunkUnloadCheck = false;
	public static int skipDuctTicksAmount = 0;
	public static boolean disableTesseractRecursion = false;

	public static boolean paranoidNetwork = true;
	public static boolean superParanoidNetwork = true;

	public static boolean fluidDamage = true;

	public static String bypassSecurityPermission = "cofh.bypasssecurity";
	public static String creativeDismantlePermission = "cofh.creativedismantle";

	public static boolean plateTeleportPlayerAndItemOnly = true;
	public static int activatorRulePolicy = 0;


	public static final Set<String> activatorBlackList = Sets.newHashSet("minecraft:stone", "IC2:blockMachine:5");
	public static final Set<String> activatorContinuousWhiteList = Sets.newHashSet();
	public static final Set<String> servoItemBlackList = Sets.newHashSet();
	public static final Set<String> assemblerBlackList = Sets.newHashSet();
	public static final Set<String> breakerBlackList = Sets.newHashSet();
	public static final Set<String> pipeBlackList = Sets.newHashSet();

	public static void init()
	{
		try
		{
			File configDir = new File(Loader.instance().getConfigDir(), "Events");
			if (!configDir.isDirectory() && !configDir.mkdirs())
				throw new IllegalStateException("Cannot create config directory " + configDir.getAbsolutePath());
			Configuration cfg = new Configuration(new File(configDir, "ThermalMods.cfg"));
			cfg.load();
			String c = CATEGORY_GENERAL;

			activatorEvent = cfg.getBoolean("activatorEvent", c, activatorEvent, "Активатор (взаимодействие с блоками/сущностями)");
			activatorEventCache = cfg.getBoolean("activatorEventCache", c, activatorEventCache, "Кэш Активатора (может повысить производительность, но замедлит реакцию механизма на изменения в системе прав)");
			activatorNoContinuousUsing = cfg.getBoolean("activatorNoContinuousUsing", c, activatorNoContinuousUsing, "Запрет для Активатора на использование луков, еды и пр. предметов продолжительного действия");
			clearInvOnBreak = cfg.getBoolean("clearInvOnBreak", c, clearInvOnBreak, "Очистка инвентаря блока при разрушении (защита от дюпа)");
			tankCreativeNoChangeFluid = cfg.getBoolean("tankCreativeNoChangeFluid", c, tankCreativeNoChangeFluid, "Запретить менять тип жидкости в Творческой цистерне");
			fixMaxStackSize = cfg.getBoolean("fixMaxStackSize", c, fixMaxStackSize, "Исправление максимального размера стака некоторых предметов");
			fixMaxDamage = cfg.getBoolean("fixMaxDamage", c, fixMaxDamage, "Исправление максимального subId некоторых предметов (фикс получения творческих предметов через наковальню)");

			useFastEntityAABBCheck = cfg.getBoolean("useFastEntityAABBCheck", c, useFastEntityAABBCheck, "Использовать оптимальный алгоритм поиска коллизий AABB мобов");
			useFastDuctChunkUnloadCheck = cfg.getBoolean("useFastDuctChunkUnloadCheck", c, useFastDuctChunkUnloadCheck, "Использовать оптимальный алгоритм проверки выгрузки соседних чанков для труб (в некоторых случаях [если кто-то работает с коллекцией чанков в тайлах труб напрямую] может быть небезопасно)");
			skipDuctTicksAmount = cfg.getInt("skipDuctTicksAmount", c, skipDuctTicksAmount, 0, Integer.MAX_VALUE, "Количество тиков, пропускаемых трубами (0 - без пропусков) (временно не работает)");
			disableTesseractRecursion = cfg.getBoolean("disableTesseractRecursion", CATEGORY_PERFORMANCE, disableTesseractRecursion, "Запрет рекурсивной работы Тессеракта (фикс краша, оптимизация)");

			paranoidNetwork = cfg.getBoolean("paranoidNetwork", c, paranoidNetwork, "Расширенные проверки в сетевом коде (больше безопасность, но есть риск поломки какого-то функционала)");
			superParanoidNetwork = cfg.getBoolean("superParanoidNetwork", c, superParanoidNetwork, "Расширенные проверки в сетевом коде (больше безопасность, но есть риск поломки какого-то функционала)");

			fluidDamage = cfg.getBoolean("fluidDamage", c, fluidDamage, "Нанесение урона жидкостями");

			bypassSecurityPermission = cfg.getString("bypassSecurityPermission", c, bypassSecurityPermission, "Разрешение для обхода защиты блоков и предметов");
			creativeDismantlePermission = cfg.getString("creativeDismantlePermission", c, creativeDismantlePermission, "Разрешение для демонтирования творческих блоков");

			plateTeleportPlayerAndItemOnly = cfg.getBoolean("plateTeleportPlayerAndItemOnly", c, plateTeleportPlayerAndItemOnly, "Разрешить телепортацию с помощью Телепортирующей пластины и Транслокационной пластины только для игроков и предметов");

			activatorRulePolicy = cfg.getInt("activatorRulePolicy", c, activatorRulePolicy, 0, 1, "Политика использования списка правил Активатора (0 - отмена работы при наличии запрета вне зависимости от порядка; 1 - решение принимается первым подходящим правилом)");


			readStringSet(cfg, "activatorBlackList", c, "Чёрный список предметов для Активатора", activatorBlackList);
			readStringSet(cfg, "activatorContinuousWhiteList", c, "Белый список 'зажимаемых' предметов для Активатора", activatorContinuousWhiteList);
			readStringSet(cfg, "servoItemBlackList", c, "Чёрный список предметов для Труб", servoItemBlackList);
			readStringSet(cfg, "assemblerBlackList", c, "Чёрный список предметов для Циклического сборщика", assemblerBlackList);
			readStringSet(cfg, "breakerBlackList", c, "Чёрный список предметов для Разрушителя территории", breakerBlackList);
			readStringSet(cfg, "pipeBlackList", c, "Чёрный список подключаемых блоков для труб", pipeBlackList);

			cfg.save();

			ActivatorConfig.init();
		}
		catch (Throwable throwable)
		{
			System.err.println("Failed load config. Use default values.");
			throwable.printStackTrace();
		}
	}

	public static boolean inList(Set<String> list, ItemStack stack)
	{
		return stack != null && !list.isEmpty() && inList(list, stack.getItem(), stack.getItemDamage());
	}

	public static boolean inList(Set<String> list, Item item, int meta)
	{
		if (list.isEmpty())
			return false;

		if (item instanceof ItemBlock)
			return inList(list, ((ItemBlock) item).field_150939_a, meta);

		return inList(list, getId(item), meta);
	}

	public static boolean inList(Set<String> list, Block block, int meta)
	{
		return !list.isEmpty() && inList(list, getId(block), meta);
	}

	private static boolean inList(Set<String> list, String id, int meta)
	{
		return id != null && (list.contains(id) || list.contains(id + ':' + meta));
	}

	private static void readStringSet(Configuration cfg, String name, String category, String comment, Set<String> def)
	{
		Set<String> temp = getStringSet(cfg, name, category, comment, def);
		def.clear();
		def.addAll(temp);
	}

	private static Set<String> getStringSet(Configuration cfg, String name, String category, String comment, Set<String> def)
	{
		return getStringSet(cfg, name, category, comment, def.toArray(new String[0]));
	}

	private static Set<String> getStringSet(Configuration cfg, String name, String category, String comment, String... def)
	{
		return Sets.newHashSet(cfg.getStringList(name, category, def, comment));
	}

	private static String getId(Item item)
	{
		return GameData.getItemRegistry().getNameForObject(item);
	}

	private static String getId(Block block)
	{
		return GameData.getBlockRegistry().getNameForObject(block);
	}

	static
	{
		init();
	}
}
