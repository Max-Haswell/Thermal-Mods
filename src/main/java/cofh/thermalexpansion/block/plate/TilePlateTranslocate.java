package cofh.thermalexpansion.block.plate;

import cofh.api.tileentity.IRedstoneControl;
import cofh.core.network.PacketCoFHBase;
import cofh.core.util.CoreUtils;
import cofh.lib.util.helpers.MathHelper;
import cofh.lib.util.helpers.ServerHelper;
import cofh.thermalexpansion.gui.client.plate.GuiPlateTranslocate;
import cofh.thermalexpansion.gui.container.ContainerTEBase;
import cofh.thermalexpansion.network.PacketTEBase;
import com.gamerforea.cofh.EventConfig;
import com.gamerforea.eventhelper.util.EventUtils;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.nbt.NBTTagCompound;

public class TilePlateTranslocate extends TilePlateBase implements IRedstoneControl
{
	public static final byte MIN_DISTANCE = 0;
	public static final byte MAX_DISTANCE = 16;
	public byte distance = 16;
	protected boolean isPowered;
	protected ControlMode rsMode = ControlMode.DISABLED;

	public static void initialize()
	{
		GameRegistry.registerTileEntity(TilePlateTranslocate.class, "cofh.thermalexpansion.PlateTranslocate");
	}

	public TilePlateTranslocate()
	{
		super(BlockPlate.Types.TRANSLOCATE);
	}

	@Override
	public void onEntityCollidedWithBlock(Entity entity)
	{
		// TODO gamerforEA code start
		if (EventConfig.plateTeleportPlayerAndItemOnly && !(entity instanceof EntityPlayer || entity instanceof EntityItem))
			return;
		// TODO gamerforEA code end

		if (this.redstoneControlOrDisable())
		{
			int[] directionOffsets = this.getVector(this.distance);
			int toXBlock = this.xCoord + directionOffsets[0];
			int toYBlock = this.yCoord + directionOffsets[1];
			int toZBlock = this.zCoord + directionOffsets[2];
			double toX;
			double toY;
			double toZ;
			if (!(entity instanceof EntityLivingBase) && entity.getBoundingBox() == null)
			{
				toX = entity.posX + directionOffsets[0];
				toY = entity.posY + directionOffsets[1];
				toZ = entity.posZ + directionOffsets[2];
			}
			else
			{
				toX = toXBlock + 0.5;
				toY = toYBlock + 0.125;
				toZ = toZBlock + 0.5;
			}
			Block toBlock = this.worldObj.getBlock(toXBlock, toYBlock, toZBlock);
			if (!toBlock.isOpaqueCube() && !toBlock.getMaterial().isSolid())
				if (entity instanceof EntityLivingBase)
				{
					if (this.worldObj.isRemote)
						return;

					// TODO gamerforEA code start
					if (entity instanceof EntityPlayer && EventUtils.cantBreak((EntityPlayer) entity, toX, toY, toZ))
						return;
					// TODO gamerforEA code end

					CoreUtils.teleportEntityTo((EntityLivingBase) entity, toX, toY, toZ, true);
				}
				else
				{
					entity.setLocationAndAngles(toX, toY, toZ, entity.rotationYaw, entity.rotationPitch);
					entity.worldObj.playSoundAtEntity(entity, "mob.endermen.portal", 0.5F, 1.0F);
				}
		}
	}

	@Override
	protected boolean readPortableTagInternal(EntityPlayer var1, NBTTagCompound var2)
	{
		this.distance = var2.getByte("Dist");
		NBTTagCompound var3 = var2.getCompoundTag("RS");
		this.rsMode = ControlMode.values()[var3.getByte("Mode")];
		return true;
	}

	@Override
	protected boolean writePortableTagInternal(EntityPlayer var1, NBTTagCompound var2)
	{
		var2.setByte("Dist", this.distance);
		NBTTagCompound var3 = new NBTTagCompound();
		var3.setByte("Mode", (byte) this.rsMode.ordinal());
		var2.setTag("RS", var3);
		return true;
	}

	@Override
	public Object getGuiClient(InventoryPlayer var1)
	{
		return new GuiPlateTranslocate(var1, this);
	}

	@Override
	public Object getGuiServer(InventoryPlayer var1)
	{
		return new ContainerTEBase(var1, this, false, false);
	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		super.readFromNBT(var1);
		this.distance = var1.getByte("Dist");
		NBTTagCompound var2 = var1.getCompoundTag("RS");
		this.isPowered = var2.getBoolean("Power");
		this.rsMode = ControlMode.values()[var2.getByte("Mode")];
	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
		var1.setByte("Dist", this.distance);
		NBTTagCompound var2 = new NBTTagCompound();
		var2.setBoolean("Power", this.isPowered);
		var2.setByte("Mode", (byte) this.rsMode.ordinal());
		var1.setTag("RS", var2);
	}

	@Override
	public PacketCoFHBase getPacket()
	{
		PacketCoFHBase var1 = super.getPacket();
		var1.addByte(this.distance);
		return var1;
	}

	@Override
	public PacketCoFHBase getGuiPacket()
	{
		PacketCoFHBase var1 = super.getGuiPacket();
		var1.addByte(this.distance);
		return var1;
	}

	@Override
	public PacketCoFHBase getModePacket()
	{
		PacketCoFHBase var1 = super.getModePacket();
		var1.addByte(MathHelper.clamp(this.distance, 0, 16));
		return var1;
	}

	@Override
	protected void handleGuiPacket(PacketCoFHBase var1)
	{
		super.handleGuiPacket(var1);
		this.distance = var1.getByte();
	}

	@Override
	protected void handleModePacket(PacketCoFHBase var1)
	{
		super.handleModePacket(var1);
		byte var2 = var1.getByte();
		if (var2 != this.distance)
			this.distance = var2;

	}

	@Override
	public void handleTilePacket(PacketCoFHBase var1, boolean var2)
	{
		super.handleTilePacket(var1, var2);
		if (!var2)
			this.distance = var1.getByte();
		else
			var1.getByte();

	}

	@Override
	public void onNeighborBlockChange()
	{
		this.setPowered(this.worldObj.isBlockIndirectlyGettingPowered(this.xCoord, this.yCoord, this.zCoord));
	}

	public final boolean redstoneControlOrDisable()
	{
		return this.rsMode.isDisabled() || this.isPowered == this.rsMode.getState();
	}

	@Override
	public final void setPowered(boolean var1)
	{
		boolean var2 = this.isPowered;
		this.isPowered = var1;
		if (var2 != this.isPowered)
			if (ServerHelper.isClientWorld(this.worldObj))
				this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
			else
				PacketTEBase.sendRSPowerUpdatePacketToClients(this, this.worldObj, this.xCoord, this.yCoord, this.zCoord);

	}

	@Override
	public final boolean isPowered()
	{
		return this.isPowered;
	}

	@Override
	public final void setControl(ControlMode var1)
	{
		this.rsMode = var1;
		if (ServerHelper.isClientWorld(this.worldObj))
			PacketTEBase.sendRSConfigUpdatePacketToServer(this, this.xCoord, this.yCoord, this.zCoord);
		else
		{
			this.sendUpdatePacket(Side.CLIENT);
			boolean var2 = this.isPowered;
			this.isPowered = !var2;
			this.setPowered(var2);
		}

	}

	@Override
	public final ControlMode getControl()
	{
		return this.rsMode;
	}
}
