package cofh.thermaldynamics.duct.fluid;

import cofh.thermaldynamics.duct.BlockDuct;
import cofh.thermaldynamics.duct.attachments.cover.CoverHoleRender;
import cofh.thermaldynamics.multiblock.MultiBlockGrid;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

public class TileFluidDuctSuper extends TileFluidDuct
{
	private FluidGridSuper internalGridFS;

	@Override
	public void setGrid(MultiBlockGrid grid)
	{
		super.setGrid(grid);

		// TODO gamerforEA code start
		if (grid instanceof FluidGridSuper)
			// TODO gamerforEA code end
			this.internalGridFS = (FluidGridSuper) grid;
	}

	@Override
	public MultiBlockGrid getNewGrid()
	{
		return new FluidGridSuper(this.worldObj);
	}

	@Override
	public int fill(ForgeDirection var1, FluidStack var2, boolean var3)
	{
		// TODO gamerforEA code start
		if (this.internalGridFS == null)
			return 0;
		// TODO gamerforEA code end

		return var2 != null && this.isOpen(var1) && this.matchesFilter(var1, var2) ? this.internalGridFS.sendFluid(var2, !var3) : 0;
	}

	@Override
	public CoverHoleRender.ITransformer[] getHollowMask(byte var1)
	{
		BlockDuct.ConnectionTypes var2 = this.getRenderConnectionType(var1);
		return var2 == BlockDuct.ConnectionTypes.TILECONNECTION ? CoverHoleRender.hollowDuctTile : var2 == BlockDuct.ConnectionTypes.NONE ? null : CoverHoleRender.hollowDuctLarge;
	}
}
