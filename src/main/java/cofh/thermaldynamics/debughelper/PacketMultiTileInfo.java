package cofh.thermaldynamics.debughelper;

import cofh.core.network.ITileInfoPacketHandler;
import cofh.core.network.PacketCoFHBase;
import cofh.core.network.PacketTileInfo;
import cofh.lib.util.position.BlockPosition;
import cofh.lib.util.position.ChunkCoord;
import cofh.thermaldynamics.multiblock.IMultiBlock;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.*;
import java.util.Map.Entry;

public class PacketMultiTileInfo extends PacketCoFHBase
{
	public ByteArrayInputStream stream;
	public byte[] data;

	public static HashMap<ChunkCoord, List<BlockPosition>> buildList(Collection<IMultiBlock> multiBlockList)
	{
		HashMap<ChunkCoord, List<BlockPosition>> chunkToBlocksMap = new HashMap<>();

		for (IMultiBlock multiBlock : multiBlockList)
		{
			BlockPosition blockPosition = new BlockPosition(multiBlock.x(), multiBlock.y(), multiBlock.z());
			ChunkCoord coord = new ChunkCoord(blockPosition);
			List<BlockPosition> blocks = chunkToBlocksMap.computeIfAbsent(coord, k -> new LinkedList<>());
			blocks.add(blockPosition);
		}

		return chunkToBlocksMap;
	}

	public PacketMultiTileInfo()
	{
	}

	public PacketMultiTileInfo(HashMap<ChunkCoord, List<BlockPosition>> chunkToBlocksMap)
	{
		this.addInt(chunkToBlocksMap.entrySet().size());

		for (Entry<ChunkCoord, List<BlockPosition>> entry : chunkToBlocksMap.entrySet())
		{
			this.addInt(entry.getKey().chunkX);
			this.addInt(entry.getKey().chunkZ);
			this.addShort(entry.getValue().size());

			for (BlockPosition blockPosition : entry.getValue())
			{
				this.addByte((blockPosition.x & 15) << 4 | blockPosition.z & 15);
				this.addByte(blockPosition.y);
			}
		}
	}

	@Override
	public void handlePacket(EntityPlayer player, boolean isServer)
	{
		ArrayList<ITileInfoPacketHandler> tiles = new ArrayList<>();

		int chunksCount = this.getInt();
		for (int i = 0; i < chunksCount; ++i)
		{
			int chunkX = this.getInt();
			int chunkZ = this.getInt();

			// TODO gamerforEA code replace, old code:
			// Chunk chunk = player.worldObj.getChunkFromChunkCoords(chunkX, chunkZ);
			IChunkProvider chunkProvider = player.worldObj.getChunkProvider();
			Chunk chunk = chunkProvider.chunkExists(chunkX, chunkZ) ? chunkProvider.provideChunk(chunkX, chunkZ) : null;
			// TODO gamerforEA code end

			short blocksCount = this.getShort();

			for (int j = 0; j < blocksCount; ++j)
			{
				byte encodedXZ = this.getByte();
				int y = this.getInt();

				// TODO gamerforEA code start
				if (chunk == null)
					continue;
				// TODO gamerforEA code end

				TileEntity tile = chunk.getTileEntityUnsafe(encodedXZ >> 4, y, encodedXZ & 15);
				if (tile instanceof ITileInfoPacketHandler)
					tiles.add((ITileInfoPacketHandler) tile);
			}
		}

		byte[] bytes = new byte[this.stream.available()];

		assert this.stream.read(bytes, 0, bytes.length) == bytes.length;

		PacketTileInfo packetTileInfo = new PacketTileInfo();

		for (ITileInfoPacketHandler tile : tiles)
		{
			packetTileInfo.datain = new DataInputStream(new ByteArrayInputStream(bytes));
			tile.handleTileInfoPacket(packetTileInfo, isServer, player);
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
