package cofh.thermaldynamics.duct.light;

import cofh.core.network.PacketCoFHBase;
import cofh.thermaldynamics.multiblock.IMultiBlock;
import com.google.common.collect.Iterables;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;

public class PacketLight extends PacketCoFHBase
{
	public ByteArrayInputStream stream;

	public PacketLight()
	{
	}

	public PacketLight(boolean var1, LightGrid var2)
	{
		this.addBool(var1);
		this.addVarInt(var2.idleSet.size() + var2.nodeSet.size());

		for (IMultiBlock var4 : Iterables.concat(var2.nodeSet, var2.idleSet))
		{
			this.addVarInt(var4.x());
			this.addVarInt(var4.y());
			this.addVarInt(var4.z());
		}

	}

	@Override
	public void handlePacket(EntityPlayer player, boolean isServer)
	{
		boolean lit = this.getBool();
		int count = this.getVarInt();
		World world = player.worldObj;

		for (int i = 0; i < count; ++i)
		{
			int x = this.getVarInt();
			int y = this.getVarInt();
			int z = this.getVarInt();

			// TODO gamerforEA code start
			if (isServer)
				continue;
			// TODO gamerforEA code end

			if (world.blockExists(x, y, z))
			{
				TileEntity tile = world.getTileEntity(x, y, z);
				if (tile instanceof TileLightDuct)
				{
					TileLightDuct tileDuct = (TileLightDuct) tile;
					tileDuct.lit = lit;
					tileDuct.checkLight();
				}
			}
		}
	}

	@Override
	public void decodeInto(ChannelHandlerContext var1, ByteBuf var2)
	{
		this.datain = new DataInputStream(this.stream = new ByteArrayInputStream(var2.array()));

		try
		{
			this.datain.skipBytes(1);
		}
		catch (IOException var4)
		{
			var4.printStackTrace();
		}

	}
}
