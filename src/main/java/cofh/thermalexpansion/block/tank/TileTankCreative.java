package cofh.thermalexpansion.block.tank;

import com.gamerforea.cofh.EventConfig;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

public class TileTankCreative extends TileTank
{
	public static void initialize()
	{
		GameRegistry.registerTileEntity(TileTankCreative.class, "thermalexpansion.TankCreative");
	}

	public TileTankCreative()
	{
	}

	public TileTankCreative(int var1)
	{
		super(var1);
	}

	@Override
	protected void transferFluid()
	{
		if (this.tank.getFluidAmount() > 0 && this.adjacentHandlers[0] != null)
			this.adjacentHandlers[0].fill(ForgeDirection.VALID_DIRECTIONS[1], new FluidStack(this.tank.getFluid(), '切'), true);
	}

	@Override
	public int fill(ForgeDirection from, FluidStack resource, boolean doFill)
	{
		if (from.ordinal() == 0 && this.mode == 1)
			return 0;
		if (from.ordinal() > 1 && from.ordinal() < 6)
			return 0;
		if (resource != null && resource.getFluid() != null && !resource.isFluidEqual(this.tank.getFluid()))
		{
			// TODO gamerforEA code start
			if (EventConfig.tankCreativeNoChangeFluid && this.tank.getFluidAmount() > 0)
				return 0;
			// TODO gamerforEA code end

			this.tank.setFluid(new FluidStack(resource.getFluid(), 1000));
			this.sendUpdatePacket(Side.CLIENT);
			this.updateRender();
			return 0;
		}
		return 0;
	}

	@Override
	public FluidStack drain(ForgeDirection var1, FluidStack var2, boolean var3)
	{
		return var1.ordinal() == 0 && this.mode == 1 ? null : var1.ordinal() > 1 && var1.ordinal() < 6 ? null : var2 != null && var2.isFluidEqual(this.tank.getFluid()) ? var2.copy() : null;
	}

	@Override
	public FluidStack drain(ForgeDirection var1, int var2, boolean var3)
	{
		return var1.ordinal() == 0 && this.mode == 1 ? null : var1.ordinal() > 1 && var1.ordinal() < 6 ? null : this.tank.getFluid() == null ? null : new FluidStack(this.tank.getFluid(), var2);
	}
}
