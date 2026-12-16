package cofh.core.network;

import com.gamerforea.cofh.EventConfig;
import com.gamerforea.cofh.ModUtils;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;

public class PacketTile extends PacketCoFHBase
{
	public static void initialize()
	{
		PacketHandler.instance.registerPacket(PacketTile.class);
	}

	public PacketTile()
	{
	}

	public PacketTile(TileEntity var1)
	{
		this.addInt(var1.xCoord);
		this.addInt(var1.yCoord);
		this.addInt(var1.zCoord);
	}

	@Override
	public void handlePacket(EntityPlayer player, boolean isServer)
	{
		int x = this.getInt();
		int y = this.getInt();
		int z = this.getInt();

		// TODO gamerforEA code start
		if (!player.worldObj.blockExists(x, y, z))
			return;
		// TODO gamerforEA code end

		TileEntity tile = player.worldObj.getTileEntity(x, y, z);
		if (tile instanceof ITilePacketHandler)
		{
			// TODO gamerforEA code start
			if (isServer && EventConfig.superParanoidNetwork && !ModUtils.isOpenedTile(player, tile))
				return;
			// TODO gamerforEA code end

			((ITilePacketHandler) tile).handleTilePacket(this, isServer);
			tile.getWorldObj().markBlockForUpdate(tile.xCoord, tile.yCoord, tile.zCoord);
			if (isServer)
				tile.getWorldObj().func_147453_f(tile.xCoord, tile.yCoord, tile.zCoord, tile.getBlockType());
		}

	}

	public static PacketTile newPacket(TileEntity var0)
	{
		return new PacketTile(var0);
	}
}
