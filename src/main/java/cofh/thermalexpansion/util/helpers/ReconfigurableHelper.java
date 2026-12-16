package cofh.thermalexpansion.util.helpers;

import cofh.thermalexpansion.block.TileReconfigurable;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.Constants.NBT;

public class ReconfigurableHelper
{
	public static final byte DEFAULT_FACING = 3;
	public static final byte[] DEFAULT_SIDES = { (byte) 0, (byte) 0, (byte) 0, (byte) 0, (byte) 0, (byte) 0 };

	public static NBTTagCompound setItemStackTagReconfig(NBTTagCompound var0, TileReconfigurable var1)
	{
		if (var1 == null)
			return null;
		else
		{
			if (var0 == null)
				var0 = new NBTTagCompound();

			var0.setByte("Facing", (byte) var1.getFacing());
			var0.setByteArray("SideCache", var1.sideCache);
			return var0;
		}
	}

	public static byte getFacingFromNBT(NBTTagCompound var0)
	{
		return !var0.hasKey("Facing") ? 3 : var0.getByte("Facing");
	}

	public static byte[] getSideCacheFromNBT(NBTTagCompound var0, byte[] var1)
	{
		if (var0 == null)
			return var1.clone();
		else
		{
			// TODO gamerforEA code start
			if (!var0.hasKey("SideCache", NBT.TAG_BYTE_ARRAY))
				return var1.clone();
			// TODO gamerforEA code end

			byte[] var2 = var0.getByteArray("SideCache");
			return var2.length < 6 ? var1.clone() : var2;
		}
	}

	public static boolean hasReconfigInfo(ItemStack var0)
	{
		return var0.stackTagCompound != null && var0.stackTagCompound.hasKey("Facing") && var0.stackTagCompound.hasKey("SideCache");
	}

	public static boolean setFacing(ItemStack var0, int var1)
	{
		if (var1 >= 0 && var1 <= 5)
		{
			if (var0.stackTagCompound == null)
				var0.setTagCompound(new NBTTagCompound());

			var0.stackTagCompound.setByte("Facing", (byte) var1);
			return true;
		}
		else
			return false;
	}

	public static boolean setSideCache(ItemStack var0, byte[] var1)
	{
		if (var1.length < 6)
			return false;
		else
		{
			if (var0.stackTagCompound == null)
				var0.setTagCompound(new NBTTagCompound());

			var0.stackTagCompound.setByteArray("SideCache", var1);
			return true;
		}
	}

	public static byte getFacing(ItemStack var0)
	{
		return var0.stackTagCompound != null && var0.stackTagCompound.hasKey("Facing") ? var0.stackTagCompound.getByte("Facing") : 3;
	}

	public static byte[] getSideCache(ItemStack var0)
	{
		if (var0.stackTagCompound == null)
			return DEFAULT_SIDES.clone();
		else
		{
			// TODO gamerforEA code start
			if (!var0.stackTagCompound.hasKey("SideCache", NBT.TAG_BYTE_ARRAY))
				return DEFAULT_SIDES.clone();
			// TODO gamerforEA code end

			byte[] var1 = var0.stackTagCompound.getByteArray("SideCache");
			return var1.length < 6 ? DEFAULT_SIDES.clone() : var1;
		}
	}

	public static byte[] getSideCache(ItemStack var0, byte[] var1)
	{
		if (var0.stackTagCompound == null)
			return var1.clone();
		else
		{
			// TODO gamerforEA code start
			if (!var0.stackTagCompound.hasKey("SideCache", NBT.TAG_BYTE_ARRAY))
				return var1.clone();
			// TODO gamerforEA code end

			byte[] var2 = var0.stackTagCompound.getByteArray("SideCache");
			return var2.length < 6 ? var1.clone() : var2;
		}
	}
}
