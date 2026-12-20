package cofh.thermaldynamics.block;

import cofh.api.tileentity.IPortableData;
import cofh.api.tileentity.ITileInfo;
import cofh.core.block.TileCoFHBase;
import cofh.core.network.ITileInfoPacketHandler;
import cofh.core.network.ITilePacketHandler;
import cofh.core.network.PacketCoFHBase;
import cofh.core.render.hitbox.CustomHitBox;
import cofh.core.render.hitbox.ICustomHitBox;
import cofh.lib.util.helpers.BlockHelper;
import cofh.lib.util.helpers.ServerHelper;
import cofh.lib.util.position.BlockPosition;
import cofh.repack.codechicken.lib.raytracer.IndexedCuboid6;
import cofh.repack.codechicken.lib.raytracer.RayTracer;
import cofh.repack.codechicken.lib.vec.Cuboid6;
import cofh.repack.codechicken.lib.vec.Vector3;
import cofh.thermaldynamics.core.TickHandler;
import cofh.thermaldynamics.duct.BlockDuct;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.TDDucts;
import cofh.thermaldynamics.duct.TileStructuralDuct;
import cofh.thermaldynamics.duct.attachments.cover.Cover;
import cofh.thermaldynamics.duct.attachments.cover.CoverHoleRender;
import cofh.thermaldynamics.duct.attachments.relay.Relay;
import cofh.thermaldynamics.duct.energy.TileEnergyDuct;
import cofh.thermaldynamics.duct.entity.TileTransportDuctBase;
import cofh.thermaldynamics.duct.fluid.TileFluidDuct;
import cofh.thermaldynamics.duct.item.TileItemDuct;
import cofh.thermaldynamics.duct.light.TileLightDuct;
import cofh.thermaldynamics.multiblock.IMultiBlock;
import cofh.thermaldynamics.multiblock.MultiBlockFormer;
import cofh.thermaldynamics.multiblock.MultiBlockGrid;
import cofh.thermaldynamics.util.Utils;
import com.gamerforea.cofh.EventConfig;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.util.ForgeDirection;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public abstract class TileTDBase extends TileCoFHBase
		implements IMultiBlock, ITilePacketHandler, ICustomHitBox, ITileInfoPacketHandler, IPortableData, ITileInfo
{
	public static Cuboid6[] subSelection = new Cuboid6[12];
	public static Cuboid6 selection = new Cuboid6(0.3D, 0.3D, 0.3D, 0.7D, 0.7D, 0.7D);
	public static Cuboid6[] subSelection_large = new Cuboid6[12];
	public static Cuboid6 selectionlarge = new Cuboid6(0.1D, 0.1D, 0.1D, 0.9D, 0.9D, 0.9D);
	public int facadeMask;
	public boolean isValid = true;
	public boolean isNode = false;
	public MultiBlockGrid myGrid;
	public IMultiBlock[] neighborMultiBlocks = new IMultiBlock[ForgeDirection.VALID_DIRECTIONS.length];
	public TileTDBase.NeighborTypes[] neighborTypes = { NeighborTypes.NONE, NeighborTypes.NONE, NeighborTypes.NONE, NeighborTypes.NONE, NeighborTypes.NONE, NeighborTypes.NONE };
	public TileTDBase.ConnectionTypes[] connectionTypes = { ConnectionTypes.NORMAL, ConnectionTypes.NORMAL, ConnectionTypes.NORMAL, ConnectionTypes.NORMAL, ConnectionTypes.NORMAL, ConnectionTypes.NORMAL, ConnectionTypes.BLOCKED };
	public byte internalSideCounter = 0;
	public Attachment[] attachments = { null, null, null, null, null, null };
	public Cover[] covers = new Cover[6];
	LinkedList<Attachment> tickingAttachments = new LinkedList<>();
	public static final SubTileMultiBlock[] blankSubTiles = new SubTileMultiBlock[0];
	public SubTileMultiBlock[] subTiles;
	public long lastUpdateTime;
	public int hashCode;
	public LinkedList<WeakReference<Chunk>> neighbourChunks;
	Duct duct;
	public boolean isOutput;
	public boolean isInput;

	// TODO gamerforEA code start
	private final boolean fastDuctChunkUnloadCheck = isFastDuctChunkUnloadCheckEnabled();
	protected final List<Chunk> fastNeighbourChunks = fastDuctChunkUnloadCheck ? new ArrayList<>(4) : null;
	// TODO gamerforEA code end

	public TileTDBase()
	{
		this.subTiles = blankSubTiles;
		this.lastUpdateTime = -1L;
		this.hashCode = 0;

		// TODO gamerforEA code start
		if (!this.fastDuctChunkUnloadCheck)
			// TODO gamerforEA code end
			this.neighbourChunks = new LinkedList<>();

		this.duct = null;
		this.isOutput = false;
		this.isInput = false;
	}

	private static final Field FAST_DUCT_CHUNK_UNLOAD_CHECK_FIELD = findFastDuctChunkUnloadCheckField();

	private static Field findFastDuctChunkUnloadCheckField()
	{
		try
		{
			Class<?> eventConfig = Class.forName("com.gamerforea.cofh.EventConfig", false, TileTDBase.class.getClassLoader());
			Field field = eventConfig.getDeclaredField("useFastDuctChunkUnloadCheck");
			field.setAccessible(true);
			return field;
		}
		catch (Exception ignored)
		{
			return null;
		}
		catch (LinkageError ignored)
		{
			return null;
		}
	}

	private static boolean isFastDuctChunkUnloadCheckEnabled()
	{
		try
		{
			return FAST_DUCT_CHUNK_UNLOAD_CHECK_FIELD != null && FAST_DUCT_CHUNK_UNLOAD_CHECK_FIELD.getBoolean(null);
		}
		catch (Exception ignored)
		{
			return false;
		}
		catch (LinkageError ignored)
		{
			return false;
		}
	}

	private static void genSelectionBoxes(Cuboid6[] var0, int var1, double var2, double var4, double var6)
	{
		var0[var1] = new Cuboid6(var4, 0.0D, var4, var6, var2, var6);
		var0[var1 + 1] = new Cuboid6(var4, 1.0D - var2, var4, var6, 1.0D, var6);
		var0[var1 + 2] = new Cuboid6(var4, var4, 0.0D, var6, var6, var2);
		var0[var1 + 3] = new Cuboid6(var4, var4, 1.0D - var2, var6, var6, 1.0D);
		var0[var1 + 4] = new Cuboid6(0.0D, var4, var4, var2, var6, var6);
		var0[var1 + 5] = new Cuboid6(1.0D - var2, var4, var4, 1.0D, var6, var6);
	}

	@Override
	public void onChunkUnload()
	{
		if (ServerHelper.isServerWorld(this.worldObj))
		{
			for (SubTileMultiBlock var4 : this.subTiles)
			{
				var4.onChunkUnload();
			}

			if (this.myGrid != null)
			{
				this.tileUnloading();
				this.myGrid.removeBlock(this);
			}
		}

		super.invalidate();
	}

	public void tileUnloading()
	{
	}

	@Override
	public World world()
	{
		return this.getWorldObj();
	}

	@Override
	public int x()
	{
		return this.xCoord;
	}

	@Override
	public int y()
	{
		return this.yCoord;
	}

	@Override
	public int z()
	{
		return this.zCoord;
	}

	@Override
	public void invalidate()
	{
		super.invalidate();
		if (ServerHelper.isServerWorld(this.worldObj))
		{
			for (SubTileMultiBlock var4 : this.subTiles)
			{
				var4.invalidate();
			}

			if (this.myGrid != null)
				this.myGrid.removeBlock(this);
		}

	}

	@Override
	public void setInvalidForForming()
	{
		this.isValid = false;
	}

	@Override
	public void setValidForForming()
	{
		this.isValid = true;
	}

	@Override
	public boolean isValidForForming()
	{
		return this.isValid;
	}

	@Override
	public abstract MultiBlockGrid getNewGrid();

	@Override
	public MultiBlockGrid getGrid()
	{
		return this.myGrid;
	}

	@Override
	public void setGrid(MultiBlockGrid var1)
	{
		this.myGrid = var1;
	}

	@Override
	public IMultiBlock getConnectedSide(byte var1)
	{
		return var1 >= this.neighborMultiBlocks.length ? null : this.neighborMultiBlocks[var1];
	}

	@Override
	public boolean isBlockedSide(int var1)
	{
		return this.connectionTypes[var1] == TileTDBase.ConnectionTypes.BLOCKED || this.attachments[var1] != null && !this.attachments[var1].allowPipeConnection();
	}

	@Override
	public boolean isSideConnected(byte var1)
	{
		if (var1 >= this.neighborMultiBlocks.length)
			return false;
		IMultiBlock var2 = this.neighborMultiBlocks[var1];
		return var2 != null && !this.isBlockedSide(var1) && !var2.isBlockedSide(var1 ^ 1);
	}

	// TODO gamerforEA code start
	public static TileEntity getAdjacentTileEntity(TileEntity origin, ForgeDirection direction)
	{
		TileEntity tile = BlockPosition.getAdjacentTileEntity(origin, direction);
		if (tile != null)
		{
			if (EventConfig.pipeBlackList.isEmpty())
				return tile;

			Block block = tile.getBlockType();
			int meta = tile.getBlockMetadata();
			if (!EventConfig.inList(EventConfig.pipeBlackList, block, meta))
				return tile;
		}
		return null;
	}

	public static TileEntity getAdjacentTileEntity(TileEntity origin, int side)
	{
		TileEntity tile = BlockHelper.getAdjacentTileEntity(origin, side);
		if (tile != null)
		{
			if (EventConfig.pipeBlackList.isEmpty())
				return tile;

			Block block = tile.getBlockType();
			int meta = tile.getBlockMetadata();
			if (!EventConfig.inList(EventConfig.pipeBlackList, block, meta))
				return tile;
		}
		return null;
	}
	// TODO gamerforEA code end

	@Override
	public void setNotConnected(byte var1)
	{
		// TODO gamerforEA use TileTDBase.getAdjacentTileEntity
		TileEntity var2 = getAdjacentTileEntity(this, ForgeDirection.getOrientation(var1));

		if (this.isSignificantTile(var2, var1))
		{
			this.neighborMultiBlocks[var1] = null;
			this.neighborTypes[var1] = TileTDBase.NeighborTypes.OUTPUT;
			if (!this.isNode)
			{
				this.isNode = true;
				if (this.myGrid != null)
					this.myGrid.addBlock(this);
			}
		}
		else if (this.isStructureTile(var2, var1))
		{
			this.neighborMultiBlocks[var1] = null;
			this.neighborTypes[var1] = TileTDBase.NeighborTypes.STRUCTURE;
		}
		else
		{
			this.neighborTypes[var1] = TileTDBase.NeighborTypes.NONE;
			this.neighborMultiBlocks[var1] = null;
			this.connectionTypes[var1] = TileTDBase.ConnectionTypes.BLOCKED;
		}

		this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);

		for (SubTileMultiBlock var6 : this.subTiles)
		{
			var6.onNeighbourChange();
		}

	}

	public boolean isStructureTile(TileEntity var1, int var2)
	{
		return false;
	}

	public boolean removeAttachment(Attachment var1)
	{
		if (var1 == null)
			return false;
		this.attachments[var1.side] = null;
		this.tickingAttachments.remove(var1);
		this.connectionTypes[var1.side] = TileTDBase.ConnectionTypes.NORMAL;
		this.worldObj.notifyBlocksOfNeighborChange(this.xCoord, this.yCoord, this.zCoord, this.getBlockType());
		this.onNeighborBlockChange();
		if (this.myGrid != null)
			this.myGrid.destroyAndRecreate();

		for (SubTileMultiBlock var5 : this.subTiles)
		{
			var5.destroyAndRecreate();
		}

		this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
		return true;
	}

	public boolean addAttachment(Attachment var1)
	{
		if (this.attachments[var1.side] == null && var1.canAddToTile(this))
		{
			if (ServerHelper.isClientWorld(this.worldObj))
				return true;
			this.attachments[var1.side] = var1;
			if (var1.doesTick())
				this.tickingAttachments.add(var1);

			this.connectionTypes[var1.side] = TileTDBase.ConnectionTypes.BLOCKED;
			this.worldObj.notifyBlocksOfNeighborChange(this.xCoord, this.yCoord, this.zCoord, this.getBlockType());
			this.onNeighborBlockChange();
			if (this.myGrid != null)
				this.myGrid.destroyAndRecreate();

			for (SubTileMultiBlock var5 : this.subTiles)
			{
				var5.destroyAndRecreate();
			}

			return true;
		}
		return false;
	}

	@Override
	public void blockPlaced()
	{
		if (ServerHelper.isServerWorld(this.worldObj))
			TickHandler.addMultiBlockToCalculate(this);

	}

	@Override
	public void onNeighborBlockChange()
	{
		if (!ServerHelper.isClientWorld(this.worldObj) || this.lastUpdateTime != this.worldObj.getTotalWorldTime())
			if (!this.isInvalid())
			{
				boolean var1 = this.isNode;
				this.isNode = false;
				boolean var2 = this.isInput;
				this.isInput = false;
				boolean var3 = this.isOutput;
				this.isOutput = false;

				for (byte var4 = 0; var4 < ForgeDirection.VALID_DIRECTIONS.length; ++var4)
				{
					this.handleSideUpdate(var4);
				}

				if (this.myGrid != null)
					if (var1 != this.isNode)
						this.myGrid.addBlock(this);
					else if (this.isOutput != var3 || this.isInput != var2)
						this.myGrid.onMajorGridChange();

				for (SubTileMultiBlock var7 : this.subTiles)
				{
					var7.onNeighbourChange();
				}

				for (Attachment var10 : this.tickingAttachments)
				{
					var10.postNeighbourChange();
				}

				if (ServerHelper.isServerWorld(this.worldObj))
					this.rebuildChunkCache();

				this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
			}
	}

	public void handleSideUpdate(int var1)
	{
		if (this.cachesExist())
			this.clearCache(var1);

		this.handleAttachmentUpdate(var1);
		this.handleTileSideUpdate(var1);
	}

	public void handleAttachmentUpdate(int var1)
	{
		this.neighborTypes[var1] = null;
		if (this.attachments[var1] != null)
		{
			this.attachments[var1].onNeighborChange();
			this.neighborMultiBlocks[var1] = null;
			this.neighborTypes[var1] = this.attachments[var1].getNeighborType();
			if (this.neighborTypes[var1] == TileTDBase.NeighborTypes.MULTIBLOCK)
			{
				TileEntity var4 = this.getAdjTileEntitySafe(var1);
				if (this.isConnectable(var4, var1) && this.isUnblocked(var4, var1))
					this.neighborMultiBlocks[var1] = (IMultiBlock) var4;
				else
					this.neighborTypes[var1] = NeighborTypes.NONE;
			}
			else if (this.neighborTypes[var1] == TileTDBase.NeighborTypes.OUTPUT)
			{
				TileEntity var2 = this.getAdjTileEntitySafe(var1);
				if (this.isSignificantTile(var2, var1))
				{
					if (!this.cachesExist())
						this.createCaches();

					this.cacheImportant(var2, var1);
				}

				this.isOutput = true;
			}
			else if (this.neighborTypes[var1] == TileTDBase.NeighborTypes.INPUT)
			{
				TileEntity var3 = this.getAdjTileEntitySafe(var1);
				if (var3 != null)
				{
					if (!this.cachesExist())
						this.createCaches();

					this.cacheInputTile(var3, var1);
				}

				this.isInput = true;
			}
			else
				this.neighborMultiBlocks[var1] = null;

			this.connectionTypes[var1] = TileTDBase.ConnectionTypes.NORMAL;
			this.isNode = this.attachments[var1].isNode();
		}

	}

	public void handleTileSideUpdate(int side)
	{
		if (this.neighborTypes[side] == null)
		{
			TileEntity tile = this.getAdjTileEntitySafe(side);
			if (tile == null)
			{
				this.neighborMultiBlocks[side] = null;
				this.neighborTypes[side] = TileTDBase.NeighborTypes.NONE;
				if (this.connectionTypes[side] != TileTDBase.ConnectionTypes.FORCED)
					this.connectionTypes[side] = ConnectionTypes.NORMAL;
			}
			else if (this.isConnectable(tile, side) && this.isUnblocked(tile, side))
			{
				this.neighborMultiBlocks[side] = (IMultiBlock) tile;
				this.neighborTypes[side] = TileTDBase.NeighborTypes.MULTIBLOCK;
			}
			else if (this.connectionTypes[side].allowTransfer && this.isSignificantTile(tile, side))
			{
				this.neighborMultiBlocks[side] = null;
				this.neighborTypes[side] = TileTDBase.NeighborTypes.OUTPUT;
				if (!this.cachesExist())
					this.createCaches();

				this.cacheImportant(tile, side);
				this.isNode = true;
				this.isOutput = true;
			}
			else if (this.connectionTypes[side].allowTransfer && this.isStructureTile(tile, side))
			{
				this.neighborMultiBlocks[side] = null;
				this.neighborTypes[side] = TileTDBase.NeighborTypes.STRUCTURE;
				if (!this.cachesExist())
					this.createCaches();

				this.cacheStructural(tile, side);
				this.isNode = true;
			}
			else
			{
				this.neighborMultiBlocks[side] = null;
				this.neighborTypes[side] = TileTDBase.NeighborTypes.NONE;
			}
		}
	}

	public void cacheInputTile(TileEntity var1, int var2)
	{
	}

	public TileEntity getAdjTileEntitySafe(int var1)
	{
		// TODO gamerforEA use TileTDBase.getAdjacentTileEntity
		return getAdjacentTileEntity(this, var1);
	}

	public boolean checkForChunkUnload()
	{
		// TODO gamerforEA code start
		if (this.fastDuctChunkUnloadCheck)
		{
			if (this.fastNeighbourChunks.isEmpty())
				return false;

			List<Chunk> list = this.fastNeighbourChunks;
			for (int i = 0, size = list.size(); i < size; i++)
			{
				Chunk chunk = list.get(i);
				if (!chunk.isChunkLoaded)
				{
					this.fastNeighbourChunks.clear();
					this.onNeighborBlockChange();
					return true;
				}
			}

			return false;
		}
		// TODO gamerforEA code end

		if (this.neighbourChunks.isEmpty())
			return false;

		for (WeakReference<Chunk> chunkRef : this.neighbourChunks)
		{
			Chunk chunk = chunkRef.get();
			if (chunk != null && !chunk.isChunkLoaded)
			{
				this.neighbourChunks.clear();
				this.onNeighborBlockChange();
				return true;
			}
		}

		return false;
	}

	public void rebuildChunkCache()
	{
		// TODO gamerforEA code start
		if (this.fastDuctChunkUnloadCheck)
		{
			if (!this.fastNeighbourChunks.isEmpty())
				this.fastNeighbourChunks.clear();

			if (this.isNode)
			{
				int x = this.x();
				int z = this.z();
				int chunkX = x >> 4;
				int chunkZ = z >> 4;
				IChunkProvider chunkProvider = this.worldObj.getChunkProvider();
				for (byte side = 0; side < 6; ++side)
				{
					NeighborTypes neighborType = this.neighborTypes[side];
					if (neighborType == NeighborTypes.INPUT || neighborType == NeighborTypes.OUTPUT)
					{
						int xx = x + Facing.offsetsXForSide[side];
						int zz = z + Facing.offsetsZForSide[side];
						int chunkXX = xx >> 4;
						int chunkZZ = zz >> 4;
						if ((chunkXX != chunkX || chunkZZ != chunkZ) && chunkProvider.chunkExists(chunkXX, chunkZZ))
						{
							Chunk chunk = chunkProvider.provideChunk(chunkXX, chunkZZ);
							if (chunk != null)
								this.fastNeighbourChunks.add(chunk);
						}
					}
				}
			}

			return;
		}
		// TODO gamerforEA code end

		if (!this.neighbourChunks.isEmpty())
			this.neighbourChunks.clear();

		if (this.isNode)
		{
			Chunk tileChunk = this.worldObj.getChunkFromBlockCoords(this.x(), this.y());

			for (byte i = 0; i < 6; ++i)
			{
				NeighborTypes neighborType = this.neighborTypes[i];
				if (neighborType == NeighborTypes.INPUT || neighborType == NeighborTypes.OUTPUT)
				{
					Chunk chunk = this.worldObj.getChunkFromBlockCoords(this.x() + Facing.offsetsXForSide[i], this.z() + Facing.offsetsZForSide[i]);
					if (chunk != tileChunk)
						this.neighbourChunks.add(new WeakReference<>(chunk));
				}
			}
		}
	}

	public void cacheStructural(TileEntity var1, int var2)
	{
	}

	@Override
	public void onNeighborTileChange(int neighborX, int neighborY, int neighborZ)
	{
		if (!ServerHelper.isClientWorld(this.worldObj) || this.lastUpdateTime != this.worldObj.getTotalWorldTime())
			if (!this.isInvalid())
			{
				int var4 = BlockHelper.determineAdjacentSide(this, neighborX, neighborY, neighborZ);
				boolean var5 = this.isNode;
				boolean var6 = this.isInput;
				boolean var7 = this.isOutput;
				this.handleSideUpdate(var4);

				for (SubTileMultiBlock var11 : this.subTiles)
				{
					var11.onNeighbourChange();
				}

				this.checkIsNode();
				if (var5 != this.isNode && this.myGrid != null)
					this.myGrid.addBlock(this);
				else if (this.myGrid != null && (this.isOutput != var7 || this.isInput != var6))
					this.myGrid.onMajorGridChange();

				for (Attachment var13 : this.tickingAttachments)
				{
					var13.postNeighbourChange();
				}

				if (ServerHelper.isServerWorld(this.worldObj))
					this.rebuildChunkCache();

			}
	}

	public void checkIsNode()
	{
		this.isNode = false;

		for (byte var1 = 0; var1 < ForgeDirection.VALID_DIRECTIONS.length; ++var1)
		{
			if (this.neighborTypes[var1] == TileTDBase.NeighborTypes.OUTPUT || this.neighborTypes[var1] == TileTDBase.NeighborTypes.STRUCTURE || this.attachments[var1] != null && this.attachments[var1].isNode())
				this.isNode = true;

			if (this.neighborTypes[var1] == TileTDBase.NeighborTypes.OUTPUT)
				this.isOutput = true;

			if (this.neighborTypes[var1] == TileTDBase.NeighborTypes.INPUT)
				this.isInput = true;
		}

	}

	public void tickInternalSideCounter(int var1)
	{
		for (int var2 = var1; var2 < this.neighborTypes.length; ++var2)
		{
			if (this.neighborTypes[var2] == NeighborTypes.OUTPUT && this.connectionTypes[var2] == ConnectionTypes.NORMAL)
			{
				this.internalSideCounter = (byte) var2;
				return;
			}
		}

		for (int var3 = 0; var3 < var1; ++var3)
		{
			if (this.neighborTypes[var3] == NeighborTypes.OUTPUT && this.connectionTypes[var3] == ConnectionTypes.NORMAL)
			{
				this.internalSideCounter = (byte) var3;
				return;
			}
		}

	}

	public boolean isConnectable(TileEntity var1, int var2)
	{
		return var1 instanceof TileTDBase;
	}

	public boolean isUnblocked(TileEntity var1, int var2)
	{
		return !this.isBlockedSide(var2) && !((TileTDBase) var1).isBlockedSide(var2 ^ 1);
	}

	public boolean isSignificantTile(TileEntity var1, int var2)
	{
		return false;
	}

	@Override
	public String getName()
	{
		return "tile.thermaldynamics.multiblock.name";
	}

	@Override
	public int getType()
	{
		return 0;
	}

	@Override
	public void tickMultiBlock()
	{
		if (!this.isInvalid())
		{
			this.onNeighborBlockChange();
			this.formGrid();

			for (SubTileMultiBlock var4 : this.subTiles)
			{
				var4.onNeighbourChange();
				var4.formGrid();
			}

		}
	}

	public void formGrid()
	{
		if (this.myGrid == null && ServerHelper.isServerWorld(this.worldObj))
			new MultiBlockFormer().formGrid(this);

	}

	@Override
	public boolean tickPass(int var1)
	{
		if (this.checkForChunkUnload())
			return false;
		if (!this.tickingAttachments.isEmpty())
			for (Attachment var3 : this.tickingAttachments)
			{
				var3.tick(var1);
			}
		return true;
	}

	@Override
	public boolean isNode()
	{
		return this.isNode;
	}

	@Override
	public boolean existsYet()
	{
		return this.worldObj != null && this.worldObj.blockExists(this.xCoord, this.yCoord, this.zCoord) && this.worldObj.getBlock(this.xCoord, this.yCoord, this.zCoord) instanceof BlockDuct;
	}

	@Override
	public IMultiBlock[] getSubTiles()
	{
		return this.subTiles;
	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		super.readFromNBT(var1);

		for (byte var2 = 0; var2 < 6; ++var2)
		{
			if (var1.hasKey("attachment" + var2, 10))
			{
				NBTTagCompound var3 = var1.getCompoundTag("attachment" + var2);
				short var4 = var3.getShort("id");
				this.attachments[var2] = AttachmentRegistry.createAttachment(this, var2, var4);
				if (this.attachments[var2] != null)
				{
					this.attachments[var2].readFromNBT(var3);
					if (this.attachments[var2].doesTick())
						this.tickingAttachments.add(this.attachments[var2]);
				}
			}
			else
				this.attachments[var2] = null;

			if (var1.hasKey("facade" + var2, 10))
			{
				NBTTagCompound var6 = var1.getCompoundTag("facade" + var2);
				this.covers[var2] = new Cover(this, var2);
				this.covers[var2].readFromNBT(var6);
			}
			else
				this.covers[var2] = null;

			this.connectionTypes[var2] = TileTDBase.ConnectionTypes.values()[var1.getByte("conTypes" + var2)];
		}

		this.recalcFacadeMask();

		for (int var5 = 0; var5 < this.subTiles.length; ++var5)
		{
			this.subTiles[var5].readFromNBT(var1.getCompoundTag("subTile" + var5));
		}

		TickHandler.addMultiBlockToCalculate(this);
	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);

		for (int var2 = 0; var2 < 6; ++var2)
		{
			if (this.attachments[var2] != null)
			{
				NBTTagCompound var3 = new NBTTagCompound();
				var3.setShort("id", (short) this.attachments[var2].getId());
				this.attachments[var2].writeToNBT(var3);
				var1.setTag("attachment" + var2, var3);
			}

			if (this.covers[var2] != null)
			{
				NBTTagCompound var6 = new NBTTagCompound();
				this.covers[var2].writeToNBT(var6);
				var1.setTag("facade" + var2, var6);
			}

			var1.setByte("conTypes" + var2, (byte) this.connectionTypes[var2].ordinal());
		}

		for (int var5 = 0; var5 < this.subTiles.length; ++var5)
		{
			SubTileMultiBlock var7 = this.subTiles[var5];
			NBTTagCompound var4 = new NBTTagCompound();
			var7.writeToNBT(var4);
			var1.setTag("subTile" + var5, var4);
		}

	}

	@Override
	public boolean openGui(EntityPlayer var1)
	{
		MovingObjectPosition var2 = RayTracer.retraceBlock(this.worldObj, var1, this.xCoord, this.yCoord, this.zCoord);
		if (var2 == null)
			return false;
		int var3 = var2.subHit;
		return var3 > 13 && var3 < 20 ? this.attachments[var3 - 14].openGui(var1) : super.openGui(var1);
	}

	public Duct getDuctType()
	{
		if (this.duct == null)
		{
			// TODO gamerforEA code replace, old code:
			// this.duct = TDDucts.getDuct(((BlockDuct) this.getBlockType()).offset + this.getBlockMetadata());
			Block block = this.getBlockType();
			if (block instanceof BlockDuct)
				this.duct = TDDucts.getDuct(((BlockDuct) block).offset + this.getBlockMetadata());
			else
			{
				block = this.worldObj.getBlock(this.xCoord, this.yCoord, this.zCoord);
				if (block instanceof BlockDuct)
				{
					this.blockType = block;
					this.blockMetadata = this.worldObj.getBlockMetadata(this.xCoord, this.yCoord, this.zCoord);
					this.duct = TDDucts.getDuct(((BlockDuct) block).offset + this.blockMetadata);
				}
			}

			if (this.duct == null)
			{
				String w = this.worldObj.getWorldInfo().getWorldName();
				int x = this.xCoord;
				int y = this.yCoord;
				int z = this.zCoord;
				System.err.println("[ThermalDynamics] Invalid duct type: World: " + w + " X: " + x + " Y: " + y + " Z: " + z);

				Duct type = null;
				if (this instanceof TileEnergyDuct)
					type = TDDucts.energyBasic;
				else if (this instanceof TileFluidDuct)
					type = TDDucts.fluidBasic;
				else if (this instanceof TileItemDuct)
					type = TDDucts.itemBasic;
				else if (this instanceof TileLightDuct)
					type = TDDucts.lightDuct;
				else if (this instanceof TileStructuralDuct)
					type = TDDucts.structure;
				else if (this instanceof TileTransportDuctBase)
					type = TDDucts.transportBasic;

				this.duct = type == null ? TDDucts.energyBasic : type;
			}
			// TODO gamerforEA code end
		}

		return this.duct;
	}

	public void addTraceableCuboids(List<IndexedCuboid6> var1)
	{
		if (!this.getDuctType().isLargeTube())
			this.addTraceableCuboids(var1, selection, subSelection);
		else
			this.addTraceableCuboids(var1, selectionlarge, subSelection_large);

	}

	public void addTraceableCuboids(List<IndexedCuboid6> var1, Cuboid6 var2, Cuboid6[] var3)
	{
		Vector3 var4 = new Vector3(this.xCoord, this.yCoord, this.zCoord);

		for (int var5 = 0; var5 < 6; ++var5)
		{
			if (this.attachments[var5] != null)
			{
				var1.add(new IndexedCuboid6(var5 + 14, this.attachments[var5].getCuboid().add(var4)));
				if (this.neighborTypes[var5] != TileTDBase.NeighborTypes.NONE)
					var1.add(new IndexedCuboid6(var5 + 14, var3[var5 + 6].copy().add(var4)));
			}

			if (this.covers[var5] != null)
				var1.add(new IndexedCuboid6(var5 + 20, this.covers[var5].getCuboid().add(var4)));

			if (this.neighborTypes[var5] == TileTDBase.NeighborTypes.OUTPUT)
				var1.add(new IndexedCuboid6(var5, var3[var5].copy().add(var4)));
			else if (this.neighborTypes[var5] == TileTDBase.NeighborTypes.MULTIBLOCK)
				var1.add(new IndexedCuboid6(var5 + 6, var3[var5 + 6].copy().add(var4)));
			else if (this.neighborTypes[var5] == TileTDBase.NeighborTypes.STRUCTURE)
				var1.add(new IndexedCuboid6(var5, var3[var5 + 6].copy().add(var4)));
		}

		var1.add(new IndexedCuboid6(13, var2.copy().add(var4)));
	}

	@Override
	public boolean onWrench(EntityPlayer var1, int var2)
	{
		if (Utils.isHoldingUsableWrench(var1, this.xCoord, this.yCoord, this.zCoord))
		{
			MovingObjectPosition var3 = RayTracer.retraceBlock(this.worldObj, var1, this.xCoord, this.yCoord, this.zCoord);
			if (var3 == null)
				return false;

			int var4 = var3.subHit;
			if (var4 >= 0 && var4 <= 13)
			{
				int var5 = var4 == 13 ? var2 : var4 < 6 ? var4 : var4 - 6;
				this.onNeighborBlockChange();
				this.connectionTypes[var5] = this.connectionTypes[var5].next();
				TileEntity var6 = BlockHelper.getAdjacentTileEntity(this, var5);
				if (this.isConnectable(var6, var5))
					((TileTDBase) var6).connectionTypes[var5 ^ 1] = this.connectionTypes[var5];

				this.worldObj.notifyBlocksOfNeighborChange(this.xCoord, this.yCoord, this.zCoord, this.getBlockType());
				if (this.myGrid != null)
					this.myGrid.destroyAndRecreate();

				for (SubTileMultiBlock var10 : this.subTiles)
				{
					var10.destroyAndRecreate();
				}

				this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
				return true;
			}

			if (var4 > 13 && var4 < 20)
				return this.attachments[var4 - 14].onWrenched();

			if (var4 >= 20 && var4 < 26)
				return this.covers[var4 - 20].onWrenched();
		}

		return false;
	}

	public void doDebug(EntityPlayer var1)
	{
	}

	public boolean addFacade(Cover var1)
	{
		if (this.covers[var1.side] != null)
			return false;
		this.covers[var1.side] = var1;
		this.recalcFacadeMask();
		this.getWorldObj().notifyBlocksOfNeighborChange(this.xCoord, this.yCoord, this.zCoord, this.getBlockType());
		this.onNeighborBlockChange();
		this.getWorldObj().markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
		return true;
	}

	public void removeFacade(Cover var1)
	{
		this.covers[var1.side] = null;
		this.recalcFacadeMask();
		this.getWorldObj().notifyBlocksOfNeighborChange(this.xCoord, this.yCoord, this.zCoord, this.getBlockType());
		this.onNeighborBlockChange();
		this.getWorldObj().markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
	}

	public void recalcFacadeMask()
	{
		this.facadeMask = 0;

		for (byte var1 = 0; var1 < 6; ++var1)
		{
			if (this.covers[var1] != null)
				this.facadeMask |= 1 << var1;
		}

	}

	@Override
	public PacketCoFHBase getPacket()
	{
		PacketCoFHBase var1 = super.getPacket();
		int var2 = 0;
		this.recalcFacadeMask();

		for (byte var3 = 0; var3 < this.neighborTypes.length; ++var3)
		{
			var1.addByte(this.neighborTypes[var3].ordinal());
			var1.addByte(this.connectionTypes[var3].ordinal());
			if (this.attachments[var3] != null)
				var2 |= 1 << var3;
		}

		var1.addBool(this.isNode);
		var1.addByte(var2);

		for (byte var4 = 0; var4 < 6; ++var4)
		{
			if (this.attachments[var4] != null)
			{
				var1.addByte(this.attachments[var4].getId());
				this.attachments[var4].addDescriptionToPacket(var1);
			}
		}

		var1.addByte(this.facadeMask);

		for (byte var5 = 0; var5 < 6; ++var5)
		{
			if (this.covers[var5] != null)
				this.covers[var5].addDescriptionToPacket(var1);
		}

		var1.addInt(this.myGrid == null ? 0 : this.myGrid.hashCode());
		return var1;
	}

	@Override
	public void handleTileInfoPacket(PacketCoFHBase packet, boolean isServer, EntityPlayer player)
	{
		byte packetType = packet.getByte();
		if (packetType == 0)
			this.handleInfoPacket(packet, isServer, player);
		else if (packetType >= 1 && packetType <= 6)
			this.attachments[packetType - 1].handleInfoPacket(packet, isServer, player);

	}

	public void handleInfoPacket(PacketCoFHBase var1, boolean var2, EntityPlayer var3)
	{
	}

	public abstract boolean cachesExist();

	public abstract void createCaches();

	public abstract void cacheImportant(TileEntity var1, int var2);

	public abstract void clearCache(int var1);

	@Override
	public void handleTilePacket(PacketCoFHBase packet, boolean isServer)
	{
		if (!isServer)
		{
			for (byte var3 = 0; var3 < this.neighborTypes.length; ++var3)
			{
				this.neighborTypes[var3] = TileTDBase.NeighborTypes.values()[packet.getByte()];
				this.connectionTypes[var3] = TileTDBase.ConnectionTypes.values()[packet.getByte()];
			}

			this.isNode = packet.getBool();
			byte var5 = packet.getByte();

			for (byte var4 = 0; var4 < 6; ++var4)
			{
				if ((var5 & 1 << var4) != 0)
				{
					this.attachments[var4] = AttachmentRegistry.createAttachment(this, var4, packet.getByte());
					this.attachments[var4].getDescriptionFromPacket(packet);
				}
				else
					this.attachments[var4] = null;
			}

			this.facadeMask = packet.getByte();

			for (byte var6 = 0; var6 < 6; ++var6)
			{
				if ((this.facadeMask & 1 << var6) != 0)
				{
					this.covers[var6] = new Cover(this, var6);
					this.covers[var6].getDescriptionFromPacket(packet);
				}
				else
					this.covers[var6] = null;
			}

			this.recalcFacadeMask();
			this.hashCode = packet.getInt();
			this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
			this.lastUpdateTime = this.worldObj.getTotalWorldTime();
		}

	}

	public BlockDuct.ConnectionTypes getRenderConnectionType(int var1)
	{
		return this.attachments[var1] != null ? this.attachments[var1].getRenderConnectionType() : getDefaultConnectionType(this.neighborTypes[var1], this.connectionTypes[var1]);
	}

	public static BlockDuct.ConnectionTypes getDefaultConnectionType(TileTDBase.NeighborTypes var0, TileTDBase.ConnectionTypes var1)
	{
		return var0 == TileTDBase.NeighborTypes.STRUCTURE ? BlockDuct.ConnectionTypes.STRUCTURE : var0 == TileTDBase.NeighborTypes.INPUT ? BlockDuct.ConnectionTypes.DUCT : var0 == TileTDBase.NeighborTypes.NONE ? var1 == TileTDBase.ConnectionTypes.FORCED ? BlockDuct.ConnectionTypes.DUCT : BlockDuct.ConnectionTypes.NONE : var1 != TileTDBase.ConnectionTypes.BLOCKED && var1 != TileTDBase.ConnectionTypes.REJECTED ? var0 == TileTDBase.NeighborTypes.OUTPUT ? BlockDuct.ConnectionTypes.TILECONNECTION : BlockDuct.ConnectionTypes.DUCT : BlockDuct.ConnectionTypes.NONE;
	}

	public void randomDisplayTick()
	{
	}

	@Override
	public boolean canUpdate()
	{
		return false;
	}

	public boolean renderAdditional(int var1, int[] var2, int var3)
	{
		return false;
	}

	public boolean isSubNode()
	{
		return false;
	}

	public IIcon getBaseIcon()
	{
		return this.getDuctType().iconBaseTexture;
	}

	public ItemStack getDrop()
	{
		return new ItemStack(this.getBlockType(), 1, this.getBlockMetadata());
	}

	public void onPlacedBy(EntityLivingBase var1, ItemStack var2)
	{
	}

	public void dropAdditional(ArrayList<ItemStack> var1)
	{
	}

	@SideOnly(Side.CLIENT)
	public CoverHoleRender.ITransformer[] getHollowMask(byte var1)
	{
		BlockDuct.ConnectionTypes var2 = this.getRenderConnectionType(var1);
		return var2 == BlockDuct.ConnectionTypes.TILECONNECTION ? CoverHoleRender.hollowDuctTile : var2 == BlockDuct.ConnectionTypes.NONE ? null : CoverHoleRender.hollowDuct;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public AxisAlignedBB getRenderBoundingBox()
	{
		return AxisAlignedBB.getBoundingBox(this.xCoord, this.yCoord, this.zCoord, this.xCoord + 1, this.yCoord + 1, this.zCoord + 1);
	}

	@Override
	public String getDataType()
	{
		return "tile.thermaldynamics.duct";
	}

	public void cofh_invalidate()
	{
		this.markChunkDirty();
	}

	@Override
	public void addRelays()
	{
		for (Attachment var4 : this.attachments)
		{
			if (var4 != null)
				if (var4.getId() == 7)
				{
					Relay var5 = (Relay) var4;
					if (var5.isInput())
						this.myGrid.addSignalInput(var5);
					else
						this.myGrid.addSignalOutput(var4);
				}
				else if (var4.respondsToSignallum())
					this.myGrid.addSignalOutput(var4);
		}

	}

	@Override
	public boolean shouldRenderCustomHitBox(int var1, EntityPlayer var2)
	{
		return var1 == 13 || var1 > 5 && var1 < 13 && !Utils.isHoldingUsableWrench(var2, this.xCoord, this.yCoord, this.zCoord);
	}

	@Override
	public CustomHitBox getCustomHitBox(int var1, EntityPlayer var2)
	{
		double var3 = this.getDuctType().isLargeTube() ? 0.075D : 0.3D;
		double var5 = 1.0D - var3 * 2.0D;
		CustomHitBox var7 = new CustomHitBox(var5, var5, var5, this.xCoord + var3, this.yCoord + var3, this.zCoord + var3);

		for (int var8 = 0; var8 < this.neighborTypes.length; ++var8)
		{
			if (this.neighborTypes[var8] == NeighborTypes.MULTIBLOCK)
			{
				var7.drawSide(var8, true);
				var7.setSideLength(var8, var3);
			}
			else if (this.neighborTypes[var8] != NeighborTypes.NONE)
			{
				var7.drawSide(var8, true);
				var7.setSideLength(var8, 0.04D);
			}
		}

		return var7;
	}

	@Override
	public void readPortableData(EntityPlayer var1, NBTTagCompound var2)
	{
		if (var2.hasKey("AttachmentType", 8))
		{
			MovingObjectPosition var3 = RayTracer.retraceBlock(this.worldObj, var1, this.xCoord, this.yCoord, this.zCoord);
			if (var3 != null)
			{
				int var4 = var3.subHit;
				if (var4 > 13 && var4 < 20)
					if (this.attachments[var4 - 14] instanceof IPortableData)
					{
						IPortableData var5 = (IPortableData) this.attachments[var4 - 14];
						if (var2.getString("AttachmentType").equals(var5.getDataType()))
							var5.readPortableData(var1, var2);

					}
			}
		}
	}

	@Override
	public void writePortableData(EntityPlayer var1, NBTTagCompound var2)
	{
		MovingObjectPosition var3 = RayTracer.retraceBlock(this.worldObj, var1, this.xCoord, this.yCoord, this.zCoord);
		if (var3 != null)
		{
			int var4 = var3.subHit;
			if (var4 > 13 && var4 < 20)
				if (this.attachments[var4 - 14] instanceof IPortableData)
				{
					IPortableData var5 = (IPortableData) this.attachments[var4 - 14];
					var5.writePortableData(var1, var2);
					if (!var2.hasNoTags())
						var2.setString("AttachmentType", var5.getDataType());

				}
		}
	}

	@Override
	public void getTileInfo(List<IChatComponent> var1, ForgeDirection var2, EntityPlayer var3, boolean var4)
	{
		MultiBlockGrid var5 = this.getGrid();
		if (var5 != null)
		{
			var1.add(new ChatComponentTranslation("info.thermaldynamics.info.duct"));
			var5.addInfo(var1, var3, var4);
			if (this.subTiles.length != 0)
				for (SubTileMultiBlock var9 : this.subTiles)
				{
					if (var9.grid != null)
						var9.grid.addInfo(var1, var3, var4);
				}
		}

		Attachment var10 = this.getAttachmentSelected(var3);
		if (var10 != null)
		{
			var1.add(new ChatComponentTranslation("info.thermaldynamics.info.attachment"));
			int var11 = var1.size();
			var10.addInfo(var1, var3, var4);
			if (var1.size() == var11)
				var1.remove(var11 - 1);
		}

	}

	public Attachment getAttachmentSelected(EntityPlayer var1)
	{
		MovingObjectPosition var2 = RayTracer.retraceBlock(this.worldObj, var1, this.xCoord, this.yCoord, this.zCoord);
		if (var2 == null)
			return null;
		int var3 = var2.subHit;
		return var3 > 13 && var3 < 20 ? this.attachments[var3 - 14] : var3 >= 20 && var3 < 26 ? this.covers[var3 - 20] : null;
	}

	public Object getConfigGuiServer(InventoryPlayer var1)
	{
		return null;
	}

	public Object getConfigGuiClient(InventoryPlayer var1)
	{
		return null;
	}

	static
	{
		GameRegistry.registerTileEntityWithAlternatives(TileTDBase.class, "thermaldynamics.Duct", "thermaldynamics.multiblock");
		genSelectionBoxes(subSelection, 0, 0.25D, 0.2D, 0.8D);
		genSelectionBoxes(subSelection, 6, 0.3D, 0.3D, 0.7D);
		genSelectionBoxes(subSelection_large, 0, 0.1D, 0.1D, 0.9D);
		genSelectionBoxes(subSelection_large, 6, 0.1D, 0.1D, 0.9D);
	}

	public enum ConnectionTypes
	{
		NORMAL(true),
		ONEWAY(true),
		REJECTED(false),
		BLOCKED(false),
		FORCED(true);

		public final boolean allowTransfer;

		ConnectionTypes(boolean var3)
		{
			this.allowTransfer = var3;
		}

		public TileTDBase.ConnectionTypes next()
		{
			return this == NORMAL ? BLOCKED : NORMAL;
		}
	}

	public enum NeighborTypes
	{
		NONE,
		MULTIBLOCK,
		OUTPUT(true),
		INPUT(true),
		STRUCTURE(true),
		DUCT_ATTACHMENT;

		public final boolean attachedToNeightbour;

		NeighborTypes()
		{
			this(false);
		}

		NeighborTypes(boolean var3)
		{
			this.attachedToNeightbour = var3;
		}
	}
}
