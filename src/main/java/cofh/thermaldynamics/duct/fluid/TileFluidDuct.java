package cofh.thermaldynamics.duct.fluid;

import cofh.core.CoFHProps;
import cofh.core.network.PacketCoFHBase;
import cofh.core.network.PacketHandler;
import cofh.core.network.PacketTileInfo;
import cofh.lib.util.helpers.FluidHelper;
import cofh.lib.util.helpers.ServerHelper;
import cofh.thermaldynamics.block.TileTDBase;
import cofh.thermaldynamics.duct.attachments.filter.IFilterAttachment;
import cofh.thermaldynamics.duct.attachments.filter.IFilterFluid;
import cofh.thermaldynamics.multiblock.IMultiBlock;
import cofh.thermaldynamics.multiblock.MultiBlockGrid;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

public class TileFluidDuct extends TileTDBase implements IFluidHandler
{
	public IFluidHandler[] cache;
	public IFilterFluid[] filterCache;
	private int input;
	public FluidGrid fluidGrid;
	public FluidStack mySavedFluid;
	public FluidStack myRenderFluid;
	public FluidStack fluidForGrid;
	public FluidStack myConnectionFluid;
	private static TileFluidDuct lightingUpdate = null;

	@Override
	public MultiBlockGrid getNewGrid()
	{
		return new FluidGrid(this.worldObj);
	}

	@Override
	public boolean isSignificantTile(TileEntity var1, int var2)
	{
		return !(var1 instanceof IMultiBlock) && FluidHelper.isFluidHandler(var1);
	}

	@Override
	public boolean tickPass(int var1)
	{
		if (!super.tickPass(var1))
			return false;
		if (this.fluidGrid != null && this.cachesExist())
		{
			if (var1 == 0)
			{
				int var2 = this.fluidGrid.toDistribute;
				int var3 = 0;

				for (int var4 = this.internalSideCounter; var4 < this.neighborTypes.length && var3 < var2; ++var4)
				{
					var3 += this.transfer(var4, var2 - var3, false, this.fluidGrid.myTank.getFluid(), true);
					if (var3 >= var2)
					{
						this.tickInternalSideCounter(var4 + 1);
						break;
					}
				}

				for (int var5 = 0; var5 < this.internalSideCounter && var3 < var2; ++var5)
				{
					var3 += this.transfer(var5, var2 - var3, false, this.fluidGrid.myTank.getFluid(), true);
					if (var3 >= var2)
					{
						this.tickInternalSideCounter(var5 + 1);
						break;
					}
				}
			}

			return true;
		}
		return true;
	}

	public int transfer(int var1, boolean var2, FluidStack var3, boolean var4)
	{
		if (!this.cachesExist())
			return 0;
		int var5 = 0;

		for (int var6 = this.internalSideCounter; var6 < this.neighborTypes.length && var5 < var1; ++var6)
		{
			var5 += this.transfer(var6, var1 - var5, var2, var3, var4);
			if (var5 >= var1)
			{
				this.tickInternalSideCounter(var6 + 1);
				break;
			}
		}

		for (int var7 = 0; var7 < this.internalSideCounter && var5 < var1; ++var7)
		{
			var5 += this.transfer(var7, var1 - var5, var2, var3, var4);
			if (var5 >= var1)
			{
				this.tickInternalSideCounter(var7 + 1);
				break;
			}
		}

		return var5;
	}

	public int transfer(int var1, int var2, boolean var3, FluidStack var4, boolean var5)
	{
		if (this.neighborTypes[var1] == TileTDBase.NeighborTypes.OUTPUT && this.connectionTypes[var1] != TileTDBase.ConnectionTypes.BLOCKED)
		{
			if (this.cache[var1] != null && var4 != null)
			{
				if (!this.filterCache[var1].allowFluid(var4))
					return 0;
				FluidStack var6 = var4.copy();
				var6.amount = var2;
				int var7 = this.cache[var1].fill(ForgeDirection.VALID_DIRECTIONS[var1 ^ 1], var6, false);
				if (var7 > 0)
				{
					if (var3)
						return var7;
					if (var5)
						var6 = this.fluidGrid.myTank.drain(var7, true);
					else
						var6.amount = var7;

					return this.cache[var1].fill(ForgeDirection.VALID_DIRECTIONS[var1 ^ 1], var6, true);
				}
				return 0;
			}
			return 0;
		}
		return 0;
	}

	@Override
	public int getLightValue()
	{
		if (this.getDuctType().opaque)
			return 0;
		byte var1 = 4;
		int var2 = Math.min(this.getRenderFluidLevel(), var1);
		int var3 = FluidHelper.getFluidLuminosity(this.getConnectionFluid()) * var2 / var1;
		if (lightingUpdate != null && lightingUpdate != this)
			--var3;

		return var3 & ~var3 >> 31;
	}

	@Override
	public void updateLighting()
	{
		lightingUpdate = this;
		super.updateLighting();
		lightingUpdate = null;
	}

	public void updateFluid()
	{
		if (!this.getDuctType().opaque)
			this.sendRenderPacket();

	}

	@Override
	public boolean shouldRenderInPass(int var1)
	{
		return !this.getDuctType().opaque && this.myRenderFluid != null && super.shouldRenderInPass(var1);
	}

	@Override
	public boolean isConnectable(TileEntity var1, int var2)
	{
		return var1 instanceof TileFluidDuct;
	}

	public FluidStack getConnectionFluid()
	{
		return ServerHelper.isClientWorld(this.worldObj) ? this.myRenderFluid : this.fluidGrid == null ? this.myConnectionFluid : this.fluidGrid.getFluid();
	}

	@Override
	public void setGrid(MultiBlockGrid var1)
	{
		super.setGrid(var1);
		this.fluidGrid = (FluidGrid) var1;
	}

	@Override
	public void handleInfoPacket(PacketCoFHBase var1, boolean var2, EntityPlayer var3)
	{
		if (ServerHelper.isClientWorld(this.worldObj))
		{
			byte var4 = var1.getByte();
			this.handleTileInfoPacketType(var1, var4);
		}

	}

	@Override
	public boolean cachesExist()
	{
		return this.cache != null;
	}

	@Override
	public void createCaches()
	{
		this.cache = new IFluidHandler[6];
		this.filterCache = new IFilterFluid[] { IFilterFluid.nullFilter, IFilterFluid.nullFilter, IFilterFluid.nullFilter, IFilterFluid.nullFilter, IFilterFluid.nullFilter, IFilterFluid.nullFilter };
	}

	@Override
	public void cacheImportant(TileEntity var1, int var2)
	{
		if (this.attachments[var2] instanceof IFilterAttachment)
			this.filterCache[var2] = ((IFilterAttachment) this.attachments[var2]).getFluidFilter();

		this.cache[var2] = (IFluidHandler) var1;
	}

	@Override
	public void cacheInputTile(TileEntity var1, int var2)
	{
		if (this.attachments[var2] instanceof IFilterAttachment)
			this.filterCache[var2] = ((IFilterAttachment) this.attachments[var2]).getFluidFilter();

	}

	@Override
	public void clearCache(int var1)
	{
		this.filterCache[var1] = IFilterFluid.nullFilter;
		this.cache[var1] = null;
	}

	public void handleTileInfoPacketType(PacketCoFHBase var1, byte var2)
	{
		if (var2 == 3)
		{
			this.myRenderFluid = var1.getFluidStack();
			this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
		}

	}

	@Override
	public void tileUnloading()
	{
		if (this.mySavedFluid != null && this.fluidGrid != null)
			this.fluidGrid.myTank.drain(this.mySavedFluid.amount, true);

	}

	public int getRenderFluidLevel()
	{
		return this.myRenderFluid != null ? this.myRenderFluid.amount : this.fluidGrid == null ? this.myConnectionFluid != null ? this.myConnectionFluid.amount : 0 : this.fluidGrid.getRenderLevel();
	}

	@Override
	public PacketCoFHBase getPacket()
	{
		PacketCoFHBase var1 = super.getPacket();
		if (this.fluidGrid != null)
			var1.addFluidStack(this.fluidGrid.getRenderFluid());
		else
			var1.addFluidStack(this.myConnectionFluid);

		return var1;
	}

	@Override
	public void handleTilePacket(PacketCoFHBase packet, boolean isServer)
	{
		super.handleTilePacket(packet, isServer);

		// TODO gamerforEA code start
		if (isServer)
		{
			packet.getFluidStack();
			return;
		}
		// TODO gamerforEA code end

		this.myRenderFluid = packet.getFluidStack();
	}

	public void sendRenderPacket()
	{
		if (this.fluidGrid != null)
			if (!this.getDuctType().opaque)
			{
				this.updateLighting();
				PacketTileInfo var1 = PacketTileInfo.newPacket(this);
				var1.addByte(0);
				var1.addByte((byte) 3);
				var1.addFluidStack(this.fluidGrid.getRenderFluid());
				PacketHandler.sendToAllAround(var1, this);
			}
	}

	@Override
	public int fill(ForgeDirection var1, FluidStack var2, boolean var3)
	{
		return this.isOpen(var1) && this.matchesFilter(var1, var2) ? this.fluidGrid.myTank.fill(var2, var3) : 0;
	}

	public boolean matchesFilter(ForgeDirection var1, FluidStack var2)
	{
		return this.filterCache == null || var1 == ForgeDirection.UNKNOWN || this.filterCache[var1.ordinal()].allowFluid(var2);
	}

	@Override
	public FluidStack drain(ForgeDirection var1, FluidStack var2, boolean var3)
	{
		return this.isOpen(var1) ? this.fluidGrid.myTank.drain(var2, var3) : null;
	}

	@Override
	public FluidStack drain(ForgeDirection var1, int var2, boolean var3)
	{
		return this.isOpen(var1) ? this.fluidGrid.myTank.drain(var2, var3) : null;
	}

	@Override
	public boolean canFill(ForgeDirection var1, Fluid var2)
	{
		return this.isOpen(var1);
	}

	@Override
	public boolean canDrain(ForgeDirection var1, Fluid var2)
	{
		return this.isOpen(var1);
	}

	public boolean isOpen(ForgeDirection var1)
	{
		return this.fluidGrid != null && (var1 == ForgeDirection.UNKNOWN || (this.neighborTypes[var1.ordinal()] == TileTDBase.NeighborTypes.OUTPUT || this.neighborTypes[var1.ordinal()] == TileTDBase.NeighborTypes.INPUT) && this.connectionTypes[var1.ordinal()] != TileTDBase.ConnectionTypes.BLOCKED);
	}

	@Override
	public FluidTankInfo[] getTankInfo(ForgeDirection var1)
	{
		return this.fluidGrid != null ? new FluidTankInfo[] { this.fluidGrid.myTank.getInfo() } : CoFHProps.EMPTY_TANK_INFO;
	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
		if (this.fluidGrid != null && this.fluidGrid.hasValidFluid())
		{
			this.mySavedFluid = this.fluidGrid.getNodeShare(this);
			this.mySavedFluid.writeToNBT(var1);
			var1.setTag("ConnFluid", new NBTTagCompound());
			this.myConnectionFluid = this.fluidGrid.getConnectionFluid();
			this.myConnectionFluid.writeToNBT(var1.getCompoundTag("ConnFluid"));
		}
		else
		{
			this.mySavedFluid = null;
			this.myConnectionFluid = null;
		}

	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		super.readFromNBT(var1);
		this.fluidForGrid = FluidStack.loadFluidStackFromNBT(var1);
		if (var1.hasKey("ConnFluid"))
			this.myConnectionFluid = FluidStack.loadFluidStackFromNBT(var1.getCompoundTag("ConnFluid"));

	}

	public class TileFluidPackets
	{
		public static final byte GUI_BUTTON = 0;
		public static final byte SET_FILTER = 1;
		public static final byte FILTERS = 2;
		public static final byte UPDATE_RENDER = 3;
		public static final byte TEMPERATURE = 4;
	}
}
