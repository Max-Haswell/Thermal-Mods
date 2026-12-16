package cofh.thermalexpansion.block.cache;

import cofh.api.inventory.IInventoryRetainer;
import cofh.api.tileentity.ITileInfo;
import cofh.core.network.PacketCoFHBase;
import cofh.core.render.IconRegistry;
import cofh.lib.util.helpers.ItemHelper;
import cofh.lib.util.helpers.MathHelper;
import cofh.lib.util.helpers.StringHelper;
import cofh.thermalexpansion.ThermalExpansion;
import cofh.thermalexpansion.block.TileReconfigurable;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.IIcon;
import net.minecraftforge.common.util.ForgeDirection;
import powercrystals.minefactoryreloaded.api.IDeepStorageUnit;

import java.util.List;

public class TileCache extends TileReconfigurable
		implements IDeepStorageUnit, ISidedInventory, IInventoryRetainer, ITileInfo
{
	public static int[] CAPACITY = { Integer.MAX_VALUE, 10000, '鱀', 160000, 640000 };
	public static final int[] SLOTS = { 0, 1 };
	public static final byte[] DEFAULT_SIDES = { (byte) 1, (byte) 0, (byte) 0, (byte) 0, (byte) 0, (byte) 0 };
	int meterTracker;
	int compareTracker;
	public byte type = 1;
	public boolean locked;
	public int maxCacheStackSize;
	public ItemStack storedStack;

	public static void initialize()
	{
		GameRegistry.registerTileEntity(TileCache.class, "thermalexpansion.Cache");
	}

	public TileCache()
	{
		this.inventory = new ItemStack[2];
	}

	public TileCache(int var1)
	{
		this.type = (byte) var1;
		this.inventory = new ItemStack[2];
		this.maxCacheStackSize = CAPACITY[this.type] - 128;
	}

	@Override
	public String getName()
	{
		return "tile.thermalexpansion.cache." + BlockCache.NAMES[this.getType()] + ".name";
	}

	@Override
	public int getType()
	{
		return this.type;
	}

	@Override
	public int getComparatorInput(int var1)
	{
		return this.compareTracker;
	}

	public int getScaledItemsStored(int var1)
	{
		return MathHelper.round((long) this.getStoredCount() * (long) var1 / CAPACITY[this.type]);
	}

	@Override
	public boolean canUpdate()
	{
		return false;
	}

	public boolean toggleLock()
	{
		this.locked = !this.locked;
		if (this.getStoredCount() <= 0 && !this.locked)
			this.clearInventory();

		this.sendUpdatePacket(Side.CLIENT);
		return this.locked;
	}

	protected void balanceStacks()
	{
		this.inventory[0] = null;
		this.inventory[1] = ItemHelper.cloneStack(this.storedStack, Math.min(this.storedStack.getMaxStackSize(), this.storedStack.stackSize));
		this.storedStack.stackSize -= this.inventory[1].stackSize;
		if (this.storedStack.stackSize > this.maxCacheStackSize)
		{
			this.inventory[0] = ItemHelper.cloneStack(this.storedStack, this.storedStack.stackSize - this.maxCacheStackSize);
			this.storedStack.stackSize = this.maxCacheStackSize;
		}

	}

	protected void clearInventory()
	{
		if (!this.locked)
		{
			this.storedStack = null;
			this.sendUpdatePacket(Side.CLIENT);
		}
		else if (this.storedStack != null)
			this.storedStack.stackSize = 0;

		this.inventory[0] = null;
		this.inventory[1] = null;
	}

	protected void updateTrackers()
	{
		int var1 = this.getScaledItemsStored(14) + (this.getStoredCount() > 0 ? 1 : 0);
		if (this.compareTracker != var1)
		{
			this.compareTracker = var1;
			this.callNeighborTileChange();
		}

		var1 = Math.min(8, this.getScaledItemsStored(9));
		if (this.meterTracker != var1)
		{
			this.meterTracker = var1;
			this.sendUpdatePacket(Side.CLIENT);
		}

	}

	@Override
	public boolean hasGui()
	{
		return false;
	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		this.type = var1.getByte("Type");
		this.facing = var1.getByte("Facing");
		this.locked = var1.getBoolean("LockItem");
		if (var1.hasKey("Item"))
		{
			this.storedStack = ItemHelper.readItemStackFromNBT(var1.getCompoundTag("Item"));
			this.maxCacheStackSize = CAPACITY[this.type] - this.storedStack.getMaxStackSize() * 2;
		}
		else
			this.maxCacheStackSize = CAPACITY[this.type] - 128;

		super.readFromNBT(var1);
	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
		var1.setByte("Type", this.type);
		var1.setByte("Facing", this.facing);
		var1.setBoolean("LockItem", this.locked);
		if (this.storedStack != null)
			var1.setTag("Item", ItemHelper.writeItemStackToNBT(this.storedStack, new NBTTagCompound()));

	}

	@Override
	public PacketCoFHBase getPacket()
	{
		PacketCoFHBase var1 = super.getPacket();
		var1.addBool(this.locked);
		var1.addItemStack(this.storedStack);
		if (this.storedStack != null)
			var1.addInt(this.getStoredCount());

		return var1;
	}

	@Override
	public void handleTilePacket(PacketCoFHBase packet, boolean isServer)
	{
		super.handleTilePacket(packet, isServer);
		this.locked = packet.getBool();

		// TODO gamerforEA code start
		if (isServer)
		{
			if (packet.getItemStack() != null)
				packet.getInt();
			return;
		}
		// TODO gamerforEA code end

		this.storedStack = packet.getItemStack();
		if (this.storedStack != null)
		{
			this.storedStack.stackSize = packet.getInt();
			this.inventory[1] = null;
			this.balanceStacks();
		}
		else
		{
			this.storedStack = null;
			this.inventory[0] = null;
			this.inventory[1] = null;
		}

	}

	@Override
	public ItemStack getStoredItemType()
	{
		return ItemHelper.cloneStack(this.storedStack, this.getStoredCount());
	}

	@Override
	public void setStoredItemCount(int var1)
	{
		if (this.storedStack != null)
		{
			this.storedStack.stackSize = Math.min(var1, this.getMaxStoredCount());
			if (var1 > 0)
				this.balanceStacks();
			else
				this.clearInventory();

			this.updateTrackers();
			this.markDirty();
		}
	}

	@Override
	public void setStoredItemType(ItemStack var1, int var2)
	{
		if (var1 == null)
			this.clearInventory();
		else
		{
			this.storedStack = ItemHelper.cloneStack(var1, Math.min(var2, this.getMaxStoredCount()));
			this.maxCacheStackSize = CAPACITY[this.type] - this.storedStack.getMaxStackSize() * 2;
			this.balanceStacks();
		}

		this.updateTrackers();
		this.sendUpdatePacket(Side.CLIENT);
		this.markDirty();
	}

	@Override
	public int getMaxStoredCount()
	{
		return CAPACITY[this.type];
	}

	@Override
	public ItemStack decrStackSize(int var1, int var2)
	{
		if (this.inventory[var1] == null)
			return null;
		if (this.inventory[var1].stackSize <= var2)
			var2 = this.inventory[var1].stackSize;

		ItemStack var3 = this.inventory[var1].splitStack(var2);
		if (this.inventory[var1].stackSize <= 0)
			this.inventory[var1] = null;

		this.storedStack.stackSize += (this.inventory[0] == null ? 0 : this.inventory[0].stackSize) + (this.inventory[1] == null ? 0 : this.inventory[1].stackSize);
		if (this.storedStack.stackSize > 0)
			this.balanceStacks();
		else
			this.clearInventory();

		this.updateTrackers();
		this.markDirty();
		return var3;
	}

	@Override
	public void setInventorySlotContents(int var1, ItemStack var2)
	{
		this.inventory[var1] = var2;
		boolean var3 = this.storedStack == null;
		if (var1 == 0)
		{
			if (this.inventory[0] == null)
				return;

			if (this.storedStack == null)
			{
				this.storedStack = this.inventory[0].copy();
				this.inventory[0] = null;
				this.maxCacheStackSize = CAPACITY[this.type] - this.storedStack.getMaxStackSize() * 2;
			}
			else
				this.storedStack.stackSize += this.inventory[0].stackSize + (this.inventory[1] == null ? 0 : this.inventory[1].stackSize);

			this.balanceStacks();
		}
		else
		{
			if (this.storedStack == null)
			{
				if (this.inventory[1] == null)
					return;

				this.storedStack = this.inventory[1].copy();
				this.storedStack.stackSize = 0;
				this.maxCacheStackSize = CAPACITY[this.type] - this.storedStack.getMaxStackSize() * 2;
			}

			this.storedStack.stackSize += (this.inventory[0] == null ? 0 : this.inventory[0].stackSize) + (this.inventory[1] == null ? 0 : this.inventory[1].stackSize);
			if (this.storedStack.stackSize > 0)
				this.balanceStacks();
			else
				this.clearInventory();
		}

		this.updateTrackers();
		if (var3 != (this.storedStack == null))
			this.sendUpdatePacket(Side.CLIENT);

		if (this.inWorld)
			this.markChunkDirty();

	}

	@Override
	public boolean isItemValidForSlot(int var1, ItemStack var2)
	{
		return var1 == 0 && (this.storedStack == null || ItemHelper.itemsIdentical(var2, this.storedStack));
	}

	@Override
	public int getNumConfig(int var1)
	{
		return 1;
	}

	@Override
	public int[] getAccessibleSlotsFromSide(int var1)
	{
		return SLOTS;
	}

	@Override
	public boolean canInsertItem(int var1, ItemStack var2, int var3)
	{
		return var1 == 0 && (this.storedStack == null || ItemHelper.itemsIdentical(var2, this.storedStack));
	}

	@Override
	public boolean canExtractItem(int var1, ItemStack var2, int var3)
	{
		return var1 == 1;
	}

	@Override
	public IIcon getTexture(int var1, int var2)
	{
		return var2 == 1 ? var1 != this.facing ? IconRegistry.getIcon("CacheBlank") : IconRegistry.getIcon("CacheMeter", Math.min(8, this.getScaledItemsStored(9))) : var1 == 0 ? IconRegistry.getIcon("CacheBottom", this.type) : var1 == 1 ? IconRegistry.getIcon("CacheTop", this.type) : var1 != this.facing ? IconRegistry.getIcon("CacheSide", this.type) : IconRegistry.getIcon("CacheFace", this.type);
	}

	@Override
	public void getTileInfo(List<IChatComponent> var1, ForgeDirection var2, EntityPlayer var3, boolean var4)
	{
		if (!var4)
		{
			if (this.storedStack != null)
			{
				var1.add(new ChatComponentText(StringHelper.localize("info.cofh.item") + ": " + StringHelper.getItemName(this.storedStack)));
				var1.add(new ChatComponentText(StringHelper.localize("info.cofh.amount") + ": " + this.getStoredCount() + " / " + CAPACITY[this.type]));
			}
			else
				var1.add(new ChatComponentText(StringHelper.localize("info.cofh.item") + ": " + StringHelper.localize("info.cofh.empty")));

			var1.add(new ChatComponentText(this.locked ? StringHelper.localize("info.cofh.locked") : StringHelper.localize("info.cofh.unlocked")));
		}
	}

	public int getStoredCount()
	{
		return this.storedStack == null ? 0 : this.storedStack.stackSize + (this.inventory[0] == null ? 0 : this.inventory[0].stackSize) + (this.inventory[1] == null ? 0 : this.inventory[1].stackSize);
	}

	public ItemStack insertItem(ForgeDirection direction, ItemStack stack, boolean simulate)
	{
		if (stack == null)
			return null;

		// TODO gamerforEA code start
		if (stack.stackSize <= 0)
			return null;
		// TODO gamerforEA code end

		if (this.storedStack == null)
		{
			if (!simulate)
				this.setStoredItemType(stack, stack.stackSize);
			return null;
		}

		if (this.getStoredCount() == CAPACITY[this.type])
			return stack;

		if (ItemHelper.itemsIdentical(stack, this.storedStack))
		{
			if (this.getStoredCount() + stack.stackSize > CAPACITY[this.type])
			{
				// TODO gamerforEA code replace, old code:
				// ItemStack resultStack = ItemHelper.cloneStack(stack, CAPACITY[this.type] - this.getStoredCount());
				ItemStack resultStack = ItemHelper.cloneStack(stack, this.getStoredCount() + stack.stackSize - CAPACITY[this.type]);
				// TODO gamerforEA code end

				if (!simulate)
					this.setStoredItemCount(CAPACITY[this.type]);

				return resultStack;
			}

			if (!simulate)
				this.setStoredItemCount(this.getStoredCount() + stack.stackSize);

			return null;
		}

		return stack;
	}

	public ItemStack extractItem(ForgeDirection direction, int amount, boolean simulate)
	{
		if (this.storedStack == null)
			return null;

		// TODO gamerforEA code start
		if (amount <= 0)
			return null;
		// TODO gamerforEA code end

		ItemStack stack = ItemHelper.cloneStack(this.storedStack, Math.min(this.getStoredCount(), Math.min(amount, this.storedStack.getMaxStackSize())));

		// TODO gamerforEA code start
		if (stack.stackSize <= 0)
			return null;
		// TODO gamerforEA code end

		if (!simulate)
			this.setStoredItemCount(this.getStoredCount() - stack.stackSize);
		return stack;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public boolean shouldRenderInPass(int var1)
	{
		return var1 == 0 && this.storedStack != null;
	}

	static
	{
		String var0 = "Cache.";
		CAPACITY[4] = MathHelper.clamp(ThermalExpansion.config.get(var0 + StringHelper.titleCase(BlockCache.NAMES[4]), "Capacity", CAPACITY[4]), CAPACITY[4] / 8, 1000000000);
		CAPACITY[3] = MathHelper.clamp(ThermalExpansion.config.get(var0 + StringHelper.titleCase(BlockCache.NAMES[3]), "Capacity", CAPACITY[3]), CAPACITY[3] / 8, CAPACITY[4]);
		CAPACITY[2] = MathHelper.clamp(ThermalExpansion.config.get(var0 + StringHelper.titleCase(BlockCache.NAMES[2]), "Capacity", CAPACITY[2]), CAPACITY[2] / 8, CAPACITY[3]);
		CAPACITY[1] = MathHelper.clamp(ThermalExpansion.config.get(var0 + StringHelper.titleCase(BlockCache.NAMES[1]), "Capacity", CAPACITY[1]), CAPACITY[1] / 8, CAPACITY[2]);
	}
}
