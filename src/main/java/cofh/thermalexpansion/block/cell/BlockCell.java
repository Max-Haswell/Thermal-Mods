package cofh.thermalexpansion.block.cell;

import cofh.core.render.IconRegistry;
import cofh.core.util.crafting.RecipeUpgradeOverride;
import cofh.lib.util.helpers.BlockHelper;
import cofh.lib.util.helpers.ItemHelper;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.ThermalExpansion;
import cofh.thermalexpansion.block.BlockTEBase;
import cofh.thermalexpansion.block.simple.BlockFrame;
import cofh.thermalexpansion.core.TEProps;
import cofh.thermalexpansion.item.TEItems;
import cofh.thermalexpansion.util.crafting.PulverizerManager;
import cofh.thermalexpansion.util.crafting.TECraftingHandler;
import cofh.thermalexpansion.util.helpers.ReconfigurableHelper;
import cofh.thermalfoundation.item.TFItems;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.List;

public class BlockCell extends BlockTEBase
{
	public static final String[] NAMES = { "creative", "basic", "hardened", "reinforced", "resonant" };
	public static final float[] HARDNESS = { -1.0F, 5.0F, 15.0F, 20.0F, 20.0F };
	public static final int[] RESISTANCE = { 1200, 15, 90, 120, 120 };
	public static boolean[] enable = new boolean[BlockCell.Types.values().length];
	public static final String TEXTURE_DEFAULT = "CellConfig_";
	public static final String TEXTURE_CB = "CellConfig_CB_";
	public static String textureSelection;
	public static ItemStack cellCreative;
	public static ItemStack cellBasic;
	public static ItemStack cellHardened;
	public static ItemStack cellReinforced;
	public static ItemStack cellResonant;

	public BlockCell()
	{
		super(Material.iron);
		this.setHardness(20.0F);
		this.setResistance(120.0F);
		this.setBlockName("thermalexpansion.cell");
	}

	@Override
	public TileEntity createNewTileEntity(World var1, int var2)
	{
		return var2 >= Types.values().length ? null : var2 == Types.CREATIVE.ordinal() ? !enable[Types.CREATIVE.ordinal()] ? null : new TileCellCreative(var2) : new TileCell(var2);
	}

	@Override
	public void getSubBlocks(Item var1, CreativeTabs var2, List var3)
	{
		if (enable[0])
			var3.add(ItemBlockCell.setDefaultTag(new ItemStack(var1, 1, 0), -1));

		for (int var4 = 1; var4 < BlockCell.Types.values().length; ++var4)
		{
			var3.add(ItemBlockCell.setDefaultTag(new ItemStack(var1, 1, var4), 0));
			var3.add(ItemBlockCell.setDefaultTag(new ItemStack(var1, 1, var4), TileCell.CAPACITY[var4]));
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
				TileCell var7 = (TileCell) var1.getTileEntity(var2, var3, var4);
				var7.setEnergyStored(var6.stackTagCompound.getInteger("Energy"));
				var7.energySend = var6.stackTagCompound.getInteger("Send");
				var7.energyReceive = var6.stackTagCompound.getInteger("Recv");
				int var8 = BlockHelper.determineXZPlaceFacing(var5);
				byte var9 = ReconfigurableHelper.getFacing(var6);
				byte[] var10 = ReconfigurableHelper.getSideCache(var6, var7.getDefaultSides());
				var7.sideCache[0] = var10[0];
				var7.sideCache[1] = var10[1];
				var7.sideCache[var8] = var10[var9];
				var7.sideCache[BlockHelper.getLeftSide(var8)] = var10[BlockHelper.getLeftSide(var9)];
				var7.sideCache[BlockHelper.getRightSide(var8)] = var10[BlockHelper.getRightSide(var9)];
				var7.sideCache[BlockHelper.getOppositeSide(var8)] = var10[BlockHelper.getOppositeSide(var9)];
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
	public int getRenderBlockPass()
	{
		return 1;
	}

	@Override
	public int getRenderType()
	{
		return TEProps.renderIdCell;
	}

	@Override
	public boolean canRenderInPass(int var1)
	{
		renderPass = var1;
		return var1 < 2;
	}

	@Override
	public boolean hasComparatorInputOverride()
	{
		return true;
	}

	@Override
	public boolean isSideSolid(IBlockAccess var1, int var2, int var3, int var4, ForgeDirection var5)
	{
		return true;
	}

	@Override
	public IIcon getIcon(int var1, int var2)
	{
		return IconRegistry.getIcon("Cell" + 2 * var2);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerBlockIcons(IIconRegister var1)
	{
		for (int var2 = 0; var2 < 9; ++var2)
		{
			IconRegistry.addIcon("CellMeter" + var2, "thermalexpansion:cell/Cell_Meter_" + var2, var1);
		}

		IconRegistry.addIcon("CellMeterCreative", "thermalexpansion:cell/Cell_Meter_Creative", var1);
		IconRegistry.addIcon("Cell0", "thermalexpansion:cell/Cell_Creative", var1);
		IconRegistry.addIcon("Cell1", "thermalexpansion:cell/Cell_Creative_Inner", var1);
		IconRegistry.addIcon("Cell2", "thermalexpansion:cell/Cell_Basic", var1);
		IconRegistry.addIcon("Cell3", "thermalexpansion:cell/Cell_Basic_Inner", var1);
		IconRegistry.addIcon("Cell4", "thermalexpansion:cell/Cell_Hardened", var1);
		IconRegistry.addIcon("Cell5", "thermalexpansion:cell/Cell_Hardened_Inner", var1);
		IconRegistry.addIcon("Cell6", "thermalexpansion:cell/Cell_Reinforced", var1);
		IconRegistry.addIcon("Cell7", "thermalexpansion:cell/Cell_Reinforced_Inner", var1);
		IconRegistry.addIcon("Cell8", "thermalexpansion:cell/Cell_Resonant", var1);
		IconRegistry.addIcon("Cell9", "thermalexpansion:cell/Cell_Resonant_Inner", var1);
		IconRegistry.addIcon("CellConfig_0", "thermalexpansion:config/Config_None", var1);
		IconRegistry.addIcon("CellConfig_1", "thermalexpansion:cell/Cell_Config_Orange", var1);
		IconRegistry.addIcon("CellConfig_2", "thermalexpansion:cell/Cell_Config_Blue", var1);
		IconRegistry.addIcon("CellConfig_CB_0", "thermalexpansion:config/Config_None", var1);
		IconRegistry.addIcon("CellConfig_CB_1", "thermalexpansion:cell/Cell_Config_Orange_CB", var1);
		IconRegistry.addIcon("CellConfig_CB_2", "thermalexpansion:cell/Cell_Config_Blue_CB", var1);
		IconRegistry.addIcon("StorageRedstone", "thermalexpansion:cell/Cell_Center_Solid", var1);
	}

	@Override
	public NBTTagCompound getItemStackTag(World var1, int var2, int var3, int var4)
	{
		NBTTagCompound var5 = super.getItemStackTag(var1, var2, var3, var4);
		TileCell var6 = (TileCell) var1.getTileEntity(var2, var3, var4);
		if (var6 != null)
		{
			if (var5 == null)
				var5 = new NBTTagCompound();

			ReconfigurableHelper.setItemStackTagReconfig(var5, var6);
			var5.setInteger("Energy", var6.getEnergyStored(ForgeDirection.UNKNOWN));
			var5.setInteger("Send", var6.energySend);
			var5.setInteger("Recv", var6.energyReceive);
		}

		return var5;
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
		TileCell.initialize();
		TileCellCreative.initialize();
		cellCreative = new ItemStack(this, 1, BlockCell.Types.CREATIVE.ordinal());
		cellBasic = new ItemStack(this, 1, BlockCell.Types.BASIC.ordinal());
		cellHardened = new ItemStack(this, 1, BlockCell.Types.HARDENED.ordinal());
		cellReinforced = new ItemStack(this, 1, BlockCell.Types.REINFORCED.ordinal());
		cellResonant = new ItemStack(this, 1, BlockCell.Types.RESONANT.ordinal());
		ItemBlockCell.setDefaultTag(cellCreative, 0);
		ItemBlockCell.setDefaultTag(cellBasic, 0);
		ItemBlockCell.setDefaultTag(cellHardened, 0);
		ItemBlockCell.setDefaultTag(cellReinforced, 0);
		ItemBlockCell.setDefaultTag(cellResonant, 0);
		GameRegistry.registerCustomItemStack("cellCreative", cellCreative);
		GameRegistry.registerCustomItemStack("cellBasic", cellBasic);
		GameRegistry.registerCustomItemStack("cellHardened", cellHardened);
		GameRegistry.registerCustomItemStack("cellReinforced", cellReinforced);
		GameRegistry.registerCustomItemStack("cellResonant", cellResonant);
		return true;
	}

	@Override
	public boolean postInit()
	{
		if (enable[BlockCell.Types.BASIC.ordinal()])
		{
			GameRegistry.addRecipe(ItemHelper.ShapedRecipe(cellBasic, " I ", "IXI", " P ", 'I', "ingotCopper", 'X', BlockFrame.frameCellBasic, 'P', TEItems.powerCoilElectrum));
			PulverizerManager.addRecipe(4000, cellBasic, ItemHelper.cloneStack(Items.redstone, 8), ItemHelper.cloneStack(TFItems.ingotLead, 3));
		}

		if (enable[BlockCell.Types.HARDENED.ordinal()])
		{
			GameRegistry.addRecipe(ItemHelper.ShapedRecipe(cellHardened, " I ", "IXI", " P ", 'I', "ingotCopper", 'X', BlockFrame.frameCellHardened, 'P', TEItems.powerCoilElectrum));
			GameRegistry.addRecipe(new RecipeUpgradeOverride(cellHardened, new Object[] { " I ", "IXI", " I ", 'I', "ingotInvar", 'X', cellBasic }).addInteger("Send", TileCell.MAX_SEND[1], TileCell.MAX_SEND[2]).addInteger("Recv", TileCell.MAX_RECEIVE[1], TileCell.MAX_RECEIVE[2]));
			GameRegistry.addRecipe(ItemHelper.ShapedRecipe(cellHardened, "IYI", "YXY", "IPI", 'I', "ingotInvar", 'X', BlockFrame.frameCellBasic, 'Y', "ingotCopper", 'P', TEItems.powerCoilElectrum));
			PulverizerManager.addRecipe(4000, cellHardened, ItemHelper.cloneStack(Items.redstone, 8), ItemHelper.cloneStack(TFItems.ingotInvar, 3));
		}

		if (enable[BlockCell.Types.REINFORCED.ordinal()])
			GameRegistry.addRecipe(ItemHelper.ShapedRecipe(cellReinforced, " X ", "YCY", "IPI", 'C', BlockFrame.frameCellReinforcedFull, 'I', "ingotLead", 'P', TEItems.powerCoilElectrum, 'X', "ingotElectrum", 'Y', "ingotElectrum"));

		if (enable[BlockCell.Types.RESONANT.ordinal()])
		{
			GameRegistry.addRecipe(ItemHelper.ShapedRecipe(cellResonant, " X ", "YCY", "IPI", 'C', BlockFrame.frameCellResonantFull, 'I', "ingotLead", 'P', TEItems.powerCoilElectrum, 'X', "ingotElectrum", 'Y', "ingotElectrum"));
			GameRegistry.addRecipe(new RecipeUpgradeOverride(cellResonant, new Object[] { " I ", "IXI", " I ", 'I', "ingotEnderium", 'X', cellReinforced }).addInteger("Send", TileCell.MAX_SEND[3], TileCell.MAX_SEND[4]).addInteger("Recv", TileCell.MAX_RECEIVE[3], TileCell.MAX_RECEIVE[4]));
		}

		TECraftingHandler.addSecureRecipe(cellCreative);
		TECraftingHandler.addSecureRecipe(cellBasic);
		TECraftingHandler.addSecureRecipe(cellHardened);
		TECraftingHandler.addSecureRecipe(cellReinforced);
		TECraftingHandler.addSecureRecipe(cellResonant);
		return true;
	}

	static
	{
		String var0 = "Cell.";
		enable[0] = ThermalExpansion.config.get(var0 + StringHelper.titleCase(NAMES[0]), "Enable", true);

		for (int var1 = 1; var1 < BlockCell.Types.values().length; ++var1)
		{
			enable[var1] = ThermalExpansion.config.get(var0 + StringHelper.titleCase(NAMES[var1]), "Recipe.Enable", true);
		}

		textureSelection = "CellConfig_";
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
