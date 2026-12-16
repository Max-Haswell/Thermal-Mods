package cofh.thermalexpansion.util;

import buildcraft.api.tools.IToolWrench;
import buildcraft.api.transport.IPipeTile;
import cofh.api.item.IAugmentItem;
import cofh.api.item.IToolHammer;
import cofh.api.transport.IItemDuct;
import cofh.lib.util.helpers.BlockHelper;
import cofh.lib.util.helpers.InventoryHelper;
import com.gamerforea.eventhelper.util.EventUtils;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

public class Utils
{
	private static boolean bcWrenchExists = false;
	private static boolean bcPipeExists = false;

	public static boolean isAugmentItem(ItemStack var0)
	{
		return var0 != null && var0.getItem() instanceof IAugmentItem;
	}

	public static int addToAdjacentInsertion(TileEntity var0, int var1, ItemStack var2)
	{
		return addToAdjacentInsertion(var0.xCoord, var0.yCoord, var0.zCoord, var0.getWorldObj(), var1, var2);
	}

	public static int addToAdjacentInsertion(int var0, int var1, int var2, World var3, int var4, ItemStack var5)
	{
		TileEntity var6 = BlockHelper.getAdjacentTileEntity(var3, var0, var1, var2, var4);
		if (!InventoryHelper.isInsertion(var6))
			return var5.stackSize;
		var5 = InventoryHelper.addToInsertion(var6, var4, var5);
		return var5 == null ? 0 : var5.stackSize;
	}

	public static int addToInsertion(TileEntity var0, int var1, ItemStack var2)
	{
		if (!InventoryHelper.isInsertion(var0))
			return var2.stackSize;
		var2 = InventoryHelper.addToInsertion(var0, var1, var2);
		return var2 == null ? 0 : var2.stackSize;
	}

	public static int addToInsertion(int var0, int var1, int var2, World var3, int var4, ItemStack var5)
	{
		TileEntity var6 = var3.getTileEntity(var0, var1, var2);
		if (!InventoryHelper.isInsertion(var6))
			return var5.stackSize;
		var5 = InventoryHelper.addToInsertion(var6, var4, var5);
		return var5 == null ? 0 : var5.stackSize;
	}

	public static int addToInsertion(IInventory var0, int var1, ItemStack var2)
	{
		if (!InventoryHelper.isInsertion(var0))
			return var2.stackSize;
		var2 = InventoryHelper.addToInsertion(var0, var1, var2);
		return var2 == null ? 0 : var2.stackSize;
	}

	public static int canAddToInventory(int var0, int var1, int var2, World var3, int var4, ItemStack var5)
	{
		TileEntity var6 = var3.getTileEntity(var0, var1, var2);
		if (!InventoryHelper.isInventory(var6))
			return var5.stackSize;
		var5 = InventoryHelper.simulateInsertItemStackIntoInventory((IInventory) var6, var5, var4 ^ 1);
		return var5 == null ? 0 : var5.stackSize;
	}

	public static int addToPipeTile(TileEntity var0, int var1, ItemStack var2)
	{
		return bcPipeExists ? addToPipeTile_do(var0, var1, var2) : 0;
	}

	private static int addToPipeTile_do(TileEntity var0, int var1, ItemStack var2)
	{
		if (var0 instanceof IPipeTile)
			return ((IPipeTile) var0).injectItem(var2, true, ForgeDirection.VALID_DIRECTIONS[var1 ^ 1]);
		return 0;
	}

	public static boolean isAdjacentInput(TileEntity var0, int var1)
	{
		return isAdjacentInput(var0.xCoord, var0.yCoord, var0.zCoord, var0.getWorldObj(), var1);
	}

	public static boolean isAdjacentInput(int var0, int var1, int var2, World var3, int var4)
	{
		TileEntity var5 = BlockHelper.getAdjacentTileEntity(var3, var0, var1, var2, var4);
		return isAccessibleInput(var5, var4);
	}

	public static boolean isAdjacentOutput(TileEntity var0, int var1)
	{
		return isAdjacentOutput(var0.xCoord, var0.yCoord, var0.zCoord, var0.getWorldObj(), var1);
	}

	public static boolean isAdjacentOutput(int var0, int var1, int var2, World var3, int var4)
	{
		TileEntity var5 = BlockHelper.getAdjacentTileEntity(var3, var0, var1, var2, var4);
		return isAccessibleOutput(var5, var4);
	}

	public static boolean isAccessibleInput(TileEntity tile, int side)
	{
		return (!(tile instanceof ISidedInventory) || ((ISidedInventory) tile).getAccessibleSlotsFromSide(BlockHelper.SIDE_OPPOSITE[side]).length > 0) && tile instanceof IInventory && ((IInventory) tile).getSizeInventory() > 0;
	}

	public static boolean isAccessibleOutput(TileEntity var0, int var1)
	{
		return (!(var0 instanceof ISidedInventory) || ((ISidedInventory) var0).getAccessibleSlotsFromSide(BlockHelper.SIDE_OPPOSITE[var1]).length > 0) && (var0 instanceof IInventory && ((IInventory) var0).getSizeInventory() > 0 || var0 instanceof IItemDuct);
	}

	public static boolean isHoldingBlock(EntityPlayer var0)
	{
		Item var1 = var0.getCurrentEquippedItem() != null ? var0.getCurrentEquippedItem().getItem() : null;
		return var1 instanceof ItemBlock;
	}

	public static boolean isHoldingUsableWrench(EntityPlayer var0, int var1, int var2, int var3)
	{
		// TODO gamerforEA code start
		if (EventUtils.cantBreak(var0, var1, var2, var3))
			return false;
		// TODO gamerforEA code end

		Item var4 = var0.getCurrentEquippedItem() != null ? var0.getCurrentEquippedItem().getItem() : null;
		return var4 instanceof IToolHammer ? ((IToolHammer) var4).isUsable(var0.getCurrentEquippedItem(), var0, var1, var2, var3) : bcWrenchExists && canHandleBCWrench(var4, var0, var1, var2, var3);
	}

	public static void usedWrench(EntityPlayer var0, int var1, int var2, int var3)
	{
		Item var4 = var0.getCurrentEquippedItem() != null ? var0.getCurrentEquippedItem().getItem() : null;
		if (var4 instanceof IToolHammer)
			((IToolHammer) var4).toolUsed(var0.getCurrentEquippedItem(), var0, var1, var2, var3);
		else if (bcWrenchExists)
			bcWrenchUsed(var4, var0, var1, var2, var3);

	}

	private static boolean canHandleBCWrench(Item var0, EntityPlayer var1, int var2, int var3, int var4)
	{
		return var0 instanceof IToolWrench && ((IToolWrench) var0).canWrench(var1, var2, var3, var4);
	}

	private static void bcWrenchUsed(Item var0, EntityPlayer var1, int var2, int var3, int var4)
	{
		if (var0 instanceof IToolWrench)
			((IToolWrench) var0).wrenchUsed(var1, var2, var3, var4);

	}

	public static boolean isPipeTile(TileEntity var0)
	{
		return bcPipeExists && isPipeTile_do(var0);
	}

	private static boolean isPipeTile_do(TileEntity var0)
	{
		return var0 instanceof IPipeTile;
	}

	static
	{
		try
		{
			Class.forName("buildcraft.api.tools.IToolWrench");
			bcWrenchExists = true;
		}
		catch (Throwable ignored)
		{
		}

		try
		{
			Class.forName("buildcraft.api.transport.IPipeTile");
			bcPipeExists = true;
		}
		catch (Throwable ignored)
		{
		}

	}
}
