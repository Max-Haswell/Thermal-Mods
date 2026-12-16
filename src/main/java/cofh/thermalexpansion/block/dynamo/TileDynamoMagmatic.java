package cofh.thermalexpansion.block.dynamo;

import cofh.core.network.PacketCoFHBase;
import cofh.core.util.fluid.FluidTankAdv;
import cofh.thermalexpansion.gui.client.dynamo.GuiDynamoMagmatic;
import cofh.thermalexpansion.gui.container.ContainerTEBase;
import cpw.mods.fml.common.registry.GameRegistry;
import gnu.trove.map.hash.TObjectIntHashMap;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.*;

public class TileDynamoMagmatic extends TileDynamoBase implements IFluidHandler
{
	static final int TYPE = BlockDynamo.Types.MAGMATIC.ordinal();
	FluidTankAdv tank = new FluidTankAdv(4000);
	FluidStack renderFluid = new FluidStack(FluidRegistry.LAVA, 1000);
	static TObjectIntHashMap<Fluid> fuels = new TObjectIntHashMap();

	public static void initialize()
	{
		GameRegistry.registerTileEntity(TileDynamoMagmatic.class, "thermalexpansion.DynamoMagmatic");
	}

	@Override
	public int getType()
	{
		return TYPE;
	}

	@Override
	public int getLightValue()
	{
		return this.isActive ? 14 : 0;
	}

	@Override
	protected boolean canGenerate()
	{
		return this.fuelRF > 0 || this.tank.getFluidAmount() >= 50;
	}

	@Override
	public void generate()
	{
		if (this.fuelRF <= 0)
		{
			this.fuelRF += getFuelEnergy(this.tank.getFluid()) * this.fuelMod / 100;
			this.tank.drain(50, true);
		}

		int var1 = this.calcEnergy() * this.energyMod;
		this.energyStorage.modifyEnergyStored(var1);
		this.fuelRF -= var1;
	}

	@Override
	public IIcon getActiveIcon()
	{
		return this.renderFluid.getFluid().getIcon(this.renderFluid);
	}

	@Override
	public Object getGuiClient(InventoryPlayer var1)
	{
		return new GuiDynamoMagmatic(var1, this);
	}

	@Override
	public Object getGuiServer(InventoryPlayer var1)
	{
		return new ContainerTEBase(var1, this);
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
		this.tank.readFromNBT(var1);
		if (!isValidFuel(this.tank.getFluid()))
			this.tank.setFluid(null);

		if (this.tank.getFluid() != null)
			this.renderFluid = this.tank.getFluid();

	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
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
		return var1;
	}

	@Override
	protected void handleGuiPacket(PacketCoFHBase var1)
	{
		super.handleGuiPacket(var1);
		this.tank.setFluid(var1.getFluidStack());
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

	public static boolean isValidFuel(FluidStack var0)
	{
		return var0 != null && fuels.containsKey(var0.getFluid());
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

	public static boolean removeFuel(Fluid var0)
	{
		fuels.remove(var0);
		return true;
	}

	public static int getFuelEnergy(FluidStack var0)
	{
		return var0 == null ? 0 : fuels.get(var0.getFluid());
	}
}
