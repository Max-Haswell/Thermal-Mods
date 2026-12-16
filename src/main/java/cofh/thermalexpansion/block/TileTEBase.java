package cofh.thermalexpansion.block;

import cofh.api.tileentity.IPortableData;
import cofh.core.block.TileCoFHBase;
import cofh.core.network.*;
import cofh.lib.util.helpers.ServerHelper;
import cofh.thermalexpansion.ThermalExpansion;
import cofh.thermalexpansion.core.TEProps;
import com.gamerforea.cofh.EventConfig;
import com.gamerforea.cofh.ModUtils;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.nbt.NBTTagCompound;

public abstract class TileTEBase extends TileCoFHBase
		implements ITileInfoPacketHandler, ITilePacketHandler, IPortableData
{
	protected String tileName = "";

	public boolean setInvName(String var1)
	{
		if (var1.isEmpty())
			return false;
		else
		{
			this.tileName = var1;
			return true;
		}
	}

	protected boolean readPortableTagInternal(EntityPlayer var1, NBTTagCompound var2)
	{
		return false;
	}

	protected boolean writePortableTagInternal(EntityPlayer var1, NBTTagCompound var2)
	{
		return false;
	}

	@Override
	public int getInvSlotCount()
	{
		return 0;
	}

	public boolean hasGui()
	{
		return false;
	}

	@Override
	public boolean openGui(EntityPlayer var1)
	{
		if (this.hasGui())
		{
			var1.openGui(ThermalExpansion.instance, 0, this.worldObj, this.xCoord, this.yCoord, this.zCoord);
			return true;
		}
		else
			return false;
	}

	@Override
	public void sendGuiNetworkData(Container var1, ICrafting var2)
	{
		if (var2 instanceof EntityPlayer)
		{
			PacketCoFHBase var3 = this.getGuiPacket();
			if (var3 != null)
				PacketHandler.sendTo(var3, (EntityPlayer) var2);
		}

	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		super.readFromNBT(var1);
		if (var1.hasKey("Name"))
			this.tileName = var1.getString("Name");

	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
		var1.setString("Version", "1.7.10R4.1.5");
		if (!this.tileName.isEmpty())
			var1.setString("Name", this.tileName);

	}

	@Override
	public PacketCoFHBase getPacket()
	{
		PacketCoFHBase var1 = super.getPacket();
		var1.addString(this.tileName);
		return var1;
	}

	public PacketCoFHBase getGuiPacket()
	{
		PacketTileInfo var1 = PacketTileInfo.newPacket(this);
		var1.addByte(TEProps.PacketID.GUI.ordinal());
		return var1;
	}

	public PacketCoFHBase getFluidPacket()
	{
		PacketTileInfo var1 = PacketTileInfo.newPacket(this);
		var1.addByte(TEProps.PacketID.FLUID.ordinal());
		return var1;
	}

	public PacketCoFHBase getModePacket()
	{
		PacketTileInfo var1 = PacketTileInfo.newPacket(this);
		var1.addByte(TEProps.PacketID.MODE.ordinal());
		return var1;
	}

	protected void handleGuiPacket(PacketCoFHBase var1)
	{
	}

	protected void handleFluidPacket(PacketCoFHBase var1)
	{
	}

	protected void handleModePacket(PacketCoFHBase var1)
	{
		this.markChunkDirty();
	}

	public void sendFluidPacket()
	{
		PacketHandler.sendToDimension(this.getFluidPacket(), this.worldObj.provider.dimensionId);
	}

	public void sendModePacket()
	{
		if (ServerHelper.isClientWorld(this.worldObj))
			PacketHandler.sendToServer(this.getModePacket());

	}

	@Override
	public void handleTilePacket(PacketCoFHBase var1, boolean var2)
	{
		if (ServerHelper.isClientWorld(this.worldObj))
			this.tileName = var1.getString();
		else
			var1.getString();

	}

	@Override
	public void handleTileInfoPacket(PacketCoFHBase packet, boolean isServer, EntityPlayer player)
	{
		switch (TEProps.PacketID.values()[packet.getByte()])
		{
			case GUI:
				// TODO gamerforEA code start
				if (isServer)
					return;
				// TODO gamerforEA code end

				this.handleGuiPacket(packet);
				return;
			case FLUID:
				// TODO gamerforEA code start
				if (isServer)
					return;
				// TODO gamerforEA code end

				this.handleFluidPacket(packet);
				return;
			case MODE:
				// TODO gamerforEA code start
				if (isServer && EventConfig.paranoidNetwork && !ModUtils.isOpenedTile(player, this))
					return;
				// TODO gamerforEA code end

				this.handleModePacket(packet);
				return;
			default:
		}
	}

	@Override
	public String getDataType()
	{
		return this.getName();
	}

	@Override
	public void readPortableData(EntityPlayer var1, NBTTagCompound var2)
	{
		if (this.canPlayerAccess(var1))
			if (this.readPortableTagInternal(var1, var2))
			{
				this.markDirty();
				this.sendUpdatePacket(Side.CLIENT);
			}
	}

	@Override
	public void writePortableData(EntityPlayer var1, NBTTagCompound var2)
	{
		if (this.canPlayerAccess(var1))
			if (this.writePortableTagInternal(var1, var2))
				;
	}

	public static class EnergyConfig
	{
		public int minPower = 8;
		public int maxPower = 80;
		public int maxEnergy = '鱀';
		public int minPowerLevel;
		public int maxPowerLevel;
		public int energyRamp;

		public EnergyConfig()
		{
			this.minPowerLevel = 1 * this.maxEnergy / 10;
			this.maxPowerLevel = 9 * this.maxEnergy / 10;
			this.energyRamp = this.maxPowerLevel / this.maxPower;
		}

		public EnergyConfig(TileTEBase.EnergyConfig var1)
		{
			this.minPowerLevel = 1 * this.maxEnergy / 10;
			this.maxPowerLevel = 9 * this.maxEnergy / 10;
			this.energyRamp = this.maxPowerLevel / this.maxPower;
			this.minPower = var1.minPower;
			this.maxPower = var1.maxPower;
			this.maxEnergy = var1.maxEnergy;
			this.minPowerLevel = var1.minPowerLevel;
			this.maxPowerLevel = var1.maxPowerLevel;
			this.energyRamp = var1.energyRamp;
		}

		public TileTEBase.EnergyConfig copy()
		{
			return new TileTEBase.EnergyConfig(this);
		}

		public boolean setParams(int var1, int var2, int var3)
		{
			this.minPower = var1;
			this.maxPower = var2;
			this.maxEnergy = var3;
			this.maxPowerLevel = var3 * 8 / 10;
			this.energyRamp = var2 > 0 ? this.maxPowerLevel / var2 : 0;
			this.minPowerLevel = var1 * this.energyRamp;
			return true;
		}

		public boolean setParamsPower(int var1)
		{
			return this.setParams(var1 / 4, var1, var1 * 1200);
		}

		public boolean setParamsPower(int var1, int var2)
		{
			return this.setParams(var1 / 4, var1, var1 * 1200 * var2);
		}

		public boolean setParamsEnergy(int var1)
		{
			return this.setParams(var1 / 4800, var1 / 1200, var1);
		}

		public boolean setParamsEnergy(int var1, int var2)
		{
			var1 = var1 * var2;
			return this.setParams(var1 / 4800, var1 / 1200, var1);
		}

		public boolean setParamsDefault(int var1)
		{
			this.maxPower = var1;
			this.minPower = var1 / 10;
			this.maxEnergy = var1 * 500;
			this.minPowerLevel = 1 * this.maxEnergy / 10;
			this.maxPowerLevel = 9 * this.maxEnergy / 10;
			this.energyRamp = this.maxPowerLevel / var1;
			return true;
		}
	}

	public static class SideConfig
	{
		public int numConfig;
		public int[][] slotGroups;
		public boolean[] allowInsertionSide;
		public boolean[] allowExtractionSide;
		public boolean[] allowInsertionSlot;
		public boolean[] allowExtractionSlot;
		public int[] sideTex;
		public byte[] defaultSides;
	}
}
