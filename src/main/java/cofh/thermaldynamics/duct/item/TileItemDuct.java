package cofh.thermaldynamics.duct.item;

import cofh.api.inventory.IInventoryConnection;
import cofh.api.inventory.IInventoryConnection.ConnectionType;
import cofh.api.transport.IItemDuct;
import cofh.core.crash.CrashHelper;
import cofh.core.network.PacketCoFHBase;
import cofh.core.network.PacketHandler;
import cofh.core.network.PacketTileInfo;
import cofh.lib.util.helpers.InventoryHelper;
import cofh.lib.util.helpers.ItemHelper;
import cofh.repack.codechicken.lib.vec.BlockCoord;
import cofh.thermaldynamics.block.Attachment;
import cofh.thermaldynamics.block.TileTDBase;
import cofh.thermaldynamics.core.TickHandlerClient;
import cofh.thermaldynamics.debughelper.ErrorHelper;
import cofh.thermaldynamics.duct.DuctItem;
import cofh.thermaldynamics.duct.attachments.IStuffable;
import cofh.thermaldynamics.duct.attachments.filter.IFilterAttachment;
import cofh.thermaldynamics.duct.attachments.filter.IFilterItems;
import cofh.thermaldynamics.duct.attachments.servo.ServoItem;
import cofh.thermaldynamics.multiblock.*;
import com.gamerforea.cofh.EventConfig;
import com.google.common.collect.Iterables;
import gnu.trove.iterator.TObjectIntIterator;
import net.minecraft.crash.CrashReport;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.ReportedException;
import net.minecraftforge.common.util.ForgeDirection;
import powercrystals.minefactoryreloaded.api.IDeepStorageUnit;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public class TileItemDuct extends TileTDBase implements IMultiBlockRoute, IItemDuct
{
	public ItemGrid internalGrid;
	public List<TravelingItem> myItems = new LinkedList();
	public List<TravelingItem> itemsToRemove = new LinkedList();
	public List<TravelingItem> itemsToAdd = new LinkedList();
	public byte pathWeightType = 0;
	public byte ticksExisted = 0;
	public static final byte maxTicksExistedBeforeFindAlt = 2;
	public static final byte maxTicksExistedBeforeStuff = 6;
	public static final byte maxTicksExistedBeforeDump = 10;
	static int[] _PIPE_LEN = { 40, 10, 60, 40 };
	static int[] _PIPE_HALF_LEN = { _PIPE_LEN[0] / 2, _PIPE_LEN[1] / 2, _PIPE_LEN[2] / 2, _PIPE_LEN[3] / 2 };
	static float[] _PIPE_TICK_LEN = { 1.0F / _PIPE_LEN[0], 1.0F / _PIPE_LEN[1], 1.0F / _PIPE_LEN[2], 1.0F / _PIPE_LEN[3] };
	static float[][][] _SIDE_MODS = new float[4][6][3];
	static int INSERT_SIZE = 8;
	public IFilterItems[] filterCache;
	public IInventory[] cache;
	public ISidedInventory[] cache2;
	public IDeepStorageUnit[] cache3;
	public TileItemDuct.CacheType[] cacheType;
	public static final TileItemDuct.RouteInfo noRoute;
	boolean wasVisited = false;
	public boolean hasChanged = false;
	public static final int maxCenterLine = 10;
	public int centerLine = 0;
	public int[] centerLineSub = new int[6];

	@Override
	public ItemStack insertItem(ForgeDirection direction, ItemStack stack)
	{
		if (stack == null)
			return null;

		// TODO gamerforEA code start
		if (stack.stackSize <= 0)
			return null;
		// TODO gamerforEA code end

		int side = direction.ordinal();
		if (this.neighborTypes[side] == TileTDBase.NeighborTypes.INPUT || this.neighborTypes[side] == TileTDBase.NeighborTypes.OUTPUT && this.connectionTypes[side].allowTransfer)
		{
			if (this.internalGrid == null)
				return stack;

			// TODO gamerforEA code start
			if (EventConfig.inList(EventConfig.servoItemBlackList, stack))
				return stack;
			// TODO gamerforEA code end

			Attachment attachment = this.attachments[side];
			if (attachment != null && attachment.getId() == 2)
				return ((ServoItem) attachment).insertItem(stack);

			// TODO gamerforEA code clear:
			// ItemStack notInsertedStack = ItemHelper.cloneStack(stack);

			if (this.filterCache != null && !this.filterCache[side].matchesFilter(stack))
				return stack;

			// TODO gamerforEA code replace, old code:
			// ItemStack toInsertStack = ItemHelper.cloneStack(stack, Math.min(INSERT_SIZE, stack.stackSize));
			ItemStack toInsertStack = stack.stackSize <= INSERT_SIZE ? stack : ItemHelper.cloneStack(stack, INSERT_SIZE);
			// TODO gamerforEA code end

			TravelingItem travelingItem = ServoItem.findRouteForItem(toInsertStack, this.getCache(false).outputRoutes, this, side, ServoItem.range[0], (byte) 1);
			if (travelingItem == null)
				return stack;

			// TODO gamerforEA code start
			ItemStack notInsertedStack = ItemHelper.cloneStack(stack);
			// TODO gamerforEA code end

			notInsertedStack.stackSize -= travelingItem.stack.stackSize;
			this.insertNewItem(travelingItem);
			return notInsertedStack.stackSize > 0 ? notInsertedStack : null;
		}
		return stack;
	}

	public Route getRoute(IMultiBlockRoute var1)
	{
		RouteCache cache = this.getCache();

		// TODO gamerforEA code start
		if (cache == null)
			return null;
		// TODO gamerforEA code end

		for (Route r : cache.outputRoutes)
		{
			if (r.endPoint == var1 || r.endPoint.x() == var1.x() && r.endPoint.y() == var1.y() && r.endPoint.z() == var1.z())
				return r;
		}

		return null;
	}

	@Override
	public boolean isSignificantTile(TileEntity var1, int var2)
	{
		if (!(var1 instanceof IInventory))
			return false;
		if (var1 instanceof IInventoryConnection)
		{
			ConnectionType var3 = ((IInventoryConnection) var1).canConnectInventory(ForgeDirection.VALID_DIRECTIONS[var2 ^ 1]);
			if (var3 == ConnectionType.DENY)
				return false;

			if (var3 == ConnectionType.FORCE)
				return true;
		}

		if (((IInventory) var1).getSizeInventory() == 0)
			return false;
		if (var1 instanceof ISidedInventory)
		{
			int[] var4 = ((ISidedInventory) var1).getAccessibleSlotsFromSide(var2 ^ 1);
			if (var4 == null)
			{
				ErrorHelper.reportProblemOnce(var1.getClass().getName() + " - returns null from getAccessibleSlotsFromSide() with side=" + (var2 ^ 1));
				return false;
			}

			return var4.length != 0;
		}

		return true;
	}

	@Override
	public void setGrid(MultiBlockGrid var1)
	{
		super.setGrid(var1);
		this.internalGrid = (ItemGrid) var1;
	}

	@Override
	public MultiBlockGrid getNewGrid()
	{
		return new ItemGrid(this.worldObj);
	}

	@Override
	public boolean tickPass(int var1)
	{
		if (!super.tickPass(var1))
			return false;
		if (var1 == 0)
		{
			if (this.ticksExisted < 10)
				++this.ticksExisted;

			this.tickItems();
		}

		return true;
	}

	@Override
	public int getWeight()
	{
		return this.pathWeightType == 1 ? 1000 : this.pathWeightType == 2 ? -1000 : this.getDuctType().pathWeight;
	}

	@Override
	public IIcon getBaseIcon()
	{
		return this.pathWeightType == 1 ? ((DuctItem) this.getDuctType()).iconBaseTextureDense : this.pathWeightType == 2 ? ((DuctItem) this.getDuctType()).iconBaseTextureVacuum : super.getBaseIcon();
	}

	@Override
	public boolean isOutput()
	{
		return this.isOutput;
	}

	@Override
	public boolean canStuffItem()
	{
		for (Attachment var4 : this.attachments)
		{
			if (var4 instanceof IStuffable)
				return true;
		}

		return false;
	}

	@Override
	public int getMaxRange()
	{
		return Integer.MAX_VALUE;
	}

	@Override
	public TileTDBase.NeighborTypes getCachedSideType(byte var1)
	{
		return this.neighborTypes[var1];
	}

	@Override
	public TileTDBase.ConnectionTypes getConnectionType(byte var1)
	{
		return this.connectionTypes[var1];
	}

	@Override
	public IMultiBlock getCachedTile(byte var1)
	{
		return this.neighborMultiBlocks[var1];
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
	public boolean shouldRenderInPass(int var1)
	{
		return var1 == 0 && (!this.myItems.isEmpty() || !this.itemsToAdd.isEmpty() || this.centerLine > 0);
	}

	public RouteCache getCache()
	{
		return this.getCache(true);
	}

	public RouteCache getCache(boolean var1)
	{
		// TODO gamerforEA code start
		if (this.internalGrid == null)
		{
			this.formGrid();
			if (this.internalGrid == null)
				return null;
		}
		// TODO gamerforEA code end

		return var1 ? this.internalGrid.getRoutesFromOutput(this) : this.internalGrid.getRoutesFromOutputNonUrgent(this);
	}

	public void pulseLineDo(int var1)
	{
		if (!this.getDuctType().opaque)
		{
			PacketTileInfo var2 = PacketTileInfo.newPacket(this);
			var2.addByte(0);
			var2.addByte((byte) 5);
			var2.addByte(var1);
			PacketHandler.sendToAllAround(var2, this);
		}

	}

	public void pulseLine(byte var1)
	{
		this.pulseLineDo(1 << var1);
	}

	public void pulseLine(byte var1, byte var2)
	{
		this.pulseLineDo(1 << var1 | 1 << var2);
	}

	public void pulseLine()
	{
		this.pulseLineDo(63);
	}

	public int getPipeLength()
	{
		return _PIPE_LEN[this.getDuctType().type];
	}

	public int getPipeHalfLength()
	{
		return _PIPE_HALF_LEN[this.getDuctType().type];
	}

	public float[][] getSideCoordsModifier()
	{
		return _SIDE_MODS[this.getDuctType().type];
	}

	public void stuffItem(TravelingItem var1)
	{
		Attachment var2 = this.attachments[var1.direction];
		if (var2 instanceof IStuffable)
		{
			this.signalRepoll();
			((IStuffable) var2).stuffItem(var1.stack);
		}

	}

	public boolean acceptingItems()
	{
		return true;
	}

	public void insertNewItem(TravelingItem travelingItem)
	{
		// TODO gamerforEA code start
		if (this.internalGrid == null)
		{
			this.formGrid();
			if (this.internalGrid == null)
				return;
		}
		// TODO gamerforEA code end

		this.internalGrid.poll(travelingItem);
		this.transferItem(travelingItem);
	}

	public void transferItem(TravelingItem var1)
	{
		this.itemsToAdd.add(var1);
	}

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
			for (TravelingItem travelingItem : this.myItems)
			{
				travelingItem.tickForward(this);
				if (this.internalGrid.repoll)
					this.internalGrid.poll(travelingItem);
			}

			if (this.itemsToRemove.size() > 0)
			{
				this.myItems.removeAll(this.itemsToRemove);
				this.itemsToRemove.clear();
				this.hasChanged = true;
			}
		}

		if (this.hasChanged)
		{
			this.sendTravelingItemsPacket();
			this.hasChanged = false;
		}

	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		super.readFromNBT(var1);
		this.itemsToAdd.clear();
		this.myItems.clear();
		if (var1.hasKey("TravellingItems", 9))
		{
			NBTTagList var2 = var1.getTagList("TravellingItems", 10);

			for (int var3 = 0; var3 < var2.tagCount(); ++var3)
			{
				NBTTagCompound var4 = var2.getCompoundTagAt(var3);
				TravelingItem var5 = new TravelingItem(var4);
				if (var5.stack != null)
					this.myItems.add(var5);
			}
		}

		this.pathWeightType = var1.getByte("Weight");
	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
		NBTTagList var2 = new NBTTagList();

		for (TravelingItem var4 : Iterables.concat(this.itemsToAdd, this.myItems))
		{
			NBTTagCompound var5 = new NBTTagCompound();
			var4.toNBT(var5);
			var2.appendTag(var5);
		}

		if (var2.tagCount() > 0)
			var1.setTag("TravellingItems", var2);

		if (this.pathWeightType != 0)
			var1.setByte("Weight", this.pathWeightType);

	}

	public void sendTravelingItemsPacket()
	{
		if (!this.getDuctType().opaque)
		{
			PacketTileInfo var1 = PacketTileInfo.newPacket(this);
			var1.addByte(0);
			var1.addByte((byte) 2);
			int var2 = this.myItems.size();
			var2 = Math.min(var2, 6);
			var1.addByte(var2);

			for (int var3 = 0; var3 < var2; ++var3)
			{
				this.myItems.get(var3).writePacket(var1);
			}

			PacketHandler.sendToAllAround(var1, this);
		}

	}

	@Override
	public void handleInfoPacket(PacketCoFHBase packet, boolean isServer, EntityPlayer player)
	{
		// TODO gamerforEA code start
		if (isServer)
			return;
		// TODO gamerforEA code end

		byte packetType = packet.getByte();
		this.handlePacketType(packet, packetType);
	}

	@Override
	public boolean cachesExist()
	{
		return this.cache != null;
	}

	@Override
	public void createCaches()
	{
		this.filterCache = new IFilterItems[] { IFilterItems.nullFilter, IFilterItems.nullFilter, IFilterItems.nullFilter, IFilterItems.nullFilter, IFilterItems.nullFilter, IFilterItems.nullFilter };
		this.cache = new IInventory[6];
		this.cache2 = new ISidedInventory[6];
		this.cache3 = new IDeepStorageUnit[6];
		this.cacheType = new TileItemDuct.CacheType[] { TileItemDuct.CacheType.NONE, TileItemDuct.CacheType.NONE, TileItemDuct.CacheType.NONE, TileItemDuct.CacheType.NONE, TileItemDuct.CacheType.NONE, TileItemDuct.CacheType.NONE };
	}

	public void handlePacketType(PacketCoFHBase packet, int packetType)
	{
		if (packetType == 5)
		{
			byte var3 = packet.getByte();

			for (int var4 = 0; var4 < 6; ++var4)
			{
				if ((var3 & 1 << var4) != 0)
					this.centerLineSub[var4] = 10;
			}

			this.centerLine = 10;
			if (!TickHandlerClient.tickBlocks.contains(this))
				TickHandlerClient.tickBlocksToAdd.add(this);
		}
		else if (packetType == 2)
		{
			this.myItems.clear();
			byte var5 = packet.getByte();
			if (var5 > 0)
			{
				for (byte var6 = 0; var6 < var5; ++var6)
				{
					this.myItems.add(TravelingItem.fromPacket(packet, this));
				}

				if (!TickHandlerClient.tickBlocks.contains(this))
					TickHandlerClient.tickBlocksToAdd.add(this);
			}
		}

	}

	@Override
	public void cacheImportant(TileEntity var1, int var2)
	{
		this.cache[var2] = (IInventory) var1;
		if (var1 instanceof IDeepStorageUnit)
			this.cache3[var2] = (IDeepStorageUnit) var1;

		if (var1 instanceof ISidedInventory)
		{
			this.cache2[var2] = (ISidedInventory) var1;
			this.cacheType[var2] = TileItemDuct.CacheType.ISIDEDINV;
		}
		else
			this.cacheType[var2] = CacheType.IINV;

		if (this.attachments[var2] instanceof IFilterAttachment)
			this.filterCache[var2] = ((IFilterAttachment) this.attachments[var2]).getItemFilter();

	}

	@Override
	public void clearCache(int var1)
	{
		this.filterCache[var1] = IFilterItems.nullFilter;
		this.cache[var1] = null;
		this.cache2[var1] = null;
		this.cache3[var1] = null;
		this.cacheType[var1] = TileItemDuct.CacheType.NONE;
	}

	public void removeItem(TravelingItem var1, boolean var2)
	{
		if (var2)
			this.signalRepoll();

		this.itemsToRemove.add(var1);
	}

	@Override
	public PacketCoFHBase getPacket()
	{
		PacketCoFHBase var1 = super.getPacket();
		var1.addByte(this.pathWeightType);
		return var1;
	}

	@Override
	public void handleTilePacket(PacketCoFHBase packet, boolean isServer)
	{
		super.handleTilePacket(packet, isServer);
		if (!isServer)
			this.pathWeightType = packet.getByte();

	}

	@Override
	public void onPlacedBy(EntityLivingBase var1, ItemStack var2)
	{
		super.onPlacedBy(var1, var2);
		if (var2.hasTagCompound())
		{
			byte var3 = var2.getTagCompound().getByte("DenseType");
			if (var3 == 1 || var3 == 2)
				this.pathWeightType = var3;
		}

		this.ticksExisted = 10;
	}

	@Override
	public void dropAdditional(ArrayList<ItemStack> var1)
	{
		for (TravelingItem var3 : Iterables.concat(this.myItems, this.itemsToAdd))
		{
			var1.add(var3.stack);
		}

		super.dropAdditional(var1);
	}

	@Override
	public ItemStack getDrop()
	{
		ItemStack var1 = super.getDrop();
		if (this.pathWeightType != 0)
		{
			if (var1.stackTagCompound == null)
				var1.stackTagCompound = new NBTTagCompound();

			var1.stackTagCompound.setByte("DenseType", this.pathWeightType);
		}

		return var1;
	}

	public void tickItemsClient()
	{
		if (this.centerLine > 0)
		{
			--this.centerLine;

			for (int var1 = 0; var1 < 6; ++var1)
			{
				if (this.centerLineSub[var1] > 0)
					--this.centerLineSub[var1];
			}
		}

		if (this.itemsToAdd.size() > 0)
		{
			this.myItems.addAll(this.itemsToAdd);
			this.itemsToAdd.clear();
		}

		if (this.myItems.size() > 0)
		{
			for (int var2 = 0; var2 < this.myItems.size(); ++var2)
			{
				this.myItems.get(var2).tickClientForward(this);
			}

			if (this.itemsToRemove.size() > 0)
			{
				this.myItems.removeAll(this.itemsToRemove);
				this.itemsToRemove.clear();
			}
		}
		else if (this.centerLine == 0)
			TickHandlerClient.tickBlocksToRemove.add(this);

	}

	@Override
	public boolean isConnectable(TileEntity var1, int var2)
	{
		return var1 instanceof TileItemDuct;
	}

	@Override
	public TileItemDuct.RouteInfo canRouteItem(ItemStack stack)
	{
		if (this.internalGrid != null && this.cachesExist())
		{
			/* TODO gamerforEA code replace, old code:
			for (byte side = this.internalSideCounter; side < ForgeDirection.VALID_DIRECTIONS.length; ++side)
			{
				if (this.neighborTypes[side] == NeighborTypes.OUTPUT && this.connectionTypes[side].allowTransfer && this.itemPassesFiltering(side, stack) && this.cache[side] != null)
				{
					ItemStack transferedStack = stack.copy();
					transferedStack.stackSize = Math.min(this.getMoveStackSize(side), transferedStack.stackSize);
					if (transferedStack.stackSize > 0)
					{
						int notTransfered = this.simTransferI(side, transferedStack.copy());
						notTransfered = notTransfered + stack.stackSize - transferedStack.stackSize;
						if (notTransfered < stack.stackSize)
						{
							this.tickInternalSideCounter(side + 1);
							return new RouteInfo(notTransfered, side);
						}
					}
				}
			}

			for (byte side = 0; side < this.internalSideCounter; ++side)
			{
				if (this.neighborTypes[side] == NeighborTypes.OUTPUT && this.connectionTypes[side].allowTransfer && this.itemPassesFiltering(side, stack) && this.cache[side] != null)
				{
					ItemStack transferedStack = stack.copy();
					transferedStack.stackSize = Math.min(this.getMoveStackSize(side), transferedStack.stackSize);
					if (transferedStack.stackSize > 0)
					{
						int notTransfered = this.simTransferI(side, transferedStack.copy());
						notTransfered = notTransfered + stack.stackSize - transferedStack.stackSize;
						if (notTransfered < stack.stackSize)
						{
							this.tickInternalSideCounter(side + 1);
							return new RouteInfo(notTransfered, side);
						}
					}
				}
			}

			return noRoute; */
			RouteInfo routeInfo = this.canRouteItem(stack, this.internalSideCounter, (byte) ForgeDirection.VALID_DIRECTIONS.length);
			if (routeInfo != noRoute)
				return routeInfo;
			return this.canRouteItem(stack, (byte) 0, this.internalSideCounter);
			// TODO gamerforEA code end
		}
		return noRoute;
	}

	// TODO gamerforEA code start
	private TileItemDuct.RouteInfo canRouteItem(ItemStack stack, byte beginSide, byte endSide)
	{
		if (stack != null && stack.stackSize > 0)
			for (byte side = beginSide; side < endSide; ++side)
			{
				if (this.neighborTypes[side] == NeighborTypes.OUTPUT && this.connectionTypes[side].allowTransfer && this.cache[side] != null && this.itemPassesFiltering(side, stack))
				{
					int stackSizeToTransfer = Math.min(this.getMoveStackSize(side), stack.stackSize);
					if (stackSizeToTransfer > 0)
					{
						int stackSize = this.simTransferI(side, ItemHelper.cloneStack(stack, stackSizeToTransfer)) + stack.stackSize - stackSizeToTransfer;
						if (stackSize < stack.stackSize)
						{
							this.tickInternalSideCounter(side + 1);
							return new RouteInfo(stackSize, side);
						}
					}
				}
			}
		return noRoute;
	}
	// TODO gamerforEA code end

	public int simTransferI(int side, ItemStack stack)
	{
		try
		{
			ItemStack notTransferedStack = this.simTransfer(side, stack);
			return notTransferedStack == null ? 0 : notTransferedStack.stackSize;
		}
		catch (Exception var6)
		{
			IInventory var4 = this.cache == null ? null : this.cache[side];
			CrashReport var5 = CrashHelper.makeDetailedCrashReport(var6, "Inserting", this, "Inserting Item", stack, "Side", side, "Cache", var4, "Type", this.cacheType == null ? null : this.cacheType[side], "Grid", this.internalGrid);
			CrashHelper.addSurroundingDetails(var5, "ItemDuct", this);
			CrashHelper.addInventoryContents(var5, "Destination Invetory", var4);
			throw new ReportedException(var5);
		}
	}

	public ItemStack simTransfer(int side, ItemStack stack)
	{
		if (stack == null)
			return null;
		if (this.internalGrid != null && this.cachesExist())
		{
			boolean shouldIncRouteItems = this.filterCache[side].shouldIncRouteItems();
			int maxStock = this.filterCache[side].getMaxStock();
			if (this.cache3[side] != null)
			{
				ItemStack storedStack = this.cache3[side].getStoredItemType();
				if (storedStack != null && !ItemHelper.itemsIdentical(storedStack, stack))
					return stack;

				int var15 = storedStack != null ? storedStack.stackSize : 0;
				int var17 = Math.min(this.cache3[side].getMaxStoredCount(), maxStock);
				if (var15 >= var17)
					return stack;
				if (shouldIncRouteItems)
				{
					StackMap var18 = this.internalGrid.travelingItems.get(new BlockCoord(this).offset(side));
					if (var18 != null && !var18.isEmpty())
					{
						StackMap.IteratorItemstack var9 = var18.getItems();

						while (var15 < var17 && var9.hasNext())
						{
							ItemStack var10 = var9.next();
							boolean var11 = ItemHelper.itemsIdentical(stack, var10);
							if (storedStack == null && !var11)
								return stack;

							if (var11)
								var15 += var10.stackSize;
						}

						if (var15 >= var17)
							return stack;
					}
				}

				stack.stackSize -= var17 - var15;
				return stack.stackSize <= 0 ? null : stack;
			}

			if (!shouldIncRouteItems)
				return simulateInsertItemStackIntoInventory(this.cache[side], stack, side ^ 1, maxStock);

			StackMap stackMap = this.internalGrid.travelingItems.get(new BlockCoord(this).offset(side));
			if (stackMap != null && !stackMap.isEmpty())
			{
				if (stackMap.size() == 1)
				{
					if (ItemHelper.itemsIdentical(stack, stackMap.getItems().next()))
					{
						stack.stackSize += stackMap.getItems().next().stackSize;
						return simulateInsertItemStackIntoInventory(this.cache[side], stack, side ^ 1, maxStock);
					}
				}
				else
				{
					int var6 = 0;

					for (ItemStack var8 : stackMap.getItems())
					{
						if (!ItemHelper.itemsIdentical(stack, var8))
						{
							var6 = -1;
							break;
						}

						var6 += var8.stackSize;
					}

					if (var6 >= 0)
					{
						stack.stackSize += var6;
						return simulateInsertItemStackIntoInventory(this.cache[side], stack, side ^ 1, maxStock);
					}
				}

				SimulatedInv simulatedInv = this.cacheType[side] == CacheType.ISIDEDINV ? SimulatedInv.wrapInvSided(this.cache2[side]) : SimulatedInv.wrapInv(this.cache[side]);

				for (TObjectIntIterator<StackMap.ItemEntry> iterator = stackMap.iterator(); iterator.hasNext(); )
				{
					iterator.advance();
					StackMap.ItemEntry itemEntry = iterator.key();
					int stackSize = iterator.value();
					if (InventoryHelper.insertItemStackIntoInventory(simulatedInv, itemEntry.toItemStack(stackSize), itemEntry.side ^ 1) != null && ItemHelper.itemsIdentical(stack, itemEntry.toItemStack(stackSize)))
						return stack;
				}

				stack = simulateInsertItemStackIntoInventory(simulatedInv, stack, side ^ 1, maxStock);
				simulatedInv.clear();
				return stack;
			}
			return simulateInsertItemStackIntoInventory(this.cache[side], stack, side ^ 1, maxStock);
		}
		return stack;
	}

	@Override
	public byte getStuffedSide()
	{
		for (byte var1 = 0; var1 < 6; ++var1)
		{
			if (this.attachments[var1] instanceof IStuffable && ((IStuffable) this.attachments[var1]).canStuff())
				return var1;
		}

		for (byte var2 = 0; var2 < 6; ++var2)
		{
			if (this.attachments[var2] instanceof IStuffable)
				return var2;
		}

		throw new RuntimeException("IStuffable disappeared during calculation!");
	}

	@Override
	public boolean acceptingStuff()
	{
		for (byte var1 = 0; var1 < 6; ++var1)
		{
			if (this.attachments[var1] instanceof IStuffable)
				return ((IStuffable) this.attachments[var1]).canStuff();
		}

		return false;
	}

	private boolean stuffed()
	{
		return false;
	}

	private boolean itemPassesFiltering(byte side, ItemStack stack)
	{
		return this.filterCache[side].matchesFilter(stack);
	}

	public int getMoveStackSize(byte var1)
	{
		return 64;
	}

	public int insertIntoInventory(ItemStack var1, int var2)
	{
		return this.cachesExist() && this.cache[var2] != null ? !this.filterCache[var2].matchesFilter(var1) ? var1.stackSize : this.insertIntoInventory_do(var1, var2) : var1.stackSize;
	}

	public void signalRepoll()
	{
		if (this.internalGrid != null)
			this.internalGrid.shouldRepoll = true;

	}

	public int insertIntoInventory_do(ItemStack var1, int var2)
	{
		this.signalRepoll();
		var1 = insertItemStackIntoInventory(this.cache[var2], var1, var2 ^ 1, this.filterCache[var2].getMaxStock());
		return var1 == null ? 0 : var1.stackSize;
	}

	public static int getNumItems(IInventory var0, int var1, ItemStack var2, int var3)
	{
		if (var0 instanceof IDeepStorageUnit)
		{
			ItemStack var11 = ((IDeepStorageUnit) var0).getStoredItemType();
			return ItemHelper.itemsIdentical(var11, var2) ? var11.stackSize : 0;
		}
		int var4 = 0;
		if (var0 instanceof ISidedInventory)
		{
			ISidedInventory var12 = (ISidedInventory) var0;

			for (int var9 : var12.getAccessibleSlotsFromSide(var1))
			{
				ItemStack var10 = var12.getStackInSlot(var9);
				if (ItemHelper.itemsIdentical(var10, var2))
				{
					var4 += var10.stackSize;
					if (var4 >= var3)
						return var4;
				}
			}

			return var4;
		}
		for (int var5 = 0; var5 < var0.getSizeInventory(); ++var5)
		{
			ItemStack var6 = var0.getStackInSlot(var5);
			if (ItemHelper.itemsIdentical(var6, var2))
			{
				var4 += var6.stackSize;
				if (var4 >= var3)
					return var4;
			}
		}

		return var4;
	}

	public static ItemStack insertItemStackIntoInventory(IInventory var0, ItemStack var1, int var2, int var3)
	{
		if (var3 >= 0 && var3 != Integer.MAX_VALUE)
		{
			int var4 = var3 - getNumItems(var0, var2, var1, var3);
			if (var4 <= 0)
				return var1;
			if (var1.stackSize < var4)
				return InventoryHelper.insertItemStackIntoInventory(var0, var1, var2);
			ItemStack var5 = InventoryHelper.insertItemStackIntoInventory(var0, var1.splitStack(var4), var2);
			if (var5 != null)
				var1.stackSize += var5.stackSize;

			return var1;
		}
		return InventoryHelper.insertItemStackIntoInventory(var0, var1, var2);
	}

	public static ItemStack simulateInsertItemStackIntoInventory(IInventory inventory, ItemStack stack, int side, int amount)
	{
		if (amount >= 0 && amount != Integer.MAX_VALUE)
		{
			int var4 = amount - getNumItems(inventory, side, stack, amount);
			if (var4 <= 0)
				return stack;

			if (stack.stackSize <= var4)
				return InventoryHelper.simulateInsertItemStackIntoInventory(inventory, stack, side);

			ItemStack var5 = InventoryHelper.simulateInsertItemStackIntoInventory(inventory, stack.splitStack(var4), side);
			if (var5 != null)
				stack.stackSize += var5.stackSize;

			return stack;
		}
		return InventoryHelper.simulateInsertItemStackIntoInventory(inventory, stack, side);
	}

	static
	{
		for (int var0 = 0; var0 < 4; ++var0)
		{
			float var1 = _PIPE_TICK_LEN[var0];
			_SIDE_MODS[var0][0] = new float[] { 0.0F, -var1, 0.0F };
			_SIDE_MODS[var0][1] = new float[] { 0.0F, var1, 0.0F };
			_SIDE_MODS[var0][2] = new float[] { 0.0F, 0.0F, -var1 };
			_SIDE_MODS[var0][3] = new float[] { 0.0F, 0.0F, var1 };
			_SIDE_MODS[var0][4] = new float[] { -var1, 0.0F, 0.0F };
			_SIDE_MODS[var0][5] = new float[] { var1, 0.0F, 0.0F };
		}

		noRoute = new TileItemDuct.RouteInfo();
	}

	public enum CacheType
	{
		NONE,
		IINV,
		ISIDEDINV
	}

	public static class RouteInfo
	{
		public boolean canRoute = false;
		public int stackSize = -1;
		public byte side = -1;

		public RouteInfo(int stackSize, byte side)
		{
			this.canRoute = true;
			this.stackSize = stackSize;
			this.side = side;
		}

		public RouteInfo()
		{
		}
	}

	public class TileInfoPackets
	{
		public static final byte GUI_BUTTON = 0;
		public static final byte STUFFED_UPDATE = 1;
		public static final byte TRAVELING_ITEMS = 2;
		public static final byte STUFFED_ITEMS = 3;
		public static final byte REQUEST_STUFFED_ITEMS = 4;
		public static final byte PULSE_LINE = 5;
		public static final byte ENDER_POWER = 6;
	}
}
