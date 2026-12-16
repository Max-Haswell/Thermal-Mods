package cofh.thermaldynamics.duct.attachments.servo;

import cofh.lib.util.helpers.ItemHelper;
import cofh.thermaldynamics.block.TileTDBase;
import cofh.thermaldynamics.duct.Duct;
import cofh.thermaldynamics.duct.attachments.filter.FilterLogic;
import cofh.thermaldynamics.duct.item.ItemGrid;
import cofh.thermaldynamics.duct.item.TileItemDuct;
import cofh.thermaldynamics.duct.item.TravelingItem;
import cofh.thermaldynamics.multiblock.Route;
import cofh.thermaldynamics.multiblock.RouteCache;
import cofh.thermaldynamics.multiblock.listtypes.ListWrapper;
import com.gamerforea.cofh.EventConfig;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;

import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;

public class ServoItem extends ServoBase
{
	public static int[] range = { Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE };
	public static int[] maxSize = { 4, 16, 64, 64, 64 };
	public static boolean[] multiStack = { false, false, false, true, true };
	public LinkedList<ItemStack> stuffedItems = new LinkedList();
	public TileItemDuct itemDuct;
	public RouteCache cache = null;
	public ListWrapper<Route> routeList = new ListWrapper();
	public static int[] tickDelays = { 60, 40, 20, 10, 10 };
	public static byte[] speedBoost = { (byte) 1, (byte) 1, (byte) 1, (byte) 2, (byte) 3 };
	public IInventory cachedInv;
	public ISidedInventory cachedSidedInv;
	public TileItemDuct.CacheType cacheType;

	public ServoItem(TileTDBase var1, byte var2, int var3)
	{
		super(var1, var2, var3);
		this.itemDuct = (TileItemDuct) var1;
	}

	public ServoItem(TileTDBase var1, byte var2)
	{
		super(var1, var2);
		this.itemDuct = (TileItemDuct) var1;
	}

	@Override
	public int getId()
	{
		return 2;
	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
		if (this.isStuffed())
		{
			NBTTagList var2 = new NBTTagList();

			for (ItemStack var4 : this.stuffedItems)
			{
				NBTTagCompound var5 = new NBTTagCompound();
				ItemHelper.writeItemStackToNBT(var4, var5);
				var2.appendTag(var5);
			}

			var1.setTag("StuffedInv", var2);
		}

	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		super.readFromNBT(var1);
		this.stuffedItems.clear();
		if (var1.hasKey("StuffedInv", 9))
		{
			NBTTagList var2 = var1.getTagList("StuffedInv", 10);

			for (int var3 = 0; var3 < var2.tagCount(); ++var3)
			{
				ItemStack var4 = ItemHelper.readItemStackFromNBT(var2.getCompoundTagAt(var3));
				if (var4 != null && var4.getItem() != null)
					this.stuffedItems.add(var4);
			}
		}

		this.stuffed = this.isStuffed();
	}

	@Override
	public boolean canStuff()
	{
		return true;
	}

	@Override
	public void stuffItem(ItemStack stack)
	{
		for (ItemStack stuffedStack : this.stuffedItems)
		{
			if (ItemHelper.itemsEqualWithMetadata(stack, stuffedStack, true))
			{
				stuffedStack.stackSize += stack.stackSize;
				if (stuffedStack.stackSize < 0)
					stuffedStack.stackSize = Integer.MAX_VALUE;
				return;
			}
		}

		this.stuffedItems.add(stack.copy());
		this.onNeighborChange();
	}

	@Override
	public List<ItemStack> getDrops()
	{
		List<ItemStack> drops = super.getDrops();
		if (this.isStuffed())
			for (ItemStack stuffedStack : this.stuffedItems)
			{
				int maxStackSize = stuffedStack.getMaxStackSize();
				ItemStack stack = stuffedStack.copy();

				while (stack.stackSize > 0 && drops.size() <= 30)
				{
					if (stack.stackSize <= maxStackSize)
					{
						drops.add(ItemHelper.cloneStack(stack));
						break;
					}

					drops.add(stack.splitStack(maxStackSize));
				}
			}

		return drops;
	}

	public int tickDelay()
	{
		return tickDelays[this.type];
	}

	@Override
	public boolean onWrenched()
	{
		if (!this.isStuffed())
			return super.onWrenched();
		for (ItemStack var2 : this.stuffedItems)
		{
			while (var2.stackSize > 0)
			{
				this.dropItemStack(var2.splitStack(Math.min(var2.stackSize, var2.getMaxStackSize())));
			}
		}

		this.stuffedItems.clear();
		this.onNeighborChange();
		return true;
	}

	@Override
	public void tick(int var1)
	{
		if (var1 != 0)
		{
			if (this.isPowered && this.itemDuct.world().getTotalWorldTime() % this.tickDelay() == 0L)
				if (this.verifyCache())
					if (!this.cache.outputRoutes.isEmpty())
						if (var1 == 1)
						{
							if (this.isStuffed())
								this.handleStuffedItems();
							else if (this.stuffed)
								this.onNeighborChange();
						}
						else if (var1 == 2 && !this.stuffed)
						{
							if (!this.isValidInput)
								return;

							this.handleItemSending();
						}
		}
		else if (this.isPowered && (this.isValidInput || this.isStuffed()) && this.itemDuct.world().getTotalWorldTime() % this.tickDelay() == 0L)
			ItemGrid.toTick.add(this);
	}

	public boolean verifyCache()
	{
		RouteCache cache = this.itemDuct.getCache(false);
		if (!cache.isFinishedGenerating())
			return false;

		if (cache != this.cache || this.routeList.type != this.getSortType())
		{
			this.cache = cache;
			this.routeList.setList(this.cache.outputRoutes, this.getSortType());
		}

		return true;
	}

	public void handleItemSending()
	{
		if (this.cacheType == TileItemDuct.CacheType.ISIDEDINV)
		{
			int[] slots = this.cachedSidedInv.getAccessibleSlotsFromSide(this.side ^ 1);

			for (int i = 0; i < slots.length; ++i)
			{
				int slot = slots[i];
				ItemStack stack = this.cachedSidedInv.getStackInSlot(slot);
				if (stack == null)
					continue;

				// TODO gamerforEA code start
				if (stack.stackSize <= 0)
					continue;

				if (EventConfig.inList(EventConfig.servoItemBlackList, stack))
					continue;
				// TODO gamerforEA code end

				stack = this.limitOutput(stack.copy(), this.cachedInv, slot, this.side);
				if (stack == null || stack.stackSize <= 0)
					continue;

				if (this.cachedSidedInv.canExtractItem(slot, stack, this.side ^ 1) && this.filter.matchesFilter(stack))
				{
					TravelingItem travelingItem = this.getRouteForItem(stack);
					if (travelingItem == null)
						continue;

					int limitedStackSize = travelingItem.stack.stackSize;
					travelingItem.stack = this.cachedSidedInv.decrStackSize(slot, travelingItem.stack.stackSize);
					if (travelingItem.stack != null && travelingItem.stack.stackSize > 0)
					{
						if (multiStack[this.type] && travelingItem.stack.stackSize < limitedStackSize)
						{
							++i;

							for (; i < slots.length && travelingItem.stack.stackSize < limitedStackSize; ++i)
							{
								slot = slots[i];
								stack = this.cachedSidedInv.getStackInSlot(slot);

								// TODO gamerforEA code start
								if (stack == null || stack.stackSize <= 0)
									continue;
								// TODO gamerforEA code end

								// TODO gamerforEA code replace, old code:
								// if (ItemHelper.itemsEqualWithMetadata(travelingItem.stack, stack, true) && this.cachedSidedInv.canExtractItem(slot, stack, this.side ^ 1))
								if (this.cachedSidedInv.canExtractItem(slot, stack, this.side ^ 1) && ItemHelper.itemsEqualWithMetadata(travelingItem.stack, stack, true))
								// TODO gamerforEA code end
								{
									// TODO gamerforEA code start
									if (EventConfig.inList(EventConfig.servoItemBlackList, stack))
										continue;
									// TODO gamerforEA code end

									stack = this.cachedSidedInv.decrStackSize(slot, limitedStackSize - travelingItem.stack.stackSize);
									if (stack != null)
										travelingItem.stack.stackSize += stack.stackSize;
								}
							}
						}

						// TODO gamerforEA code start
						if (this.cachedSidedInv != null)
							// TODO gamerforEA code end
							this.cachedSidedInv.markDirty();

						// TODO gamerforEA code start
						if (this.itemDuct != null)
							// TODO gamerforEA code end
							this.itemDuct.insertNewItem(travelingItem);

						return;
					}

					this.cachedSidedInv.markDirty();
				}
			}
		}
		else if (this.cacheType == TileItemDuct.CacheType.IINV)
			for (int slot = 0; slot < this.cachedInv.getSizeInventory(); ++slot)
			{
				ItemStack stack = this.cachedInv.getStackInSlot(slot);
				if (stack == null)
					continue;

				// TODO gamerforEA code start
				if (stack.stackSize <= 0)
					continue;

				if (EventConfig.inList(EventConfig.servoItemBlackList, stack))
					continue;
				// TODO gamerforEA code end

				stack = this.limitOutput(stack.copy(), this.cachedInv, slot, this.side);
				if (stack == null || stack.stackSize <= 0)
					continue;

				if (this.filter.matchesFilter(stack))
				{
					TravelingItem travelingItem = this.getRouteForItem(stack);
					if (travelingItem == null)
						continue;

					int limitedStackSize = travelingItem.stack.stackSize;
					travelingItem.stack = this.cachedInv.decrStackSize(slot, travelingItem.stack.stackSize);
					if (travelingItem.stack != null && travelingItem.stack.stackSize > 0)
					{
						if (multiStack[this.type] && travelingItem.stack.stackSize < limitedStackSize)
						{
							++slot;

							for (; slot < this.cachedInv.getSizeInventory() && travelingItem.stack.stackSize < limitedStackSize; ++slot)
							{
								stack = this.cachedInv.getStackInSlot(slot);

								// TODO gamerforEA code start
								if (stack == null || stack.stackSize <= 0)
									continue;
								// TODO gamerforEA code end

								if (ItemHelper.itemsEqualWithMetadata(travelingItem.stack, stack, true))
								{
									// TODO gamerforEA code start
									if (EventConfig.inList(EventConfig.servoItemBlackList, stack))
										continue;
									// TODO gamerforEA code end

									stack = this.cachedInv.decrStackSize(slot, limitedStackSize - travelingItem.stack.stackSize);
									if (stack != null)
										travelingItem.stack.stackSize += stack.stackSize;
								}
							}
						}

						// TODO gamerforEA code start
						if (this.cachedInv != null)
							// TODO gamerforEA code end
							this.cachedInv.markDirty();

						// TODO gamerforEA code start
						if (this.itemDuct != null)
							// TODO gamerforEA code end
							this.itemDuct.insertNewItem(travelingItem);

						return;
					}

					this.cachedInv.markDirty();
				}
			}

	}

	public void handleStuffedItems()
	{
		for (Iterator<ItemStack> iterator = this.stuffedItems.iterator(); iterator.hasNext(); )
		{
			ItemStack stuffedStack = iterator.next();

			/* TODO gamerforEA code replace, old code:
			ItemStack routeStack = stuffedStack.copy();
			routeStack.stackSize = Math.min(routeStack.stackSize, routeStack.getMaxStackSize()); */
			int maxStackSize = stuffedStack.getMaxStackSize();
			ItemStack routeStack = stuffedStack.stackSize <= maxStackSize ? stuffedStack : ItemHelper.cloneStack(stuffedStack, maxStackSize);
			// TODO gamerforEA code end

			TravelingItem travelingItem = this.getRouteForItem(routeStack);
			if (travelingItem != null)
			{
				stuffedStack.stackSize -= travelingItem.stack.stackSize;
				if (stuffedStack.stackSize <= 0)
					iterator.remove();

				this.itemDuct.insertNewItem(travelingItem);
				return;
			}
		}

	}

	public byte getSpeed()
	{
		return speedBoost[this.type];
	}

	public static TravelingItem findRouteForItem(ItemStack stack, Iterable<Route> routes, TileItemDuct duct, int side, int range, byte speed)
	{
		if (stack != null && stack.stackSize != 0)
		{
			/* TODO gamerforEA code clear:
			stack = stack.copy();
			if (stack.stackSize == 0)
				return null; */

			for (Route route : routes)
			{
				if (route.pathDirections.size() <= range)
				{
					TileItemDuct.RouteInfo routeInfo = route.endPoint.canRouteItem(stack);
					if (routeInfo.canRoute)
					{
						int var9 = stack.stackSize - routeInfo.stackSize;
						if (var9 > 0)
						{
							Route newRoute = route.copy();
							newRoute.pathDirections.add(routeInfo.side);

							// TODO gamerforEA code start
							stack = stack.copy();
							// TODO gamerforEA code end

							stack.stackSize -= routeInfo.stackSize;
							return new TravelingItem(stack, duct, newRoute, (byte) (side ^ 1), speed);
						}
					}
				}
			}

			return null;
		}
		return null;
	}

	public int getMaxRange()
	{
		return range[this.type];
	}

	public ItemStack limitOutput(ItemStack stack, IInventory inventory, int var3, byte var4)
	{
		stack.stackSize = Math.min(stack.stackSize, this.filter.getLevel(0));
		return stack;
	}

	@Override
	public void onNeighborChange()
	{
		if (this.stuffed != !this.stuffedItems.isEmpty())
		{
			this.stuffed = this.isStuffed();
			this.tile.getWorldObj().markBlockForUpdate(this.tile.xCoord, this.tile.yCoord, this.tile.zCoord);
		}

		super.onNeighborChange();
	}

	@Override
	public boolean isStuffed()
	{
		return !this.stuffedItems.isEmpty();
	}

	@Override
	public boolean isValidTile(TileEntity var1)
	{
		return var1 instanceof IInventory;
	}

	@Override
	public void clearCache()
	{
		this.cacheType = TileItemDuct.CacheType.NONE;
		this.cachedInv = null;
		this.cachedSidedInv = null;
	}

	@Override
	public void cacheTile(TileEntity var1)
	{
		this.cachedInv = (IInventory) var1;
		if (var1 instanceof ISidedInventory)
		{
			this.cacheType = TileItemDuct.CacheType.ISIDEDINV;
			this.cachedSidedInv = (ISidedInventory) var1;
		}
		else
			this.cacheType = TileItemDuct.CacheType.IINV;

	}

	public ItemStack insertItem(ItemStack stack)
	{
		if (!this.filter.matchesFilter(stack))
			return stack;

		ItemStack toInsertStack = this.limitOutput(stack.copy(), null, -1, (byte) 0);
		TravelingItem travelingItem = this.getRouteForItem(toInsertStack);
		if (travelingItem == null)
			return stack;

		/* TODO gamerforEA code replace, old code:
		stack.stackSize -= travelingItem.stack.stackSize;
		this.itemDuct.insertNewItem(travelingItem);
		return stack.stackSize > 0 ? stack : null; */
		ItemStack notInsertedStack = ItemHelper.cloneStack(stack);
		notInsertedStack.stackSize -= travelingItem.stack.stackSize;
		this.itemDuct.insertNewItem(travelingItem);
		return notInsertedStack.stackSize > 0 ? notInsertedStack : null;
		// TODO gamerforEA code end
	}

	public TravelingItem getRouteForItem(ItemStack stack)
	{
		return !this.verifyCache() ? null : findRouteForItem(stack, this.routeList, this.itemDuct, this.side, this.getMaxRange(), this.getSpeed());
	}

	public ListWrapper.SortType getSortType()
	{
		int var1 = this.filter.getLevel(1);
		return ListWrapper.SortType.values()[var1];
	}

	@Override
	public FilterLogic createFilterLogic()
	{
		return new FilterLogic(this.type, Duct.Type.ITEM, this);
	}
}
