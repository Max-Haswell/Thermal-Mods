package cofh.thermalexpansion.block.workbench;

import cofh.api.core.ICustomInventory;
import cofh.api.inventory.IInventoryRetainer;
import cofh.core.network.PacketCoFHBase;
import cofh.core.network.PacketHandler;
import cofh.core.network.PacketTileInfo;
import cofh.core.util.oredict.OreDictionaryArbiter;
import cofh.lib.util.helpers.InventoryHelper;
import cofh.lib.util.helpers.ItemHelper;
import cofh.thermalexpansion.ThermalExpansion;
import cofh.thermalexpansion.block.TileInventory;
import cofh.thermalexpansion.gui.client.GuiWorkbench;
import cofh.thermalexpansion.gui.container.ContainerWorkbench;
import cofh.thermalexpansion.util.helpers.SchematicHelper;
import com.gamerforea.cofh.EventConfig;
import com.gamerforea.cofh.ModUtils;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

public class TileWorkbench extends TileInventory implements ICustomInventory, ISidedInventory, IInventoryRetainer
{
	public static int[] INVENTORY = { 36, 18, 27, 33, 36 };
	public static int[] SCHEMATICS = { 12, 3, 6, 9, 12 };
	private static int[][] SLOTS = new int[INVENTORY.length][];
	public static boolean enableSecurity;
	public byte type = 1;
	public int selectedSchematic = 0;
	public boolean[] missingItem = { false, false, false, false, false, false, false, false, false };
	public ItemStack[] craftingGrid = new ItemStack[9];
	public boolean updateClient = false;

	public static void initialize()
	{
		GameRegistry.registerTileEntity(TileWorkbench.class, "thermalexpansion.NewWorkbench");
		configure();
	}

	public static void configure()
	{
		String var0 = "Enable this to allow for Workbenches to be securable.";
		enableSecurity = ThermalExpansion.config.get("Security", "Workbench.All.Securable", enableSecurity, var0);
	}

	public TileWorkbench()
	{
		this.inventory = new ItemStack[SCHEMATICS[1] + INVENTORY[1]];
	}

	public TileWorkbench(int var1)
	{
		this.type = (byte) var1;
		this.inventory = new ItemStack[SCHEMATICS[var1] + INVENTORY[var1]];
	}

	@Override
	public String getName()
	{
		return "tile.thermalexpansion.workbench." + BlockWorkbench.NAMES[this.getType()] + ".name";
	}

	@Override
	public int getType()
	{
		return this.type;
	}

	public int getCurrentSchematicSlot()
	{
		return this.selectedSchematic;
	}

	@Override
	public boolean canUpdate()
	{
		return false;
	}

	public boolean createItem(boolean var1, ItemStack stack)
	{
		ItemStack[] inventory = InventoryHelper.cloneInventory(this.inventory);
		boolean var6 = false;

		for (int i = 0; i < 9; ++i)
		{
			ItemStack gridStack = this.craftingGrid[i];
			String oreName = OreDictionaryArbiter.getOreName(gridStack);
			if (gridStack != null)
			{
				for (int j = 0; j < this.getSizeInventory(); ++j)
				{
					if (inventory[j] != null && ItemHelper.craftingEquivalent(inventory[j], gridStack, oreName, stack))
					{
						// TODO gamerforEA code start
						if (inventory[j].getItemDamage() != gridStack.getItemDamage())
							continue;
						if (!ItemHelper.doNBTsMatch(inventory[j].stackTagCompound, gridStack.stackTagCompound))
							continue;
						// TODO gamerforEA code end

						this.craftingGrid[i] = ItemHelper.cloneStack(inventory[j], 1);
						--inventory[j].stackSize;
						if (inventory[j].getItem().hasContainerItem(inventory[j]))
						{
							ItemStack var9 = inventory[j].getItem().getContainerItem(inventory[j]);
							if (var9 != null)
							{
								if (var9.isItemStackDamageable() && var9.getItemDamage() > var9.getMaxDamage())
									var9 = null;

								if (var9 != null && (!inventory[j].getItem().doesContainerItemLeaveCraftingGrid(inventory[j]) || !InventoryHelper.addItemStackToInventory(inventory, var9, SCHEMATICS[this.type])))
								{
									if (inventory[j].stackSize > 0)
										return false;

									inventory[j] = var9;
									if (var9.stackSize <= 0)
										inventory[j].stackSize = 1;
								}
							}
						}

						if (inventory[j].stackSize <= 0)
							inventory[j] = null;

						var6 = true;
						break;
					}
				}

				if (!var6)
					return false;

				var6 = false;
			}
		}

		if (var1)
			this.inventory = inventory;

		return true;
	}

	public boolean createItemClient(boolean var1, ItemStack stack)
	{
		ItemStack[] inventory = InventoryHelper.cloneInventory(this.inventory);
		boolean var6 = false;
		boolean var7 = true;
		this.missingItem = new boolean[] { false, false, false, false, false, false, false, false, false };

		for (int i = 0; i < 9; ++i)
		{
			ItemStack gridStack = this.craftingGrid[i];
			String oreName = OreDictionaryArbiter.getOreName(gridStack);
			if (gridStack != null)
			{
				for (int j = 0; j < this.getSizeInventory(); ++j)
				{
					if (inventory[j] != null && ItemHelper.craftingEquivalent(inventory[j], gridStack, oreName, stack))
					{
						// TODO gamerforEA code start
						if (inventory[j].getItemDamage() != gridStack.getItemDamage())
							continue;
						if (!ItemHelper.doNBTsMatch(inventory[j].stackTagCompound, gridStack.stackTagCompound))
							continue;
						// TODO gamerforEA code end

						this.craftingGrid[i] = ItemHelper.cloneStack(inventory[j], 1);
						--inventory[j].stackSize;
						if (inventory[j].getItem().hasContainerItem(inventory[j]))
						{
							ItemStack var10 = inventory[j].getItem().getContainerItem(inventory[j]);
							if (var10 == null || var10.isItemStackDamageable() && var10.getItemDamage() > var10.getMaxDamage())
								var10 = null;

							if (var10 != null && (!inventory[j].getItem().doesContainerItemLeaveCraftingGrid(inventory[j]) || !InventoryHelper.addItemStackToInventory(inventory, var10, 2)))
							{
								if (inventory[j].stackSize > 0)
									return false;

								inventory[j] = var10;
								if (var10.stackSize <= 0)
									inventory[j].stackSize = 1;
							}
						}

						if (inventory[j].stackSize <= 0)
							inventory[j] = null;

						var6 = true;
						break;
					}
				}

				if (!var6)
				{
					var7 = false;
					this.missingItem[i] = true;
				}

				var6 = false;
			}
		}

		if (!var7)
			return false;
		else
		{
			if (var1)
				this.inventory = inventory;

			return true;
		}
	}

	@Override
	public boolean enableSecurity()
	{
		return enableSecurity;
	}

	public void clearCraftingGrid()
	{
		this.updateClient = true;

		for (int var1 = 0; var1 < 9; ++var1)
		{
			this.craftingGrid[var1] = null;
		}

		PacketHandler.sendToServer(PacketTileInfo.newPacket(this).addByte(TileWorkbench.PacketInfoID.CLEAR_GRID.ordinal()));
	}

	public void setCraftingGrid()
	{
		this.updateClient = true;

		for (int var1 = 0; var1 < 9; ++var1)
		{
			this.craftingGrid[var1] = SchematicHelper.getSchematicSlot(this.getStackInSlot(this.getCurrentSchematicSlot()), var1);
		}

		PacketHandler.sendToServer(PacketTileInfo.newPacket(this).addByte(TileWorkbench.PacketInfoID.SET_GRID.ordinal()));
	}

	public void setCurrentSchematicSlot(int var1)
	{
		this.selectedSchematic = var1;
	}

	@Override
	public PacketCoFHBase getPacket()
	{
		PacketCoFHBase var1 = super.getPacket();
		var1.addByte(this.type);
		var1.addByte(this.selectedSchematic);
		return var1;
	}

	@Override
	public PacketCoFHBase getGuiPacket()
	{
		return null;
	}

	@Override
	public void handleTilePacket(PacketCoFHBase packet, boolean isServer)
	{
		super.handleTilePacket(packet, isServer);

		// TODO gamerforEA code start
		if (isServer)
			packet.getByte();
		else
			// TODO gamerforEA code end
			this.type = packet.getByte();

		this.selectedSchematic = packet.getByte();
	}

	@Override
	public void handleTileInfoPacket(PacketCoFHBase packet, boolean isServer, EntityPlayer player)
	{
		// TODO gamerforEA code start
		if (isServer && EventConfig.paranoidNetwork && !ModUtils.isOpenedTile(player, this))
			return;
		// TODO gamerforEA code end

		byte packetType = packet.getByte();
		if (packetType == TileWorkbench.PacketInfoID.CLEAR_GRID.ordinal())
			for (int var5 = 0; var5 < 9; ++var5)
			{
				this.craftingGrid[var5] = null;
				if (player.openContainer != null)
					player.openContainer.onCraftMatrixChanged(null);
			}
		else if (packetType == TileWorkbench.PacketInfoID.SET_GRID.ordinal())
			for (int var7 = 0; var7 < 9; ++var7)
			{
				this.craftingGrid[var7] = SchematicHelper.getSchematicSlot(this.getStackInSlot(this.getCurrentSchematicSlot()), var7);
				if (player.openContainer != null)
					player.openContainer.onCraftMatrixChanged(null);
			}
		else if (packetType == TileWorkbench.PacketInfoID.NEI_SUP.ordinal())
		{
			for (int var6 = 0; var6 < 9; ++var6)
			{
				this.craftingGrid[var6] = null;
			}

			byte var8;
			while ((var8 = packet.getByte()) >= 0)
			{
				this.craftingGrid[var8] = packet.getItemStack();
			}

			Container var9 = player.openContainer;
			if (var9 != null)
			{
				((ICrafting) player).sendContainerAndContentsToPlayer(var9, var9.getInventory());
				var9.onCraftMatrixChanged(null);
			}
		}

	}

	@Override
	public Object getGuiClient(InventoryPlayer var1)
	{
		return new GuiWorkbench(var1, this);
	}

	@Override
	public Object getGuiServer(InventoryPlayer var1)
	{
		return new ContainerWorkbench(var1, this);
	}

	@Override
	public void sendGuiNetworkData(Container var1, ICrafting var2)
	{
		var2.sendProgressBarUpdate(var1, 0, this.canPlayerAccess((EntityPlayer) var2) ? 1 : 0);
	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		this.type = var1.getByte("Type");
		this.selectedSchematic = var1.getByte("Mode");
		this.readCraftingFromNBT(var1);
		this.inventory = new ItemStack[SCHEMATICS[this.type] + INVENTORY[this.type]];
		super.readFromNBT(var1);
	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
		var1.setByte("Type", this.type);
		var1.setByte("Mode", (byte) this.selectedSchematic);
		this.writeCraftingToNBT(var1);
	}

	public void readCraftingFromNBT(NBTTagCompound var1)
	{
		NBTTagList var2 = var1.getTagList("Crafting", 10);
		this.craftingGrid = new ItemStack[9];

		for (int var3 = 0; var3 < var2.tagCount(); ++var3)
		{
			NBTTagCompound var4 = var2.getCompoundTagAt(var3);
			int var5 = var4.getInteger("Slot");
			if (var5 >= 0 && var5 < this.craftingGrid.length)
				this.craftingGrid[var5] = ItemStack.loadItemStackFromNBT(var4);
		}

	}

	public void writeCraftingToNBT(NBTTagCompound var1)
	{
		NBTTagList var2 = new NBTTagList();

		for (int var3 = 0; var3 < this.craftingGrid.length; ++var3)
		{
			if (this.craftingGrid[var3] != null)
			{
				NBTTagCompound var4 = new NBTTagCompound();
				var4.setInteger("Slot", var3);
				this.craftingGrid[var3].writeToNBT(var4);
				var2.appendTag(var4);
			}
		}

		var1.setTag("Crafting", var2);
	}

	@Override
	public ItemStack decrStackSize(int var1, int var2)
	{
		ItemStack var3 = super.decrStackSize(var1, var2);
		this.updateClient = true;
		return var3;
	}

	@Override
	public void setInventorySlotContents(int var1, ItemStack var2)
	{
		super.setInventorySlotContents(var1, var2);
		this.updateClient = true;
	}

	@Override
	public ItemStack[] getInventorySlots(int var1)
	{
		return this.craftingGrid;
	}

	@Override
	public int getSlotStackLimit(int var1)
	{
		return 1;
	}

	@Override
	public void onSlotUpdate()
	{
		this.markDirty();
	}

	@Override
	public int[] getAccessibleSlotsFromSide(int var1)
	{
		return SLOTS[this.type];
	}

	@Override
	public boolean canInsertItem(int var1, ItemStack var2, int var3)
	{
		return var1 >= SCHEMATICS[this.type];
	}

	@Override
	public boolean canExtractItem(int var1, ItemStack var2, int var3)
	{
		return var1 >= SCHEMATICS[this.type];
	}

	static
	{
		for (int var0 = 0; var0 < SLOTS.length; ++var0)
		{
			int[] var1 = new int[INVENTORY[var0]];
			int var2 = 0;

			for (int var3 = SCHEMATICS[var0]; var2 < var1.length; ++var2)
			{
				var1[var2] = var3++;
			}

			SLOTS[var0] = var1;
		}

		enableSecurity = true;
	}

	public enum PacketInfoID
	{
		CLEAR_GRID,
		SET_GRID,
		NEI_SUP
	}
}
