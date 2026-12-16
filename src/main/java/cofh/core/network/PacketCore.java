package cofh.core.network;

import cofh.CoFHCore;
import net.minecraft.entity.player.EntityPlayer;

public class PacketCore extends PacketCoFHBase
{
	public static void initialize()
	{
		PacketHandler.instance.registerPacket(PacketCore.class);
	}

	@Override
	public void handlePacket(EntityPlayer player, boolean isServer)
	{
		try
		{
			byte packetType = this.getByte();

			// TODO gamerforEA code start
			if (isServer)
				return;
			// TODO gamerforEA code end

			switch (PacketCore.PacketTypes.values()[packetType])
			{
				case CONFIG_SYNC:
					CoFHCore.instance.handleConfigSync(this);
					return;
				default:
					CoFHCore.log.error("Unknown Packet! Internal: COFH, ID: " + packetType);
			}
		}
		catch (Exception var4)
		{
			CoFHCore.log.error("Packet payload failure! Please check your config files!");
			var4.printStackTrace();
		}

	}

	public static void sendConfigSyncPacketToClient(EntityPlayer var0)
	{
		PacketHandler.sendTo(CoFHCore.instance.getConfigSync(), var0);
	}

	public static PacketCoFHBase getPacket(PacketCore.PacketTypes var0)
	{
		return new PacketCore().addByte(var0.ordinal());
	}

	public enum PacketTypes
	{
		CONFIG_SYNC
	}
}
