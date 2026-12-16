package cofh.thermalfoundation.fluid;

import cofh.core.fluid.BlockFluidInteractive;
import cofh.lib.util.helpers.BlockHelper;
import cofh.lib.util.helpers.ServerHelper;
import cofh.thermalfoundation.ThermalFoundation;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.material.MaterialLiquid;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.Random;

public class BlockFluidPyrotheum extends BlockFluidInteractive
{
	Random random = new Random();
	public static final int LEVELS = 5;
	public static final Material materialFluidPyrotheum = new MaterialLiquid(MapColor.tntColor);
	private static boolean effect = true;
	private static boolean enableSourceFall = true;

	public BlockFluidPyrotheum()
	{
		super("thermalfoundation", TFFluids.fluidPyrotheum, Material.lava, "pyrotheum");
		this.setQuantaPerBlock(5);
		this.setTickRate(10);
		this.setHardness(1000.0F);
		this.setLightOpacity(1);
		this.setParticleColor(1.0F, 0.7F, 0.15F);
	}

	@Override
	public boolean preInit()
	{
		GameRegistry.registerBlock(this, "FluidPyrotheum");
		this.addInteraction(Blocks.cobblestone, Blocks.stone);
		this.addInteraction(Blocks.grass, Blocks.dirt);
		this.addInteraction(Blocks.sand, Blocks.glass);
		this.addInteraction(Blocks.water, Blocks.stone);
		this.addInteraction(Blocks.flowing_water, Blocks.stone);
		this.addInteraction(Blocks.clay, Blocks.hardened_clay);
		this.addInteraction(Blocks.ice, Blocks.stone);
		this.addInteraction(Blocks.snow, Blocks.air);
		this.addInteraction(Blocks.snow_layer, Blocks.air);

		for (int var1 = 0; var1 < 8; ++var1)
		{
			this.addInteraction(Blocks.stone_stairs, var1, Blocks.stone_brick_stairs, var1);
		}

		String var3 = "Fluid.Pyrotheum";
		String var2 = "Enable this for Fluid Pyrotheum to be worse than lava.";
		effect = ThermalFoundation.config.get(var3, "Effect", true, var2);
		var2 = "Enable this for Fluid Pyrotheum Source blocks to gradually fall downwards.";
		enableSourceFall = ThermalFoundation.config.get(var3, "Fall", enableSourceFall, var2);
		return true;
	}

	@Override
	public void onEntityCollidedWithBlock(World var1, int var2, int var3, int var4, Entity var5)
	{
		if (effect)
			if (!ServerHelper.isClientWorld(var1))
				if (!(var5 instanceof EntityPlayer) && var5 instanceof EntityCreeper)
				{
					var1.createExplosion(var5, var5.posX, var5.posY, var5.posZ, 6.0F, var5.worldObj.getGameRules().getGameRuleBooleanValue("mobGriefing"));
					var5.setDead();
				}
	}

	@Override
	public int getLightValue(IBlockAccess var1, int var2, int var3, int var4)
	{
		return TFFluids.fluidPyrotheum.getLuminosity();
	}

	@Override
	public int getFireSpreadSpeed(IBlockAccess var1, int var2, int var3, int var4, ForgeDirection var5)
	{
		return effect ? 800 : 0;
	}

	@Override
	public int getFlammability(IBlockAccess var1, int var2, int var3, int var4, ForgeDirection var5)
	{
		return 0;
	}

	@Override
	public boolean isFlammable(IBlockAccess var1, int var2, int var3, int var4, ForgeDirection var5)
	{
		return effect && var5.ordinal() > ForgeDirection.UP.ordinal() && var1.getBlock(var2, var3 - 1, var4) != this;
	}

	@Override
	public boolean isFireSource(World var1, int var2, int var3, int var4, ForgeDirection var5)
	{
		return effect;
	}

	@Override
	public void updateTick(World var1, int var2, int var3, int var4, Random var5)
	{
		if (effect)
			this.checkForInteraction(var1, var2, var3, var4);

		if (enableSourceFall && var1.getBlockMetadata(var2, var3, var4) == 0)
		{
			Block var6 = var1.getBlock(var2, var3 + this.densityDir, var4);
			int var7 = var1.getBlockMetadata(var2, var3 + this.densityDir, var4);
			if (var6 == this && var7 != 0 || var6.isFlammable(var1, var2, var3 + this.densityDir, var4, ForgeDirection.UP))
			{
				var1.setBlock(var2, var3 + this.densityDir, var4, this, 0, 3);
				var1.setBlockToAir(var2, var3, var4);
				return;
			}
		}

		super.updateTick(var1, var2, var3, var4, var5);
	}

	protected void checkForInteraction(World var1, int var2, int var3, int var4)
	{
		if (var1.getBlock(var2, var3, var4) == this)
		{
			for (int var8 = 0; var8 < 6; ++var8)
			{
				int var5 = var2 + BlockHelper.SIDE_COORD_MOD[var8][0];
				int var6 = var3 + BlockHelper.SIDE_COORD_MOD[var8][1];
				int var7 = var4 + BlockHelper.SIDE_COORD_MOD[var8][2];
				this.interactWithBlock(var1, var5, var6, var7);
			}

			this.interactWithBlock(var1, var2 - 1, var3, var4 - 1);
			this.interactWithBlock(var1, var2 - 1, var3, var4 + 1);
			this.interactWithBlock(var1, var2 + 1, var3, var4 - 1);
			this.interactWithBlock(var1, var2 + 1, var3, var4 + 1);
		}
	}

	protected void interactWithBlock(World var1, int var2, int var3, int var4)
	{
		/* TODO gamerforEA code clear:
		Block var5 = var1.getBlock(var2, var3, var4);
		if (var5 != Blocks.air && var5 != this)
		{
			int var6 = var1.getBlockMetadata(var2, var3, var4);
			if (this.hasInteraction(var5, var6))
			{
				BlockWrapper var7 = this.getInteraction(var5, var6);
				var1.setBlock(var2, var3, var4, var7.block, var7.metadata, 3);
				this.triggerInteractionEffects(var1, var2, var3, var4);
			}
			else if (var5.isFlammable(var1, var2, var3, var4, ForgeDirection.UP))
				var1.setBlock(var2, var3, var4, Blocks.fire);
			else if (var1.isSideSolid(var2, var3, var4, ForgeDirection.UP) && var1.isAirBlock(var2, var3 + 1, var4))
				var1.setBlock(var2, var3 + 1, var4, Blocks.fire, 0, 3);
		} */
	}

	protected void triggerInteractionEffects(World var1, int var2, int var3, int var4)
	{
		if (this.random.nextInt(16) == 0)
			var1.playSoundEffect(var2 + 0.5F, var3 + 0.5F, var4 + 0.5F, "random.fizz", 0.5F, 2.2F + (var1.rand.nextFloat() - var1.rand.nextFloat()) * 0.8F);

	}
}
