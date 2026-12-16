package cofh.thermalexpansion.block.strongbox;

import cofh.core.enchantment.CoFHEnchantment;
import cofh.core.util.crafting.RecipeUpgrade;
import cofh.lib.util.helpers.ItemHelper;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.ThermalExpansion;
import cofh.thermalexpansion.block.BlockTEBase;
import cofh.thermalexpansion.block.TileInventory;
import cofh.thermalexpansion.util.crafting.TECraftingHandler;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

public class BlockStrongbox extends BlockTEBase
{
	public static final String[] NAMES = { "creative", "basic", "hardened", "reinforced", "resonant" };
	public static final float[] HARDNESS = { -1.0F, 5.0F, 15.0F, 20.0F, 20.0F };
	public static final int[] RESISTANCE = { 1200, 15, 90, 120, 120 };
	public static boolean[] enable = new boolean[BlockStrongbox.Types.values().length];
	public static ItemStack strongboxCreative;
	public static ItemStack strongboxBasic;
	public static ItemStack strongboxHardened;
	public static ItemStack strongboxReinforced;
	public static ItemStack strongboxResonant;

	public BlockStrongbox()
	{
		super(Material.iron);
		this.setHardness(20.0F);
		this.setResistance(120.0F);
		this.setBlockName("thermalexpansion.strongbox");
		this.setBlockBounds(0.0625F, 0.0F, 0.0625F, 0.9375F, 0.875F, 0.9375F);
	}

	@Override
	public TileEntity createNewTileEntity(World var1, int var2)
	{
		return var2 >= Types.values().length ? null : var2 == Types.CREATIVE.ordinal() ? !enable[Types.CREATIVE.ordinal()] ? null : new TileStrongboxCreative(var2) : new TileStrongbox(var2);
	}

	@Override
	public void getSubBlocks(Item var1, CreativeTabs var2, List var3)
	{
		if (enable[0])
			var3.add(new ItemStack(var1, 1, 0));

		for (int var4 = 1; var4 < BlockStrongbox.Types.values().length; ++var4)
		{
			var3.add(new ItemStack(var1, 1, var4));
		}

	}

	@Override
	public void onBlockPlacedBy(World var1, int var2, int var3, int var4, EntityLivingBase var5, ItemStack var6)
	{
		if (var1.getBlockMetadata(var2, var3, var4) == 0 && !enable[0])
			var1.setBlockToAir(var2, var3, var4);
		else
		{
			if (var6.stackTagCompound != null)
			{
				TileStrongbox var7 = (TileStrongbox) var1.getTileEntity(var2, var3, var4);
				var7.enchant = (byte) EnchantmentHelper.getEnchantmentLevel(CoFHEnchantment.holding.effectId, var6);
				var7.createInventory();
				if (var6.stackTagCompound.hasKey("Inventory"))
					var7.readInventoryFromNBT(var6.stackTagCompound);
			}

			super.onBlockPlacedBy(var1, var2, var3, var4, var5, var6);
		}
	}

	@Override
	public float getBlockHardness(World var1, int var2, int var3, int var4)
	{
		return HARDNESS[var1.getBlockMetadata(var2, var3, var4)];
	}

	@Override
	public float getExplosionResistance(Entity var1, World var2, int var3, int var4, int var5, double var6, double var8, double var10)
	{
		return (float) RESISTANCE[var2.getBlockMetadata(var3, var4, var5)];
	}

	@Override
	public int getRenderType()
	{
		return -1;
	}

	@Override
	public NBTTagCompound getItemStackTag(World var1, int var2, int var3, int var4)
	{
		NBTTagCompound var5 = super.getItemStackTag(var1, var2, var3, var4);
		TileStrongbox var6 = (TileStrongbox) var1.getTileEntity(var2, var3, var4);
		if (var6 != null)
		{
			if (var5 == null)
				var5 = new NBTTagCompound();

			if (var6.enchant > 0)
				CoFHEnchantment.addEnchantment(var5, CoFHEnchantment.holding.effectId, var6.enchant);

			var6.writeInventoryToNBT(var5);
		}

		return var5;
	}

	@Override
	public ArrayList<ItemStack> dismantleBlock(EntityPlayer var1, World var2, int var3, int var4, int var5, boolean var6)
	{
		NBTTagCompound var7 = this.getItemStackTag(var2, var3, var4, var5);
		TileEntity var8 = var2.getTileEntity(var3, var4, var5);
		if (var8 instanceof TileInventory)
			((TileInventory) var8).inventory = new ItemStack[((TileInventory) var8).inventory.length];

		return this.dismantleBlock(var1, var7, var2, var3, var4, var5, var6, false);
	}

	@Override
	public boolean canDismantle(EntityPlayer player, World world, int x, int y, int z)
	{
		// TODO gamerforEA code replace, old code:
		// return (world.getBlockMetadata(x, y, z) != Types.CREATIVE.ordinal() || CoreUtils.isOp(player)) && super.canDismantle(player, world, x, y, z);
		return (world.getBlockMetadata(x, y, z) != Types.CREATIVE.ordinal() || this.canCreativeDismantle(player)) && super.canDismantle(player, world, x, y, z);
		// TODO gamerforEA code end
	}

	@Override
	public boolean initialize()
	{
		TileStrongbox.initialize();
		TileStrongboxCreative.initialize();
		strongboxCreative = new ItemStack(this, 1, BlockStrongbox.Types.CREATIVE.ordinal());
		strongboxBasic = new ItemStack(this, 1, BlockStrongbox.Types.BASIC.ordinal());
		strongboxHardened = new ItemStack(this, 1, BlockStrongbox.Types.HARDENED.ordinal());
		strongboxReinforced = new ItemStack(this, 1, BlockStrongbox.Types.REINFORCED.ordinal());
		strongboxResonant = new ItemStack(this, 1, BlockStrongbox.Types.RESONANT.ordinal());
		GameRegistry.registerCustomItemStack("strongboxCreative", strongboxCreative);
		GameRegistry.registerCustomItemStack("strongboxBasic", strongboxBasic);
		GameRegistry.registerCustomItemStack("strongboxHardened", strongboxHardened);
		GameRegistry.registerCustomItemStack("strongboxReinforced", strongboxReinforced);
		GameRegistry.registerCustomItemStack("strongboxResonant", strongboxResonant);
		return true;
	}

	@Override
	public boolean postInit()
	{
		if (enable[BlockStrongbox.Types.BASIC.ordinal()])
			GameRegistry.addRecipe(ItemHelper.ShapedRecipe(strongboxBasic, " I ", "IXI", " I ", 'I', "ingotTin", 'X', Blocks.chest));

		if (enable[BlockStrongbox.Types.HARDENED.ordinal()])
		{
			GameRegistry.addRecipe(new RecipeUpgrade(strongboxHardened, new Object[] { " I ", "IXI", " I ", 'I', "ingotInvar", 'X', strongboxBasic }));
			GameRegistry.addRecipe(ItemHelper.ShapedRecipe(strongboxHardened, "IYI", "YXY", "IYI", 'I', "ingotInvar", 'X', Blocks.chest, 'Y', "ingotTin"));
		}

		if (enable[BlockStrongbox.Types.REINFORCED.ordinal()])
			GameRegistry.addRecipe(new RecipeUpgrade(strongboxReinforced, new Object[] { " G ", "GXG", " G ", 'X', strongboxHardened, 'G', "blockGlassHardened" }));

		if (enable[BlockStrongbox.Types.RESONANT.ordinal()])
			GameRegistry.addRecipe(new RecipeUpgrade(strongboxResonant, new Object[] { " I ", "IXI", " I ", 'I', "ingotEnderium", 'X', strongboxReinforced }));

		TECraftingHandler.addSecureRecipe(strongboxCreative);
		TECraftingHandler.addSecureRecipe(strongboxBasic);
		TECraftingHandler.addSecureRecipe(strongboxHardened);
		TECraftingHandler.addSecureRecipe(strongboxReinforced);
		TECraftingHandler.addSecureRecipe(strongboxResonant);
		return true;
	}

	static
	{
		String var0 = "Strongbox.";
		enable[0] = ThermalExpansion.config.get(var0 + StringHelper.titleCase(NAMES[0]), "Enable", true);

		for (int var1 = 1; var1 < BlockStrongbox.Types.values().length; ++var1)
		{
			enable[var1] = ThermalExpansion.config.get(var0 + StringHelper.titleCase(NAMES[var1]), "Recipe.Enable", true);
		}

	}

	public enum Types
	{
		CREATIVE,
		BASIC,
		HARDENED,
		REINFORCED,
		RESONANT
	}
}
