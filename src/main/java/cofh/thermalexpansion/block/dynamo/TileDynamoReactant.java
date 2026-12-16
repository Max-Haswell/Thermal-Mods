package cofh.thermalexpansion.block.dynamo;

import cofh.core.CoFHProps;
import cofh.core.network.PacketCoFHBase;
import cofh.core.util.fluid.FluidTankAdv;
import cofh.lib.inventory.ComparableItemStack;
import cofh.lib.util.helpers.ItemHelper;
import cofh.thermalexpansion.gui.client.dynamo.GuiDynamoReactant;
import cofh.thermalexpansion.gui.container.dynamo.ContainerDynamoReactant;
import cpw.mods.fml.common.registry.GameRegistry;
import gnu.trove.map.hash.TObjectIntHashMap;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.*;

public class TileDynamoReactant extends TileDynamoBase implements IFluidHandler
{
	static final int TYPE = BlockDynamo.Types.REACTANT.ordinal();
	FluidTankAdv tank = new FluidTankAdv(4000);
	FluidStack renderFluid = new FluidStack(FluidRegistry.LAVA, 1000);
	int reactantRF;
	int currentReactantRF;
	int reactantMod = 100;
	static int sugarRF = 16000;
	static int gunpowderRF = 160000;
	static int blazePowderRF = 640000;
	static int ghastTearRF = 1600000;
	static int netherStarRF = 6400000;
	static TObjectIntHashMap<Fluid> fuels = new TObjectIntHashMap();
	static TObjectIntHashMap<ComparableItemStack> reactants = new TObjectIntHashMap();

	public static void initialize()
	{
		GameRegistry.registerTileEntity(TileDynamoReactant.class, "thermalexpansion.DynamoReactant");
	}

	public TileDynamoReactant()
	{
		this.inventory = new ItemStack[1];
	}

	@Override
	public int getType()
	{
		return TYPE;
	}

	@Override
	protected boolean canGenerate()
	{
		return this.fuelRF > 0 ? this.reactantRF > 0 || getReactantEnergy(this.inventory[0]) > 0 : this.reactantRF > 0 ? this.tank.getFluidAmount() >= 50 : this.tank.getFluidAmount() >= 50 && getReactantEnergy(this.inventory[0]) > 0;
	}

	@Override
	protected void generate()
	{
		if (this.fuelRF <= 0)
		{
			this.fuelRF = getFuelEnergy(this.tank.getFluid()) * this.reactantMod / 100 * this.fuelMod / 100;
			this.tank.drain(50, true);
		}

		if (this.reactantRF <= 0)
		{
			int var1 = getReactantEnergy(this.inventory[0]) / 100 * this.fuelMod;
			this.reactantMod = getReactantMod(this.inventory[0]);
			this.reactantRF += var1;
			this.currentReactantRF = var1;
			this.inventory[0] = ItemHelper.consumeItem(this.inventory[0]);
		}

		int var2 = this.calcEnergy() * this.energyMod;
		this.energyStorage.modifyEnergyStored(var2);
		this.fuelRF -= var2;
		this.reactantRF -= var2;
	}

	@Override
	public IIcon getActiveIcon()
	{
		return this.renderFluid.getFluid().getIcon();
	}

	@Override
	public Object getGuiClient(InventoryPlayer var1)
	{
		return new GuiDynamoReactant(var1, this);
	}

	@Override
	public Object getGuiServer(InventoryPlayer var1)
	{
		return new ContainerDynamoReactant(var1, this);
	}

	@Override
	public int getScaledDuration(int var1)
	{
		if (this.currentReactantRF <= 0)
			this.currentReactantRF = sugarRF;

		return this.reactantRF * var1 / this.currentReactantRF;
	}

	@Override
	public FluidTankAdv getTank(int var1)
	{
		return this.tank;
	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		super.readFromNBT(var1);
		this.currentReactantRF = var1.getInteger("ReactMax");
		this.reactantRF = var1.getInteger("React");
		this.tank.readFromNBT(var1);
		if (!isValidFuel(this.tank.getFluid()))
			this.tank.setFluid(null);

		if (this.tank.getFluid() != null)
			this.renderFluid = this.tank.getFluid();

		if (this.currentReactantRF <= 0)
			this.currentReactantRF = sugarRF;

	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
		var1.setInteger("ReactMax", this.currentReactantRF);
		var1.setInteger("React", this.reactantRF);
		this.tank.writeToNBT(var1);
	}

	@Override
	public PacketCoFHBase getPacket()
	{
		PacketCoFHBase var1 = super.getPacket();
		var1.addFluidStack(this.tank.getFluid());
		return var1;
	}

	@Override
	public PacketCoFHBase getGuiPacket()
	{
		PacketCoFHBase var1 = super.getGuiPacket();
		var1.addFluidStack(this.tank.getFluid());
		var1.addInt(this.reactantRF);
		var1.addInt(this.currentReactantRF);
		return var1;
	}

	@Override
	protected void handleGuiPacket(PacketCoFHBase var1)
	{
		super.handleGuiPacket(var1);
		this.tank.setFluid(var1.getFluidStack());
		this.reactantRF = var1.getInt();
		this.currentReactantRF = var1.getInt();
	}

	@Override
	public void handleTilePacket(PacketCoFHBase packet, boolean isServer)
	{
		super.handleTilePacket(packet, isServer);

		// TODO gamerforEA code start
		if (isServer)
		{
			packet.getFluidStack();
			return;
		}
		// TODO gamerforEA code end

		this.renderFluid = packet.getFluidStack();
		if (this.renderFluid == null)
			this.renderFluid = new FluidStack(FluidRegistry.LAVA, 1000);

	}

	@Override
	public int fill(ForgeDirection var1, FluidStack var2, boolean var3)
	{
		return var2 != null && (this.augmentCoilDuct || var1.ordinal() != this.facing) ? isValidFuel(var2) ? this.tank.fill(var2, var3) : 0 : 0;
	}

	@Override
	public FluidStack drain(ForgeDirection var1, FluidStack var2, boolean var3)
	{
		return var2 != null && (this.augmentCoilDuct || var1.ordinal() != this.facing) ? isValidFuel(var2) ? this.tank.drain(var2.amount, var3) : null : null;
	}

	@Override
	public FluidStack drain(ForgeDirection var1, int var2, boolean var3)
	{
		return !this.augmentCoilDuct && var1.ordinal() == this.facing ? null : this.tank.drain(var2, var3);
	}

	@Override
	public FluidTankInfo[] getTankInfo(ForgeDirection var1)
	{
		return new FluidTankInfo[] { this.tank.getInfo() };
	}

	@Override
	public boolean isItemValidForSlot(int var1, ItemStack var2)
	{
		return getReactantEnergy(var2) > 0;
	}

	@Override
	public int[] getAccessibleSlotsFromSide(int var1)
	{
		return var1 == this.facing && !this.augmentCoilDuct ? CoFHProps.EMPTY_INVENTORY : SLOTS;
	}

	public static boolean isValidFuel(FluidStack var0)
	{
		return var0 != null && fuels.containsKey(var0.getFluid());
	}

	public static boolean isValidReactant(ItemStack var0)
	{
		return var0 != null && reactants.containsKey(new ComparableItemStack(var0));
	}

	public static boolean addFuel(Fluid var0, int var1)
	{
		if (var0 != null && var1 >= 10000 && var1 <= 200000000)
		{
			fuels.put(var0, var1 / 20);
			return true;
		}
		return false;
	}

	public static boolean addReactant(ItemStack var0, int var1)
	{
		if (var0 != null && var1 >= 10000 && var1 <= 200000000)
		{
			reactants.put(new ComparableItemStack(var0), var1);
			return true;
		}
		return false;
	}

	public static boolean removeFuel(Fluid var0)
	{
		fuels.remove(var0);
		return true;
	}

	public static boolean removeReactant(ItemStack var0)
	{
		reactants.remove(var0);
		return true;
	}

	public static int getFuelEnergy(FluidStack var0)
	{
		return var0 == null ? 0 : fuels.get(var0.getFluid());
	}

	public static int getReactantEnergy(ItemStack var0)
	{
		return var0 == null ? 0 : reactants.get(new ComparableItemStack(var0));
	}

	public static int getReactantMod(ItemStack var0)
	{
		return var0 == null ? 0 : 100;
	}

	static
	{
		addReactant(new ItemStack(Items.sugar, 1, 0), 16000);
		addReactant(new ItemStack(Items.gunpowder, 1, 0), 160000);
		addReactant(new ItemStack(Items.blaze_powder, 1, 0), 640000);
		addReactant(new ItemStack(Items.ghast_tear, 1, 0), 1600000);
		addReactant(new ItemStack(Items.nether_star, 1, 0), 6400000);
	}
}
