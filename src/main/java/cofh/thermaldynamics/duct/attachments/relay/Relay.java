package cofh.thermaldynamics.duct.attachments.relay;

import cofh.api.block.IBlockConfigGui;
import cofh.api.tileentity.IPortableData;
import cofh.core.network.PacketCoFHBase;
import cofh.core.network.PacketHandler;
import cofh.core.network.PacketTileInfo;
import cofh.core.render.RenderUtils;
import cofh.lib.util.helpers.ServerHelper;
import cofh.repack.codechicken.lib.vec.Cuboid6;
import cofh.repack.codechicken.lib.vec.Translation;
import cofh.thermaldynamics.ThermalDynamics;
import cofh.thermaldynamics.block.Attachment;
import cofh.thermaldynamics.block.TileTDBase;
import cofh.thermaldynamics.duct.BlockDuct;
import cofh.thermaldynamics.duct.attachments.cover.CoverHoleRender;
import cofh.thermaldynamics.gui.client.GuiRelay;
import cofh.thermaldynamics.gui.container.ContainerRelay;
import cofh.thermaldynamics.multiblock.MultiBlockGrid;
import cofh.thermaldynamics.render.RenderDuct;
import com.gamerforea.cofh.EventConfig;
import com.gamerforea.cofh.ModUtils;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Direction;
import net.minecraft.util.Facing;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.LinkedList;
import java.util.List;

public class Relay extends Attachment implements IBlockConfigGui, IPortableData
{
	public byte type = 0;
	public int powerLevel;
	public byte invert = 0;
	public byte threshold = 0;

	public Relay(TileTDBase var1, byte var2)
	{
		super(var1, var2);
	}

	public Relay(TileTDBase var1, byte var2, int var3)
	{
		super(var1, var2);
		this.type = (byte) var3;
	}

	@Override
	public String getName()
	{
		return "item.thermaldynamics.relay.name";
	}

	@Override
	public int getId()
	{
		return 7;
	}

	@Override
	public Cuboid6 getCuboid()
	{
		return TileTDBase.subSelection[this.side].copy();
	}

	@Override
	public TileTDBase.NeighborTypes getNeighborType()
	{
		return null;
	}

	@Override
	public BlockDuct.ConnectionTypes getRenderConnectionType()
	{
		return BlockDuct.ConnectionTypes.DUCT;
	}

	@Override
	public boolean isNode()
	{
		return true;
	}

	@Override
	public boolean render(int var1, RenderBlocks var2)
	{
		if (var1 == 1)
			return false;
		Translation var3 = RenderUtils.getRenderVector((double) this.tile.xCoord + 0.5D, (double) this.tile.yCoord + 0.5D, (double) this.tile.zCoord + 0.5D).translation();
		RenderDuct.modelConnection[1 + (this.type & 1)][this.side].render(var3, RenderUtils.getIconTransformation(RenderDuct.signalTexture));
		return true;
	}

	@Override
	public ItemStack getPickBlock()
	{
		return new ItemStack(ThermalDynamics.itemRelay);
	}

	@Override
	public List<ItemStack> getDrops()
	{
		LinkedList var1 = new LinkedList();
		var1.add(this.getPickBlock());
		return var1;
	}

	@Override
	public void onNeighborChange()
	{
		super.onNeighborChange();
		if (this.type == 0 || this.type == 2)
		{
			int var1 = this.getRawRedstoneLevel();
			var1 = this.adjustPowerLevel(var1);
			this.setPowerLevel(var1);
		}

	}

	public int adjustPowerLevel(int var1)
	{
		if (this.shouldThreshold())
			var1 = var1 >= this.threshold ? 15 : 0;

		if (this.shouldInvert())
			var1 = 15 - var1;

		return var1;
	}

	public boolean shouldThreshold()
	{
		return (this.invert & 2) != 0;
	}

	public boolean shouldInvert()
	{
		return (this.invert & 1) == 1;
	}

	public int getRawRedstoneLevel()
	{
		int var1 = this.tile.xCoord + Facing.offsetsXForSide[this.side];
		int var2 = this.tile.yCoord + Facing.offsetsYForSide[this.side];
		int var3 = this.tile.zCoord + Facing.offsetsZForSide[this.side];
		int var4 = 0;
		Block var5 = this.tile.world().getBlock(var1, var2, var3);
		if (this.type == 0)
			if (isBlockDuct(var5))
			{
				TileTDBase var6 = (TileTDBase) this.tile.world().getTileEntity(var1, var2, var3);
				Attachment var7 = var6.attachments[this.side ^ 1];
				if (var7 != null)
					var4 = var7.getRSOutput();
			}
			else
			{
				var4 = Math.max(var4, this.tile.world().getIndirectPowerLevelTo(var1, var2, var3, this.side));
				if (var5 == Blocks.redstone_wire)
					var4 = Math.max(var4, this.tile.world().getBlockMetadata(var1, var2, var3));
			}

		if (this.type == 2)
			if (var5.hasComparatorInputOverride())
				var4 = var5.getComparatorInputOverride(this.tile.world(), var1, var2, var3, Direction.facingToDirection[this.side ^ 1]);
			else if (var5.isNormalCube(this.tile.world(), var1, var2, var3))
			{
				var1 = var1 + Facing.offsetsXForSide[this.side];
				var2 = var2 + Facing.offsetsYForSide[this.side];
				var3 = var3 + Facing.offsetsZForSide[this.side];
				Block var11 = this.tile.world().getBlock(var1, var2, var3);
				if (var11.hasComparatorInputOverride())
					var4 = var11.getComparatorInputOverride(this.tile.world(), var1, var2, var3, Direction.facingToDirection[this.side ^ 1]);
			}

		return var4;
	}

	public static boolean isBlockDuct(Block var0)
	{
		for (BlockDuct var4 : ThermalDynamics.blockDuct)
		{
			if (var0 == var4)
				return true;
		}

		return false;
	}

	public boolean isInput()
	{
		return this.type == 0 || this.type == 2;
	}

	public boolean isOutput()
	{
		return this.type == 1;
	}

	public int getPowerLevel()
	{
		return this.type == 1 ? this.adjustPowerLevel(this.powerLevel) : this.powerLevel;
	}

	@Override
	public int getRSOutput()
	{
		return this.isOutput() ? this.getPowerLevel() : 0;
	}

	public void setPowerLevel(int var1)
	{
		if (this.powerLevel != var1)
		{
			this.powerLevel = var1;
			if (this.tile.myGrid != null)
				this.tile.myGrid.signalsUpToDate = false;

			if (this.isOutput())
			{
				this.tile.world().notifyBlockOfNeighborChange(this.tile.xCoord + Facing.offsetsXForSide[this.side], this.tile.yCoord + Facing.offsetsYForSide[this.side], this.tile.zCoord + Facing.offsetsZForSide[this.side], this.tile.getBlockType());

				for (int var2 = 0; var2 < 6; ++var2)
				{
					if (this.side != (var2 ^ 1))
						this.tile.world().notifyBlockOfNeighborChange(this.tile.xCoord + Facing.offsetsXForSide[this.side] + Facing.offsetsXForSide[var2], this.tile.yCoord + Facing.offsetsYForSide[this.side] + Facing.offsetsYForSide[var2], this.tile.zCoord + Facing.offsetsZForSide[this.side] + Facing.offsetsZForSide[var2], this.tile.getBlockType());
				}
			}
		}

	}

	@Override
	public void checkSignal()
	{
		MultiBlockGrid var1 = this.tile.myGrid;
		if (var1 != null && var1.rs != null)
			this.setPowerLevel(var1.rs.redstoneLevel);
	}

	@Override
	@SideOnly(Side.CLIENT)
	public CoverHoleRender.ITransformer[] getHollowMask()
	{
		return CoverHoleRender.hollowDuctTile;
	}

	@Override
	public boolean respondsToSignallum()
	{
		return true;
	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
		var1.setByte("type", this.type);
		var1.setByte("invert", this.invert);
		var1.setByte("threshold", this.threshold);
		var1.setByte("power", (byte) this.powerLevel);
	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		super.readFromNBT(var1);
		this.type = var1.getByte("type");
		if (var1.hasKey("invert", 1))
			this.setInvert(var1.getByte("invert"));

		if (var1.hasKey("threshold", 1))
			this.setThreshold(var1.getByte("threshold"));

		this.powerLevel = var1.getByte("power");
	}

	@Override
	public void addDescriptionToPacket(PacketCoFHBase var1)
	{
		var1.addByte(this.type);
	}

	@Override
	public void getDescriptionFromPacket(PacketCoFHBase var1)
	{
		this.type = var1.getByte();
	}

	@Override
	public boolean openGui(EntityPlayer player)
	{
		if (ServerHelper.isClientWorld(this.tile.world()))
			return true;
		PacketHandler.sendTo(this.getPacket(), player);
		player.openGui(ThermalDynamics.instance, 1 + this.side, this.tile.getWorldObj(), this.tile.xCoord, this.tile.yCoord, this.tile.zCoord);
		return true;
	}

	@Override
	public boolean shouldRSConnect()
	{
		return true;
	}

	@Override
	public boolean canAddToTile(TileTDBase var1)
	{
		return !var1.getDuctType().isLargeTube();
	}

	public void setInvert(byte var1)
	{
		this.invert = var1;
	}

	public void setThreshold(byte var1)
	{
		this.threshold = var1;
	}

	@Override
	public boolean openConfigGui(IBlockAccess var1, int var2, int var3, int var4, ForgeDirection var5, EntityPlayer var6)
	{
		return true;
	}

	@Override
	public Object getGuiClient(InventoryPlayer var1)
	{
		return new GuiRelay(this);
	}

	@Override
	public Object getGuiServer(InventoryPlayer var1)
	{
		return new ContainerRelay(this);
	}

	public void sendUpdatePacket()
	{
		PacketHandler.sendToServer(this.getPacket());
	}

	public PacketTileInfo getPacket()
	{
		PacketTileInfo packet = this.getNewPacket();
		packet.addByte(this.type);
		packet.addByte(this.threshold);
		packet.addByte(this.invert);
		return packet;
	}

	@Override
	public void handleInfoPacket(PacketCoFHBase packet, boolean isServer, EntityPlayer player)
	{
		super.handleInfoPacket(packet, isServer, player);

		// TODO gamerforEA code start
		if (isServer && EventConfig.paranoidNetwork && !ModUtils.isOpenedTile(player, this))
			return;
		// TODO gamerforEA code end

		byte var4 = this.type;
		this.type = packet.getByte();
		this.threshold = packet.getByte();
		this.invert = packet.getByte();
		if (isServer)
		{
			this.tile.world().notifyBlocksOfNeighborChange(this.tile.xCoord, this.tile.yCoord, this.tile.zCoord, this.tile.getBlockType());
			this.onNeighborChange();
			if (this.type != var4 && this.tile.myGrid != null)
				this.tile.myGrid.resetRelays();
		}

		this.tile.world().markBlockForUpdate(this.tile.x(), this.tile.y(), this.tile.z());
	}

	@Override
	public void sendGuiNetworkData(Container var1, List var2, boolean var3)
	{
		super.sendGuiNetworkData(var1, var2, var3);
		if (var3)
			for (Object player : var2)
			{
				if (player instanceof EntityPlayer)
					PacketHandler.sendTo(this.getPacket(), (EntityPlayer) player);
			}

	}

	@Override
	public String getDataType()
	{
		return "RedstoneRelay";
	}

	@Override
	public void readPortableData(EntityPlayer var1, NBTTagCompound var2)
	{
		this.readFromNBT(var2);
		this.tile.world().notifyBlocksOfNeighborChange(this.tile.xCoord, this.tile.yCoord, this.tile.zCoord, this.tile.getBlockType());
		this.onNeighborChange();
		if (this.tile.myGrid != null)
			this.tile.myGrid.resetRelays();

		this.onNeighborChange();
		this.tile.world().markBlockForUpdate(this.tile.x(), this.tile.y(), this.tile.z());
	}

	@Override
	public void writePortableData(EntityPlayer var1, NBTTagCompound var2)
	{
		this.writeToNBT(var2);
	}
}
