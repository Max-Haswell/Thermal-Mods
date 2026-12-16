package cofh.thermalexpansion.block.strongbox;

import cofh.api.inventory.IInventoryRetainer;
import cofh.api.tileentity.IReconfigurableFacing;
import cofh.core.CoFHProps;
import cofh.core.network.PacketCoFHBase;
import cofh.lib.util.helpers.BlockHelper;
import cofh.lib.util.helpers.MathHelper;
import cofh.lib.util.helpers.ServerHelper;
import cofh.thermalexpansion.ThermalExpansion;
import cofh.thermalexpansion.block.TileInventory;
import cofh.thermalexpansion.gui.client.GuiStrongbox;
import cofh.thermalexpansion.gui.container.ContainerStrongbox;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;

public class TileStrongbox extends TileInventory implements IReconfigurableFacing, ISidedInventory, IInventoryRetainer
{
	public static boolean enableSecurity = true;
	public byte type = 1;
	public byte enchant = 0;
	public byte facing = 3;
	public double prevLidAngle;
	public double lidAngle;
	public int numUsingPlayers;

	public static void initialize()
	{
		GameRegistry.registerTileEntity(TileStrongbox.class, "thermalexpansion.Strongbox");
		configure();
	}

	public static void configure()
	{
		String var0 = "Enable this to allow for Strongboxes to be securable.";
		enableSecurity = ThermalExpansion.config.get("Security", "Strongbox.All.Securable", enableSecurity, var0);
	}

	public TileStrongbox()
	{
	}

	public TileStrongbox(int var1)
	{
		this.type = (byte) var1;
		this.createInventory();
	}

	@Override
	public String getName()
	{
		return "tile.thermalexpansion.strongbox." + BlockStrongbox.NAMES[this.getType()] + ".name";
	}

	@Override
	public int getType()
	{
		return this.type;
	}

	@Override
	public boolean enableSecurity()
	{
		return enableSecurity;
	}

	@Override
	public boolean onWrench(EntityPlayer var1, int var2)
	{
		return this.rotateBlock();
	}

	@Override
	public boolean receiveClientEvent(int var1, int var2)
	{
		if (var1 == 1)
		{
			this.numUsingPlayers = var2;
			return true;
		}
		return false;
	}

	@Override
	public void updateEntity()
	{
		this.getNumPlayers();
		if (this.numUsingPlayers > 0 && !this.worldObj.isRemote && this.worldObj.getTotalWorldTime() % 200L == 0L)
			this.worldObj.addBlockEvent(this.xCoord, this.yCoord, this.zCoord, this.getBlockType(), 1, this.numUsingPlayers);

		this.prevLidAngle = this.lidAngle;
		this.lidAngle = MathHelper.approachLinear(this.lidAngle, this.numUsingPlayers > 0 ? 1.0D : 0.0D, 0.1D);
		if (this.prevLidAngle >= 0.5D && this.lidAngle < 0.5D)
			this.worldObj.playSoundEffect((double) this.xCoord + 0.5D, (double) this.yCoord + 0.5D, (double) this.zCoord + 0.5D, "random.chestclosed", 0.5F, this.worldObj.rand.nextFloat() * 0.1F + 0.9F);
		else if (this.prevLidAngle == 0.0D && this.lidAngle > 0.0D)
			this.worldObj.playSoundEffect((double) this.xCoord + 0.5D, (double) this.yCoord + 0.5D, (double) this.zCoord + 0.5D, "random.chestopen", 0.5F, this.worldObj.rand.nextFloat() * 0.1F + 0.9F);

	}

	public double getRadianLidAngle(float var1)
	{
		double var2 = MathHelper.interpolate(this.prevLidAngle, this.lidAngle, (double) var1);
		var2 = 1.0D - var2;
		var2 = 1.0D - var2 * var2 * var2;
		return var2 * 3.141592653589793D * -0.5D;
	}

	public int getStorageIndex()
	{
		return this.type > 0 ? Math.min(2 * this.type + this.enchant, CoFHProps.STORAGE_SIZE.length - 1) : 0;
	}

	public void createInventory()
	{
		this.inventory = new ItemStack[CoFHProps.STORAGE_SIZE[this.getStorageIndex()]];
	}

	public void getNumPlayers()
	{
		if (!ServerHelper.isClientWorld(this.worldObj))
			if (this.numUsingPlayers != 0 && (this.worldObj.getTotalWorldTime() + (long) this.xCoord + (long) this.yCoord + (long) this.zCoord) % 200L == 0L)
			{
				this.numUsingPlayers = 0;
				float var1 = 5.0F;

				for (EntityPlayer var4 : (Iterable<? extends EntityPlayer>) this.worldObj.getEntitiesWithinAABB(EntityPlayer.class, AxisAlignedBB.getBoundingBox((double) ((float) this.xCoord - var1), (double) ((float) this.yCoord - var1), (double) ((float) this.zCoord - var1), (double) ((float) (this.xCoord + 1) + var1), (double) ((float) (this.yCoord + 1) + var1), (double) ((float) (this.zCoord + 1) + var1))))
				{
					if (var4.openContainer instanceof ContainerStrongbox)
					{
						TileStrongbox var5 = ((ContainerStrongbox) var4.openContainer).getTile();
						if (var5 == this)
							++this.numUsingPlayers;
					}
				}
			}
	}

	@Override
	public Object getGuiClient(InventoryPlayer var1)
	{
		return new GuiStrongbox(var1, this);
	}

	@Override
	public Object getGuiServer(InventoryPlayer var1)
	{
		return new ContainerStrongbox(var1, this);
	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		this.type = var1.getByte("Type");
		this.enchant = var1.getByte("Enchant");
		this.facing = var1.getByte("Facing");
		if (this.type > 0)
			this.inventory = new ItemStack[CoFHProps.STORAGE_SIZE[this.getStorageIndex()]];
		else
			this.inventory = new ItemStack[1];

		super.readFromNBT(var1);
	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
		var1.setByte("Type", this.type);
		var1.setByte("Enchant", this.enchant);
		var1.setByte("Facing", this.facing);
	}

	@Override
	public PacketCoFHBase getPacket()
	{
		PacketCoFHBase var1 = super.getPacket();
		var1.addByte(this.type);
		var1.addByte(this.enchant);
		var1.addByte(this.facing);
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
		{
			packet.getByte();
			packet.getByte();
			packet.getByte();
			return;
		}
		// TODO gamerforEA code end

		this.type = packet.getByte();
		byte prevEnchant = this.enchant;
		this.enchant = packet.getByte();
		if (!isServer)
		{
			this.facing = packet.getByte();
			if (this.enchant != prevEnchant || this.inventory.length <= 0)
				this.createInventory();
		}
		else
			packet.getByte();

	}

	@Override
	public void openInventory()
	{
		if (this.numUsingPlayers < 0)
			this.numUsingPlayers = 0;

		++this.numUsingPlayers;
		this.worldObj.addBlockEvent(this.xCoord, this.yCoord, this.zCoord, this.getBlockType(), 1, this.numUsingPlayers);
		this.worldObj.notifyBlocksOfNeighborChange(this.xCoord, this.yCoord, this.zCoord, this.getBlockType());
	}

	@Override
	public void closeInventory()
	{
		if (this.getBlockType() != null && this.getBlockType() instanceof BlockStrongbox)
		{
			--this.numUsingPlayers;
			this.worldObj.addBlockEvent(this.xCoord, this.yCoord, this.zCoord, this.getBlockType(), 1, this.numUsingPlayers);
			this.worldObj.notifyBlocksOfNeighborChange(this.xCoord, this.yCoord, this.zCoord, this.getBlockType());
		}

	}

	@Override
	public int getFacing()
	{
		return this.facing;
	}

	@Override
	public boolean allowYAxisFacing()
	{
		return false;
	}

	@Override
	public boolean rotateBlock()
	{
		this.facing = BlockHelper.SIDE_LEFT[this.facing];
		this.sendUpdatePacket(Side.CLIENT);
		return true;
	}

	@Override
	public boolean setFacing(int var1)
	{
		if (var1 >= 2 && var1 <= 5)
		{
			this.facing = (byte) var1;
			this.markDirty();
			this.sendUpdatePacket(Side.CLIENT);
			return true;
		}
		return false;
	}

	@Override
	public int[] getAccessibleSlotsFromSide(int var1)
	{
		return this.access.isPublic() ? CoFHProps.SLOTS[this.getStorageIndex()] : CoFHProps.EMPTY_INVENTORY;
	}

	@Override
	public boolean canInsertItem(int var1, ItemStack var2, int var3)
	{
		return this.access.isPublic();
	}

	@Override
	public boolean canExtractItem(int var1, ItemStack var2, int var3)
	{
		return this.access.isPublic();
	}
}
