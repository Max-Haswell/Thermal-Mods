package cofh.thermalexpansion.block.workbench;

import cofh.core.render.IconRegistry;
import cofh.core.util.crafting.RecipeUpgrade;
import cofh.lib.util.helpers.ItemHelper;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.ThermalExpansion;
import cofh.thermalexpansion.block.BlockTEBase;
import cofh.thermalexpansion.block.TileInventory;
import cofh.thermalexpansion.block.strongbox.BlockStrongbox;
import cofh.thermalexpansion.util.crafting.TECraftingHandler;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.ArrayList;
import java.util.List;

public class BlockWorkbench extends BlockTEBase
{
	public static final String[] NAMES = { "creative", "basic", "hardened", "reinforced", "resonant" };
	public static final float[] HARDNESS = { -1.0F, 5.0F, 15.0F, 20.0F, 20.0F };
	public static final int[] RESISTANCE = { 1200, 15, 90, 120, 120 };
	public static boolean[] enable = new boolean[BlockWorkbench.Types.values().length];
	public static ItemStack workbenchCreative;
	public static ItemStack workbenchBasic;
	public static ItemStack workbenchHardened;
	public static ItemStack workbenchReinforced;
	public static ItemStack workbenchResonant;

	public BlockWorkbench()
	{
		super(Material.iron);
		this.setHardness(15.0F);
		this.setResistance(25.0F);
		this.setBlockName("thermalexpansion.workbench");
	}

	@Override
	public TileEntity createNewTileEntity(World var1, int var2)
	{
		return var2 >= Types.values().length ? null : var2 == Types.CREATIVE.ordinal() ? !enable[Types.CREATIVE.ordinal()] ? null : new TileWorkbenchCreative(var2) : new TileWorkbench(var2);
	}

	@Override
	public void getSubBlocks(Item var1, CreativeTabs var2, List var3)
	{
		if (enable[0])
			var3.add(new ItemStack(var1, 1, 0));

		for (int var4 = 1; var4 < BlockWorkbench.Types.values().length; ++var4)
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
				TileWorkbench var7 = (TileWorkbench) var1.getTileEntity(var2, var3, var4);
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
	public boolean isNormalCube(IBlockAccess var1, int var2, int var3, int var4)
	{
		return false;
	}

	@Override
	public boolean isOpaqueCube()
	{
		return true;
	}

	@Override
	public boolean isSideSolid(IBlockAccess var1, int var2, int var3, int var4, ForgeDirection var5)
	{
		return true;
	}

	@Override
	public boolean renderAsNormalBlock()
	{
		return true;
	}

	@Override
	public IIcon getIcon(int var1, int var2)
	{
		return var1 == 0 ? IconRegistry.getIcon("WorkbenchBottom", var2) : var1 == 1 ? IconRegistry.getIcon("WorkbenchTop", var2) : IconRegistry.getIcon("WorkbenchSide", var2);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerBlockIcons(IIconRegister var1)
	{
		for (int var2 = 0; var2 < BlockWorkbench.Types.values().length; ++var2)
		{
			IconRegistry.addIcon("WorkbenchBottom" + var2, "thermalexpansion:workbench/Workbench_" + StringHelper.titleCase(NAMES[var2]) + "_Bottom", var1);
			IconRegistry.addIcon("WorkbenchTop" + var2, "thermalexpansion:workbench/Workbench_" + StringHelper.titleCase(NAMES[var2]) + "_Top", var1);
			IconRegistry.addIcon("WorkbenchSide" + var2, "thermalexpansion:workbench/Workbench_" + StringHelper.titleCase(NAMES[var2]) + "_Side", var1);
		}

	}

	@Override
	public NBTTagCompound getItemStackTag(World var1, int var2, int var3, int var4)
	{
		NBTTagCompound var5 = super.getItemStackTag(var1, var2, var3, var4);
		TileWorkbench var6 = (TileWorkbench) var1.getTileEntity(var2, var3, var4);
		if (var6 != null)
		{
			if (var5 == null)
				var5 = new NBTTagCompound();

			var5.setByte("Mode", (byte) var6.selectedSchematic);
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
		TileWorkbench.initialize();
		TileWorkbenchCreative.initialize();
		workbenchCreative = new ItemStack(this, 1, BlockWorkbench.Types.CREATIVE.ordinal());
		workbenchBasic = new ItemStack(this, 1, BlockWorkbench.Types.BASIC.ordinal());
		workbenchHardened = new ItemStack(this, 1, BlockWorkbench.Types.HARDENED.ordinal());
		workbenchReinforced = new ItemStack(this, 1, BlockWorkbench.Types.REINFORCED.ordinal());
		workbenchResonant = new ItemStack(this, 1, BlockWorkbench.Types.RESONANT.ordinal());
		GameRegistry.registerCustomItemStack("workbenchCreative", workbenchCreative);
		GameRegistry.registerCustomItemStack("workbenchBasic", workbenchBasic);
		GameRegistry.registerCustomItemStack("workbenchHardened", workbenchHardened);
		GameRegistry.registerCustomItemStack("workbenchReinforced", workbenchReinforced);
		GameRegistry.registerCustomItemStack("workbenchResonant", workbenchResonant);
		return true;
	}

	@Override
	public boolean postInit()
	{
		if (enable[BlockWorkbench.Types.BASIC.ordinal()])
		{
			GameRegistry.addRecipe(new RecipeUpgrade(7, workbenchBasic, new Object[] { " X ", "ICI", " P ", 'C', Blocks.crafting_table, 'I', "ingotCopper", 'P', BlockStrongbox.strongboxBasic, 'X', Items.paper }));
			GameRegistry.addRecipe(ItemHelper.ShapedRecipe(workbenchBasic, "YXY", "ICI", "YPY", 'C', Blocks.crafting_table, 'I', "ingotCopper", 'P', Blocks.chest, 'X', Items.paper, 'Y', "ingotTin"));
		}

		if (enable[BlockWorkbench.Types.HARDENED.ordinal()])
		{
			GameRegistry.addRecipe(new RecipeUpgrade(workbenchHardened, new Object[] { " I ", "IXI", " I ", 'I', "ingotInvar", 'X', workbenchBasic }));
			GameRegistry.addRecipe(new RecipeUpgrade(7, workbenchHardened, new Object[] { "IPI", "CTC", "IBI", 'T', Blocks.crafting_table, 'C', "ingotCopper", 'B', BlockStrongbox.strongboxBasic, 'P', Items.paper, 'I', "ingotInvar" }));
		}

		if (enable[BlockWorkbench.Types.REINFORCED.ordinal()])
			GameRegistry.addRecipe(new RecipeUpgrade(workbenchReinforced, new Object[] { " I ", "IXI", " I ", 'I', "ingotSignalum", 'X', workbenchHardened }));

		if (enable[BlockWorkbench.Types.RESONANT.ordinal()])
			GameRegistry.addRecipe(new RecipeUpgrade(workbenchResonant, new Object[] { " I ", "IXI", " I ", 'I', "ingotEnderium", 'X', workbenchReinforced }));

		TECraftingHandler.addSecureRecipe(workbenchCreative);
		TECraftingHandler.addSecureRecipe(workbenchBasic);
		TECraftingHandler.addSecureRecipe(workbenchHardened);
		TECraftingHandler.addSecureRecipe(workbenchReinforced);
		TECraftingHandler.addSecureRecipe(workbenchResonant);
		return true;
	}

	static
	{
		String var0 = "Workbench.";
		enable[0] = ThermalExpansion.config.get(var0 + StringHelper.titleCase(NAMES[0]), "Enable", true);

		for (int var1 = 1; var1 < BlockWorkbench.Types.values().length; ++var1)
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
