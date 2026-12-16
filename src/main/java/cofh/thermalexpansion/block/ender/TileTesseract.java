package cofh.thermalexpansion.block.ender;

import cofh.api.energy.IEnergyHandler;
import cofh.api.energy.IEnergyReceiver;
import cofh.api.inventory.IInventoryConnection;
import cofh.api.transport.IEnderEnergyHandler;
import cofh.api.transport.IEnderFluidHandler;
import cofh.api.transport.IEnderItemHandler;
import cofh.core.CoFHProps;
import cofh.core.RegistryEnderAttuned;
import cofh.core.network.PacketCoFHBase;
import cofh.core.network.PacketHandler;
import cofh.core.network.PacketTileInfo;
import cofh.core.util.CoreUtils;
import cofh.lib.util.helpers.*;
import cofh.thermalexpansion.ThermalExpansion;
import cofh.thermalexpansion.block.TileRSControl;
import cofh.thermalexpansion.gui.client.ender.GuiTesseract;
import cofh.thermalexpansion.gui.container.ContainerTEBase;
import cofh.thermalexpansion.util.Utils;
import com.gamerforea.cofh.EventConfig;
import com.gamerforea.cofh.ModUtils;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import java.util.*;

public class TileTesseract extends TileRSControl
		implements IEnergyHandler, IEnderEnergyHandler, IEnderFluidHandler, IEnderItemHandler, IFluidHandler,
		IInventoryConnection, ISidedInventory
{
	// TODO gamerforEA code start
	private static final ThreadLocal<Set<TileTesseract>> TESSERACT_CALL_STACK = ThreadLocal.withInitial(() -> Collections.newSetFromMap(new IdentityHashMap<>()));
	// TODO gamerforEA code end

	protected static final int[] SLOTS = { 0 };
	private boolean isSendingEnergy = false;
	private boolean isSendingFluid = false;
	private boolean isSendingItems = false;
	int itemTrackerAdjacent;
	int itemTrackerRemote;
	int fluidTrackerAdjacent;
	int fluidTrackerRemote;
	int energyTrackerAdjacent;
	int energyTrackerRemote;
	boolean cached = false;
	IEnergyReceiver[] adjacentEnergyReceivers = new IEnergyReceiver[6];
	IFluidHandler[] adjacentFluidHandlers = new IFluidHandler[6];
	public int frequency = -1;
	public byte modeItem = (byte) TileTesseract.TransferMode.RECV.ordinal();
	public byte modeFluid = (byte) TileTesseract.TransferMode.RECV.ordinal();
	public byte modeEnergy = (byte) TileTesseract.TransferMode.RECV.ordinal();

	public static void initialize()
	{
		GameRegistry.registerTileEntity(TileTesseract.class, "thermalexpansion.Tesseract");
	}

	public TileTesseract()
	{
		this.inventory = new ItemStack[1];
	}

	@Override
	public String getName()
	{
		return "tile.thermalexpansion.ender.tesseract.name";
	}

	@Override
	public int getType()
	{
		return 0;
	}

	@Override
	public boolean sendRedstoneUpdates()
	{
		return true;
	}

	@Override
	public boolean shouldRenderInPass(int var1)
	{
		return var1 == 0;
	}

	@Override
	public void blockBroken()
	{
		this.removeFromRegistry();
	}

	@Override
	public void onChunkUnload()
	{
		this.removeFromRegistry();
	}

	@Override
	public void onNeighborBlockChange()
	{
		super.onNeighborBlockChange();
		this.updateAdjacentHandlers();
	}

	@Override
	public void onNeighborTileChange(int neighborX, int neighborY, int neighborZ)
	{
		super.onNeighborTileChange(neighborX, neighborY, neighborZ);
		this.updateAdjacentHandler(neighborX, neighborY, neighborZ);
	}

	@Override
	public void invalidate()
	{
		super.invalidate();
		this.blockBroken();
	}

	@Override
	public void validate()
	{
		super.validate();
		if (this.frequency != -1)
			this.addToRegistry();

	}

	@Override
	public void updateEntity()
	{
		if (!ServerHelper.isClientWorld(this.worldObj))
		{
			if (!this.cached)
				this.updateAdjacentHandlers();

			if (this.timeCheck() && this.inventory[0] != null)
			{
				this.sendItem(this.inventory[0]);
				if (this.inventory[0].stackSize <= 0)
				{
					this.inventory[0] = null;
					this.callNeighborTileChange();
				}
			}

		}
	}

	protected void updateAdjacentHandlers()
	{
		if (!ServerHelper.isClientWorld(this.worldObj))
		{
			for (int side = 0; side < 6; ++side)
			{
				TileEntity tile = BlockHelper.getAdjacentTileEntity(this, side);
				if (!(tile instanceof TileTesseract))
				{
					if (FluidHelper.isFluidHandler(tile))
						this.adjacentFluidHandlers[side] = (IFluidHandler) tile;
					else
						this.adjacentFluidHandlers[side] = null;

					if (EnergyHelper.isEnergyReceiverFromSide(tile, ForgeDirection.VALID_DIRECTIONS[side ^ 1]))
						this.adjacentEnergyReceivers[side] = (IEnergyReceiver) tile;
					else
						this.adjacentEnergyReceivers[side] = null;
				}
			}

			this.cached = true;
		}
	}

	protected void updateAdjacentHandler(int x, int y, int z)
	{
		if (!ServerHelper.isClientWorld(this.worldObj))
		{
			int side = BlockHelper.determineAdjacentSide(this, x, y, z);
			TileEntity tile = this.worldObj.getTileEntity(x, y, z);
			if (!(tile instanceof TileTesseract))
			{
				if (FluidHelper.isFluidHandler(tile))
					this.adjacentFluidHandlers[side] = (IFluidHandler) tile;
				else
					this.adjacentFluidHandlers[side] = null;

				if (EnergyHelper.isEnergyReceiverFromSide(tile, ForgeDirection.VALID_DIRECTIONS[side ^ 1]))
					this.adjacentEnergyReceivers[side] = (IEnergyReceiver) tile;
				else
					this.adjacentEnergyReceivers[side] = null;

			}
		}
	}

	public boolean isOwner(String owner)
	{
		return owner != null && owner.equals(this.owner);
	}

	public void addEntry(int var1, String var2)
	{
		if (ServerHelper.isClientWorld(this.worldObj))
			PacketHandler.sendToServer(PacketTileInfo.newPacket(this).addByte(PacketInfoID.ALTER_NAME_LIST.ordinal()).addBool(false).addString(this.getChannelString()).addInt(var1).addString(var2));

	}

	public void removeEntry(int var1, String var2)
	{
		if (ServerHelper.isClientWorld(this.worldObj))
			PacketHandler.sendToServer(PacketTileInfo.newPacket(this).addByte(PacketInfoID.ALTER_NAME_LIST.ordinal()).addBool(true).addString(this.getChannelString()).addInt(var1).addString(var2));

	}

	public void addToRegistry()
	{
		if (ServerHelper.isServerWorld(this.worldObj))
			RegistryEnderAttuned.getRegistry().add(this);

	}

	public void removeFromRegistry()
	{
		if (ServerHelper.isServerWorld(this.worldObj))
			RegistryEnderAttuned.getRegistry().remove(this);

	}

	public void setTileInfo(int frequency)
	{
		if (ServerHelper.isClientWorld(this.worldObj))
		{
			this.frequency = frequency;
			PacketHandler.sendToServer(PacketTileInfo.newPacket(this).addByte(TileTesseract.PacketInfoID.TILE_INFO.ordinal()).addByte(this.modeItem).addByte(this.modeFluid).addByte(this.modeEnergy).addByte(this.access.ordinal()).addInt(frequency));
		}
	}

	int sendEnergy(int amount, boolean doSend)
	{
		if (amount <= 0)
			return 0;

		// TODO gamerforEA code start
		Set<TileTesseract> callStack = null;
		if (EventConfig.disableTesseractRecursion)
		{
			callStack = TESSERACT_CALL_STACK.get();
			if (!callStack.add(this))
				return 0;
		}

		try
		{
			// TODO gamerforEA code end

			int prevAmount = amount;
			List<IEnderEnergyHandler> handlers = RegistryEnderAttuned.getRegistry().getLinkedEnergyOutputs(this);
			if (handlers != null && handlers.size() > 0)
			{
				this.isSendingEnergy = true;
				++this.energyTrackerRemote;
				this.energyTrackerRemote %= handlers.size();

				for (int i = this.energyTrackerRemote; i < handlers.size() && amount > 0; ++i)
				{
					IEnderEnergyHandler handler = handlers.get(i);
					if (handler.canReceiveEnergy())
						amount = handler.receiveEnergy(amount, doSend);
					if (amount <= 0)
						this.energyTrackerRemote = i;
				}

				for (int i = 0; i < handlers.size() && i < this.energyTrackerRemote && amount > 0; ++i)
				{
					IEnderEnergyHandler handler = handlers.get(i);
					if (handler.canReceiveEnergy())
						amount = handler.receiveEnergy(amount, doSend);
					if (amount <= 0)
						this.energyTrackerRemote = i;
				}
			}

			this.isSendingEnergy = false;
			return prevAmount - amount;

			// TODO gamerforEA code start
		}
		finally
		{
			if (callStack != null)
				callStack.remove(this);
		}
		// TODO gamerforEA code end
	}

	int sendFluid(FluidStack fluidStack, boolean doSend)
	{
		int prevAmount = fluidStack.amount;
		if (prevAmount <= 0)
			return 0;

		// TODO gamerforEA code start
		Set<TileTesseract> callStack = null;
		if (EventConfig.disableTesseractRecursion)
		{
			callStack = TESSERACT_CALL_STACK.get();
			if (!callStack.add(this))
				return 0;
		}

		try
		{
			// TODO gamerforEA code end

			List<IEnderFluidHandler> handlers = RegistryEnderAttuned.getRegistry().getLinkedFluidOutputs(this);
			if (handlers != null && handlers.size() > 0)
			{
				this.isSendingFluid = true;
				++this.fluidTrackerRemote;
				this.fluidTrackerRemote %= handlers.size();

				for (int i = this.fluidTrackerRemote; i < handlers.size() && fluidStack != null && fluidStack.amount > 0; ++i)
				{
					IEnderFluidHandler handler = handlers.get(i);
					if (handler.canReceiveFluid())
						fluidStack = handler.receiveFluid(fluidStack, doSend);
					if (fluidStack == null || fluidStack.amount <= 0)
						this.fluidTrackerRemote = i;
				}

				for (int i = 0; i < handlers.size() && i < this.fluidTrackerRemote && fluidStack != null && fluidStack.amount > 0; ++i)
				{
					IEnderFluidHandler handler = handlers.get(i);
					if (handler.canReceiveFluid())
						fluidStack = handler.receiveFluid(fluidStack, doSend);
					if (fluidStack == null || fluidStack.amount <= 0)
						this.fluidTrackerRemote = i;
				}
			}

			this.isSendingFluid = false;
			return prevAmount - (fluidStack == null ? 0 : fluidStack.amount);

			// TODO gamerforEA code start
		}
		finally
		{
			if (callStack != null)
				callStack.remove(this);
		}
		// TODO gamerforEA code end
	}

	void sendItem(ItemStack stack)
	{
		// TODO gamerforEA code start
		Set<TileTesseract> callStack = null;
		if (EventConfig.disableTesseractRecursion)
		{
			callStack = TESSERACT_CALL_STACK.get();
			if (!callStack.add(this))
				return;
		}

		try
		{
			// TODO gamerforEA code end

			List<IEnderItemHandler> handlers = RegistryEnderAttuned.getRegistry().getLinkedItemOutputs(this);
			if (handlers != null && handlers.size() > 0)
			{
				this.isSendingItems = true;
				++this.itemTrackerRemote;
				this.itemTrackerRemote %= handlers.size();

				for (int i = this.itemTrackerRemote; i < handlers.size() && stack != null && stack.stackSize > 0; ++i)
				{
					IEnderItemHandler handler = handlers.get(i);
					if (handler.canReceiveItems())
						stack = handler.receiveItem(stack);

					if (stack == null || stack.stackSize == 0)
						this.itemTrackerRemote = i;
				}

				for (int i = 0; i < handlers.size() && i < this.itemTrackerRemote && stack != null && stack.stackSize > 0; ++i)
				{
					IEnderItemHandler handler = handlers.get(i);
					if (handler.canReceiveItems())
						stack = handler.receiveItem(stack);

					if (stack == null || stack.stackSize == 0)
						this.itemTrackerRemote = i;
				}
			}

			if (stack != null && stack.stackSize > 0)
			{
				this.inventory[0] = stack;
				this.worldObj.notifyBlocksOfNeighborChange(this.xCoord, this.yCoord, this.zCoord, this.getBlockType());
			}

			this.isSendingItems = false;

			// TODO gamerforEA code start
		}
		finally
		{
			if (callStack != null)
				callStack.remove(this);
		}
		// TODO gamerforEA code end
	}

	public void incrEnergyTrackerAdjacent()
	{
		++this.energyTrackerAdjacent;

		for (int i = this.energyTrackerAdjacent; i < 6; ++i)
		{
			if (this.adjacentEnergyReceivers[i] != null)
			{
				this.energyTrackerAdjacent = i;
				return;
			}
		}

		this.energyTrackerAdjacent %= 6;

		for (int i = 0; i < this.energyTrackerAdjacent; ++i)
		{
			if (this.adjacentEnergyReceivers[i] != null)
			{
				this.energyTrackerAdjacent = i;
				return;
			}
		}

		this.energyTrackerAdjacent = 0;
	}

	public void incrFluidTrackerAdjacent()
	{
		++this.fluidTrackerAdjacent;

		for (int i = this.fluidTrackerAdjacent; i < 6; ++i)
		{
			if (this.adjacentFluidHandlers[i] != null)
			{
				this.fluidTrackerAdjacent = i;
				return;
			}
		}

		this.fluidTrackerAdjacent %= 6;

		for (int i = 0; i < this.fluidTrackerAdjacent; ++i)
		{
			if (this.adjacentFluidHandlers[i] != null)
			{
				this.fluidTrackerAdjacent = i;
				return;
			}
		}

		this.fluidTrackerAdjacent = 0;
	}

	public void incrItemTrackerAdjacent()
	{
		++this.itemTrackerAdjacent;

		for (int i = this.itemTrackerAdjacent; i < 6; ++i)
		{
			if (Utils.isAdjacentOutput(this, i))
			{
				this.itemTrackerAdjacent = i;
				return;
			}
		}

		this.itemTrackerAdjacent %= 6;

		for (int i = 0; i < this.itemTrackerAdjacent; ++i)
		{
			if (Utils.isAdjacentOutput(this, i))
			{
				this.itemTrackerAdjacent = i;
				return;
			}
		}

		this.itemTrackerAdjacent = 0;
	}

	public int addToAdjInventory(TileEntity origin, int side, ItemStack stack)
	{
		TileEntity tile = BlockHelper.getAdjacentTileEntity(origin, side);
		return tile instanceof TileTesseract ? stack.stackSize : Utils.addToAdjacentInsertion(this, side, stack);
	}

	public boolean isAdjacentInventory(int side)
	{
		TileEntity tile = BlockHelper.getAdjacentTileEntity(this.worldObj, this.xCoord, this.yCoord, this.zCoord, side);
		return !(tile instanceof TileTesseract) && Utils.isAccessibleOutput(tile, side);
	}

	public boolean modeSendEnergy()
	{
		return this.modeEnergy == TileTesseract.TransferMode.SEND.ordinal() || this.modeEnergy == TileTesseract.TransferMode.SENDRECV.ordinal();
	}

	public boolean modeReceiveEnergy()
	{
		return this.modeEnergy == TileTesseract.TransferMode.RECV.ordinal() || this.modeEnergy == TileTesseract.TransferMode.SENDRECV.ordinal();
	}

	public boolean modeSendFluid()
	{
		return this.modeFluid == TileTesseract.TransferMode.SEND.ordinal() || this.modeFluid == TileTesseract.TransferMode.SENDRECV.ordinal();
	}

	public boolean modeReceiveFluid()
	{
		return this.modeFluid == TileTesseract.TransferMode.RECV.ordinal() || this.modeFluid == TileTesseract.TransferMode.SENDRECV.ordinal();
	}

	public boolean modeSendItems()
	{
		return this.modeItem == TileTesseract.TransferMode.SEND.ordinal() || this.modeItem == TileTesseract.TransferMode.SENDRECV.ordinal();
	}

	public boolean modeReceiveItems()
	{
		return this.modeItem == TileTesseract.TransferMode.RECV.ordinal() || this.modeItem == TileTesseract.TransferMode.SENDRECV.ordinal();
	}

	public void incEnergyMode()
	{
		++this.modeEnergy;
		if (this.modeEnergy > 3)
			this.modeEnergy = 0;

	}

	public void decEnergyMode()
	{
		--this.modeEnergy;
		if (this.modeEnergy < 0)
			this.modeEnergy = 3;

	}

	public void incFluidMode()
	{
		++this.modeFluid;
		if (this.modeFluid > 3)
			this.modeFluid = 0;

	}

	public void decFluidMode()
	{
		--this.modeFluid;
		if (this.modeFluid < 0)
			this.modeFluid = 3;

	}

	public void incItemMode()
	{
		++this.modeItem;
		if (this.modeItem > 3)
			this.modeItem = 0;

	}

	public void decItemMode()
	{
		--this.modeItem;
		if (this.modeItem < 0)
			this.modeItem = 3;

	}

	@Override
	protected boolean readPortableTagInternal(EntityPlayer var1, NBTTagCompound var2)
	{
		this.rsMode = RedstoneControlHelper.getControlFromNBT(var2);
		this.frequency = var2.getInteger("Frequency");
		this.modeItem = var2.getByte("ModeItems");
		this.modeFluid = var2.getByte("ModeFluid");
		this.modeEnergy = var2.getByte("ModeEnergy");
		return true;
	}

	@Override
	protected boolean writePortableTagInternal(EntityPlayer var1, NBTTagCompound var2)
	{
		RedstoneControlHelper.setItemStackTagRS(var2, this);
		var2.setInteger("Frequency", this.frequency);
		var2.setByte("ModeItems", this.modeItem);
		var2.setByte("ModeFluid", this.modeFluid);
		var2.setByte("ModeEnergy", this.modeEnergy);
		return true;
	}

	@Override
	public Object getGuiClient(InventoryPlayer var1)
	{
		return new GuiTesseract(var1, this);
	}

	@Override
	public Object getGuiServer(InventoryPlayer var1)
	{
		return new ContainerTEBase(var1, this, false, false);
	}

	@Override
	public boolean openGui(EntityPlayer var1)
	{
		if (CoreUtils.isFakePlayer(var1))
			return true;
		if (this.canPlayerAccess(var1))
		{
			var1.openGui(ThermalExpansion.instance, 0, this.worldObj, this.xCoord, this.yCoord, this.zCoord);
			return true;
		}
		if (ServerHelper.isServerWorld(this.worldObj))
			var1.addChatMessage(new ChatComponentTranslation("chat.cofh.secure", this.getOwnerName()));

		return true;
	}

	@Override
	public void sendGuiNetworkData(Container var1, ICrafting var2)
	{
		var2.sendProgressBarUpdate(var1, 0, this.canPlayerAccess((EntityPlayer) var2) ? 1 : 0);
	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		super.readFromNBT(var1);
		this.modeItem = var1.getByte("Item.Mode");
		this.modeFluid = var1.getByte("Fluid.Mode");
		this.modeEnergy = var1.getByte("Energy.Mode");
		this.itemTrackerAdjacent = var1.getInteger("Item.Adj");
		this.itemTrackerRemote = var1.getInteger("Item.Rem");
		this.fluidTrackerAdjacent = var1.getInteger("Fluid.Adj");
		this.fluidTrackerRemote = var1.getInteger("Fluid.Rem");
		this.energyTrackerAdjacent = var1.getInteger("Energy.Adj");
		this.energyTrackerRemote = var1.getInteger("Energy.Rem");
		this.frequency = var1.getInteger("Frequency");
	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
		var1.setByte("Item.Mode", this.modeItem);
		var1.setByte("Fluid.Mode", this.modeFluid);
		var1.setByte("Energy.Mode", this.modeEnergy);
		var1.setInteger("Item.Adj", this.itemTrackerAdjacent);
		var1.setInteger("Item.Rem", this.itemTrackerRemote);
		var1.setInteger("Fluid.Adj", this.fluidTrackerAdjacent);
		var1.setInteger("Fluid.Rem", this.fluidTrackerRemote);
		var1.setInteger("Energy.Adj", this.energyTrackerAdjacent);
		var1.setInteger("Energy.Rem", this.energyTrackerRemote);
		var1.setInteger("Frequency", this.frequency);
	}

	@Override
	public PacketCoFHBase getPacket()
	{
		PacketCoFHBase var1 = super.getPacket();
		var1.addByte(this.modeEnergy);
		var1.addByte(this.modeFluid);
		var1.addByte(this.modeItem);
		var1.addInt(this.frequency);
		return var1;
	}

	@Override
	public PacketCoFHBase getGuiPacket()
	{
		return null;
	}

	@Override
	public void handleTilePacket(PacketCoFHBase var1, boolean var2)
	{
		super.handleTilePacket(var1, var2);
		this.modeEnergy = var1.getByte();
		this.modeFluid = var1.getByte();
		this.modeItem = var1.getByte();
		this.frequency = var1.getInt();
		this.isActive = this.frequency != -1;
	}

	@Override
	public void handleTileInfoPacket(PacketCoFHBase packet, boolean isServer, EntityPlayer player)
	{
		// TODO gamerforEA code start
		if (isServer && EventConfig.paranoidNetwork && !ModUtils.isOpenedTile(player, this))
			return;
		// TODO gamerforEA code end

		switch (TileTesseract.PacketInfoID.values()[packet.getByte()])
		{
			case ALTER_NAME_LIST:
				boolean var4 = packet.getBool();
				String var5 = packet.getString();
				int var6 = packet.getInt();
				String var7 = packet.getString();
				if (var4)
					RegistryEnderAttuned.removeChannelFrequency(player, var5, var6);
				else
					RegistryEnderAttuned.updateChannelFrequency(player, var5, var6, var7);

				return;
			case TILE_INFO:
				this.removeFromRegistry();
				this.modeItem = packet.getByte();
				this.modeFluid = packet.getByte();
				this.modeEnergy = packet.getByte();
				this.access = AccessMode.values()[packet.getByte()];
				this.frequency = packet.getInt();
				this.addToRegistry();
				this.isActive = this.frequency != -1;
				this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
				this.callNeighborTileChange();
				return;
			default:
		}
	}

	@Override
	public int getSizeInventory()
	{
		return 1;
	}

	@Override
	public ItemStack getStackInSlot(int slot)
	{
		return null;
	}

	@Override
	public ItemStack decrStackSize(int slot, int amount)
	{
		return null;
	}

	@Override
	public ItemStack getStackInSlotOnClosing(int slot)
	{
		return null;
	}

	@Override
	public void setInventorySlotContents(int slot, ItemStack stack)
	{
		this.sendItem(stack);
	}

	@Override
	public String getChannelString()
	{
		return this.access.isPublic() ? "_public_" : String.valueOf(this.owner.getName()).toLowerCase(Locale.US);
	}

	@Override
	public int getFrequency()
	{
		return this.frequency;
	}

	@Override
	public boolean setFrequency(int var1)
	{
		if (this.access.isPublic() && var1 <= 999 && var1 >= 0)
		{
			this.removeFromRegistry();
			this.frequency = var1;
			this.addToRegistry();
			this.isActive = true;
			this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
			this.markDirty();
			return true;
		}
		return false;
	}

	@Override
	public boolean clearFrequency()
	{
		if (!this.access.isPublic())
			return false;
		this.removeFromRegistry();
		this.frequency = -1;
		this.addToRegistry();
		this.isActive = false;
		this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
		this.markDirty();
		return true;
	}

	@Override
	public boolean canSendEnergy()
	{
		return this.modeSendEnergy();
	}

	@Override
	public boolean canReceiveEnergy()
	{
		return !this.isSendingEnergy && this.modeReceiveEnergy();
	}

	@Override
	public int receiveEnergy(int amount, boolean doRecieve)
	{
		if (!this.redstoneControlOrDisable())
			return amount;
		for (int var3 = this.energyTrackerAdjacent; var3 < 6 && amount > 0; ++var3)
		{
			if (this.adjacentEnergyReceivers[var3] != null)
				amount -= this.adjacentEnergyReceivers[var3].receiveEnergy(ForgeDirection.VALID_DIRECTIONS[var3 ^ 1], amount, doRecieve);
		}

		for (int var4 = 0; var4 < this.energyTrackerAdjacent && var4 < 6 && amount > 0; ++var4)
		{
			if (this.adjacentEnergyReceivers[var4] != null)
				amount -= this.adjacentEnergyReceivers[var4].receiveEnergy(ForgeDirection.VALID_DIRECTIONS[var4 ^ 1], amount, doRecieve);
		}

		this.incrEnergyTrackerAdjacent();
		return amount;
	}

	@Override
	public boolean canSendFluid()
	{
		return this.modeSendFluid();
	}

	@Override
	public boolean canReceiveFluid()
	{
		return !this.isSendingFluid && this.modeReceiveFluid();
	}

	@Override
	public FluidStack receiveFluid(FluidStack var1, boolean var2)
	{
		if (!this.redstoneControlOrDisable())
			return var1;
		for (int var3 = this.fluidTrackerAdjacent; var3 < 6 && var1.amount > 0; ++var3)
		{
			if (this.adjacentFluidHandlers[var3] != null)
				var1.amount -= this.adjacentFluidHandlers[var3].fill(ForgeDirection.VALID_DIRECTIONS[var3 ^ 1], var1, var2);
		}

		for (int var4 = 0; var4 < this.fluidTrackerAdjacent && var4 < 6 && var1.amount > 0; ++var4)
		{
			if (this.adjacentFluidHandlers[var4] != null)
				var1.amount -= this.adjacentFluidHandlers[var4].fill(ForgeDirection.VALID_DIRECTIONS[var4 ^ 1], var1, var2);
		}

		this.incrFluidTrackerAdjacent();
		return var1;
	}

	@Override
	public boolean canSendItems()
	{
		return this.modeSendItems();
	}

	@Override
	public boolean canReceiveItems()
	{
		return !this.isSendingItems && this.modeReceiveItems();
	}

	@Override
	public ItemStack receiveItem(ItemStack stack)
	{
		if (!this.redstoneControlOrDisable())
			return stack;

		for (int side = this.itemTrackerAdjacent; side < 6 && stack != null && stack.stackSize > 0; ++side)
		{
			if (this.isAdjacentInventory(side))
				stack.stackSize = this.addToAdjInventory(this, side, stack.copy());
		}

		for (int side = 0; side < this.itemTrackerAdjacent && stack != null && stack.stackSize > 0; ++side)
		{
			if (this.isAdjacentInventory(side))
				stack.stackSize = this.addToAdjInventory(this, side, stack.copy());
		}

		this.incrItemTrackerAdjacent();
		return stack;
	}

	@Override
	public int receiveEnergy(ForgeDirection direction, int amount, boolean doRecieve)
	{
		return this.frequency != -1 && this.redstoneControlOrDisable() && this.canSendEnergy() && !ServerHelper.isClientWorld(this.worldObj) ? this.sendEnergy(amount, doRecieve) : 0;
	}

	@Override
	public int extractEnergy(ForgeDirection side, int var2, boolean var3)
	{
		return 0;
	}

	@Override
	public int getEnergyStored(ForgeDirection side)
	{
		return 0;
	}

	@Override
	public int getMaxEnergyStored(ForgeDirection side)
	{
		return 0;
	}

	@Override
	public boolean canConnectEnergy(ForgeDirection side)
	{
		return true;
	}

	@Override
	public int fill(ForgeDirection side, FluidStack fluidStack, boolean doFill)
	{
		return this.frequency != -1 && this.redstoneControlOrDisable() && this.canSendFluid() && !ServerHelper.isClientWorld(this.worldObj) && fluidStack != null ? this.sendFluid(fluidStack, doFill) : 0;
	}

	@Override
	public FluidStack drain(ForgeDirection side, FluidStack fluidStack, boolean doDrain)
	{
		return null;
	}

	@Override
	public FluidStack drain(ForgeDirection side, int amount, boolean doDrain)
	{
		return null;
	}

	@Override
	public boolean canFill(ForgeDirection side, Fluid var2)
	{
		return true;
	}

	@Override
	public boolean canDrain(ForgeDirection side, Fluid var2)
	{
		return false;
	}

	@Override
	public FluidTankInfo[] getTankInfo(ForgeDirection side)
	{
		return CoFHProps.EMPTY_TANK_INFO;
	}

	@Override
	public boolean setAccess(AccessMode accessMode)
	{
		this.access = accessMode;
		this.sendUpdatePacket(Side.SERVER);
		if (ServerHelper.isClientWorld(this.worldObj))
			this.setTileInfo(-1);

		return true;
	}

	public void setAccessQuick(AccessMode var1)
	{
		this.access = var1;
	}

	@Override
	public ConnectionType canConnectInventory(ForgeDirection side)
	{
		return ConnectionType.FORCE;
	}

	@Override
	public int[] getAccessibleSlotsFromSide(int side)
	{
		// TODO gamerforEA code start
		if (this.inventory == null || this.inventory.length == 0)
			return CoFHProps.EMPTY_INVENTORY;
		// TODO gamerforEA code end

		return this.frequency != -1 && this.redstoneControlOrDisable() && this.canSendItems() && this.inventory[0] == null ? SLOTS : CoFHProps.EMPTY_INVENTORY;
	}

	@Override
	public boolean canInsertItem(int slot, ItemStack stack, int side)
	{
		// TODO gamerforEA code start
		if (this.inventory == null || this.inventory.length == 0)
			return false;
		// TODO gamerforEA code end

		if (this.frequency != -1 && this.redstoneControlOrDisable() && this.canSendItems() && this.inventory[0] == null)
		{
			// TODO gamerforEA code start
			if (EventConfig.disableTesseractRecursion)
			{
				Set<TileTesseract> callStack = TESSERACT_CALL_STACK.get();
				return !callStack.contains(this);
			}
			// TODO gamerforEA code end

			return true;
		}

		return false;
	}

	@Override
	public boolean canExtractItem(int slot, ItemStack stack, int side)
	{
		return false;
	}

	public enum PacketInfoID
	{
		ALTER_NAME_LIST,
		TILE_INFO
	}

	public enum TransferMode
	{
		SEND,
		RECV,
		SENDRECV,
		BLOCKED
	}
}
