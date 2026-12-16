package cofh.thermalexpansion.block.device;

import cofh.api.inventory.IInventoryConnection;
import cofh.core.CoFHProps;
import cofh.core.entity.CoFHFakePlayer;
import cofh.lib.util.helpers.BlockHelper;
import cofh.lib.util.helpers.FluidHelper;
import cofh.lib.util.helpers.InventoryHelper;
import cofh.lib.util.helpers.ServerHelper;
import cofh.thermalexpansion.block.TileTEBase;
import cofh.thermalexpansion.gui.client.device.GuiBreaker;
import cofh.thermalexpansion.gui.container.ContainerTEBase;
import com.gamerforea.cofh.EventConfig;
import com.gamerforea.cofh.ModUtils;
import com.gamerforea.eventhelper.fake.FakePlayerContainer;
import com.gamerforea.eventhelper.fake.FakePlayerContainerTileEntity;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import java.util.LinkedList;

public class TileBreaker extends TileDeviceBase implements IFluidHandler, IInventoryConnection
{
	CoFHFakePlayer myFakePlayer;
	LinkedList<ItemStack> stuffedItems = new LinkedList();
	public boolean augmentFluid;

	// TODO gamerforEA code start
	public final FakePlayerContainer fake = new FakePlayerContainerTileEntity(ModUtils.profile, this);
	// TODO gamerforEA code end

	public static void initialize()
	{
		int var0 = BlockDevice.Types.BREAKER.ordinal();
		defaultSideConfig[var0] = new TileTEBase.SideConfig();
		defaultSideConfig[var0].numConfig = 2;
		defaultSideConfig[var0].slotGroups = new int[][] { new int[0], new int[0] };
		defaultSideConfig[var0].allowInsertionSide = new boolean[] { false, false };
		defaultSideConfig[var0].allowExtractionSide = new boolean[] { false, false };
		defaultSideConfig[var0].allowInsertionSlot = new boolean[0];
		defaultSideConfig[var0].allowExtractionSlot = new boolean[0];
		defaultSideConfig[var0].sideTex = new int[] { 0, 4 };
		defaultSideConfig[var0].defaultSides = new byte[] { (byte) 0, (byte) 0, (byte) 0, (byte) 0, (byte) 0, (byte) 0 };
		GameRegistry.registerTileEntity(TileBreaker.class, "thermalexpansion.Breaker");
	}

	public TileBreaker()
	{
		super(BlockDevice.Types.BREAKER);
	}

	@Override
	public void cofh_validate()
	{
		if (ServerHelper.isServerWorld(this.worldObj))
			// TODO gamerforEA add GameProfile parameter
			this.myFakePlayer = new CoFHFakePlayer((WorldServer) this.worldObj, this.fake.getProfile());

		super.cofh_validate();
	}

	@Override
	public void setDefaultSides()
	{
		this.sideCache = this.getDefaultSides();
		this.sideCache[this.facing ^ 1] = 1;
	}

	@Override
	public void updateEntity()
	{
		if (!ServerHelper.isClientWorld(this.worldObj))
			if (this.worldObj.getTotalWorldTime() % 16L == 0L && this.redstoneControlOrDisable())
			{
				if (!this.isEmpty())
					this.outputBuffer();

				if (this.isEmpty())
					this.breakBlock();
			}
	}

	public boolean isEmpty()
	{
		return this.stuffedItems.size() == 0;
	}

	public void breakBlock()
	{
		int[] coords = BlockHelper.getAdjacentCoordinatesForSide(this.xCoord, this.yCoord, this.zCoord, this.facing);

		// TODO gamerforEA code start
		if (this.fake.cantBreak(coords[0], coords[1], coords[2]))
			return;
		// TODO gamerforEA code end

		Block block = this.worldObj.getBlock(coords[0], coords[1], coords[2]);

		// TODO gamerforEA code start
		int meta = this.worldObj.getBlockMetadata(coords[0], coords[1], coords[2]);
		if (EventConfig.inList(EventConfig.breakerBlackList, block, meta))
			return;
		// TODO gamerforEA code end

		FluidStack fluidStack = this.augmentFluid ? FluidHelper.getFluidFromWorld(this.worldObj, coords[0], coords[1], coords[2], true) : null;
		if (fluidStack != null)
		{
			for (int side = 0; side < 6 && fluidStack.amount > 0; ++side)
			{
				if (this.sideCache[side] == 1)
					fluidStack.amount -= FluidHelper.insertFluidIntoAdjacentFluidHandler(this, side, fluidStack, true);
			}

			this.worldObj.setBlockToAir(coords[0], coords[1], coords[2]);
		}
		else if (CoFHFakePlayer.isBlockBreakable(this.myFakePlayer, this.worldObj, coords[0], coords[1], coords[2]))
			this.stuffedItems.addAll(BlockHelper.breakBlock(this.worldObj, this.myFakePlayer, coords[0], coords[1], coords[2], block, 0, true, false));
	}

	public void outputBuffer()
	{
		for (int var1 = 0; var1 < 6; ++var1)
		{
			if (var1 != this.facing && this.sideCache[var1] == 1)
			{
				int[] var2 = BlockHelper.getAdjacentCoordinatesForSide(this.xCoord, this.yCoord, this.zCoord, var1);
				TileEntity var3 = this.worldObj.getTileEntity(var2[0], var2[1], var2[2]);
				if (InventoryHelper.isInsertion(var3))
				{
					LinkedList var4 = new LinkedList();

					for (ItemStack var6 : this.stuffedItems)
					{
						if (var6 != null && var6.getItem() != null)
							var6 = InventoryHelper.addToInsertion(var3, var1, var6);
						else
							var6 = null;

						if (var6 != null)
							var4.add(var6);
					}

					this.stuffedItems = var4;
				}
			}
		}

	}

	@Override
	public Object getGuiClient(InventoryPlayer var1)
	{
		return new GuiBreaker(var1, this);
	}

	@Override
	public Object getGuiServer(InventoryPlayer var1)
	{
		return new ContainerTEBase(var1, this);
	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		super.readFromNBT(var1);
		NBTTagList var2 = var1.getTagList("StuffedInv", 10);
		this.stuffedItems.clear();

		for (int var3 = 0; var3 < var2.tagCount(); ++var3)
		{
			NBTTagCompound var4 = var2.getCompoundTagAt(var3);
			this.stuffedItems.add(ItemStack.loadItemStackFromNBT(var4));
		}

		// TODO gamerforEA code start
		this.fake.readFromNBT(var1);
		// TODO gamerforEA code end
	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
		new NBTTagList();
		NBTTagList var2 = new NBTTagList();

		for (int var3 = 0; var3 < this.stuffedItems.size(); ++var3)
		{
			if (this.stuffedItems.get(var3) != null)
			{
				NBTTagCompound var4 = new NBTTagCompound();
				this.stuffedItems.get(var3).writeToNBT(var4);
				var2.appendTag(var4);
			}
		}

		var1.setTag("StuffedInv", var2);

		// TODO gamerforEA code start
		this.fake.writeToNBT(var1);
		// TODO gamerforEA code end
	}

	@Override
	public int fill(ForgeDirection var1, FluidStack var2, boolean var3)
	{
		return 0;
	}

	@Override
	public FluidStack drain(ForgeDirection var1, FluidStack var2, boolean var3)
	{
		return null;
	}

	@Override
	public FluidStack drain(ForgeDirection var1, int var2, boolean var3)
	{
		return null;
	}

	@Override
	public boolean canFill(ForgeDirection var1, Fluid var2)
	{
		return false;
	}

	@Override
	public boolean canDrain(ForgeDirection var1, Fluid var2)
	{
		return false;
	}

	@Override
	public FluidTankInfo[] getTankInfo(ForgeDirection var1)
	{
		return CoFHProps.EMPTY_TANK_INFO;
	}

	@Override
	public ConnectionType canConnectInventory(ForgeDirection var1)
	{
		return var1 != ForgeDirection.UNKNOWN && var1.ordinal() != this.facing && this.sideCache[var1.ordinal()] == 1 ? ConnectionType.FORCE : ConnectionType.DEFAULT;
	}
}
