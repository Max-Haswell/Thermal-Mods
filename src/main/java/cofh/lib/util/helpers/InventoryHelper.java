package cofh.lib.util.helpers;

import cofh.api.transport.IItemDuct;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.List;

public class InventoryHelper
{
	public static ItemStack[] cloneInventory(ItemStack[] var0)
	{
		ItemStack[] var1 = new ItemStack[var0.length];

		for (int var2 = 0; var2 < var0.length; ++var2)
		{
			var1[var2] = var0[var2] == null ? null : var0[var2].copy();
		}

		return var1;
	}

	// TODO gamerforEA code start
	public static boolean addItemStackToInventory(ItemStack[] inv, ItemStack stack, int fromSlotInclusive, int toSlotInclusive)
	{
		return addItemStackToInventory(false, inv, stack, fromSlotInclusive, toSlotInclusive);
	}

	public static boolean isItemEqual(ItemStack s1, ItemStack s2)
	{
		if (s1 == s2)
			return true;
		if (s1 == null || s2 == null)
			return false;
		return s1.isItemEqual(s2) && ItemStack.areItemStackTagsEqual(s1, s2);
	}
	// TODO gamerforEA code end

	// TODO gamerforEA add hardCheck:boolean parameter
	public static boolean addItemStackToInventory(boolean hardCheck, ItemStack[] inv, ItemStack stack, int fromSlotInclusive, int toSlotInclusive)
	{
		// TODO gamerforEA add condition [2]
		if (stack == null || stack.stackSize <= 0)
			return true;
		int emptySlot = -1;

		for (int slot = fromSlotInclusive; slot <= toSlotInclusive; ++slot)
		{
			ItemStack item = inv[slot];

			// TODO gamerforEA code replace, old code:
			// if (ItemHelper.itemsEqualForCrafting(stack, item) && item.getMaxStackSize() > item.stackSize)
			if (item != null && (hardCheck ? isItemEqual(stack, item) : ItemHelper.itemsEqualForCrafting(stack, item)) && item.getMaxStackSize() > item.stackSize)
			// TODO gamerforEA code end
			{
				int canAdd = item.getMaxStackSize() - item.stackSize;
				if (canAdd >= stack.stackSize)
				{
					item.stackSize += stack.stackSize;

					// TODO gamerforEA code start
					stack.stackSize = 0;
					// TODO gamerforEA code end

					return true;
				}

				stack.stackSize -= canAdd;
				item.stackSize += canAdd;
			}
			else if (item == null && emptySlot == -1)
				emptySlot = slot;
		}

		if (emptySlot > -1)
		{
			// TODO gamerforEA code replace, old code: inv[emptySlot] = stack;
			inv[emptySlot] = stack.copy();
			stack.stackSize = 0;
			// TODO gamerforEA code end

			return true;
		}
		return false;
	}

	public static boolean addItemStackToInventory(ItemStack[] var0, ItemStack var1, int var2)
	{
		return addItemStackToInventory(var0, var1, var2, var0.length - 1);
	}

	public static boolean addItemStackToInventory(ItemStack[] var0, ItemStack var1)
	{
		return addItemStackToInventory(var0, var1, 0);
	}

	public static ItemStack extractItemStackFromInventory(IInventory var0, int var1)
	{
		if (var0 == null)
			return null;
		ItemStack var2 = null;
		if (var0 instanceof ISidedInventory)
		{
			ISidedInventory var3 = (ISidedInventory) var0;
			int[] var4 = var3.getAccessibleSlotsFromSide(var1);

			for (int var5 = 0; var5 < var4.length && var2 == null; ++var5)
			{
				if (var3.getStackInSlot(var5) != null && var3.canExtractItem(var5, var3.getStackInSlot(var5), var1))
				{
					var2 = var3.getStackInSlot(var5).copy();
					var3.setInventorySlotContents(var5, null);
				}
			}
		}
		else
			for (int var6 = 0; var6 < var0.getSizeInventory() && var2 == null; ++var6)
			{
				if (var0.getStackInSlot(var6) != null)
				{
					var2 = var0.getStackInSlot(var6).copy();
					var0.setInventorySlotContents(var6, null);
				}
			}

		if (var2 != null)
			var0.markDirty();

		return var2;
	}

	public static ItemStack insertItemStackIntoInventory(IInventory inventory, ItemStack stack, int side)
	{
		if (stack != null && inventory != null)
		{
			int prevStackSize = stack.stackSize;

			// TODO gamerforEA code start
			if (prevStackSize <= 0)
				return null;
			int maxStackSize = Math.min(inventory.getInventoryStackLimit(), stack.getMaxStackSize());
			// TODO gamerforEA code end

			if (inventory instanceof ISidedInventory)
			{
				ISidedInventory sidedInventory = (ISidedInventory) inventory;
				int[] slots = sidedInventory.getAccessibleSlotsFromSide(side);
				if (slots == null)
					return stack;

				for (int i = 0; i < slots.length && stack != null; ++i)
				{
					int slot = slots[i];

					// TODO gamerforEA code start
					ItemStack stackInSlot = inventory.getStackInSlot(slot);
					if (stackInSlot == null || stackInSlot.stackSize >= maxStackSize)
						continue;
					// TODO gamerforEA code end

					if (sidedInventory.canInsertItem(slot, stack, side))
					{
						// TODO gamerforEA code clear:
						// ItemStack stackInSlot = inventory.getStackInSlot(slot);

						if (ItemHelper.itemsEqualWithMetadata(stack, stackInSlot, true))
							stack = addToOccupiedInventorySlot(sidedInventory, slot, stack, stackInSlot);
					}
				}

				for (int i = 0; i < slots.length && stack != null; ++i)
				{
					int slot = slots[i];
					if (inventory.getStackInSlot(slot) == null && sidedInventory.canInsertItem(slot, stack, side))
						stack = addToEmptyInventorySlot(sidedInventory, slot, stack);
				}
			}
			else
			{
				int size = inventory.getSizeInventory();

				for (int slot = 0; slot < size && stack != null; ++slot)
				{
					ItemStack stackInSlot = inventory.getStackInSlot(slot);

					// TODO gamerforEA code start
					if (stackInSlot == null || stackInSlot.stackSize >= maxStackSize)
						continue;
					// TODO gamerforEA code end

					if (ItemHelper.itemsEqualWithMetadata(stack, stackInSlot, true))
						stack = addToOccupiedInventorySlot(inventory, slot, stack, stackInSlot);
				}

				for (int slot = 0; slot < size && stack != null; ++slot)
				{
					if (inventory.getStackInSlot(slot) == null)
						stack = addToEmptyInventorySlot(inventory, slot, stack);
				}
			}

			if (stack == null || stack.stackSize != prevStackSize)
				inventory.markDirty();

			return stack;
		}
		return null;
	}

	public static ItemStack simulateInsertItemStackIntoInventory(IInventory inventory, ItemStack stack, int side)
	{
		if (stack != null && inventory != null)
		{
			// TODO gamerforEA code start
			if (stack.stackSize <= 0)
				return null;
			int maxStackSize = Math.min(inventory.getInventoryStackLimit(), stack.getMaxStackSize());
			// TODO gamerforEA code end

			if (inventory instanceof ISidedInventory)
			{
				ISidedInventory sidedInventory = (ISidedInventory) inventory;
				int[] slots = sidedInventory.getAccessibleSlotsFromSide(side);
				if (slots == null)
					return stack;

				for (int i = 0; i < slots.length && stack != null; ++i)
				{
					int slot = slots[i];

					// TODO gamerforEA code start
					ItemStack stackInSlot = inventory.getStackInSlot(slot);
					if (stackInSlot == null || stackInSlot.stackSize >= maxStackSize)
						continue;
					// TODO gamerforEA code end

					if (sidedInventory.canInsertItem(slot, stack, side))
					{
						// TODO gamerforEA code clear:
						// ItemStack stackInSlot = inventory.getStackInSlot(slots[i]);

						if (ItemHelper.itemsEqualWithMetadata(stack, stackInSlot, true))
							stack = simulateAddToOccupiedInventorySlot(sidedInventory, slot, stack, stackInSlot);
					}
				}

				for (int i = 0; i < slots.length && stack != null; ++i)
				{
					int slot = slots[i];
					if (inventory.getStackInSlot(slot) == null && sidedInventory.canInsertItem(slot, stack, side))
						stack = simulateAddToEmptyInventorySlot(sidedInventory, slot, stack);
				}
			}
			else
			{
				int size = inventory.getSizeInventory();

				for (int slot = 0; slot < size && stack != null; ++slot)
				{
					ItemStack stackInSlot = inventory.getStackInSlot(slot);

					// TODO gamerforEA code start
					if (stackInSlot == null || stackInSlot.stackSize >= maxStackSize)
						continue;
					// TODO gamerforEA code end

					if (ItemHelper.itemsEqualWithMetadata(stack, stackInSlot, true))
						stack = simulateAddToOccupiedInventorySlot(inventory, slot, stack, stackInSlot);
				}

				for (int slot = 0; slot < size && stack != null; ++slot)
				{
					if (inventory.getStackInSlot(slot) == null)
						stack = simulateAddToEmptyInventorySlot(inventory, slot, stack);
				}
			}

			return stack;
		}
		return null;
	}

	public static ItemStack addToEmptyInventorySlot(IInventory inventory, int slot, ItemStack stack)
	{
		if (!inventory.isItemValidForSlot(slot, stack))
			return stack;
		int maxStackSize = inventory.getInventoryStackLimit();
		inventory.setInventorySlotContents(slot, ItemHelper.cloneStack(stack, Math.min(stack.stackSize, maxStackSize)));
		return maxStackSize >= stack.stackSize ? null : stack.splitStack(stack.stackSize - maxStackSize);
	}

	public static ItemStack addToOccupiedInventorySlot(IInventory inventory, int slot, ItemStack stack)
	{
		int maxStackSize = Math.min(inventory.getInventoryStackLimit(), stack.getMaxStackSize());
		ItemStack stackInSlot = inventory.getStackInSlot(slot);
		if (stack.stackSize + stackInSlot.stackSize > maxStackSize)
		{
			int added = maxStackSize - stackInSlot.stackSize;
			stackInSlot.stackSize = maxStackSize;
			stack.stackSize -= added;
			inventory.setInventorySlotContents(slot, stackInSlot);
			return stack;
		}
		stackInSlot.stackSize += Math.min(stack.stackSize, maxStackSize);
		inventory.setInventorySlotContents(slot, stackInSlot);
		return maxStackSize >= stack.stackSize ? null : stack.splitStack(stack.stackSize - maxStackSize);
	}

	public static ItemStack addToOccupiedInventorySlot(IInventory inventory, int slot, ItemStack stack, ItemStack stackInSlot)
	{
		int maxStackSize = Math.min(inventory.getInventoryStackLimit(), stack.getMaxStackSize());
		if (stackInSlot.stackSize >= maxStackSize)
			return stack;
		if (stack.stackSize + stackInSlot.stackSize > maxStackSize)
		{
			int added = maxStackSize - stackInSlot.stackSize;
			stackInSlot.stackSize = maxStackSize;
			stack.stackSize -= added;
			inventory.setInventorySlotContents(slot, stackInSlot);
			return stack;
		}
		stackInSlot.stackSize += stack.stackSize;
		inventory.setInventorySlotContents(slot, stackInSlot);
		return maxStackSize >= stack.stackSize ? null : stack.splitStack(stack.stackSize - maxStackSize);
	}

	public static ItemStack simulateAddToEmptyInventorySlot(IInventory inv, int slot, ItemStack stack)
	{
		// TODO gamerforEA code start
		if (stack != null && stack.getItem() == null)
			return null;
		// TODO gamerforEA code end

		if (!inv.isItemValidForSlot(slot, stack))
			return stack;
		int amount = Math.min(inv.getInventoryStackLimit(), stack.getMaxStackSize());
		return amount >= stack.stackSize ? null : stack.splitStack(stack.stackSize - amount);
	}

	public static ItemStack simulateAddToOccupiedInventorySlot(IInventory var0, int var1, ItemStack var2)
	{
		int var3 = Math.min(var0.getInventoryStackLimit(), var2.getMaxStackSize());
		ItemStack var4 = var0.getStackInSlot(var1);
		if (var2.stackSize + var4.stackSize > var3)
		{
			var2.stackSize -= var3 - var4.stackSize;
			return var2;
		}
		return var3 >= var2.stackSize ? null : var2.splitStack(var2.stackSize - var3);
	}

	public static ItemStack simulateAddToOccupiedInventorySlot(IInventory inventory, int slot, ItemStack stack, ItemStack stackInSlot)
	{
		int maxStackSize = Math.min(inventory.getInventoryStackLimit(), stack.getMaxStackSize());
		if (stackInSlot.stackSize >= maxStackSize)
			return stack;

		if (stack.stackSize + stackInSlot.stackSize > maxStackSize)
		{
			stack.stackSize -= maxStackSize - stackInSlot.stackSize;
			return stack;
		}

		return maxStackSize >= stack.stackSize ? null : stack.splitStack(stack.stackSize - maxStackSize);
	}

	public static boolean mergeItemStack(List<Slot> var0, ItemStack var1, int var2, int var3, boolean var4)
	{
		return mergeItemStack(var0, var1, var2, var3, var4, true);
	}

	public static boolean mergeItemStack(List<Slot> var0, ItemStack var1, int var2, int var3, boolean var4, boolean var5)
	{
		boolean var6 = false;
		int var7 = !var4 ? var2 : var3 - 1;
		int var8 = !var4 ? 1 : -1;
		if (var1.isStackable())
			for (; var1.stackSize > 0 && (var4 ? var7 >= var2 : var7 < var3); var7 += var8)
			{
				Slot var9 = var0.get(var7);
				ItemStack var10 = var9.getStack();
				if (var10 != null)
				{
					int var11 = Math.min(var1.getMaxStackSize(), var9.getSlotStackLimit());
					int var12 = Math.min(var11, var1.stackSize);
					if (var9.isItemValid(ItemHelper.cloneStack(var1, var12)) && var10.getItem().equals(var1.getItem()) && (!var1.getHasSubtypes() || var1.getItemDamage() == var10.getItemDamage()) && ItemStack.areItemStackTagsEqual(var1, var10))
					{
						int var13 = var10.stackSize + var1.stackSize;
						if (var13 <= var11)
						{
							var1.stackSize = 0;
							var10.stackSize = var13;
							var9.putStack(var10);
							var6 = true;
						}
						else if (var10.stackSize < var11)
						{
							var1.stackSize -= var11 - var10.stackSize;
							var10.stackSize = var11;
							var9.putStack(var10);
							var6 = true;
						}
					}
				}
			}

		if (var1.stackSize > 0)
			for (var7 = !var4 ? var2 : var3 - 1; var1.stackSize > 0 && (var4 ? var7 >= var2 : var7 < var3); var7 += var8)
			{
				Slot var15 = var0.get(var7);
				ItemStack var16 = var15.getStack();
				if (var16 == null)
				{
					int var18 = Math.min(var1.getMaxStackSize(), var15.getSlotStackLimit());
					int var19 = Math.min(var18, var1.stackSize);
					if (var15.isItemValid(ItemHelper.cloneStack(var1, var19)))
					{
						var16 = var1.splitStack(var19);
						var15.putStack(var16);
						var6 = true;
					}
				}
			}

		return var6;
	}

	public static ItemStack addToInsertion(Object var0, int var1, ItemStack var2)
	{
		if (var2 == null)
			return null;
		if (var0 instanceof IInventory)
			var2 = insertItemStackIntoInventory((IInventory) var0, var2, BlockHelper.SIDE_OPPOSITE[var1]);
		else
			var2 = ((IItemDuct) var0).insertItem(ForgeDirection.VALID_DIRECTIONS[var1 ^ 1], var2);

		return var2;
	}

	public static boolean isInventory(TileEntity var0)
	{
		return var0 instanceof IInventory;
	}

	public static boolean isInsertion(Object var0)
	{
		return var0 instanceof IInventory || var0 instanceof IItemDuct;
	}
}
