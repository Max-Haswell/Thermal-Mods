package cofh.thermalexpansion.block;

import cofh.api.tileentity.ISecurable;
import cofh.core.CoFHProps;
import cofh.core.network.PacketCoFHBase;
import cofh.lib.util.helpers.*;
import cofh.thermalexpansion.ThermalExpansion;
import cofh.thermalexpansion.util.Utils;
import com.google.common.base.Strings;
import com.mojang.authlib.GameProfile;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.PreYggdrasilConverter;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;

import java.util.UUID;

public abstract class TileInventory extends TileTEBase implements IInventory, ISecurable
{
	protected GameProfile owner = CoFHProps.DEFAULT_OWNER;
	protected AccessMode access = AccessMode.PUBLIC;
	protected boolean canAccess = true;
	protected boolean inWorld = false;
	public ItemStack[] inventory = new ItemStack[0];

	public void cofh_validate()
	{
		this.inWorld = true;
	}

	public void cofh_invalidate()
	{
		this.inWorld = false;
	}

	public boolean canAccess()
	{
		return this.canAccess;
	}

	public boolean isSecured()
	{
		return !SecurityHelper.isDefaultUUID(this.owner.getId());
	}

	public boolean enableSecurity()
	{
		return true;
	}

	public boolean extractItem(int slot, int maxAmount, int side)
	{
		if (slot > this.inventory.length)
			return false;
		ItemStack stack = this.inventory[slot];
		if (stack != null)
		{
			maxAmount = Math.min(maxAmount, stack.getMaxStackSize() - stack.stackSize);
			stack = this.inventory[slot].copy();
		}

		int prevMaxAmount = maxAmount;

		TileEntity tile = BlockHelper.getAdjacentTileEntity(this, side);

		// TODO gamerforEA add condition [1]
		if (tile instanceof IInventory && Utils.isAccessibleInput(tile, side))
		{
			if (tile instanceof ISidedInventory)
			{
				ISidedInventory inv = (ISidedInventory) tile;
				int[] slots = inv.getAccessibleSlotsFromSide(BlockHelper.SIDE_OPPOSITE[side]);
				if (slots == null)
					return false;

				for (int i = 0; i < slots.length && maxAmount > 0; ++i)
				{
					ItemStack stackInSlot = inv.getStackInSlot(slots[i]);
					if (stackInSlot != null && inv.canExtractItem(slots[i], stackInSlot, side ^ 1))
						if (stack == null)
						{
							if (this.isItemValidForSlot(slot, stackInSlot))
							{
								int extracted = Math.min(maxAmount, stackInSlot.stackSize);
								stack = ItemHelper.cloneStack(stackInSlot, extracted);
								stackInSlot.stackSize -= extracted;
								if (stackInSlot.stackSize <= 0)
									inv.setInventorySlotContents(slots[i], null);
								else
									inv.setInventorySlotContents(slots[i], stackInSlot);

								maxAmount -= extracted;
							}
						}
						else if (ItemHelper.itemsEqualWithMetadata(stack, stackInSlot, true))
						{
							int extracted = Math.min(stack.getMaxStackSize() - stack.stackSize, Math.min(maxAmount, stackInSlot.stackSize));
							stack.stackSize += extracted;
							stackInSlot.stackSize -= extracted;
							if (stackInSlot.stackSize <= 0)
								inv.setInventorySlotContents(slots[i], null);
							else
								inv.setInventorySlotContents(slots[i], stackInSlot);

							maxAmount -= extracted;
						}
				}
			}
			else
			{
				IInventory inv = (IInventory) tile;

				for (int i = 0; i < inv.getSizeInventory() && maxAmount > 0; ++i)
				{
					ItemStack stackInSlot = inv.getStackInSlot(i);
					if (stackInSlot != null)
						if (stack == null)
						{
							if (this.isItemValidForSlot(slot, stackInSlot))
							{
								int extracted = Math.min(maxAmount, stackInSlot.stackSize);
								stack = ItemHelper.cloneStack(stackInSlot, extracted);
								stackInSlot.stackSize -= extracted;
								if (stackInSlot.stackSize <= 0)
									inv.setInventorySlotContents(i, null);
								else
									inv.setInventorySlotContents(i, stackInSlot);

								maxAmount -= extracted;
							}
						}
						else if (ItemHelper.itemsEqualWithMetadata(stack, stackInSlot, true))
						{
							int extracted = Math.min(stack.getMaxStackSize() - stack.stackSize, Math.min(maxAmount, stackInSlot.stackSize));
							stack.stackSize += extracted;
							stackInSlot.stackSize -= extracted;
							if (stackInSlot.stackSize <= 0)
								inv.setInventorySlotContents(i, null);
							else
								inv.setInventorySlotContents(i, stackInSlot);

							maxAmount -= extracted;
						}
				}
			}

			if (prevMaxAmount != maxAmount)
			{
				this.inventory[slot] = stack;
				tile.markDirty();
				return true;
			}
		}

		return false;
	}

	public boolean transferItem(int var1, int var2, int var3)
	{
		if (this.inventory[var1] != null && var1 <= this.inventory.length)
		{
			ItemStack var4 = this.inventory[var1].copy();
			var2 = Math.min(var2, var4.stackSize);
			var4.stackSize = var2;
			int var5 = 0;
			TileEntity var6 = BlockHelper.getAdjacentTileEntity(this, var3);
			if (Utils.isAccessibleOutput(var6, var3))
			{
				var5 = Utils.addToInsertion(var6, var3, var4);
				if (var5 >= var2)
					return false;
				this.inventory[var1].stackSize -= var2 - var5;
				if (this.inventory[var1].stackSize <= 0)
					this.inventory[var1] = null;

				return true;
			}
			var5 = 0;
			if (Utils.isPipeTile(var6))
			{
				var5 = Utils.addToPipeTile(var6, var3, var4);
				if (var5 <= 0)
					return false;
				this.inventory[var1].stackSize -= var5;
				if (this.inventory[var1].stackSize <= 0)
					this.inventory[var1] = null;

				return true;
			}
			return false;
		}
		return false;
	}

	@Override
	public int getInvSlotCount()
	{
		return this.inventory.length;
	}

	@Override
	public boolean hasGui()
	{
		return true;
	}

	@Override
	public boolean openGui(EntityPlayer var1)
	{
		if (this.canPlayerAccess(var1))
		{
			if (this.hasGui())
				var1.openGui(ThermalExpansion.instance, 0, this.worldObj, this.xCoord, this.yCoord, this.zCoord);

			return this.hasGui();
		}
		if (ServerHelper.isServerWorld(this.worldObj))
			var1.addChatMessage(new ChatComponentTranslation("chat.cofh.secure", this.getOwnerName()));

		return false;
	}

	@Override
	public void receiveGuiNetworkData(int var1, int var2)
	{
		this.canAccess = var2 != 0;

	}

	@Override
	public void sendGuiNetworkData(Container var1, ICrafting var2)
	{
		super.sendGuiNetworkData(var1, var2);
		var2.sendProgressBarUpdate(var1, 0, this.canPlayerAccess((EntityPlayer) var2) ? 1 : 0);
	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		super.readFromNBT(var1);
		this.owner = CoFHProps.DEFAULT_OWNER;
		this.access = AccessMode.values()[var1.getByte("Access")];
		String var2 = var1.getString("OwnerUUID");
		String var3 = var1.getString("Owner");
		if (!Strings.isNullOrEmpty(var2))
			this.setOwner(new GameProfile(UUID.fromString(var2), var3));
		else
			this.setOwnerName(var3);

		if (!this.enableSecurity())
			this.access = AccessMode.PUBLIC;

		this.readInventoryFromNBT(var1);
	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
		var1.setByte("Access", (byte) this.access.ordinal());
		var1.setString("OwnerUUID", this.owner.getId().toString());
		var1.setString("Owner", this.owner.getName());
		this.writeInventoryToNBT(var1);
	}

	public void readInventoryFromNBT(NBTTagCompound var1)
	{
		NBTTagList var2 = var1.getTagList("Inventory", 10);
		this.inventory = new ItemStack[this.inventory.length];

		for (int var3 = 0; var3 < var2.tagCount(); ++var3)
		{
			NBTTagCompound var4 = var2.getCompoundTagAt(var3);
			int var5 = var4.getInteger("Slot");
			if (var5 >= 0 && var5 < this.inventory.length)
				this.inventory[var5] = ItemStack.loadItemStackFromNBT(var4);
		}

	}

	public void writeInventoryToNBT(NBTTagCompound var1)
	{
		if (this.inventory.length > 0)
		{
			NBTTagList var2 = new NBTTagList();

			for (int var3 = 0; var3 < this.inventory.length; ++var3)
			{
				if (this.inventory[var3] != null)
				{
					NBTTagCompound var4 = new NBTTagCompound();
					var4.setInteger("Slot", var3);
					this.inventory[var3].writeToNBT(var4);
					var2.appendTag(var4);
				}
			}

			if (var2.tagCount() > 0)
				var1.setTag("Inventory", var2);

		}
	}

	@Override
	public PacketCoFHBase getPacket()
	{
		PacketCoFHBase var1 = super.getPacket();
		var1.addByte((byte) this.access.ordinal());
		var1.addUUID(this.owner.getId());
		var1.addString(this.owner.getName());
		return var1;
	}

	@Override
	public void handleTilePacket(PacketCoFHBase packet, boolean isServer)
	{
		super.handleTilePacket(packet, isServer);
		this.access = AccessMode.values()[packet.getByte()];
		if (!isServer)
		{
			this.owner = CoFHProps.DEFAULT_OWNER;
			this.setOwner(new GameProfile(packet.getUUID(), packet.getString()));
		}
		else
		{
			packet.getUUID();
			packet.getString();
		}

	}

	@Override
	public int getSizeInventory()
	{
		return this.inventory.length;
	}

	@Override
	public ItemStack getStackInSlot(int var1)
	{
		return this.inventory[var1];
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

		return var3;
	}

	@Override
	public ItemStack getStackInSlotOnClosing(int var1)
	{
		if (this.inventory[var1] == null)
			return null;
		ItemStack var2 = this.inventory[var1];
		this.inventory[var1] = null;
		return var2;
	}

	@Override
	public void setInventorySlotContents(int var1, ItemStack var2)
	{
		this.inventory[var1] = var2;
		if (var2 != null && var2.stackSize > this.getInventoryStackLimit())
			var2.stackSize = this.getInventoryStackLimit();

		if (this.inWorld)
			this.markChunkDirty();

	}

	@Override
	public String getInventoryName()
	{
		return this.tileName.isEmpty() ? this.getName() : this.tileName;
	}

	@Override
	public boolean hasCustomInventoryName()
	{
		return !this.tileName.isEmpty();
	}

	@Override
	public int getInventoryStackLimit()
	{
		return 64;
	}

	@Override
	public boolean isUseableByPlayer(EntityPlayer var1)
	{
		return this.isUseable(var1);
	}

	@Override
	public void openInventory()
	{
	}

	@Override
	public void closeInventory()
	{
	}

	@Override
	public boolean isItemValidForSlot(int var1, ItemStack var2)
	{
		return true;
	}

	@Override
	public boolean setAccess(AccessMode var1)
	{
		this.access = var1;
		this.sendUpdatePacket(Side.SERVER);
		return true;
	}

	@Override
	public AccessMode getAccess()
	{
		return this.access;
	}

	@Override
	public boolean setOwnerName(String var1)
	{
		if (MinecraftServer.getServer() == null)
			return false;
		if (!Strings.isNullOrEmpty(var1) && !CoFHProps.DEFAULT_OWNER.getName().equalsIgnoreCase(var1))
		{
			String var2 = PreYggdrasilConverter.func_152719_a(var1);
			return !Strings.isNullOrEmpty(var2) && this.setOwner(new GameProfile(UUID.fromString(var2), var1));
		}
		return false;
	}

	@Override
	public boolean setOwner(GameProfile var1)
	{
		if (SecurityHelper.isDefaultUUID(this.owner.getId()))
		{
			this.owner = var1;
			if (!SecurityHelper.isDefaultUUID(this.owner.getId()))
			{
				if (MinecraftServer.getServer() != null)
					new Thread("CoFH User Loader")
					{
						@Override
						public void run()
						{
							TileInventory.this.owner = SecurityHelper.getProfile(TileInventory.this.owner.getId(), TileInventory.this.owner.getName());
						}
					}.start();

				if (this.inWorld)
					this.markChunkDirty();

				return true;
			}
		}

		return false;
	}

	@Override
	public GameProfile getOwner()
	{
		return this.owner;
	}

	@Override
	public String getOwnerName()
	{
		String var1 = this.owner.getName();
		return var1 == null ? StringHelper.localize("info.cofh.anotherplayer") : var1;
	}
}
