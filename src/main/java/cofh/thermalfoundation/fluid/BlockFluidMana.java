package cofh.thermalfoundation.fluid;

import cofh.core.fluid.BlockFluidInteractive;
import cofh.core.util.CoreUtils;
import cofh.lib.util.BlockWrapper;
import cofh.lib.util.helpers.BlockHelper;
import cofh.lib.util.helpers.MathHelper;
import cofh.thermalfoundation.ThermalFoundation;
import cofh.thermalfoundation.block.TFBlocks;
import com.gamerforea.cofh.EventConfig;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.material.MaterialLiquid;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.Random;

public class BlockFluidMana extends BlockFluidInteractive
{
	public static final int LEVELS = 6;
	public static final Material materialFluidMana = new MaterialLiquid(MapColor.purpleColor);
	private static boolean effect = true;

	public BlockFluidMana()
	{
		super("thermalfoundation", TFFluids.fluidMana, materialFluidMana, "mana");
		this.setQuantaPerBlock(6);
		this.setTickRate(10);
		this.setHardness(2000.0F);
		this.setLightOpacity(2);
		this.setParticleColor(0.2F, 0.0F, 0.4F);
	}

	@Override
	public boolean preInit()
	{
		GameRegistry.registerBlock(this, "FluidMana");
		this.addInteraction(Blocks.dirt, 0, Blocks.grass);
		this.addInteraction(Blocks.dirt, 1, Blocks.dirt, 2);
		this.addInteraction(Blocks.glass, Blocks.sand);
		this.addInteraction(Blocks.redstone_ore, -1, Blocks.lit_redstone_ore, 0);
		this.addInteraction(Blocks.lapis_ore, -1, Blocks.lapis_block, 0);
		this.addInteraction(Blocks.farmland, -1, Blocks.mycelium, 0);
		int var1 = 8;

		while (var1-- > 0)
		{
			this.addInteraction(Blocks.double_stone_slab, var1, Blocks.double_stone_slab, var1 + 8);
		}

		this.addInteraction(TFBlocks.blockOre, 2, TFBlocks.blockOre, 6);
		this.addInteraction(TFBlocks.blockOre, 3, Blocks.gold_ore);
		this.addInteraction(TFBlocks.blockStorage, 2, TFBlocks.blockStorage, 6);
		this.addInteraction(TFBlocks.blockStorage, 3, Blocks.gold_block);
		String var3 = "Fluid.Mana";
		String var2 = "Enable this for Fluid Mana to do...things.";
		effect = ThermalFoundation.config.get(var3, "Effect", true, var2);
		return true;
	}

	@Override
	public void onEntityCollidedWithBlock(World var1, int var2, int var3, int var4, Entity var5)
	{
		// TODO gamerforEA code start
		if (!EventConfig.fluidDamage)
			return;
		// TODO gamerforEA code end

		if (effect)
			if (var1.getTotalWorldTime() % 4L == 0L)
			{
				if (MathHelper.RANDOM.nextInt(100) != 0)
					return;

				int var6 = var2 - 8 + var1.rand.nextInt(17);
				int var7 = var3 + var1.rand.nextInt(8);
				int var8 = var4 - 8 + var1.rand.nextInt(17);
				if (!var1.getBlock(var6, var7, var8).getMaterial().isSolid())
					if (var5 instanceof EntityLivingBase)
						CoreUtils.teleportEntityTo((EntityLivingBase) var5, (double) var6, (double) var7, (double) var8);
					else
					{
						var5.setPosition((double) var6, (double) var7, (double) var8);
						var5.worldObj.playSoundEffect((double) var6, (double) var7, (double) var8, "mob.endermen.portal", 1.0F, 1.0F);
						var5.playSound("mob.endermen.portal", 1.0F, 1.0F);
					}
			}
	}

	@Override
	public int isProvidingWeakPower(IBlockAccess var1, int var2, int var3, int var4, int var5)
	{
		return effect ? 15 : 0;
	}

	@Override
	public int getLightValue(IBlockAccess var1, int var2, int var3, int var4)
	{
		return TFFluids.fluidMana.getLuminosity();
	}

	@Override
	public void updateTick(World var1, int var2, int var3, int var4, Random var5)
	{
		if (effect)
			this.checkForInteraction(var1, var2, var3, var4);

		if (var1.getBlockMetadata(var2, var3, var4) == 0)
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
				var5 = var5 + BlockHelper.SIDE_COORD_MOD[var8][0];
				var7 = var7 + BlockHelper.SIDE_COORD_MOD[var8][2];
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
				this.triggerInteractionEffects(var1, var2, var3, var4);
			}
			else if (var1.isSideSolid(var2, var3, var4, ForgeDirection.UP) && var1.isAirBlock(var2, var3 + 1, var4))
				if (MathHelper.RANDOM.nextInt(2) == 0)
					var1.setBlock(var2, var3 + 1, var4, Blocks.snow_layer, 0, 3);
				else
					var1.setBlock(var2, var3 + 1, var4, Blocks.fire, 0, 3);

		}
	}

	protected void triggerInteractionEffects(World var1, int var2, int var3, int var4)
	{
		if (MathHelper.RANDOM.nextInt(10) == 0)
			var1.playSoundEffect((double) ((float) var2 + 0.5F), (double) ((float) var3 + 0.5F), (double) ((float) var4 + 0.5F), "random.orb", 0.5F, 2.6F + (var1.rand.nextFloat() - var1.rand.nextFloat()) * 0.8F);

		for (int var5 = 0; var5 < 8; ++var5)
		{
			var1.spawnParticle("enchantmenttable", (double) var2 + Math.random() * 1.1D, (double) var3 + 1.3D, (double) var4 + Math.random() * 1.1D, 0.0D, -0.5D, 0.0D);
		}

	}
}
