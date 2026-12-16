package com.gamerforea.cofh;

import com.google.common.base.Strings;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.Expose;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameData;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ActivatorConfig
{
	private static final List<ActivatorRule> RULES = new ArrayList<>();
	private static final File CFG_DIR = new File(Loader.instance().getConfigDir(), "Events");
	private static final File CFG_FILE = new File(CFG_DIR, "ThermalExpansion_ActivatorRules.json");
	private static final File OLD_CFG_FILE = new File(CFG_DIR, "ThermalExpansion_Activator.json");

	public static void init()
	{
		try
		{
			if (CFG_DIR.exists())
			{
				if (!CFG_DIR.isDirectory())
				{
					ModUtils.LOGGER.error("{} is not directory", CFG_DIR.getAbsolutePath());
					return;
				}
			}
			else if (!CFG_DIR.mkdirs())
			{
				ModUtils.LOGGER.error("Directory {} not exists and can't be created", CFG_DIR.getAbsolutePath());
				return;
			}

			try
			{
				if (CFG_FILE.exists())
					if (CFG_FILE.isFile())
						readConfig(CFG_FILE);
					else
						ModUtils.LOGGER.error("{} is not file", CFG_FILE.getAbsolutePath());
				else if (OLD_CFG_FILE.exists())
					if (OLD_CFG_FILE.isFile())
					{
						readOldConfig(OLD_CFG_FILE);
						if (!OLD_CFG_FILE.delete())
							ModUtils.LOGGER.warn("Old config file {} can't be deleted", OLD_CFG_FILE.getAbsolutePath());
						saveConfig();
					}
					else
						ModUtils.LOGGER.error("{} is not file", OLD_CFG_FILE.getAbsolutePath());
				else
					createNewActivatorConfig();
			}
			catch (Throwable throwable)
			{
				throwable.printStackTrace();
			}
		}
		finally
		{
			for (String s : EventConfig.activatorBlackList)
			{
				RULES.add(new ActivatorRule(s, false, false, ActivatorRule.RuleType.ITEM));
			}
		}
	}

	private static void createNewActivatorConfig()
	{
		RULES.add(new ActivatorRule("minecraft:stone", true, false, ActivatorRule.RuleType.ITEM));
		RULES.add(new ActivatorRule("minecraft:dirt", false, true, ActivatorRule.RuleType.BLOCK));
		RULES.add(new ActivatorRule("ThermalExpansion:Cache", false, false, ActivatorRule.RuleType.BOTH));
		saveConfig();
	}

	private static void saveConfig()
	{
		try
		{
			if (CFG_FILE.isFile() || CFG_FILE.createNewFile())
			{
				Gson gson = new GsonBuilder().setPrettyPrinting().create();
				try (PrintWriter writer = new PrintWriter(CFG_FILE, "UTF-8"))
				{
					gson.toJson(RULES, writer);
				}
			}
			else
				ModUtils.LOGGER.error("{} is not file and can't be created", CFG_FILE.getAbsolutePath());
		}
		catch (Throwable throwable)
		{
			throwable.printStackTrace();
		}
	}

	private static void readConfig(File file) throws IOException
	{
		try (FileReader reader = new FileReader(file))
		{
			ActivatorRule[] tmp = new Gson().fromJson(reader, ActivatorRule[].class);
			Collections.addAll(RULES, tmp);
		}
	}

	private static void readOldConfig(File file) throws IOException
	{
		try (FileReader reader = new FileReader(file))
		{
			OldActivatorRule[] tmp = new Gson().fromJson(reader, OldActivatorRule[].class);
			for (OldActivatorRule oldRule : tmp)
			{
				RULES.add(new ActivatorRule(oldRule.blockName, oldRule.rmb, oldRule.lmb, ActivatorRule.RuleType.BLOCK));
			}
		}
	}

	public static boolean canInteract(Block block, int meta, boolean rightClick)
	{
		for (ActivatorRule data : RULES)
		{
			if (EventConfig.activatorRulePolicy == 0)
			{
				if (!data.canInteract(block, meta, rightClick))
					return false;
			}
			else if (data.isMatch(block, meta))
				return data.canInteract(block, meta, rightClick);
		}
		return true;
	}

	public static boolean canInteract(ItemStack stack, boolean rightClick)
	{
		if (stack != null)
		{
			Item item = stack.getItem();
			int meta = stack.getItemDamage();
			NBTTagCompound nbt = stack.getTagCompound();
			for (ActivatorRule data : RULES)
			{
				if (EventConfig.activatorRulePolicy == 0)
				{
					if (!data.canInteract(item, meta, nbt, rightClick))
						return false;
				}
				else if (data.isMatch(item, meta, nbt))
					return data.canInteract(item, meta, nbt, rightClick);
			}
		}
		return true;
	}

	public static final class ActivatorRule
	{
		public String blockName = "";
		public String nbt = "";
		public boolean rightClick;
		public boolean leftClick;
		public RuleType type = RuleType.BOTH;

		@Expose(serialize = false, deserialize = false)
		private NBTTagCompound deserializedNbt;

		public ActivatorRule()
		{
		}

		public ActivatorRule(String blockName, String rightClick, String leftClick, RuleType type)
		{
			this(blockName, "", rightClick, leftClick, type);
		}

		public ActivatorRule(String blockName, boolean rightClick, boolean leftClick, RuleType type)
		{
			this(blockName, "", rightClick, leftClick, type);
		}

		public ActivatorRule(String blockName, String nbt, String rightClick, String leftClick, RuleType type)
		{
			this(blockName, nbt, parseBoolean(rightClick), parseBoolean(leftClick), type);
		}

		public ActivatorRule(String blockName, String nbt, boolean rightClick, boolean leftClick, RuleType type)
		{
			this.blockName = blockName;
			this.nbt = Strings.nullToEmpty(nbt);
			this.rightClick = rightClick;
			this.leftClick = leftClick;
			this.type = type;
		}

		public boolean canInteract(Block block, int meta, boolean rightClick)
		{
			return !this.isMatch(block, meta) || (rightClick ? this.rightClick : this.leftClick);
		}

		public boolean canInteract(ItemStack stack, boolean rightClick)
		{
			return stack == null || this.canInteract(stack.getItem(), stack.getItemDamage(), stack.getTagCompound(), rightClick);
		}

		public boolean canInteract(Item item, int meta, boolean rightClick)
		{
			return this.canInteract(item, meta, null, rightClick);
		}

		public boolean canInteract(Item item, int meta, NBTTagCompound nbt, boolean rightClick)
		{
			return !this.isMatch(item, meta, nbt) || (rightClick ? this.rightClick : this.leftClick);
		}

		public boolean isMatch(Block block, int meta)
		{
			if (block != null && this.type.isBlockRule)
			{
				String name = GameData.getBlockRegistry().getNameForObject(block);
				return name != null && (this.blockName.equals(name) || this.blockName.equals(name + ':' + meta));
			}
			return false;
		}

		public boolean isMatch(Item item, int meta, NBTTagCompound nbt)
		{
			if (item != null && this.type.isItemRule)
			{
				String name = GameData.getItemRegistry().getNameForObject(item);
				if (name != null && (this.blockName.equals(name) || this.blockName.equals(name + ':' + meta)))
				{
					NBTTagCompound nbtPattern = this.getNbt();
					return nbtPattern == null || nbtPattern.hasNoTags() || nbt != null && isMatch(nbtPattern, nbt);
				}
			}
			return false;
		}

		private NBTTagCompound getNbt()
		{
			if (this.deserializedNbt != null)
				return this.deserializedNbt;
			if (!Strings.isNullOrEmpty(this.nbt))
				try
				{
					NBTBase nbtBase = JsonToNBT.func_150315_a(this.nbt);
					if (nbtBase instanceof NBTTagCompound)
						return this.deserializedNbt = (NBTTagCompound) nbtBase;
				}
				catch (NBTException e)
				{
					e.printStackTrace();
				}
			return this.deserializedNbt = new NBTTagCompound();
		}

		private static boolean isMatch(NBTTagCompound nbtPattern, NBTTagCompound nbt)
		{
			for (String key : (Iterable<? extends String>) nbtPattern.func_150296_c())
			{
				NBTBase tagPattern = nbtPattern.getTag(key);
				if (!nbt.hasKey(key, tagPattern.getId()))
					return false;
				NBTBase tag = nbt.getTag(key);
				if (tagPattern instanceof NBTTagCompound && tag instanceof NBTTagCompound)
				{
					if (!isMatch((NBTTagCompound) tagPattern, (NBTTagCompound) tag))
						return false;
				}
				else if (!tagPattern.equals(tag))
					return false;
			}
			return true;
		}

		private static boolean parseBoolean(String s)
		{
			return s != null && (s.equalsIgnoreCase("true") || s.equalsIgnoreCase("allow"));
		}

		public enum RuleType
		{
			ITEM(true, false),
			BLOCK(false, true),
			BOTH(true, true);

			public final boolean isItemRule;
			public final boolean isBlockRule;

			RuleType(boolean isItemRule, boolean isBlockRule)
			{
				this.isItemRule = isItemRule;
				this.isBlockRule = isBlockRule;
			}
		}
	}

	public static final class OldActivatorRule
	{
		public String blockName;
		public boolean rmb;
		public boolean lmb;

		public OldActivatorRule(String blockName, boolean rmb, boolean lmb)
		{
			this.blockName = blockName;
			this.rmb = rmb;
			this.lmb = lmb;
		}
	}
}
