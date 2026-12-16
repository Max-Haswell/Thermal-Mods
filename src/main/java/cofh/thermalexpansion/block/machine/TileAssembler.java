package cofh.thermalexpansion.block.machine;

import cofh.core.network.PacketCoFHBase;
import cofh.core.util.fluid.FluidTankAdv;
import cofh.lib.inventory.InventoryCraftingFalse;
import cofh.lib.util.helpers.InventoryHelper;
import cofh.lib.util.helpers.ItemHelper;
import cofh.lib.util.helpers.MathHelper;
import cofh.lib.util.helpers.ServerHelper;
import cofh.thermalexpansion.ThermalExpansion;
import cofh.thermalexpansion.block.machine.BlockMachine.Types;
import cofh.thermalexpansion.core.TEProps;
import cofh.thermalexpansion.gui.client.machine.GuiAssembler;
import cofh.thermalexpansion.gui.container.machine.ContainerAssembler;
import cofh.thermalexpansion.util.helpers.SchematicHelper;
import com.gamerforea.cofh.EventConfig;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.*;

public class TileAssembler extends TileMachineBase implements IFluidHandler
{

	public static void initialize()
	{

		int type = BlockMachine.Types.ASSEMBLER.ordinal();

		defaultSideConfig[type] = new SideConfig();
		defaultSideConfig[type].numConfig = 6;
		defaultSideConfig[type].slotGroups = new int[][] { {}, { 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20 }, { 1 }, { 3, 4, 5, 6, 7, 8, 9, 10, 11 }, { 12, 13, 14, 15, 16, 17, 18, 19, 20 }, { 0, 1, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20 } };
		defaultSideConfig[type].allowInsertionSide = new boolean[] { false, true, false, true, true, true };
		defaultSideConfig[type].allowExtractionSide = new boolean[] { false, false, true, false, false, true };

		defaultSideConfig[type].allowInsertionSlot = new boolean[] { true, true, false, true, true, true, true, true, true, true, true, true, true, true, true, true, true, true, true, true, true };
		defaultSideConfig[type].allowExtractionSlot = new boolean[] { true, true, false, true, true, true, true, true, true, true, true, true, true, true, true, true, true, true, true, true, true };

		defaultSideConfig[type].sideTex = new int[] { 0, 1, 4, 5, 6, 7 };
		defaultSideConfig[type].defaultSides = new byte[] { 1, 1, 2, 2, 2, 2 };

		String category = "Machine.Assembler";
		int basePower = MathHelper.clamp(ThermalExpansion.config.get(category, "BasePower", 20), 10, 500);
		ThermalExpansion.config.set(category, "BasePower", basePower);
		defaultEnergyConfig[type] = new EnergyConfig();
		defaultEnergyConfig[type].setParamsPower(basePower);

		GameRegistry.registerTileEntity(TileAssembler.class, "thermalexpansion.Assembler");
	}

	public static final int PROCESS_ENERGY = 20;

	private boolean needsCache = true;
	private boolean needsCraft = false;

	int outputTracker;
	FluidTankAdv tank = new FluidTankAdv(TEProps.MAX_FLUID_LARGE);
	InventoryCrafting crafting = new InventoryCraftingFalse(3, 3);
	ItemStack recipeOutput;

	FluidStack[] filledContainer = new FluidStack[9];
	ItemStack[] recipeSlot = new ItemStack[9];
	String[] recipeOre = new String[9];

	public TileAssembler()
	{

		super(Types.ASSEMBLER);
		this.inventory = new ItemStack[1 + 1 + 1 + 18];
	}

	@Override
	public void updateEntity()
	{

		if (ServerHelper.isClientWorld(this.worldObj))
			return;
		boolean curActive = this.isActive;

		if (this.redstoneControlOrDisable())
		{
			if (this.needsCraft)
				this.updateOutput();
			if (this.timeCheck())
				this.transferOutput();
		}
		else
		{
			if (this.isActive)
				this.wasActive = true;
			this.isActive = false;
		}
		this.updateIfChanged(curActive);
		this.chargeEnergy();
	}

	@Override
	protected void transferOutput()
	{

		if (!this.augmentAutoOutput)
			return;
		if (this.inventory[1] == null)
			return;
		int side;
		for (int i = this.outputTracker + 1; i <= this.outputTracker + 6; i++)
		{
			side = i % 6;

			if (this.sideCache[side] == 2)
				if (this.transferItem(1, AUTO_TRANSFER[this.level], side))
				{
					this.outputTracker = side;
					break;
				}
		}
	}

	@Override
	protected void onLevelChange()
	{

		super.onLevelChange();

		this.tank.setCapacity(TEProps.MAX_FLUID_LARGE * FLUID_CAPACITY[this.level]);
	}

	@Override
	public int getChargeSlot()
	{

		return 2;
	}

	public boolean canCreate(ItemStack recipe)
	{
		// TODO gamerforEA add condition [4]
		return recipe != null && (this.inventory[1] == null || recipe.isItemEqual(this.inventory[1]) && ItemHelper.doNBTsMatch(this.inventory[1].stackTagCompound, recipe.stackTagCompound) && this.inventory[1].stackSize + recipe.stackSize <= recipe.getMaxStackSize());
	}

	public boolean createItem()
	{
		if (this.energyStorage.getEnergyStored() < PROCESS_ENERGY)
			return false;
		ItemStack[] invCopy = InventoryHelper.cloneInventory(this.inventory);
		FluidStack fluidCopy = null;

		if (this.tank.getFluid() != null)
			fluidCopy = this.tank.getFluid().copy();
		boolean found = false;
		for (int i = 0; i < 9; i++)
		{
			if (fluidCopy != null)
				if (fluidCopy.isFluidEqual(this.filledContainer[i]))
					if (fluidCopy.amount >= this.filledContainer[i].amount)
					{
						fluidCopy.amount -= this.filledContainer[i].amount;
						this.crafting.setInventorySlotContents(i, this.recipeSlot[i].copy());
						continue; // Go to the next item in the schematic
					}
			if (this.recipeSlot[i] != null)
			{
				for (int j = 2; j < invCopy.length; j++)
				{
					if (invCopy[j] != null && ItemHelper.craftingEquivalent(invCopy[j], this.recipeSlot[i], this.recipeOre[i], this.recipeOutput))
					{
						// TODO gamerforEA code start
						if (this.inventory[j].getItemDamage() != this.recipeSlot[i].getItemDamage())
							continue;
						if (!ItemHelper.doNBTsMatch(this.inventory[j].stackTagCompound, this.recipeSlot[i].stackTagCompound))
							continue;
						// TODO gamerforEA code end

						this.crafting.setInventorySlotContents(i, invCopy[j].copy());
						invCopy[j].stackSize--;

						if (invCopy[j].getItem().hasContainerItem(invCopy[j]))
						{
							ItemStack containerStack = invCopy[j].getItem().getContainerItem(invCopy[j]);

							if (containerStack == null)
							{
								// this is absolutely stupid and nobody should ever make a container item where this gets called
							}
							else
							{
								if (containerStack.isItemStackDamageable() && containerStack.getItemDamage() > containerStack.getMaxDamage())
									containerStack = null;
								if (containerStack != null && (!invCopy[j].getItem().doesContainerItemLeaveCraftingGrid(invCopy[j]) || !InventoryHelper.addItemStackToInventory(invCopy, containerStack, 3)))
									if (invCopy[j].stackSize <= 0)
									{
										invCopy[j] = containerStack;
										if (containerStack.stackSize <= 0)
											invCopy[j].stackSize = 1;
									}
									else
										return false;
							}
						}
						if (invCopy[j].stackSize <= 0)
							invCopy[j] = null;
						found = true;
						break;
					}
				}
				if (!found)
					return false;

				found = false;
			}
			else
				this.crafting.setInventorySlotContents(i, null);
		}
		// Update the inventories since we can make it.
		this.inventory = invCopy;

		if (fluidCopy == null || fluidCopy.amount <= 0)
			fluidCopy = null;
		this.tank.setFluid(fluidCopy);
		this.energyStorage.modifyEnergyStored(-PROCESS_ENERGY);
		return true;
	}

	public void updateOutput()
	{
		if (this.inventory[0] != null)
		{
			if (this.needsCache)
			{
				this.recipeOutput = SchematicHelper.getOutput(this.inventory[0], this.worldObj);

				// TODO gamerforEA code start
				if (EventConfig.inList(EventConfig.assemblerBlackList, this.recipeOutput))
					this.recipeOutput = null;
				// TODO gamerforEA code end

				for (int i = 0; i < 9; i++)
				{
					this.recipeSlot[i] = SchematicHelper.getSchematicSlot(this.inventory[0], i);
					this.filledContainer[i] = FluidContainerRegistry.getFluidForFilledItem(this.recipeSlot[i]);
					this.recipeOre[i] = SchematicHelper.getSchematicOreSlot(this.inventory[0], i);
				}
				this.needsCache = false;
			}
			if (this.recipeOutput == null)
			{
				this.isActive = false;
				return;
			}
			if (this.canCreate(this.recipeOutput))
			{
				if (this.createItem())
				{
					this.recipeOutput = ItemHelper.findMatchingRecipe(this.crafting, this.worldObj);

					// TODO gamerforEA code start
					if (EventConfig.inList(EventConfig.assemblerBlackList, this.recipeOutput))
						this.recipeOutput = null;
					// TODO gamerforEA code end

					if (this.recipeOutput != null)
					{
						if (this.inventory[1] == null)
							this.inventory[1] = this.recipeOutput.copy();
						else
							this.inventory[1].stackSize += this.recipeOutput.stackSize;
						this.transferOutput();
						this.isActive = true;
					}
				}
				else
				{
					if (this.energyStorage.getEnergyStored() >= PROCESS_ENERGY)
						this.needsCraft = false;
					this.wasActive = true;
					this.isActive = false;
					return;
				}
			}
			else
			{
				if (this.isActive)
					this.wasActive = true;
				this.isActive = false;
			}
		}
	}

	/* GUI METHODS */
	@Override
	public Object getGuiClient(InventoryPlayer inventory)
	{

		return new GuiAssembler(inventory, this);
	}

	@Override
	public Object getGuiServer(InventoryPlayer inventory)
	{

		return new ContainerAssembler(inventory, this);
	}

	@Override
	public FluidTankAdv getTank()
	{

		return this.tank;
	}

	@Override
	public FluidStack getTankFluid()
	{

		return this.tank.getFluid();
	}

	/* NBT METHODS */
	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{

		super.readFromNBT(nbt);
		this.outputTracker = nbt.getInteger("Output");
		this.needsCraft = true;
		this.needsCache = true;
		this.tank.readFromNBT(nbt);
	}

	@Override
	public void writeToNBT(NBTTagCompound nbt)
	{

		super.writeToNBT(nbt);
		nbt.setInteger("Output", this.outputTracker);
		this.tank.writeToNBT(nbt);
	}

	/* NETWORK METHODS */
	@Override
	public PacketCoFHBase getGuiPacket()
	{

		PacketCoFHBase payload = super.getGuiPacket();
		payload.addFluidStack(this.getTankFluid());
		return payload;
	}

	@Override
	protected void handleGuiPacket(PacketCoFHBase payload)
	{

		super.handleGuiPacket(payload);
		this.tank.setFluid(payload.getFluidStack());
	}

	/* IInventory */
	@Override
	public void markDirty()
	{

		this.needsCraft = true;
		// needsCache = true;
		super.markDirty();
	}

	@Override
	public ItemStack decrStackSize(int slot, int amount)
	{

		this.needsCraft = true;
		this.needsCache = this.needsCache || slot == 0;
		return super.decrStackSize(slot, amount);
	}

	@Override
	public void setInventorySlotContents(int slot, ItemStack stack)
	{

		this.needsCraft = true;
		this.needsCache = this.needsCache || slot == 0;

		this.inventory[slot] = stack;

		if (stack != null && stack.stackSize > this.getInventoryStackLimit())
			stack.stackSize = this.getInventoryStackLimit();
	}

	/* IFluidHandler */
	@Override
	public int fill(ForgeDirection from, FluidStack resource, boolean doFill)
	{

		if (from != ForgeDirection.UNKNOWN && !this.sideConfig.allowInsertionSide[this.sideCache[from.ordinal()]])
			return 0;
		int filled = this.tank.fill(resource, doFill);

		if (doFill && filled > 0)
			this.needsCraft = true;
		return filled;
	}

	@Override
	public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain)
	{

		if (from != ForgeDirection.UNKNOWN && !this.sideConfig.allowExtractionSide[this.sideCache[from.ordinal()]])
			return null;
		if (resource == null || !resource.isFluidEqual(this.tank.getFluid()))
			return null;
		return this.tank.drain(resource.amount, doDrain);
	}

	@Override
	public FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain)
	{

		if (from != ForgeDirection.UNKNOWN && !this.sideConfig.allowExtractionSide[this.sideCache[from.ordinal()]])
			return null;
		return this.tank.drain(maxDrain, doDrain);
	}

	@Override
	public boolean canFill(ForgeDirection from, Fluid fluid)
	{

		return true;
	}

	@Override
	public boolean canDrain(ForgeDirection from, Fluid fluid)
	{

		return true;
	}

	@Override
	public FluidTankInfo[] getTankInfo(ForgeDirection from)
	{

		return new FluidTankInfo[] { this.tank.getInfo() };
	}

}
