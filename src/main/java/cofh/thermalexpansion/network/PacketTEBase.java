package cofh.thermalexpansion.network;

import cofh.api.tileentity.IRedstoneControl;
import cofh.api.tileentity.IRedstoneControl.ControlMode;
import cofh.api.tileentity.ISecurable;
import cofh.api.tileentity.ISecurable.AccessMode;
import cofh.core.network.PacketCoFHBase;
import cofh.core.network.PacketHandler;
import cofh.lib.gui.container.IAugmentableContainer;
import cofh.thermalexpansion.ThermalExpansion;
import cofh.thermalexpansion.gui.container.ISchematicContainer;
import com.gamerforea.cofh.EventConfig;
import com.gamerforea.cofh.ModUtils;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

public class PacketTEBase extends PacketCoFHBase
{
	public static void initialize()
	{
		PacketHandler.instance.registerPacket(PacketTEBase.class);
	}

	@Override
	public void handlePacket(EntityPlayer player, boolean isServer)
	{
		try
		{
			byte packetType = this.getByte();
			switch (PacketTEBase.PacketTypes.values()[packetType])
			{
				case RS_POWER_UPDATE:
				{
					int[] coords = this.getCoords();
					boolean powered = this.getBool();

					// TODO gamerforEA code start
					if (isServer)
						return;
					if (!player.worldObj.blockExists(coords[0], coords[1], coords[2]))
						return;
					// TODO gamerforEA code end

					TileEntity tile = player.worldObj.getTileEntity(coords[0], coords[1], coords[2]);

					// TODO gamerforEA code start
					if (!(tile instanceof IRedstoneControl))
						return;
					// TODO gamerforEA code end

					IRedstoneControl redstoneControl = (IRedstoneControl) tile;
					redstoneControl.setPowered(powered);
					return;
				}
				case RS_CONFIG_UPDATE:
					int[] coords = this.getCoords();
					byte controlMode = this.getByte();

					// TODO gamerforEA code start
					if (!player.worldObj.blockExists(coords[0], coords[1], coords[2]))
						return;
					// TODO gamerforEA code end

					TileEntity tile = player.worldObj.getTileEntity(coords[0], coords[1], coords[2]);

					// TODO gamerforEA code start
					if (!(tile instanceof IRedstoneControl))
						return;
					// TODO gamerforEA code end

					IRedstoneControl redstoneControl = (IRedstoneControl) tile;

					// TODO gamerforEA code start
					if (isServer && EventConfig.paranoidNetwork && !ModUtils.isOpenedTile(player, tile))
						return;
					// TODO gamerforEA code end

					redstoneControl.setControl(ControlMode.values()[controlMode]);
					return;
				case SECURITY_UPDATE:
					if (player.openContainer instanceof ISecurable)
						((ISecurable) player.openContainer).setAccess(AccessMode.values()[this.getByte()]);

					return;
				case TAB_AUGMENT:
					if (player.openContainer instanceof IAugmentableContainer)
						((IAugmentableContainer) player.openContainer).setAugmentLock(this.getBool());

					return;
				case TAB_SCHEMATIC:
					if (player.openContainer instanceof ISchematicContainer)
						((ISchematicContainer) player.openContainer).writeSchematic();

					return;
				case CONFIG_SYNC:
					// TODO gamerforEA code start
					if (isServer)
						return;
					// TODO gamerforEA code end

					ThermalExpansion.instance.handleConfigSync(this);
					return;
				default:
					ThermalExpansion.log.error("Unknown Packet! Internal: TEPH, ID: " + packetType);
			}
		}
		catch (Exception var6)
		{
			ThermalExpansion.log.error("Packet payload failure! Please check your config files!");
			var6.printStackTrace();
		}

	}

	public static void sendRSPowerUpdatePacketToClients(IRedstoneControl var0, World var1, int var2, int var3, int var4)
	{
		PacketHandler.sendToAllAround(getPacket(PacketTEBase.PacketTypes.RS_POWER_UPDATE).addCoords(var2, var3, var4).addBool(var0.isPowered()), var1, var2, var3, var4);
	}

	public static void sendRSConfigUpdatePacketToServer(IRedstoneControl var0, int var1, int var2, int var3)
	{
		PacketHandler.sendToServer(getPacket(PacketTEBase.PacketTypes.RS_CONFIG_UPDATE).addCoords(var1, var2, var3).addByte(var0.getControl().ordinal()));
	}

	public static void sendSecurityPacketToServer(ISecurable var0)
	{
		PacketHandler.sendToServer(getPacket(PacketTEBase.PacketTypes.SECURITY_UPDATE).addByte(var0.getAccess().ordinal()));
	}

	public static void sendTabAugmentPacketToServer(boolean var0)
	{
		PacketHandler.sendToServer(getPacket(PacketTEBase.PacketTypes.TAB_AUGMENT).addBool(var0));
	}

	public static void sendTabSchematicPacketToServer()
	{
		PacketHandler.sendToServer(getPacket(PacketTEBase.PacketTypes.TAB_SCHEMATIC));
	}

	public static void sendConfigSyncPacketToClient(EntityPlayer var0)
	{
		PacketHandler.sendTo(ThermalExpansion.instance.getConfigSync(), var0);
	}

	public static PacketCoFHBase getPacket(PacketTEBase.PacketTypes var0)
	{
		return new PacketTEBase().addByte(var0.ordinal());
	}

	public enum PacketTypes
	{
		RS_POWER_UPDATE,
		RS_CONFIG_UPDATE,
		SECURITY_UPDATE,
		TAB_AUGMENT,
		TAB_SCHEMATIC,
		CONFIG_SYNC
	}
}
