package cofh.thermalexpansion.block.tank;

import cofh.core.render.IconRegistry;
import cofh.core.util.crafting.RecipeUpgrade;
import cofh.lib.util.helpers.FluidHelper;
import cofh.lib.util.helpers.ItemHelper;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.ThermalExpansion;
import cofh.thermalexpansion.block.BlockTEBase;
import cofh.thermalexpansion.core.TEProps;
import com.gamerforea.cofh.EventConfig;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;

import java.util.List;

public class BlockTank extends BlockTEBase
{
	public static final String[] NAMES = { "creative", "basic", "hardened", "reinforced", "resonant" };
	public static final float[] HARDNESS = { -1.0F, 1.0F, 3.0F, 4.0F, 4.0F };
	public static final int[] RESISTANCE = { 1200, 15, 90, 120, 120 };
	public static boolean[] enable = new boolean[BlockTank.Types.values().length];
	public static ItemStack tankCreative;
	public static ItemStack tankBasic;
	public static ItemStack tankHardened;
	public static ItemStack tankReinforced;
	public static ItemStack tankResonant;

	public BlockTank()
	{
		super(Material.glass);
		this.setBlockBounds(0.125F, 0.0F, 0.125F, 0.875F, 1.0F, 0.875F);
		this.setHardness(4.0F);
		this.setResistance(120.0F);
		this.setStepSound(soundTypeGlass);
		this.setBlockName("thermalexpansion.tank");
	}

	@Override
	public TileEntity createNewTileEntity(World var1, int var2)
	{
		return var2 >= Types.values().length ? null : var2 == Types.CREATIVE.ordinal() ? !enable[Types.CREATIVE.ordinal()] ? null : new TileTankCreative(var2) : new TileTank(var2);
	}

	@Override
	public void getSubBlocks(Item var1, CreativeTabs var2, List var3)
	{
		if (enable[0])
			var3.add(new ItemStack(var1, 1, 0));

		for (int var4 = 1; var4 < BlockTank.Types.values().length; ++var4)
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
			if (var6.stackTagCompound != null && var6.stackTagCompound.hasKey("Fluid"))
			{
				FluidStack var7 = FluidStack.loadFluidStackFromNBT(var6.stackTagCompound.getCompoundTag("Fluid"));
				if (var7 != null)
				{
					TileTank var8 = (TileTank) var1.getTileEntity(var2, var3, var4);
					var8.tank.setFluid(var7);
					var8.calcLastDisplay();
				}
			}

			super.onBlockPlacedBy(var1, var2, var3, var4, var5, var6);
		}
	}

	@Override
	public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int var6, float var7, float var8, float var9)
	{
		if (super.onBlockActivated(world, x, y, z, player, var6, var7, var8, var9))
			return true;
		TileTank tile = (TileTank) world.getTileEntity(x, y, z);

		// TODO gamerforEA code start
		if (EventConfig.tankCreativeNoChangeFluid && tile instanceof TileTankCreative)
		{
			FluidStack fluid = tile.tank.getFluid();
			if (fluid != null && fluid.amount > 0)
			{
				FluidStack fluidInHand = FluidContainerRegistry.getFluidForFilledItem(player.getCurrentEquippedItem());
				if (fluidInHand != null && fluid.getFluid() != fluidInHand.getFluid())
					return false;
			}
		}
		// TODO gamerforEA code end

		return FluidHelper.fillHandlerWithContainer(tile.getWorldObj(), tile, player) || FluidHelper.fillContainerFromHandler(tile.getWorldObj(), tile, player, tile.getTankFluid()) || ItemHelper.isPlayerHoldingFluidContainer(player) || super.onBlockActivated(world, x, y, z, player, var6, var7, var8, var9);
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
		return TEProps.renderIdTank;
	}

	@Override
	public int getRenderBlockPass()
	{
		return 1;
	}

	@Override
	public boolean canRenderInPass(int var1)
	{
		renderPass = var1;
		return var1 < 2;
	}

	@Override
	public boolean isSideSolid(IBlockAccess var1, int var2, int var3, int var4, ForgeDirection var5)
	{
		return var5 == ForgeDirection.UP || var5 == ForgeDirection.DOWN;
	}

	@Override
	public boolean hasComparatorInputOverride()
	{
		return true;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerBlockIcons(IIconRegister var1)
	{
		for (int var2 = 0; var2 < BlockTank.Types.values().length; ++var2)
		{
			IconRegistry.addIcon("TankBottom" + 2 * var2, "thermalexpansion:tank/Tank_" + StringHelper.titleCase(NAMES[var2]) + "_Bottom_Blue", var1);
			IconRegistry.addIcon("TankBottom" + (2 * var2 + 1), "thermalexpansion:tank/Tank_" + StringHelper.titleCase(NAMES[var2]) + "_Bottom_Orange", var1);
			IconRegistry.addIcon("TankTop" + 2 * var2, "thermalexpansion:tank/Tank_" + StringHelper.titleCase(NAMES[var2]) + "_Top_Blue", var1);
			IconRegistry.addIcon("TankTop" + (2 * var2 + 1), "thermalexpansion:tank/Tank_" + StringHelper.titleCase(NAMES[var2]) + "_Top_Orange", var1);
			IconRegistry.addIcon("TankSide" + 2 * var2, "thermalexpansion:tank/Tank_" + StringHelper.titleCase(NAMES[var2]) + "_Side_Blue", var1);
			IconRegistry.addIcon("TankSide" + (2 * var2 + 1), "thermalexpansion:tank/Tank_" + StringHelper.titleCase(NAMES[var2]) + "_Side_Orange", var1);
		}

	}

	@Override
	public NBTTagCompound getItemStackTag(World var1, int var2, int var3, int var4)
	{
		NBTTagCompound var5 = super.getItemStackTag(var1, var2, var3, var4);
		TileTank var6 = (TileTank) var1.getTileEntity(var2, var3, var4);
		if (var6 != null)
		{
			FluidStack var7 = var6.getTankFluid();
			if (var7 != null)
			{
				var5 = new NBTTagCompound();
				var5.setTag("Fluid", var7.writeToNBT(new NBTTagCompound()));
			}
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
		TileTank.initialize();
		TileTankCreative.initialize();
		tankCreative = new ItemStack(this, 1, BlockTank.Types.CREATIVE.ordinal());
		tankBasic = new ItemStack(this, 1, BlockTank.Types.BASIC.ordinal());
		tankHardened = new ItemStack(this, 1, BlockTank.Types.HARDENED.ordinal());
		tankReinforced = new ItemStack(this, 1, BlockTank.Types.REINFORCED.ordinal());
		tankResonant = new ItemStack(this, 1, BlockTank.Types.RESONANT.ordinal());
		GameRegistry.registerCustomItemStack("tankCreative", tankCreative);
		GameRegistry.registerCustomItemStack("tankBasic", tankBasic);
		GameRegistry.registerCustomItemStack("tankHardened", tankHardened);
		GameRegistry.registerCustomItemStack("tankReinforced", tankReinforced);
		GameRegistry.registerCustomItemStack("tankResonant", tankResonant);
		return true;
	}

	@Override
	public boolean postInit()
	{
		if (enable[BlockTank.Types.BASIC.ordinal()])
			GameRegistry.addRecipe(ItemHelper.ShapedRecipe(tankBasic, " G ", "GXG", " G ", 'G', "blockGlass", 'X', "ingotCopper"));

		if (enable[BlockTank.Types.HARDENED.ordinal()])
		{
			GameRegistry.addRecipe(new RecipeUpgrade(tankHardened, new Object[] { " I ", "IXI", " I ", 'I', "ingotInvar", 'X', tankBasic }));
			GameRegistry.addRecipe(ItemHelper.ShapedRecipe(tankHardened, "IGI", "GXG", "IGI", 'I', "ingotInvar", 'X', "ingotCopper", 'G', "blockGlass"));
		}

		if (enable[BlockTank.Types.REINFORCED.ordinal()])
		{
			GameRegistry.addRecipe(new RecipeUpgrade(tankReinforced, new Object[] { " G ", "GXG", " G ", 'G', "blockGlassHardened", 'X', tankHardened }));
			GameRegistry.addRecipe(new RecipeUpgrade(tankReinforced, new Object[] { "IGI", "GXG", "IGI", 'G', "blockGlassHardened", 'I', "ingotInvar", 'X', tankBasic }));
		}

		if (enable[BlockTank.Types.RESONANT.ordinal()])
		{
			GameRegistry.addRecipe(new RecipeUpgrade(tankResonant, new Object[] { " I ", "IXI", " I ", 'I', "ingotEnderium", 'X', tankReinforced }));
			GameRegistry.addRecipe(new RecipeUpgrade(tankResonant, new Object[] { "GIG", "IXI", "GIG", 'I', "ingotEnderium", 'G', "blockGlassHardened", 'X', tankHardened }));
		}

		return true;
	}

	static
	{
		String var0 = "Tank.";
		enable[0] = ThermalExpansion.config.get(var0 + StringHelper.titleCase(NAMES[0]), "Enable", true);

		for (int var1 = 1; var1 < BlockTank.Types.values().length; ++var1)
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
