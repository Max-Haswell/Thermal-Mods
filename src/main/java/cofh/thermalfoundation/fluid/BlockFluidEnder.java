package cofh.thermalfoundation.fluid;

import cofh.core.fluid.BlockFluidCoFHBase;
import cofh.core.util.CoreUtils;
import cofh.thermalfoundation.ThermalFoundation;
import com.gamerforea.cofh.EventConfig;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.material.MaterialLiquid;
import net.minecraft.entity.Entity;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public class BlockFluidEnder extends BlockFluidCoFHBase
{
	public static final int LEVELS = 4;
	public static final Material materialFluidEnder = new MaterialLiquid(MapColor.greenColor);
	private static boolean effect = true;

	public BlockFluidEnder()
	{
		super("thermalfoundation", TFFluids.fluidEnder, materialFluidEnder, "ender");
		this.setQuantaPerBlock(4);
		this.setTickRate(20);
		this.setHardness(2000.0F);
		this.setLightOpacity(7);
		this.setParticleColor(0.05F, 0.2F, 0.2F);
	}

	@Override
	public boolean preInit()
	{
		GameRegistry.registerBlock(this, "FluidEnder");
		String var1 = "Fluid.Ender";
		String var2 = "Enable this for Fluid Ender to randomly teleport entities on contact.";
		effect = ThermalFoundation.config.get(var1, "Effect", true, var2);
		return true;
	}

	@Override
	public void onEntityCollidedWithBlock(World var1, int var2, int var3, int var4, Entity var5)
	{
		// TODO gamerforEA code start
		if (!EventConfig.fluidDamage)
			return;
		// TODO gamerforEA code end

		if (effect && !var1.isRemote)
			if (var1.getTotalWorldTime() % 8L == 0L)
			{
				int var6 = var2 - 8 + var1.rand.nextInt(17);
				int var7 = var3 + var1.rand.nextInt(8);
				int var8 = var4 - 8 + var1.rand.nextInt(17);
				if (!var1.getBlock(var6, var7, var8).getMaterial().isSolid())
					CoreUtils.teleportEntityTo(var5, (double) var6, (double) var7, (double) var8);
			}
	}

	@Override
	public int getLightValue(IBlockAccess var1, int var2, int var3, int var4)
	{
		return TFFluids.fluidEnder.getLuminosity();
	}
}
