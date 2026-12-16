package cofh.thermalexpansion.block.plate;

import cofh.api.tileentity.IRedstoneControl;
import cofh.api.transport.IEnderDestination;
import cofh.core.RegistryEnderAttuned;
import cofh.core.RegistrySocial;
import cofh.core.network.PacketCoFHBase;
import cofh.core.network.PacketHandler;
import cofh.core.network.PacketTileInfo;
import cofh.lib.util.helpers.EntityHelper;
import cofh.lib.util.helpers.ServerHelper;
import cofh.thermalexpansion.core.TeleportChannelRegistry;
import cofh.thermalexpansion.gui.client.plate.GuiPlateTeleport;
import cofh.thermalexpansion.gui.container.ContainerTEBase;
import cofh.thermalexpansion.network.PacketTEBase;
import cofh.thermalexpansion.render.particle.ParticlePortal;
import com.gamerforea.cofh.EventConfig;
import com.gamerforea.cofh.ModUtils;
import com.mojang.authlib.GameProfile;
import cpw.mods.fml.common.network.NetworkRegistry.TargetPoint;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFireworkSparkFX;
import net.minecraft.client.particle.EntityPortalFX;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityMinecartContainer;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;

import java.util.Locale;
import java.util.Random;

public class TilePlateTeleporter extends TilePlatePoweredBase implements IEnderDestination, IRedstoneControl
{
	protected static final int TELEPORT_COST = 100000;
	protected static final int DIMENSION_TELEPORT_COST = 1000000;
	protected static final int PARTICLE_DELAY = 80;
	protected static final int TELEPORT_DELAY = 130;
	private final ThreadLocal<Boolean> internalSet = new ThreadLocal();
	private Integer pendingFrequency;
	protected int frequency = -1;
	protected int destination = -1;
	protected boolean isActive;
	protected boolean isPowered;
	protected boolean playerOnly = false;
	protected ControlMode rsMode = ControlMode.DISABLED;

	public static void initialize()
	{
		GameRegistry.registerTileEntity(TilePlateTeleporter.class, "cofh.thermalexpansion.PlateTeleporter");
	}

	public TilePlateTeleporter()
	{
		super(BlockPlate.Types.TELEPORT, 2000000);
		this.filterSecure = true;
	}

	protected void teleportEntity(Entity entity, double x, double y, double z)
	{
		if (entity instanceof EntityLivingBase)
			((EntityLivingBase) entity).setPositionAndUpdate(x, y, z);
		else
			entity.setLocationAndAngles(x, y, z, entity.rotationYaw, entity.rotationPitch);

		entity.worldObj.playSoundAtEntity(entity, "mob.endermen.portal", 1.0F, 1.0F);
	}

	private static boolean posEquals(double var0, double var2, double var4, double var6, double var8, double var10)
	{
		long var12 = (long) (var0 * 64.0D);
		long var14 = (long) (var2 * 64.0D);
		long var16 = (long) (var4 * 64.0D);
		long var18 = (long) (var6 * 64.0D);
		long var20 = (long) (var8 * 64.0D);
		long var22 = (long) (var10 * 64.0D);
		return var12 == var18 & var14 == var20 & var16 == var22;
	}

	@Override
	public void onEntityCollidedWithBlock(Entity entity)
	{
		if (this.destination != -1 && !entity.worldObj.isRemote)
		{
			// TODO gamerforEA code start
			if (EventConfig.plateTeleportPlayerAndItemOnly && !(entity instanceof EntityPlayer || entity instanceof EntityItem))
				return;
			// TODO gamerforEA code end

			if (this.redstoneControlOrDisable())
				if (entity.timeUntilPortal > 0 && entity.timeUntilPortal >= entity.getPortalCooldown())
					entity.timeUntilPortal = entity.getPortalCooldown() + 130;
				else if (!posEquals(entity.lastTickPosX, entity.lastTickPosY, entity.lastTickPosZ, entity.posX, entity.posY, entity.posZ))
					entity.timeUntilPortal = 0;
				else if (!RegistryEnderAttuned.getRegistry().hasDestination(this))
				{
					if (this.destination != -1)
					{
						this.internalSet.set(Boolean.FALSE);
						this.clearDestination();
						this.internalSet.set(null);
					}
				}
				else
				{
					IEnderDestination enderDestination = RegistryEnderAttuned.getRegistry().getDestination(this, true);
					if (enderDestination != null)
					{
						if (enderDestination.isNotValid())
							;

						int consumedEnergy = 100000;
						if (enderDestination.dimension() != this.dimension())
							consumedEnergy = 1000000;
						if (entity instanceof EntityEnderman)
							consumedEnergy *= 2;
						else if (entity instanceof EntityItem)
							consumedEnergy /= 1000;

						if (this.storage.getEnergyStored() >= consumedEnergy)
						{
							if (!this.playerOnly || entity instanceof EntityPlayer)
							{
								if (this.filterSecure && !this.getAccess().isPublic())
									if (entity instanceof EntityItem)
									{
										String itemThrowerName = ((EntityItem) entity).func_145800_j();
										if (itemThrowerName == null)
											return;
										if (!this.getAccess().isRestricted() || !RegistrySocial.playerHasAccess(itemThrowerName, this.getOwner()))
										{
											GameProfile itemThrowerProfile = MinecraftServer.getServer().func_152358_ax().func_152655_a(itemThrowerName);
											if (!this.getOwner().getId().equals(itemThrowerProfile.getId()))
												return;
										}
									}
									else if (!(entity instanceof EntityPlayer) || !this.canPlayerAccess((EntityPlayer) entity))
										return;

								if (entity instanceof EntityLivingBase && entity.timeUntilPortal >= -130)
								{
									if (entity.timeUntilPortal > -130)
									{
										--entity.timeUntilPortal;
										if (entity instanceof EntityPlayerMP && (this.worldObj.getTotalWorldTime() & 1L) == 0L)
											++entity.timeUntilPortal;
									}

									int i = entity.timeUntilPortal <= -130 ? 100 : 99;
									int j = -entity.timeUntilPortal * 5 / 80;
									if ((i == 100 || j != (-entity.timeUntilPortal - 2) * 5 / 80) && (i == 100 || entity.timeUntilPortal >= -80))
									{
										World world = entity.worldObj;
										double x = entity.posX;
										double y = entity.posY + (double) entity.height * 0.75;
										double z = entity.posZ;

										PacketCoFHBase packet = this.getModePacket();
										packet.addByte(i);
										if (i == 99)
											packet.addInt(j);

										packet.addFloat((float) x);
										packet.addFloat((float) y);
										packet.addFloat((float) z);
										if (i == 100)
										{
											packet.addInt(entity.getEntityId());
											packet.addInt(enderDestination.x());
											packet.addInt(enderDestination.y());
											packet.addInt(enderDestination.z());
											packet.addInt(enderDestination.dimension());
										}

										TargetPoint targetPoint = new TargetPoint(world.provider.dimensionId, (double) this.xCoord, (double) this.yCoord, (double) this.zCoord, 50.0D);
										PacketHandler.sendToAllAround(packet, targetPoint);
									}

									if (i == 99)
										return;
								}

								if (this.storage.extractEnergy(consumedEnergy, false) == consumedEnergy)
								{
									entity.timeUntilPortal = entity.getPortalCooldown() + 130 + 5;
									double toX = (double) enderDestination.x() + 0.5D;
									double toY = (double) enderDestination.y() + 0.2D;
									double toZ = (double) enderDestination.z() + 0.5D;
									if (enderDestination.dimension() != this.dimension())
									{
										// TODO gamerforEA code start
										if (entity instanceof EntityMinecartContainer)
										{
											EntityMinecartContainer e = (EntityMinecartContainer) entity;
											try
											{
												ReflectionHelper.setPrivateValue(EntityMinecartContainer.class, e, false, "field_94112_b", "dropContentsWhenDead");
											}
											catch (Throwable throwable)
											{
												for (int i = 0; i < e.getSizeInventory(); i++)
												{
													e.setInventorySlotContents(i, null);
												}
											}
										}
										else if (entity instanceof IInventory)
										{
											IInventory entityInventory = (IInventory) entity;
											for (int i = 0; i < entityInventory.getSizeInventory(); i++)
											{
												entityInventory.setInventorySlotContents(i, null);
											}
										}
										// TODO gamerforEA code end

										EntityHelper.transferEntityToDimension(entity, toX, toY, toZ, enderDestination.dimension(), MinecraftServer.getServer().getConfigurationManager());
									}
									else
										this.teleportEntity(entity, toX, toY, toZ);
								}
							}
						}
					}
				}
		}
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void randomDisplayTick(World var1, Random var2)
	{
		if (this.isActive && var1.getTotalWorldTime() % 6L == 0L && this.redstoneControlOrDisable())
		{
			double var3 = 0.5D + 0.15D * var2.nextGaussian();
			double var5 = 0.5D + 0.15D * var2.nextGaussian();
			double[] var7 = this.fixPosition(var3, 0.0D, var5);
			ParticlePortal var8 = new ParticlePortal(var1, (double) this.xCoord + var7[0], (double) this.yCoord + var7[1], (double) this.zCoord + var7[2], 1.0F, 1.0F, 1.0F);
			var7 = this.fixVector(var8.motionX, var8.motionY, var8.motionZ);
			var8.setVelocity(var7[0], var7[1], var7[2]);
			var8.setScale(this.fixVector(0.03D, 0.1D, 0.03D));
			Minecraft.getMinecraft().effectRenderer.addEffect(var8);
		}
	}

	@SideOnly(Side.CLIENT)
	protected void addZapParticles(int var1, double var2, double var4, double var6)
	{
		var1 = var1 + 2;
		double var8 = (double) (var1 / 2);
		int var10 = var1;

		while (var10-- > 0)
		{
			int var11 = var1;

			while (var11-- > 0)
			{
				double var12 = Math.cos((double) var11 * 3.141592653589793D / var8);
				double var14 = Math.pow(Math.sin((double) var10 * 3.141592653589793D / var8) * var12, 1.0D) * 2.0D;
				double var16 = Math.pow(Math.cos((double) var10 * 3.141592653589793D / var8) * var12, 1.0D) * 2.0D;
				var12 = Math.pow(Math.sin((double) var11 * 3.141592653589793D / var8) * 1.0D, 1.0D) * 2.0D;
				EntityPortalFX var18 = new EntityPortalFX(this.worldObj, var2, var4, var6, var14, var12, var16);
				Minecraft.getMinecraft().effectRenderer.addEffect(var18);
			}
		}

	}

	@SideOnly(Side.CLIENT)
	protected void addTeleportParticles(double x, double y, double z, boolean trail)
	{
		for (int i = 15; i-- > 0; )
		{
			for (int k = 15; k-- > 0; )
			{
				double yV = Math.cos(k * Math.PI / 7.5), xV, zV;
				xV = Math.pow(Math.sin(i * Math.PI / 7.5) * yV, 3) * .15;
				zV = Math.pow(Math.cos(i * Math.PI / 7.5) * yV, 3) * .15;
				yV = Math.pow(Math.sin(k * Math.PI / 7.5) * 1., 3) * .15;
				EntityFireworkSparkFX spark = new EntityFireworkSparkFX(this.worldObj, x, y, z, xV, yV, zV, Minecraft.getMinecraft().effectRenderer)
				{
					@Override
					public void moveEntity(double x, double y, double z)
					{
						this.motionY += 0.004;
						super.moveEntity(x, y + 0.004, z);
					}
				};
				spark.setTrail(trail);
				spark.setColour(0xE54CFF);
				spark.setFadeColour(0x750C9F);
				Minecraft.getMinecraft().effectRenderer.addEffect(spark);
			}
		}
	}

	@Override
	@SideOnly(Side.CLIENT)
	protected void handleModePacket(PacketCoFHBase var1)
	{
		super.handleModePacket(var1);
		byte var2 = var1.getByte();
		switch (var2)
		{
			case 99:
				this.addZapParticles(var1.getInt(), (double) var1.getFloat(), (double) var1.getFloat(), (double) var1.getFloat());
				break;
			case 100:
				float var3 = var1.getFloat();
				float var4 = var1.getFloat();
				float var5 = var1.getFloat();
				Entity var6 = this.worldObj.getEntityByID(var1.getInt());
				this.addTeleportParticles((double) var3, (double) var4, (double) var5, var6 instanceof EntityEnderman);
				var3 = (float) var1.getInt() + 0.5F;
				var4 = (float) var1.getInt() + 0.2F;
				var5 = (float) var1.getInt() + 0.5F;
				int var7 = var1.getInt();
				if (var6 != null && !(var6 instanceof EntityPlayer))
					if (var7 != this.dimension())
						var6.setDead();
					else
						var6.setPosition((double) var3, (double) var4, (double) var5);
		}

	}

	@Override
	public PacketCoFHBase getPacket()
	{
		PacketCoFHBase var1 = super.getPacket();
		var1.addInt(this.frequency);
		var1.addInt(this.destination);
		var1.addByte(this.access.ordinal());
		return var1;
	}

	@Override
	public void handleTilePacket(PacketCoFHBase var1, boolean var2)
	{
		super.handleTilePacket(var1, var2);
		if (!var2)
		{
			this.frequency = var1.getInt();
			this.destination = var1.getInt();
			this.access = AccessMode.values()[var1.getByte()];
		}

		this.isActive = this.destination != -1;
		this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
	}

	@Override
	public void handleTileInfoPacket(PacketCoFHBase packet, boolean isServer, EntityPlayer player)
	{
		if (isServer)
		{
			if (!this.canPlayerAccess(player))
				return;

			// TODO gamerforEA code start
			if (EventConfig.paranoidNetwork && !ModUtils.isOpenedTile(player, this))
				return;
			// TODO gamerforEA code end

			this.internalSet.set(Boolean.TRUE);
			try
			{
				if (packet.getBool())
					if (packet.getBool())
					{
						int frequency = packet.getByte();
						String frequencyName = packet.getString();
						String var6 = packet.getString();
						int prevFrequency = this.frequency;
						if (frequency == 0)
							frequency = TeleportChannelRegistry.getRegistry().findFreeFrequency(frequencyName);

						if (this.setFrequency(frequency))
						{
							PacketHandler.sendTo(this.getPacket(), player);
							if (frequency == -1)
							{
								TeleportChannelRegistry.getChannels(true).removeFrequency(frequencyName, prevFrequency);
								TeleportChannelRegistry.removeChannelFrequency(player, frequencyName, prevFrequency);
							}
							else
							{
								TeleportChannelRegistry.getChannels(true).setFrequency(frequencyName, frequency, var6);
								TeleportChannelRegistry.updateChannelFrequency(player, frequencyName, frequency, var6);
							}
						}
					}
					else
						this.setDestination(packet.getInt());
				else
				{
					AccessMode accessMode = AccessMode.values()[packet.getByte()];
					if (this.frequency != -1 && this.access != accessMode)
					{
						int frequency = this.frequency;
						if (this.setFrequency(-1))
							TeleportChannelRegistry.getChannels(true).removeFrequency(this.getChannelString(), frequency);
					}

					this.access = accessMode;
				}
			}
			finally
			{
				this.internalSet.set(null);
			}
		}
		else
			super.handleTileInfoPacket(packet, isServer, player);

	}

	@Override
	public String getChannelString()
	{
		return this.access.isPublic() ? "_public_" : String.valueOf(this.owner.getName()).toLowerCase(Locale.US);
	}

	@Override
	public int getFrequency()
	{
		return this.frequency;
	}

	@Override
	public boolean setFrequency(int var1)
	{
		if (this.internalSet.get() == null && !this.access.isPublic())
			return false;
		if (!this.inWorld || var1 != this.frequency)
		{
			RegistryEnderAttuned.getRegistry().removeDestination(this);
			int var2 = this.frequency;
			this.frequency = var1;
			if (var1 != -1)
			{
				if (RegistryEnderAttuned.getRegistry().hasDestination(this, false))
				{
					this.frequency = var2;
					return false;
				}

				RegistryEnderAttuned.getRegistry().addDestination(this);
			}

			this.markDirty();
			this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
		}

		return true;
	}

	@Override
	public boolean clearFrequency()
	{
		return this.setFrequency(-1);
	}

	@Override
	public int getDestination()
	{
		return this.destination;
	}

	@Override
	public boolean setDestination(int var1)
	{
		if (this.internalSet.get() == null && !this.access.isPublic())
			return false;
		if (var1 != this.destination)
		{
			int var2 = this.destination;
			this.destination = var1;
			this.isActive = var1 != -1;
			if (this.isActive && !RegistryEnderAttuned.getRegistry().hasDestination(this, true))
			{
				this.destination = var2;
				this.isActive = var2 != -1;
				return false;
			}

			this.markDirty();
			this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
		}

		return true;
	}

	@Override
	public boolean clearDestination()
	{
		return this.setDestination(-1);
	}

	@Override
	protected boolean readPortableTagInternal(EntityPlayer var1, NBTTagCompound var2)
	{
		if (!this.getChannelString().equals(var2.getString("Channel")))
			return false;
		this.setDestination(var2.getInteger("Destination"));
		NBTTagCompound var3 = var2.getCompoundTag("RS");
		this.rsMode = ControlMode.values()[var3.getByte("Mode")];
		return true;
	}

	@Override
	protected boolean writePortableTagInternal(EntityPlayer var1, NBTTagCompound var2)
	{
		var2.setString("Channel", this.getChannelString());
		var2.setInteger("Destination", this.destination);
		NBTTagCompound var3 = new NBTTagCompound();
		var3.setByte("Mode", (byte) this.rsMode.ordinal());
		var2.setTag("RS", var3);
		return true;
	}

	@Override
	public void blockBroken()
	{
		RegistryEnderAttuned.getRegistry().removeDestination(this);
		if (this.frequency != -1)
			TeleportChannelRegistry.getChannels(!this.worldObj.isRemote).removeFrequency(this.getChannelString(), this.frequency);

	}

	@Override
	public void cofh_validate()
	{
		if (this.pendingFrequency != null)
		{
			this.internalSet.set(Boolean.FALSE);
			if (!this.setFrequency(this.frequency = this.pendingFrequency))
				this.frequency = -1;

			this.internalSet.set(null);
			this.pendingFrequency = null;
		}

		super.cofh_validate();
	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		super.readFromNBT(var1);
		this.pendingFrequency = var1.hasKey("Frequency") ? var1.getInteger("Frequency") : null;
		this.destination = var1.hasKey("Destination") ? var1.getInteger("Destination") : -1;
		NBTTagCompound var2 = var1.getCompoundTag("RS");
		this.isPowered = var2.getBoolean("Power");
		this.rsMode = ControlMode.values()[var2.getByte("Mode")];
		if (!var1.hasKey("FilterSecure"))
			this.filterSecure = true;

	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
		var1.setInteger("Frequency", this.frequency);
		var1.setInteger("Destination", this.destination);
		NBTTagCompound var2 = new NBTTagCompound();
		var2.setBoolean("Power", this.isPowered);
		var2.setByte("Mode", (byte) this.rsMode.ordinal());
		var1.setTag("RS", var2);
	}

	@Override
	public boolean isNotValid()
	{
		return !this.inWorld || this.tileEntityInvalid;
	}

	@Override
	public int x()
	{
		return this.xCoord;
	}

	@Override
	public int y()
	{
		return this.yCoord;
	}

	@Override
	public int z()
	{
		return this.zCoord;
	}

	@Override
	public int dimension()
	{
		return this.worldObj.provider.dimensionId;
	}

	@Override
	public Object getGuiClient(InventoryPlayer var1)
	{
		return new GuiPlateTeleport(var1, this);
	}

	@Override
	public Object getGuiServer(InventoryPlayer var1)
	{
		return new ContainerTEBase(var1, this, false, false);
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
	public boolean setAccess(AccessMode var1)
	{
		if (this.frequency == -1 && this.destination == -1)
		{
			if (this.worldObj.isRemote && this.access != var1)
				PacketHandler.sendToServer(PacketTileInfo.newPacket(this).addBool(false).addByte(var1.ordinal()));

			this.access = var1;
			return true;
		}
		return false;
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
