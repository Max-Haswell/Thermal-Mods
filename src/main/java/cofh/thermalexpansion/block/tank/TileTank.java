package cofh.thermalexpansion.block.tank;

import cofh.api.tileentity.ITileInfo;
import cofh.core.network.PacketCoFHBase;
import cofh.core.util.fluid.FluidTankAdv;
import cofh.lib.util.helpers.*;
import cofh.thermalexpansion.ThermalExpansion;
import cofh.thermalexpansion.block.TileTEBase;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import java.util.List;

public class TileTank extends TileTEBase implements IFluidHandler, ITileInfo
{
	protected static final int UPDATE_FACTOR = 4;
	public static final int RENDER_LEVELS = 128;
	public static int[] CAPACITY = { 1000, 8000, 32000, 128000, 512000 };
	int compareTracker;
	int lastDisplayLevel;
	FluidTankAdv tank;
	public byte mode;
	public byte type;
	boolean cached = false;
	boolean[] adjacentTanks = new boolean[2];
	IFluidHandler[] adjacentHandlers = new IFluidHandler[2];

	public static void initialize()
	{
		GameRegistry.registerTileEntity(TileTank.class, "thermalexpansion.Tank");
	}

	public TileTank()
	{
		this.tank = new FluidTankAdv(CAPACITY[1]);
	}

	public TileTank(int var1)
	{
		this.tank = new FluidTankAdv(CAPACITY[var1]);
		this.type = (byte) var1;
	}

	@Override
	public String getName()
	{
		return "tile.thermalexpansion.tank." + BlockTank.NAMES[this.getType()] + ".name";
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

	@Override
	public int getLightValue()
	{
		if (this.tank.getFluid() != null && this.tank.getFluid().getFluid() != null)
		{
			int var1 = this.tank.getFluid().getFluid().getLuminosity();
			return this.tank.getFluidAmount() <= CAPACITY[this.type] / 4 ? var1 >> 1 : this.tank.getFluidAmount() >= CAPACITY[this.type] * 3 / 4 ? var1 : (var1 >> 1) + (var1 - (var1 >> 1)) * (this.tank.getFluidAmount() - (CAPACITY[this.type] >> 2)) / (CAPACITY[this.type] >> 1);
		}
		return 0;
	}

	@Override
	public boolean onWrench(EntityPlayer var1, int var2)
	{
		this.mode = (byte) (++this.mode % 2);
		this.sendUpdatePacket(Side.CLIENT);
		return true;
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
		this.updateAdjacentHandlers();
	}

	@Override
	public void updateEntity()
	{
		if (!ServerHelper.isClientWorld(this.worldObj))
		{
			if (!this.cached)
				this.onNeighborBlockChange();

			if (this.mode == 1)
				this.transferFluid();

			if (this.timeCheck())
			{
				int var1 = this.getScaledFluidStored(15);
				if (var1 != this.compareTracker)
				{
					this.compareTracker = var1;
					this.callNeighborTileChange();
				}
			}

			if (this.timeCheckEighth())
				this.updateRender();

			super.updateEntity();
		}
	}

	@Override
	public void invalidate()
	{
		this.cached = false;
		super.invalidate();
	}

	protected int getScaledFluidStored(int var1)
	{
		return this.tank.getFluid() == null ? 0 : this.tank.getFluid().amount * var1 / this.tank.getCapacity();
	}

	protected void transferFluid()
	{
		if (this.tank.getFluidAmount() > 0 && this.adjacentHandlers[0] != null)
		{
			this.tank.drain(this.adjacentHandlers[0].fill(ForgeDirection.VALID_DIRECTIONS[1], new FluidStack(this.tank.getFluid(), Math.min(1000, this.tank.getFluidAmount())), true), true);
			if (this.tank.getFluidAmount() <= 0)
				this.updateRender();

		}
	}

	protected void updateAdjacentHandlers()
	{
		byte var1 = this.mode;
		TileEntity var2 = BlockHelper.getAdjacentTileEntity(this, 0);
		if (FluidHelper.isFluidHandler(var2))
		{
			this.adjacentHandlers[0] = (IFluidHandler) var2;
			if (var2 instanceof TileTank)
			{
				this.mode = 1;
				this.adjacentTanks[0] = true;
			}
			else
				this.adjacentTanks[0] = false;
		}
		else
		{
			this.adjacentHandlers[0] = null;
			this.adjacentTanks[0] = false;
		}

		var2 = BlockHelper.getAdjacentTileEntity(this, 1);
		if (FluidHelper.isFluidHandler(var2))
		{
			this.adjacentHandlers[1] = (IFluidHandler) var2;
			this.adjacentTanks[1] = var2 instanceof TileTank;
		}
		else
		{
			this.adjacentHandlers[1] = null;
			this.adjacentTanks[1] = false;
		}

		if (var1 != this.mode)
			this.sendUpdatePacket(Side.CLIENT);

	}

	public int getTankCapacity()
	{
		return this.tank.getCapacity();
	}

	public int getTankFluidAmount()
	{
		return this.tank.getFluidAmount();
	}

	public FluidStack getTankFluid()
	{
		return this.tank.getFluid();
	}

	public void calcLastDisplay()
	{
		this.lastDisplayLevel = (int) ((float) this.tank.getFluidAmount() / (float) CAPACITY[this.type] * 127.0F);
	}

	public void updateRender()
	{
		int var1 = 0;
		int var2 = this.getLightValue();
		if (this.tank.getFluidAmount() > 0)
		{
			var1 = (int) ((float) this.tank.getFluidAmount() / (float) CAPACITY[this.type] * 127.0F);
			if (var1 == 0)
				var1 = 1;

			if (this.lastDisplayLevel == 0)
			{
				this.lastDisplayLevel = var1;
				this.sendUpdatePacket(Side.CLIENT);
			}
		}
		else if (this.lastDisplayLevel != 0)
		{
			this.lastDisplayLevel = 0;
			this.sendUpdatePacket(Side.CLIENT);
		}

		if (var1 <= this.lastDisplayLevel - 4)
		{
			this.lastDisplayLevel = var1;
			this.sendUpdatePacket(Side.CLIENT);
		}
		else if (var1 >= this.lastDisplayLevel + 4)
		{
			this.lastDisplayLevel = var1;
			this.sendUpdatePacket(Side.CLIENT);
		}

		if (var2 != this.getLightValue())
			this.updateLighting();

	}

	@Override
	public boolean hasGui()
	{
		return false;
	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		super.readFromNBT(var1);
		this.type = var1.getByte("Type");
		this.mode = var1.getByte("Mode");
		this.tank = new FluidTankAdv(CAPACITY[this.type]);
		this.tank.readFromNBT(var1);
	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
		var1.setByte("Type", this.type);
		var1.setByte("Mode", this.mode);
		this.tank.writeToNBT(var1);
	}

	@Override
	public PacketCoFHBase getPacket()
	{
		PacketCoFHBase var1 = super.getPacket();
		var1.addByte(this.type);
		var1.addByte(this.mode);
		var1.addFluidStack(this.tank.getFluid());
		return var1;
	}

	@Override
	public void handleTilePacket(PacketCoFHBase packet, boolean isServer)
	{
		super.handleTilePacket(packet, isServer);

		// TODO gamerforEA code start
		if (isServer)
		{
			packet.getByte();
			packet.getByte();
			packet.getFluidStack();
			return;
		}
		// TODO gamerforEA code end

		this.type = packet.getByte();
		this.mode = packet.getByte();
		this.tank.setFluid(packet.getFluidStack());
	}

	@Override
	public int fill(ForgeDirection var1, FluidStack var2, boolean var3)
	{
		if (var1.ordinal() == 0 && this.mode == 1 && !this.adjacentTanks[0])
			return 0;
		int var4 = this.tank.fill(var2, var3);
		if (var1.ordinal() != 1 && this.adjacentHandlers[1] != null && this.adjacentTanks[1])
		{
			if (var4 == 0)
				return this.adjacentHandlers[1].fill(ForgeDirection.DOWN, var2, var3);

			if (var4 != var2.amount)
			{
				FluidStack var5 = var2.copy();
				var5.amount -= var4;
				return var4 + this.adjacentHandlers[1].fill(ForgeDirection.DOWN, var5, var3);
			}
		}

		return var4;
	}

	@Override
	public FluidStack drain(ForgeDirection var1, FluidStack var2, boolean var3)
	{
		return var1.ordinal() == 0 && this.mode == 1 ? null : this.tank.drain(var2, var3);
	}

	@Override
	public FluidStack drain(ForgeDirection var1, int var2, boolean var3)
	{
		return var1.ordinal() == 0 && this.mode == 1 ? null : this.tank.drain(var2, var3);
	}

	@Override
	public boolean canFill(ForgeDirection var1, Fluid var2)
	{
		return true;
	}

	@Override
	public boolean canDrain(ForgeDirection var1, Fluid var2)
	{
		return true;
	}

	@Override
	public FluidTankInfo[] getTankInfo(ForgeDirection var1)
	{
		return new FluidTankInfo[] { this.tank.getInfo() };
	}

	@Override
	public void getTileInfo(List<IChatComponent> var1, ForgeDirection var2, EntityPlayer var3, boolean var4)
	{
		if (!var4)
			if (this.tank.getFluid() != null)
			{
				var1.add(new ChatComponentText(StringHelper.localize("info.cofh.fluid") + ": " + StringHelper.getFluidName(this.tank.getFluid())));
				var1.add(new ChatComponentText(StringHelper.localize("info.cofh.amount") + ": " + this.tank.getFluidAmount() + "/" + this.tank.getCapacity() + " mB"));
			}
			else
				var1.add(new ChatComponentText(StringHelper.localize("info.cofh.fluid") + ": " + StringHelper.localize("info.cofh.empty")));
	}

	static
	{
		String var0 = "Tank.";
		CAPACITY[4] = MathHelper.clamp(ThermalExpansion.config.get(var0 + StringHelper.titleCase(BlockTank.NAMES[4]), "Capacity", CAPACITY[4]), CAPACITY[4] / 8, 1000000000);
		CAPACITY[3] = MathHelper.clamp(ThermalExpansion.config.get(var0 + StringHelper.titleCase(BlockTank.NAMES[3]), "Capacity", CAPACITY[3]), CAPACITY[3] / 8, CAPACITY[4]);
		CAPACITY[2] = MathHelper.clamp(ThermalExpansion.config.get(var0 + StringHelper.titleCase(BlockTank.NAMES[2]), "Capacity", CAPACITY[2]), CAPACITY[2] / 8, CAPACITY[3]);
		CAPACITY[1] = MathHelper.clamp(ThermalExpansion.config.get(var0 + StringHelper.titleCase(BlockTank.NAMES[1]), "Capacity", CAPACITY[1]), CAPACITY[1] / 8, CAPACITY[2]);
	}
}
