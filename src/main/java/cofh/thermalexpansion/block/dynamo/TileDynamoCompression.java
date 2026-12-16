package cofh.thermalexpansion.block.dynamo;

import cofh.core.network.PacketCoFHBase;
import cofh.core.util.fluid.FluidTankAdv;
import cofh.thermalexpansion.gui.client.dynamo.GuiDynamoCompression;
import cofh.thermalexpansion.gui.container.ContainerTEBase;
import cpw.mods.fml.common.registry.GameRegistry;
import gnu.trove.map.hash.TObjectIntHashMap;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.*;

public class TileDynamoCompression extends TileDynamoBase implements IFluidHandler
{
	static final int TYPE = BlockDynamo.Types.COMPRESSION.ordinal();
	FluidTankAdv fuelTank = new FluidTankAdv(4000);
	FluidTankAdv coolantTank = new FluidTankAdv(4000);
	FluidStack renderFluid = new FluidStack(FluidRegistry.LAVA, 1000);
	int coolantRF;
	static TObjectIntHashMap<Fluid> fuels = new TObjectIntHashMap();
	static TObjectIntHashMap<Fluid> coolants = new TObjectIntHashMap();

	public static void initialize()
	{
		GameRegistry.registerTileEntity(TileDynamoCompression.class, "thermalexpansion.DynamoCompression");
	}

	@Override
	public int getType()
	{
		return TYPE;
	}

	@Override
	protected boolean canGenerate()
	{
		return this.fuelRF > 0 ? this.coolantRF > 0 || this.coolantTank.getFluidAmount() >= 50 : this.coolantRF > 0 ? this.fuelTank.getFluidAmount() >= 50 : this.fuelTank.getFluidAmount() >= 50 && this.coolantTank.getFluidAmount() >= 50;
	}

	@Override
	protected void generate()
	{
		if (this.fuelRF <= 0)
		{
			this.fuelRF = getFuelEnergy(this.fuelTank.getFluid()) * this.fuelMod / 100;
			this.fuelTank.drain(50, true);
		}

		if (this.coolantRF <= 0)
		{
			this.coolantRF = getCoolantEnergy(this.coolantTank.getFluid()) * this.fuelMod / 100;
			this.coolantTank.drain(50, true);
		}

		int var1 = this.calcEnergy() * this.energyMod;
		this.energyStorage.modifyEnergyStored(var1);
		this.fuelRF -= var1;
		this.coolantRF -= var1;
	}

	@Override
	public IIcon getActiveIcon()
	{
		return this.renderFluid.getFluid().getIcon(this.renderFluid);
	}

	@Override
	public Object getGuiClient(InventoryPlayer var1)
	{
		return new GuiDynamoCompression(var1, this);
	}

	@Override
	public Object getGuiServer(InventoryPlayer var1)
	{
		return new ContainerTEBase(var1, this);
	}

	@Override
	public FluidTankAdv getTank(int var1)
	{
		return var1 == 0 ? this.fuelTank : this.coolantTank;
	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		super.readFromNBT(var1);
		this.coolantRF = var1.getInteger("Coolant");
		this.fuelTank.readFromNBT(var1.getCompoundTag("FuelTank"));
		this.coolantTank.readFromNBT(var1.getCompoundTag("CoolantTank"));
		if (!isValidFuel(this.fuelTank.getFluid()))
			this.fuelTank.setFluid(null);

		if (!isValidCoolant(this.coolantTank.getFluid()))
			this.coolantTank.setFluid(null);

		if (this.fuelTank.getFluid() != null)
			this.renderFluid = this.fuelTank.getFluid();

	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
		var1.setInteger("Coolant", this.coolantRF);
		var1.setTag("FuelTank", this.fuelTank.writeToNBT(new NBTTagCompound()));
		var1.setTag("CoolantTank", this.coolantTank.writeToNBT(new NBTTagCompound()));
	}

	@Override
	public PacketCoFHBase getPacket()
	{
		PacketCoFHBase var1 = super.getPacket();
		var1.addFluidStack(this.fuelTank.getFluid());
		return var1;
	}

	@Override
	public PacketCoFHBase getGuiPacket()
	{
		PacketCoFHBase var1 = super.getGuiPacket();
		var1.addFluidStack(this.fuelTank.getFluid());
		var1.addFluidStack(this.coolantTank.getFluid());
		return var1;
	}

	@Override
	protected void handleGuiPacket(PacketCoFHBase var1)
	{
		super.handleGuiPacket(var1);
		this.fuelTank.setFluid(var1.getFluidStack());
		this.coolantTank.setFluid(var1.getFluidStack());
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
		return var2 != null && (var1.ordinal() != this.facing || this.augmentCoilDuct) ? isValidFuel(var2) ? this.fuelTank.fill(var2, var3) : isValidCoolant(var2) ? this.coolantTank.fill(var2, var3) : 0 : 0;
	}

	@Override
	public FluidStack drain(ForgeDirection var1, FluidStack var2, boolean var3)
	{
		return var2 != null && (this.augmentCoilDuct || var1.ordinal() != this.facing) ? isValidFuel(var2) ? this.fuelTank.drain(var2.amount, var3) : isValidCoolant(var2) ? this.coolantTank.drain(var2.amount, var3) : null : null;
	}

	@Override
	public FluidStack drain(ForgeDirection var1, int var2, boolean var3)
	{
		return !this.augmentCoilDuct && var1.ordinal() == this.facing ? null : this.fuelTank.getFluidAmount() <= 0 ? this.coolantTank.drain(var2, var3) : this.fuelTank.drain(var2, var3);
	}

	@Override
	public FluidTankInfo[] getTankInfo(ForgeDirection var1)
	{
		return new FluidTankInfo[] { this.fuelTank.getInfo(), this.coolantTank.getInfo() };
	}

	public static boolean isValidFuel(FluidStack var0)
	{
		return var0 != null && fuels.containsKey(var0.getFluid());
	}

	public static boolean isValidCoolant(FluidStack var0)
	{
		return var0 != null && coolants.containsKey(var0.getFluid());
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

	public static boolean addCoolant(Fluid var0, int var1)
	{
		if (var0 != null && var1 >= 10000 && var1 <= 200000000)
		{
			coolants.put(var0, var1 / 20);
			return true;
		}
		return false;
	}

	public static boolean removeFuel(Fluid var0)
	{
		fuels.remove(var0);
		return true;
	}

	public static boolean removeCoolant(Fluid var0)
	{
		coolants.remove(var0);
		return true;
	}

	public static int getFuelEnergy(FluidStack var0)
	{
		return var0 == null ? 0 : fuels.get(var0.getFluid());
	}

	public static int getCoolantEnergy(FluidStack var0)
	{
		return var0 == null ? 0 : coolants.get(var0.getFluid());
	}
}
