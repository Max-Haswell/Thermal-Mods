package cofh.thermaldynamics.duct.fluid;

import cofh.core.network.PacketCoFHBase;
import com.google.common.collect.Iterables;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;

public class PacketFluid extends PacketCoFHBase
{
	public ByteArrayInputStream stream;

	public PacketFluid()
	{
	}

	public PacketFluid(FluidGrid var1, int var2)
	{
		this.addFluidStack(var1.getRenderFluid());
		this.addVarInt(var2);

		for (Object var4 : Iterables.concat(var1.nodeSet, var1.idleSet))
		{
			TileFluidDuct var5 = (TileFluidDuct) var4;
			if (!var5.getDuctType().opaque)
			{
				this.addVarInt(var5.x());
				this.addVarInt(var5.y());
				this.addVarInt(var5.z());
			}
		}

	}

	@Override
	public void handlePacket(EntityPlayer player, boolean isServer)
	{
		FluidStack fluidStack = this.getFluidStack();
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
				if (tile instanceof TileFluidDuct)
				{
					TileFluidDuct tileDuct = (TileFluidDuct) tile;
					tileDuct.myRenderFluid = fluidStack;
					tileDuct.updateLighting();
					world.markBlockForUpdate(x, y, z);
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
