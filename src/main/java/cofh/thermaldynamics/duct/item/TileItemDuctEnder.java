package cofh.thermaldynamics.duct.item;

import cofh.core.network.PacketCoFHBase;
import cofh.core.network.PacketHandler;
import cofh.core.network.PacketTileInfo;
import cofh.thermaldynamics.duct.energy.subgrid.SubTileEnergyEnder;

public class TileItemDuctEnder extends TileItemDuctPowered
{
	public boolean powered = false;
	final SubTileEnergyEnder enderEnergy;

	public TileItemDuctEnder()
	{
		this.setSubEnergy(this.enderEnergy = new SubTileEnergyEnder(this));
	}

	@Override
	public void transferItem(TravelingItem var1)
	{
		super.transferItem(var1);
	}

	@Override
	public int getPipeLength()
	{
		return this.isPowered() ? 1 : 60;
	}

	@Override
	public int getPipeHalfLength()
	{
		return this.isPowered() ? 1 : 30;
	}

	@Override
	public float[][] getSideCoordsModifier()
	{
		return _SIDE_MODS[this.isPowered() ? 3 : 2];
	}

	@Override
	public boolean acceptingItems()
	{
		return this.enderEnergy.internalGrid != null && this.enderEnergy.internalGrid.isPowered();
	}

	@Override
	public boolean isSubNode()
	{
		return true;
	}

	@Override
	public void tickItems()
	{
		if (this.itemsToAdd.size() > 0)
		{
			this.myItems.addAll(this.itemsToAdd);
			this.itemsToAdd.clear();
			this.hasChanged = true;
		}

		if (this.myItems.size() > 0)
		{
			for (TravelingItem var4 : this.myItems)
			{
				if (this.internalGrid.repoll)
					this.internalGrid.poll(var4);

				if (!var4.reRoute && var4.myPath != null)
					if (this.energy.energyGrid != null && this.energy.energyGrid.myStorage.getEnergyStored() >= 50 && this.energy.energyGrid.myStorage.extractEnergy(50, true) >= 50)
					{
						this.energy.energyGrid.myStorage.extractEnergy(50, false);
						this.multiAdvance(var4, false);
					}
					else
						var4.tickForward(this);
				else
					var4.bounceItem(this);
			}

			if (this.itemsToRemove.size() > 0)
			{
				this.myItems.removeAll(this.itemsToRemove);
				this.itemsToRemove.clear();
				this.hasChanged = true;
			}
		}

		if (this.hasChanged)
			this.internalGrid.shouldRepoll = true;

		this.updateRender();
	}

	@Override
	public void insertNewItem(TravelingItem var1)
	{
		if (this.energy.energyGrid != null && this.energy.energyGrid.myStorage.getEnergyStored() >= 50 && this.energy.energyGrid.myStorage.extractEnergy(50, true) >= 50)
		{
			this.energy.energyGrid.myStorage.extractEnergy(50, false);
			this.multiAdvance(var1, true);
		}
		else
			super.insertNewItem(var1);

	}

	public void multiAdvance(TravelingItem var1, boolean var2)
	{
		TileItemDuct var3 = this;

		TileItemDuct var4;
		do
		{
			var3.pulseLine(var1.direction, (byte) (var1.oldDirection ^ 1));
			if (var3.neighborTypes[var1.direction] != NeighborTypes.MULTIBLOCK)
			{
				if (var3.neighborTypes[var1.direction] == NeighborTypes.OUTPUT)
				{
					var1.stack.stackSize = var3.insertIntoInventory(var1.stack, var1.direction);
					if (var1.stack.stackSize > 0)
					{
						var1.reRoute = true;
						this.transferItem(var1, var3, var2);
					}
					else if (!var2)
						this.itemsToRemove.add(var1);

					return;
				}

				var1.reRoute = true;
				this.transferItem(var1, var3, var2);
				return;
			}

			var4 = (TileItemDuct) var3.getConnectedSide(var1.direction);
			if (var4 == null || var4.neighborTypes[var1.direction ^ 1] != NeighborTypes.MULTIBLOCK)
			{
				var1.reRoute = true;
				this.transferItem(var1, var3, var2);
				return;
			}

			var3 = var4;
			if (!var1.myPath.hasNextDirection())
			{
				var1.reRoute = true;
				this.transferItem(var1, var4, var2);
				return;
			}

			var1.oldDirection = var1.direction;
			var1.direction = var1.myPath.getNextDirection();
		}
		while (var4.getClass() == TileItemDuctEnder.class);

		this.transferItem(var1, var4, var2);
	}

	public void transferItem(TravelingItem var1, TileItemDuct var2, boolean var3)
	{
		if (var3)
		{
			this.internalGrid.shouldRepoll = true;
			var2.transferItem(var1);
		}
		else if (var2 != this)
		{
			var2.transferItem(var1);
			this.itemsToRemove.add(var1);
		}

	}

	public void sendPowerPacket()
	{
		PacketTileInfo var1 = PacketTileInfo.newPacket(this);
		var1.addByte(0);
		var1.addByte((byte) 6);
		var1.addBool(this.powered);
		PacketHandler.sendToAllAround(var1, this);
	}

	@Override
	public void handlePacketType(PacketCoFHBase var1, int var2)
	{
		if (var2 == 6)
		{
			this.powered = var1.getBool();
			this.centerLine = 0;

			for (int var3 = 0; var3 < this.centerLineSub.length; ++var3)
			{
				this.centerLineSub[var3] = 0;
			}
		}
		else
			super.handlePacketType(var1, var2);

	}

	@Override
	public boolean shouldRenderInPass(int var1)
	{
		return var1 == 0 && (this.powered || super.shouldRenderInPass(var1));
	}

	@Override
	public PacketCoFHBase getPacket()
	{
		PacketCoFHBase var1 = super.getPacket();
		var1.addBool(this.isPowered());
		return var1;
	}

	public boolean isPowered()
	{
		return this.enderEnergy.internalGrid != null ? this.enderEnergy.internalGrid.isPowered() : this.powered;
	}

	@Override
	public void handleTilePacket(PacketCoFHBase packet, boolean isServer)
	{
		super.handleTilePacket(packet, isServer);

		// TODO gamerforEA code start
		if (isServer)
		{
			packet.getBool();
			return;
		}
		// TODO gamerforEA code end

		this.powered = packet.getBool();
	}

	public void updateRender()
	{
		if (this.enderEnergy.internalGrid != null && this.enderEnergy.internalGrid.isPowered() != this.powered)
		{
			this.powered = this.enderEnergy.internalGrid.isPowered();
			this.sendPowerPacket();
		}

		if (!this.powered && this.hasChanged)
		{
			this.hasChanged = false;
			this.sendTravelingItemsPacket();
		}

	}
}
