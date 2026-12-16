package cofh.thermalfoundation.block;

import cofh.api.core.IInitializer;
import cofh.lib.util.helpers.ItemHelper;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalfoundation.ThermalFoundation;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.List;

public class BlockStorage extends Block implements IInitializer
{
	public static final String[] NAMES = { "copper", "tin", "silver", "lead", "nickel", "platinum", "mithril", "electrum", "invar", "bronze", "signalum", "lumium", "enderium" };
	public static final IIcon[] TEXTURES = new IIcon[NAMES.length];
	public static final int[] LIGHT = { 0, 0, 4, 0, 0, 4, 8, 0, 0, 0, 7, 15, 4 };
	public static final float[] HARDNESS = { 5.0F, 5.0F, 5.0F, 4.0F, 10.0F, 5.0F, 30.0F, 4.0F, 20.0F, 5.0F, 5.0F, 5.0F, 40.0F };
	public static final float[] RESISTANCE = { 6.0F, 6.0F, 6.0F, 12.0F, 6.0F, 6.0F, 120.0F, 6.0F, 12.0F, 6.0F, 9.0F, 9.0F, 120.0F };
	public static final int[] RARITY = { 0, 0, 0, 0, 0, 1, 2, 0, 0, 0, 1, 1, 2 };
	public static ItemStack blockCopper;
	public static ItemStack blockTin;
	public static ItemStack blockSilver;
	public static ItemStack blockLead;
	public static ItemStack blockNickel;
	public static ItemStack blockPlatinum;
	public static ItemStack blockMithril;
	public static ItemStack blockElectrum;
	public static ItemStack blockInvar;
	public static ItemStack blockBronze;
	public static ItemStack blockSignalum;
	public static ItemStack blockLumium;
	public static ItemStack blockEnderium;

	public BlockStorage()
	{
		super(Material.iron);
		this.setHardness(5.0F);
		this.setResistance(10.0F);
		this.setStepSound(soundTypeMetal);
		this.setCreativeTab(ThermalFoundation.tabCommon);
		this.setBlockName("thermalfoundation.storage");
		this.setHarvestLevel("pickaxe", 2);
		this.setHarvestLevel("pickaxe", 1, 0);
		this.setHarvestLevel("pickaxe", 1, 1);
		this.setHarvestLevel("pickaxe", 3, 6);
		this.setHarvestLevel("pickaxe", 3, 12);
	}

	@Override
	public void getSubBlocks(Item var1, CreativeTabs var2, List var3)
	{
		for (int var4 = 0; var4 < NAMES.length; ++var4)
		{
			var3.add(new ItemStack(var1, 1, var4));
		}

	}

	@Override
	public int getLightValue(IBlockAccess var1, int var2, int var3, int var4)
	{
		int meta = var1.getBlockMetadata(var2, var3, var4);

		// TODO gamerforEA code start
		meta = MathHelper.clamp_int(meta, 0, LIGHT.length - 1);
		// TODO gamerforEA code end

		return LIGHT[meta];
	}

	@Override
	public int isProvidingWeakPower(IBlockAccess var1, int var2, int var3, int var4, int var5)
	{
		return var1.getBlockMetadata(var2, var3, var4) == 10 ? 15 : 0;
	}

	@Override
	public float getBlockHardness(World var1, int var2, int var3, int var4)
	{
		int meta = var1.getBlockMetadata(var2, var3, var4);

		// TODO gamerforEA code start
		meta = MathHelper.clamp_int(meta, 0, HARDNESS.length - 1);
		// TODO gamerforEA code end

		return HARDNESS[meta];
	}

	@Override
	public float getExplosionResistance(Entity var1, World var2, int var3, int var4, int var5, double var6, double var8, double var10)
	{
		int meta = var2.getBlockMetadata(var3, var4, var5);

		// TODO gamerforEA code start
		meta = MathHelper.clamp_int(meta, 0, RESISTANCE.length - 1);
		// TODO gamerforEA code end

		return RESISTANCE[meta];
	}

	@Override
	public int damageDropped(int var1)
	{
		return var1;
	}

	@Override
	public boolean canCreatureSpawn(EnumCreatureType var1, IBlockAccess var2, int var3, int var4, int var5)
	{
		return false;
	}

	@Override
	public boolean canProvidePower()
	{
		return true;
	}

	@Override
	public boolean isBeaconBase(IBlockAccess var1, int var2, int var3, int var4, int var5, int var6, int var7)
	{
		return true;
	}

	@Override
	public boolean isNormalCube(IBlockAccess var1, int var2, int var3, int var4)
	{
		return true;
	}

	@Override
	public IIcon getIcon(int var1, int var2)
	{
		return TEXTURES[var2];
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerBlockIcons(IIconRegister var1)
	{
		for (int var2 = 0; var2 < NAMES.length; ++var2)
		{
			TEXTURES[var2] = var1.registerIcon("thermalfoundation:storage/Block_" + StringHelper.titleCase(NAMES[var2]));
		}

	}

	@Override
	public boolean preInit()
	{
		GameRegistry.registerBlock(this, ItemBlockStorage.class, "Storage");
		blockCopper = new ItemStack(this, 1, 0);
		blockTin = new ItemStack(this, 1, 1);
		blockSilver = new ItemStack(this, 1, 2);
		blockLead = new ItemStack(this, 1, 3);
		blockNickel = new ItemStack(this, 1, 4);
		blockPlatinum = new ItemStack(this, 1, 5);
		blockMithril = new ItemStack(this, 1, 6);
		blockElectrum = new ItemStack(this, 1, 7);
		blockInvar = new ItemStack(this, 1, 8);
		blockBronze = new ItemStack(this, 1, 9);
		blockSignalum = new ItemStack(this, 1, 10);
		blockLumium = new ItemStack(this, 1, 11);
		blockEnderium = new ItemStack(this, 1, 12);
		ItemHelper.registerWithHandlers("blockCopper", blockCopper);
		ItemHelper.registerWithHandlers("blockTin", blockTin);
		ItemHelper.registerWithHandlers("blockSilver", blockSilver);
		ItemHelper.registerWithHandlers("blockLead", blockLead);
		ItemHelper.registerWithHandlers("blockNickel", blockNickel);
		ItemHelper.registerWithHandlers("blockPlatinum", blockPlatinum);
		ItemHelper.registerWithHandlers("blockMithril", blockMithril);
		ItemHelper.registerWithHandlers("blockElectrum", blockElectrum);
		ItemHelper.registerWithHandlers("blockInvar", blockInvar);
		ItemHelper.registerWithHandlers("blockBronze", blockBronze);
		ItemHelper.registerWithHandlers("blockSignalum", blockSignalum);
		ItemHelper.registerWithHandlers("blockLumium", blockLumium);
		ItemHelper.registerWithHandlers("blockEnderium", blockEnderium);
		return true;
	}

	@Override
	public boolean initialize()
	{
		return true;
	}

	@Override
	public boolean postInit()
	{
		ItemHelper.addStorageRecipe(blockCopper, "ingotCopper");
		ItemHelper.addStorageRecipe(blockTin, "ingotTin");
		ItemHelper.addStorageRecipe(blockSilver, "ingotSilver");
		ItemHelper.addStorageRecipe(blockLead, "ingotLead");
		ItemHelper.addStorageRecipe(blockNickel, "ingotNickel");
		ItemHelper.addStorageRecipe(blockPlatinum, "ingotPlatinum");
		ItemHelper.addStorageRecipe(blockMithril, "ingotMithril");
		ItemHelper.addStorageRecipe(blockElectrum, "ingotElectrum");
		ItemHelper.addStorageRecipe(blockInvar, "ingotInvar");
		ItemHelper.addStorageRecipe(blockBronze, "ingotBronze");
		ItemHelper.addStorageRecipe(blockSignalum, "ingotSignalum");
		ItemHelper.addStorageRecipe(blockLumium, "ingotLumium");
		ItemHelper.addStorageRecipe(blockEnderium, "ingotEnderium");
		return true;
	}
}
