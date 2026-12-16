package cofh.thermaldynamics.duct.energy;

import cofh.api.energy.IEnergyConnection;
import cofh.api.energy.IEnergyHandler;
import cofh.api.energy.IEnergyReceiver;
import cofh.thermaldynamics.block.TileTDBase;
import cofh.thermaldynamics.multiblock.MultiBlockGrid;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

public class TileEnergyDuct extends TileTDBase implements IEnergyHandler
{
	public int energyForGrid = 0;
	public int lastStoredValue = 0;
	EnergyGrid internalGrid;
	IEnergyReceiver[] cache;

	@Override
	public void setGrid(MultiBlockGrid var1)
	{
		super.setGrid(var1);
		this.internalGrid = (EnergyGrid) var1;
	}

	@Override
	public MultiBlockGrid getNewGrid()
	{
		return new EnergyGrid(this.worldObj, this.getDuctType().type);
	}

	@Override
	public boolean canConnectEnergy(ForgeDirection var1)
	{
		return this.connectionTypes[var1.ordinal()] != TileTDBase.ConnectionTypes.BLOCKED;
	}

	@Override
	public int receiveEnergy(ForgeDirection var1, int var2, boolean var3)
	{
		return this.internalGrid != null && this.canConnectEnergy(var1) ? this.internalGrid.myStorage.receiveEnergy(var2, var3) : 0;
	}

	@Override
	public int extractEnergy(ForgeDirection var1, int var2, boolean var3)
	{
		return this.internalGrid != null && this.canConnectEnergy(var1) ? this.internalGrid.myStorage.extractEnergy(var2, var3) : 0;
	}

	@Override
	public int getEnergyStored(ForgeDirection var1)
	{
		return this.internalGrid != null ? this.internalGrid.myStorage.getEnergyStored() : 0;
	}

	@Override
	public int getMaxEnergyStored(ForgeDirection var1)
	{
		return this.internalGrid != null ? this.internalGrid.myStorage.getMaxEnergyStored() : 0;
	}

	@Override
	public boolean isConnectable(TileEntity var1, int var2)
	{
		return var1 instanceof TileEnergyDuct && ((TileEnergyDuct) var1).getDuctType().type == this.getDuctType().type;
	}

	@Override
	public boolean isSignificantTile(TileEntity var1, int var2)
	{
		return var1 instanceof IEnergyConnection && ((IEnergyConnection) var1).canConnectEnergy(ForgeDirection.VALID_DIRECTIONS[var2 ^ 1]);
	}

	@Override
	public void tileUnloading()
	{
		if (this.isNode)
			this.internalGrid.myStorage.extractEnergy(this.lastStoredValue, false);

	}

	@Override
	public boolean tickPass(int var1)
	{
		if (!super.tickPass(var1))
			return false;

		// TODO gamerforEA code start
		if (this.internalGrid == null)
			return false;
		// TODO gamerforEA code end

		int var2 = this.internalGrid.getSendableEnergy();
		int var3 = this.transmitEnergy(var2, false);
		this.internalGrid.useEnergy(var3);
		return true;
	}

	public int transmitEnergy(int var1, boolean var2)
	{
		int var3 = 0;
		if (!this.cachesExist())
			return var3;
		for (byte var4 = this.internalSideCounter; var4 < this.neighborTypes.length && var3 < var1; ++var4)
		{
			if (this.neighborTypes[var4] == NeighborTypes.OUTPUT && this.connectionTypes[var4] == ConnectionTypes.NORMAL && this.cache[var4] != null)
			{
				if (this.cache[var4].canConnectEnergy(ForgeDirection.VALID_DIRECTIONS[var4 ^ 1]))
					var3 += this.cache[var4].receiveEnergy(ForgeDirection.VALID_DIRECTIONS[var4 ^ 1], var1 - var3, var2);

				if (!var2 && var3 >= var1)
				{
					this.tickInternalSideCounter(var4 + 1);
					break;
				}
			}
		}

		for (byte var5 = 0; var5 < this.internalSideCounter && var3 < var1; ++var5)
		{
			if (this.neighborTypes[var5] == NeighborTypes.OUTPUT && this.connectionTypes[var5] == ConnectionTypes.NORMAL && this.cache[var5] != null)
			{
				if (this.cache[var5].canConnectEnergy(ForgeDirection.VALID_DIRECTIONS[var5 ^ 1]))
					var3 += this.cache[var5].receiveEnergy(ForgeDirection.VALID_DIRECTIONS[var5 ^ 1], var1 - var3, var2);

				if (!var2 && var3 >= var1)
				{
					this.tickInternalSideCounter(var5 + 1);
					break;
				}
			}
		}

		return var3;
	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		super.readFromNBT(var1);
		this.energyForGrid = var1.getInteger("Energy");
	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
		if (this.internalGrid != null)
		{
			if (this.isNode)
			{
				this.lastStoredValue = this.internalGrid.getNodeShare(this);
				var1.setInteger("Energy", this.lastStoredValue);
			}
		}
		else if (this.energyForGrid > 0)
			var1.setInteger("Energy", this.energyForGrid);
		else
			this.energyForGrid = 0;

	}

	@Override
	public boolean cachesExist()
	{
		return this.cache != null;
	}

	@Override
	public void cacheImportant(TileEntity var1, int var2)
	{
		if (var1 instanceof IEnergyReceiver)
			this.cache[var2] = (IEnergyReceiver) var1;

	}

	@Override
	public void createCaches()
	{
		this.cache = new IEnergyReceiver[6];
	}

	@Override
	public void clearCache(int var1)
	{
		this.cache[var1] = null;
	}
}
