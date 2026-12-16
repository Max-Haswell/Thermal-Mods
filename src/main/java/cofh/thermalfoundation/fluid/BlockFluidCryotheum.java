package cofh.thermalfoundation.fluid;

import cofh.core.fluid.BlockFluidInteractive;
import cofh.lib.util.BlockWrapper;
import cofh.lib.util.helpers.BlockHelper;
import cofh.lib.util.helpers.DamageHelper;
import cofh.lib.util.helpers.ServerHelper;
import cofh.thermalfoundation.ThermalFoundation;
import cofh.thermalfoundation.block.TFBlocks;
import cofh.thermalfoundation.entity.monster.EntityBlizz;
import com.gamerforea.cofh.EventConfig;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.material.MaterialLiquid;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntitySnowman;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Blocks;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.Random;

public class BlockFluidCryotheum extends BlockFluidInteractive
{
	Random random = new Random();
	public static final int LEVELS = 5;
	public static final Material materialFluidCryotheum = new MaterialLiquid(MapColor.iceColor);
	private static boolean enableSourceFall = true;
	private static boolean effect = true;

	public BlockFluidCryotheum()
	{
		super("thermalfoundation", TFFluids.fluidCryotheum, materialFluidCryotheum, "cryotheum");
		this.setQuantaPerBlock(5);
		this.setTickRate(15);
		this.setHardness(1000.0F);
		this.setLightOpacity(1);
		this.setParticleColor(0.15F, 0.7F, 1.0F);
	}

	@Override
	public boolean preInit()
	{
		GameRegistry.registerBlock(this, "FluidCryotheum");
		this.addInteraction(Blocks.grass, Blocks.dirt);
		this.addInteraction(Blocks.water, 0, Blocks.ice);
		this.addInteraction(Blocks.water, Blocks.snow);
		this.addInteraction(Blocks.flowing_water, 0, Blocks.ice);
		this.addInteraction(Blocks.flowing_water, Blocks.snow);
		this.addInteraction(Blocks.lava, 0, Blocks.obsidian);
		this.addInteraction(Blocks.lava, Blocks.stone);
		this.addInteraction(Blocks.flowing_lava, 0, Blocks.obsidian);
		this.addInteraction(Blocks.flowing_lava, Blocks.stone);
		this.addInteraction(Blocks.leaves, Blocks.air);
		this.addInteraction(Blocks.tallgrass, Blocks.air);
		this.addInteraction(Blocks.fire, Blocks.air);
		this.addInteraction(TFBlocks.blockFluidGlowstone, 0, Blocks.glowstone);
		String var1 = "Fluid.Cryotheum";
		String var2 = "Enable this for Fluid Cryotheum to be worse than lava, except cold.";
		effect = ThermalFoundation.config.get(var1, "Effect", true, var2);
		var2 = "Enable this for Fluid Cryotheum Source blocks to gradually fall downwards.";
		enableSourceFall = ThermalFoundation.config.get(var1, "Fall", enableSourceFall, var2);
		return true;
	}

	@Override
	public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity)
	{
		entity.extinguish();
		if (effect)
		{
			if (entity.motionY < -0.05D || entity.motionY > 0.05D)
				entity.motionY *= 0.05D;

			if (entity.motionZ < -0.05D || entity.motionZ > 0.05D)
				entity.motionZ *= 0.05D;

			if (entity.motionX < -0.05D || entity.motionX > 0.05D)
				entity.motionX *= 0.05D;

			if (!ServerHelper.isClientWorld(world))
				if (world.getTotalWorldTime() % 8L == 0L)
					if (!(entity instanceof EntityZombie) && !(entity instanceof EntityCreeper))
						if (!(entity instanceof EntityBlizz) && !(entity instanceof EntitySnowman))
						{
							// TODO gamerforEA code start
							if (!EventConfig.fluidDamage)
								return;
							// TODO gamerforEA code end

							if (entity instanceof EntityBlaze)
								entity.attackEntityFrom(DamageHelper.cryotheum, 10.0F);
							else
							{
								boolean var7 = entity.velocityChanged;
								entity.attackEntityFrom(DamageHelper.cryotheum, 2.0F);
								entity.velocityChanged = var7;
							}
						}
						else
						{
							((EntityLivingBase) entity).addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 120, 0));
							((EntityLivingBase) entity).addPotionEffect(new PotionEffect(Potion.regeneration.id, 120, 0));
						}
					else
					{
						EntitySnowman var6 = new EntitySnowman(world);
						var6.setLocationAndAngles(entity.posX, entity.posY, entity.posZ, entity.rotationYaw, entity.rotationPitch);
						world.spawnEntityInWorld(var6);
						entity.setDead();
					}
		}
	}

	@Override
	public int getLightValue(IBlockAccess var1, int var2, int var3, int var4)
	{
		return TFFluids.fluidCryotheum.getLuminosity();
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
			if (var6 == this && var7 != 0)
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
		Block var5 = var1.getBlock(var2, var3, var4);
		if (var5 != Blocks.air && var5 != this)
		{
			int var6 = var1.getBlockMetadata(var2, var3, var4);
			if (this.hasInteraction(var5, var6))
			{
				BlockWrapper var7 = this.getInteraction(var5, var6);
				var1.setBlock(var2, var3, var4, var7.block, var7.metadata, 3);
			}
			else if (var1.isSideSolid(var2, var3, var4, ForgeDirection.UP) && var1.isAirBlock(var2, var3 + 1, var4))
				var1.setBlock(var2, var3 + 1, var4, Blocks.snow_layer, 0, 3);

		}
	}

	protected void triggerInteractionEffects(World var1, int var2, int var3, int var4)
	{
	}
}
