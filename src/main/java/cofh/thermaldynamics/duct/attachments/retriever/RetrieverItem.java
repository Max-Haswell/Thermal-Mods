package cofh.thermaldynamics.duct.attachments.retriever;

import cofh.core.render.RenderUtils;
import cofh.lib.util.helpers.InventoryHelper;
import cofh.lib.util.helpers.ItemHelper;
import cofh.repack.codechicken.lib.vec.BlockCoord;
import cofh.repack.codechicken.lib.vec.Translation;
import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.block.TileTDBase;
import cofh.thermaldynamics.duct.attachments.servo.ServoItem;
import cofh.thermaldynamics.duct.item.SimulatedInv;
import cofh.thermaldynamics.duct.item.StackMap;
import cofh.thermaldynamics.duct.item.TileItemDuct;
import cofh.thermaldynamics.duct.item.TravelingItem;
import cofh.thermaldynamics.multiblock.Route;
import cofh.thermaldynamics.render.RenderDuct;
import com.gamerforea.cofh.EventConfig;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gnu.trove.iterator.TObjectIntIterator;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import java.util.Iterator;

public class RetrieverItem extends ServoItem
{
	boolean baseTileHasOtherOutputs = false;

	public RetrieverItem(TileTDBase var1, byte var2)
	{
		super(var1, var2);
	}

	public RetrieverItem(TileTDBase var1, byte var2, int var3)
	{
		super(var1, var2, var3);
	}

	@Override
	public int getId()
	{
		return 6;
	}

	@Override
	public ItemStack getPickBlock()
	{
		return new ItemStack(ThermalDynamics.itemRetriever, 1, this.type);
	}

	@Override
	public String getName()
	{
		return "item.thermaldynamics.retriever." + this.type + ".name";
	}

	@Override
	@SideOnly(Side.CLIENT)
	public boolean render(int var1, RenderBlocks var2)
	{
		if (var1 == 1)
			return false;
		Translation var3 = RenderUtils.getRenderVector((double) this.tile.xCoord + 0.5D, (double) this.tile.yCoord + 0.5D, (double) this.tile.zCoord + 0.5D).translation();
		RenderDuct.modelConnection[this.isPowered ? 1 : 2][this.side].render(var3, RenderUtils.getIconTransformation(RenderDuct.retrieverTexture[this.type * 2 + (this.stuffed ? 1 : 0)]));
		return true;
	}

	@Override
	public void postNeighbourChange()
	{
		this.baseTileHasOtherOutputs = false;

		for (int var1 = 0; var1 < 6; ++var1)
		{
			if ((this.tile.neighborTypes[var1] == TileTDBase.NeighborTypes.OUTPUT || this.tile.neighborTypes[var1] == TileTDBase.NeighborTypes.INPUT) && (this.tile.attachments[var1] == null || this.tile.attachments[var1].getId() != 6))
			{
				this.baseTileHasOtherOutputs = true;
				break;
			}
		}

		super.postNeighbourChange();
	}

	@Override
	public void handleItemSending()
	{
		IInventory simulatedInv = this.cacheType == TileItemDuct.CacheType.ISIDEDINV ? SimulatedInv.wrapInvSided(this.cachedSidedInv) : SimulatedInv.wrapInv(this.cachedInv);
		StackMap stackMap = this.itemDuct.internalGrid.travelingItems.get(new BlockCoord(this.itemDuct).offset(this.side));
		if (stackMap != null)
		{
			for (TObjectIntIterator<StackMap.ItemEntry> iterator = stackMap.iterator(); iterator.hasNext(); )
			{
				iterator.advance();
				StackMap.ItemEntry itemEntry = iterator.key();
				int stackSize = iterator.value();
				InventoryHelper.insertItemStackIntoInventory(simulatedInv, itemEntry.toItemStack(stackSize), itemEntry.side ^ 1);
			}
		}

		for (Route route : this.routeList)
		{
			TileItemDuct duct = (TileItemDuct) route.endPoint;

			for (int side = 0; side < 6; ++side)
			{
				int xorSide = (duct.internalSideCounter + side) % 6;
				if ((duct.attachments[xorSide] == null || duct.attachments[xorSide].getId() != 6) && duct.cachesExist() && duct.cache[xorSide] != null && (duct.neighborTypes[xorSide] == TileTDBase.NeighborTypes.OUTPUT || duct.neighborTypes[xorSide] == TileTDBase.NeighborTypes.INPUT) && duct.connectionTypes[xorSide].allowTransfer)
					if (duct.cache2[xorSide] != null)
					{
						ISidedInventory inventory = duct.cache2[xorSide];
						int[] slots = inventory.getAccessibleSlotsFromSide(xorSide ^ 1);

						for (int i = 0; i < slots.length; ++i)
						{
							int slot = slots[i];
							ItemStack stack = inventory.getStackInSlot(slot);
							if (stack == null || stack.stackSize <= 0)
								continue;

							// TODO gamerforEA code start
							if (EventConfig.inList(EventConfig.servoItemBlackList, stack))
								continue;
							// TODO gamerforEA code end

							int originalStackSize = stack.stackSize;
							stack = this.limitOutput(ItemHelper.cloneStack(stack, multiStack[this.type] ? stack.getMaxStackSize() : stack.stackSize), simulatedInv, slot, this.side);
							if (stack == null || stack.stackSize <= 0)
								continue;

							if (inventory.canExtractItem(slot, stack, xorSide ^ 1) && this.filter.matchesFilter(stack) && duct.filterCache[xorSide].matchesFilter(stack))
							{
								ItemStack notInsertedStack = TileItemDuct.simulateInsertItemStackIntoInventory(simulatedInv, stack.copy(), this.side ^ 1, this.filter.getMaxStock());
								if (notInsertedStack != null)
									stack.stackSize -= notInsertedStack.stackSize;

								int limitedStackSize = stack.stackSize;
								if (limitedStackSize <= 0)
									continue;

								Route ductRoute = duct.getRoute(this.itemDuct);
								if (ductRoute == null)
									continue;

								stack = inventory.decrStackSize(slot, Math.min(limitedStackSize, originalStackSize));
								if (stack == null || stack.stackSize <= 0)
									continue;

								ductRoute = ductRoute.copy();
								ductRoute.pathDirections.add(this.side);
								if (multiStack[this.type] && stack.stackSize < limitedStackSize)
									for (; stack.stackSize < limitedStackSize && i < slots.length; ++i)
									{
										slot = slots[i];
										ItemStack subStack = inventory.getStackInSlot(slot);
										if (subStack == null || subStack.stackSize <= 0)
											continue;

										if (inventory.canExtractItem(slot, subStack, xorSide ^ 1) && ItemHelper.itemsEqualWithMetadata(subStack, stack, true))
										{
											// TODO gamerforEA code start
											if (EventConfig.inList(EventConfig.servoItemBlackList, stack))
												continue;
											// TODO gamerforEA code end

											ItemStack var18 = inventory.decrStackSize(slot, Math.min(limitedStackSize - stack.stackSize, subStack.stackSize));
											if (var18 != null)
												stack.stackSize += var18.stackSize;
										}
									}

								duct.insertNewItem(new TravelingItem(stack, duct, ductRoute, (byte) (xorSide ^ 1), this.getSpeed()));
								return;
							}
						}
					}
					else
					{
						IInventory inventory = duct.cache[xorSide];

						for (int slot = 0; slot < inventory.getSizeInventory(); ++slot)
						{
							ItemStack stack = inventory.getStackInSlot(slot);
							if (stack == null || stack.stackSize <= 0)
								continue;

							// TODO gamerforEA code start
							if (EventConfig.inList(EventConfig.servoItemBlackList, stack))
								continue;
							// TODO gamerforEA code end

							int originalStackSize = stack.stackSize;
							stack = this.limitOutput(ItemHelper.cloneStack(stack, multiStack[this.type] ? stack.getMaxStackSize() : stack.stackSize), simulatedInv, slot, this.side);
							if (stack == null || stack.stackSize <= 0)
								continue;

							if (this.filter.matchesFilter(stack) && duct.filterCache[xorSide].matchesFilter(stack))
							{
								ItemStack notInsertedStack = TileItemDuct.simulateInsertItemStackIntoInventory(simulatedInv, stack.copy(), this.side ^ 1, this.filter.getMaxStock());
								if (notInsertedStack != null)
									stack.stackSize -= notInsertedStack.stackSize;

								int limitedStackSize = stack.stackSize;
								if (limitedStackSize <= 0)
									continue;

								Route ductRoute = duct.getRoute(this.itemDuct);
								if (ductRoute == null)
									continue;

								stack = inventory.decrStackSize(slot, Math.min(limitedStackSize, originalStackSize));
								if (stack == null || stack.stackSize <= 0)
									continue;

								ductRoute = ductRoute.copy();
								ductRoute.pathDirections.add(this.side);
								if (multiStack[this.type] && stack.stackSize < limitedStackSize)
									for (; stack.stackSize < limitedStackSize && slot < inventory.getSizeInventory(); ++slot)
									{
										ItemStack subStack = inventory.getStackInSlot(slot);
										if (subStack == null || subStack.stackSize <= 0)
											continue;

										if (ItemHelper.itemsEqualWithMetadata(subStack, stack, true))
										{
											// TODO gamerforEA code start
											if (EventConfig.inList(EventConfig.servoItemBlackList, subStack))
												continue;
											// TODO gamerforEA code end

											ItemStack var16 = inventory.decrStackSize(slot, Math.min(limitedStackSize - stack.stackSize, subStack.stackSize));
											if (var16 != null)
												stack.stackSize += var16.stackSize;
										}
									}

								duct.insertNewItem(new TravelingItem(stack, duct, ductRoute, (byte) (xorSide ^ 1), this.getSpeed()));
								return;
							}
						}
					}
			}
		}
	}

	@Override
	public void handleStuffedItems()
	{
		for (Iterator<ItemStack> iterator = this.stuffedItems.iterator(); iterator.hasNext(); )
		{
			ItemStack stuffedStack = iterator.next();
			if (this.filter.matchesFilter(stuffedStack))
			{
				stuffedStack.stackSize = this.itemDuct.insertIntoInventory(stuffedStack, this.side);
				if (stuffedStack.stackSize <= 0)
					iterator.remove();
			}
		}

		super.handleStuffedItems();
	}

	@Override
	public TileTDBase.NeighborTypes getNeighborType()
	{
		return this.isValidInput ? TileTDBase.NeighborTypes.OUTPUT : TileTDBase.NeighborTypes.DUCT_ATTACHMENT;
	}

	@Override
	public void writePortableData(EntityPlayer var1, NBTTagCompound var2)
	{
		super.writePortableData(var1, var2);
		var2.setString("DisplayType", "item.thermaldynamics.retriever.0.name");
	}
}
