package cofh.thermalexpansion.block.device;

import cofh.api.energy.EnergyStorage;
import cofh.core.entity.CoFHFakePlayer;
import cofh.core.network.PacketCoFHBase;
import cofh.lib.util.helpers.BlockHelper;
import cofh.lib.util.helpers.InventoryHelper;
import cofh.lib.util.helpers.MathHelper;
import cofh.lib.util.helpers.ServerHelper;
import cofh.thermalexpansion.ThermalExpansion;
import cofh.thermalexpansion.block.TileTEBase;
import cofh.thermalexpansion.gui.client.device.GuiActivator;
import cofh.thermalexpansion.gui.container.device.ContainerActivator;
import com.gamerforea.cofh.ActivatorConfig;
import com.gamerforea.cofh.EventConfig;
import com.gamerforea.cofh.ModUtils;
import com.gamerforea.eventhelper.fake.FakePlayerContainer;
import com.gamerforea.eventhelper.fake.FakePlayerContainerTileEntity;
import cpw.mods.fml.common.eventhandler.Event.Result;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.block.Block;
import net.minecraft.command.IEntitySelector;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.PlayerDestroyItemEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.Action;
import org.apache.commons.lang3.tuple.ImmutablePair;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class TileActivator extends TileDeviceBase
{
	static TileTEBase.EnergyConfig energyConfig;
	static int ACTIVATION_ENERGY = 20;
	static int MAX_SLOT = 9;
	public boolean leftClick = false;
	public byte tickSlot = 0;
	public boolean actsSneaking = false;
	public byte angle = 1;
	CoFHFakePlayer myFakePlayer;
	int slotTracker = 0;
	int[] tracker;

	// TODO gamerforEA code start
	private static final long CACHE_TIME_LIMIT = TimeUnit.MINUTES.toMillis(10);
	private final Map<ChunkPosition, ImmutablePair<Boolean, Long>> eventCache = new HashMap<>(6);
	public final FakePlayerContainer fake = new FakePlayerContainerTileEntity(ModUtils.profile, this);

	private boolean cantBreak(int x, int y, int z)
	{
		if (EventConfig.activatorEventCache)
		{
			ChunkPosition pos = new ChunkPosition(x, y, z);
			long time = System.currentTimeMillis();

			ImmutablePair<Boolean, Long> val = this.eventCache.get(pos);
			if (val != null && val.right > time)
				return val.left;

			boolean result = this.fake.cantBreak(x, y, z);
			this.eventCache.put(pos, new ImmutablePair<>(result, time + CACHE_TIME_LIMIT));
			return result;
		}

		return this.fake.cantBreak(x, y, z);
	}
	// TODO gamerforEA code end

	static final IEntitySelector selectAttackable = new IEntitySelector()
	{
		@Override
		public boolean isEntityApplicable(Entity var1)
		{
			return var1.canAttackWithItem();
		}
	};

	public static void initialize()
	{
		int var0 = BlockDevice.Types.ACTIVATOR.ordinal();
		defaultSideConfig[var0] = new TileTEBase.SideConfig();
		defaultSideConfig[var0].numConfig = 4;
		defaultSideConfig[var0].slotGroups = new int[][] { new int[0], { 0, 1, 2, 3, 4, 5, 6, 7, 8 }, { 0, 1, 2, 3, 4, 5, 6, 7, 8 }, { 0, 1, 2, 3, 4, 5, 6, 7, 8 } };
		defaultSideConfig[var0].allowInsertionSide = new boolean[] { false, true, false, true };
		defaultSideConfig[var0].allowExtractionSide = new boolean[] { false, false, true, true };
		defaultSideConfig[var0].allowInsertionSlot = new boolean[] { true, true, true, true, true, true, true, true, true, false };
		defaultSideConfig[var0].allowExtractionSlot = new boolean[] { true, true, true, true, true, true, true, true, true, false };
		defaultSideConfig[var0].sideTex = new int[] { 0, 1, 4, 7 };
		defaultSideConfig[var0].defaultSides = new byte[] { (byte) 1, (byte) 1, (byte) 1, (byte) 1, (byte) 1, (byte) 1 };
		String var1 = "Device.Activator";
		int var2 = MathHelper.clamp(ThermalExpansion.config.get(var1, "BasePower", 20), 0, 500);
		ThermalExpansion.config.set("Device.Activator", "BasePower", var2);
		energyConfig = new TileTEBase.EnergyConfig();
		energyConfig.setParamsPower(var2);
		String var3 = "This value sets how much energy the Activator uses when it actually does something. Set to 0 to disable it requiring energy.";
		var2 = MathHelper.clamp(ThermalExpansion.config.get(var1, "ActivationEnergy", ACTIVATION_ENERGY, var3), 0, 500);
		ThermalExpansion.config.set("Device.Activator", "ActivationEnergy", var2);
		ACTIVATION_ENERGY = var2;
		GameRegistry.registerTileEntity(TileActivator.class, "thermalexpansion.Activator");
	}

	public TileActivator()
	{
		super(BlockDevice.Types.ACTIVATOR);
		this.inventory = new ItemStack[10];
		this.energyStorage = new EnergyStorage(energyConfig.maxEnergy, energyConfig.maxPower * 3);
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
		this.sideCache[this.facing] = 0;
		this.sideCache[this.facing ^ 1] = 2;
	}

	@Override
	public void onRedstoneUpdate()
	{
		if (!ServerHelper.isClientWorld(this.worldObj))
		{
			if (!this.inWorld)
				this.cofh_validate();

			if (!this.redstoneControlOrDisable() && this.myFakePlayer.itemInUse != null)
				this.myFakePlayer.stopUsingItem();
			else if (this.myFakePlayer.ping != this.worldObj.getTotalWorldTime())
			{
				this.myFakePlayer.ping = (int) (this.worldObj.getTotalWorldTime() & 2147483647L);
				int[] var1 = BlockHelper.getAdjacentCoordinatesForSide(this.xCoord, this.yCoord, this.zCoord, this.facing);
				Block var2 = this.worldObj.getBlock(var1[0], var1[1], var1[2]);
				if (var2 != null && var2.isAir(this.worldObj, var1[0], var1[1], var1[2]))
					this.doDeploy();
			}
		}
	}

	@Override
	public void updateEntity()
	{
		if (!ServerHelper.isClientWorld(this.worldObj))
		{
			if (!this.inWorld)
				this.cofh_validate();

			if (this.hasEnergy(ACTIVATION_ENERGY))
			{
				this.myFakePlayer.ping = (int) (this.worldObj.getTotalWorldTime() & 2147483647L);
				if (!this.isActive)
					this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);

				this.isActive = true;
				boolean success = false;
				if (this.worldObj.getTotalWorldTime() % 16L == 0L && this.redstoneControlOrDisable())
					success = this.doDeploy();
				else if (this.leftClick && this.myFakePlayer.theItemInWorldManager.durabilityRemainingOnBlock > -1)
				{
					boolean canWork = success = true;
					int slot = this.getNextStackIndex();

					// TODO caunt code start
					canWork = success = ActivatorConfig.canInteract(this.getStackInSlot(slot), false);
					// TODO caunt code end

					if (canWork)
					{
						this.myFakePlayer.theItemInWorldManager.updateBlockRemoving();
						if (this.myFakePlayer.theItemInWorldManager.durabilityRemainingOnBlock >= 9)
							success = this.simLeftClick(this.myFakePlayer, this.getStackInSlot(slot), this.facing);
					}
				}
				else if (!this.leftClick && this.myFakePlayer.itemInUse != null)
				{
					success = true;
					int slot = this.getNextStackIndex();
					this.myFakePlayer.inventory.currentItem = slot;

					// TODO gamerforEA code start
					ItemStack stack = this.getStackInSlot(slot);
					if (EventConfig.activatorNoContinuousUsing && ModUtils.isContinuousUsingItem(stack) || !ActivatorConfig
							.canInteract(stack, true))
						success = false;
					else
						// TODO gamerforEA code end
						this.myFakePlayer.tickItemInUse(this.getStackInSlot(slot));

					this.checkItemsUpdated();
				}

				if (success)
					this.drainEnergy(ACTIVATION_ENERGY);
			}
			else
			{
				if (this.isActive)
					this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);

				this.isActive = false;
			}

			this.chargeEnergy();
		}
	}

	public boolean doDeploy()
	{
		int var1 = this.getNextStackIndex();
		ItemStack var2 = this.getStackInSlot(var1);
		this.updateFakePlayer(var1);
		boolean var3 = false;
		if (this.leftClick)
			var3 = this.simLeftClick(this.myFakePlayer, var2, this.facing);
		else
		{
			int[] var4 = BlockHelper.getAdjacentCoordinatesForSide(this.xCoord, this.yCoord, this.zCoord, this.facing);
			var3 = this.simRightClick(this.myFakePlayer, var2, var4[0], var4[1], var4[2], 1);
		}

		if (var2 != null && var2.stackSize <= 0)
			this.setInventorySlotContents(var1, null);

		this.checkItemsUpdated();
		return var3;
	}

	public void checkItemsUpdated()
	{
		ItemStack[] inv = this.myFakePlayer.inventory.mainInventory;

		int slot;
		for (slot = 0; slot < MAX_SLOT; ++slot)
		{
			this.setInventorySlotContents(slot, inv[slot]);
			if (this.inventory[slot] != null && this.inventory[slot].stackSize <= 0)
			{
				this.inventory[slot] = null;
				inv[slot] = null;
			}
		}

		for (; slot < inv.length; ++slot)
		{
			ItemStack stack = inv[slot];

			/* TODO gamerforEA code replace, old code:
			if (InventoryHelper.addItemStackToInventory(this.inventory, stack, 0, MAX_SLOT - 1))
				inv[slot] = null; */
			if (stack != null)
			{
				if (stack.stackSize > 0)
				{
					InventoryHelper.addItemStackToInventory(true, this.inventory, stack, 0, MAX_SLOT - 1);
					if (stack.stackSize > 0)
						this.worldObj.spawnEntityInWorld(new EntityItem(this.worldObj, this.xCoord, this.yCoord + 0.5, this.zCoord, stack
								.copy()));
				}
				inv[slot] = null;
			}
			// TODO gamerforEA code end
		}
	}

	public int getNextStackIndex()
	{
		return (!this.leftClick || this.myFakePlayer.theItemInWorldManager.durabilityRemainingOnBlock <= -1) && this.myFakePlayer.itemInUse == null ? this.tickSlot == 0 ? this
				.incrementTracker() : this.tickSlot == 1 ? this.getRandomStackIndex() : 0 : this.slotTracker;
	}

	public int getRandomStackIndex()
	{
		int var1 = 0;
		this.tracker = new int[MAX_SLOT];

		for (int var2 = 0; var2 < MAX_SLOT; ++var2)
		{
			if (this.getStackInSlot(var2) != null)
				this.tracker[var1++] = var2;
		}

		if (var1 == 0)
			return this.incrementTracker();
		int var3 = MathHelper.RANDOM.nextInt(var1 + 1);
		return var1 == var3 ? this.incrementTracker() : this.tracker[var3];
	}

	public int incrementTracker()
	{
		++this.slotTracker;
		this.slotTracker %= MAX_SLOT;

		for (int var1 = this.slotTracker; var1 < MAX_SLOT; ++var1)
		{
			if (this.inventory[var1] != null)
			{
				this.slotTracker = var1;
				return this.slotTracker;
			}
		}

		for (int var2 = 0; var2 < this.slotTracker; ++var2)
		{
			if (this.inventory[var2] != null)
			{
				this.slotTracker = var2;
				return this.slotTracker;
			}
		}

		this.slotTracker = 0;
		return this.slotTracker;
	}

	public void updateFakePlayer(int var1)
	{
		this.myFakePlayer.inventory.mainInventory = new ItemStack[36];

		for (int var2 = 0; var2 < MAX_SLOT; ++var2)
		{
			this.myFakePlayer.inventory.mainInventory[var2] = this.getStackInSlot(var2);
		}

		double var10 = this.xCoord + 0.5D;
		double var4 = this.yCoord - 1.1D;
		double var6 = this.zCoord + 0.5D;
		float var8 = this.angle == 0 ? 45.0F : this.angle == 1 ? 0.0F : -45.0F;
		float var9;
		switch (this.facing)
		{
			case 0:
				var8 = this.angle == 0 ? -90.0F : this.angle == 1 ? 0.0F : 90.0F;
				var9 = 0.0F;
				var4 -= 0.51D;
				break;
			case 1:
				var8 = this.angle == 0 ? 90.0F : this.angle == 1 ? 0.0F : -90.0F;
				var9 = 0.0F;
				++var4;
				break;
			case 2:
				var9 = 180.0F;
				var6 -= 0.51D;
				var4 += 0.5D;
				break;
			case 3:
				var9 = 0.0F;
				var6 += 0.51D;
				var4 += 0.5D;
				break;
			case 4:
				var9 = 90.0F;
				var10 -= 0.51D;
				var4 += 0.5D;
				break;
			default:
				var9 = -90.0F;
				var10 += 0.51D;
				var4 += 0.5D;
		}

		this.myFakePlayer.setPositionAndRotation(var10, var4, var6, var9, var8);
		this.myFakePlayer.isSneaking = this.actsSneaking;
		this.myFakePlayer.yOffset = -1.1F;
		this.myFakePlayer.setItemInHand(var1);
		this.myFakePlayer.onUpdate();
	}

	@Override
	public boolean rotateBlock()
	{
		if (this.inWorld && ServerHelper.isServerWorld(this.worldObj))
		{
			int[] var1 = BlockHelper.getAdjacentCoordinatesForSide(this.xCoord, this.yCoord, this.zCoord, this.facing);
			this.myFakePlayer.theItemInWorldManager.cancelDestroyingBlock(var1[0], var1[1], var1[2]);
			this.myFakePlayer.theItemInWorldManager.durabilityRemainingOnBlock = -1;
		}

		return super.rotateBlock();
	}

	public boolean simLeftClick(EntityPlayer player, ItemStack stack, int var3)
	{
		// TODO gamerforEA code start
		if (!ActivatorConfig.canInteract(stack, false))
			return false;
		// TODO gamerforEA code end

		int[] coords = BlockHelper.getAdjacentCoordinatesForSide(this.xCoord, this.yCoord, this.zCoord, this.facing);
		Block block = this.worldObj.getBlock(coords[0], coords[1], coords[2]);
		if (!block.isAir(this.worldObj, coords[0], coords[1], coords[2]))
		{
			// TODO gamerforEA code start
			if (EventConfig.activatorEvent && this.cantBreak(coords[0], coords[1], coords[2]))
				return false;
			if (!ActivatorConfig.canInteract(block, this.worldObj.getBlockMetadata(coords[0], coords[1], coords[2]), false))
				return false;
			// TODO gamerforEA code end

			if (this.myFakePlayer.theItemInWorldManager.durabilityRemainingOnBlock == -1)
				this.myFakePlayer.theItemInWorldManager.onBlockClicked(coords[0], coords[1], coords[2], this.facing ^ 1);
			else if (this.myFakePlayer.theItemInWorldManager.durabilityRemainingOnBlock >= 9)
			{
				this.myFakePlayer.theItemInWorldManager.uncheckedTryHarvestBlock(coords[0], coords[1], coords[2]);
				this.myFakePlayer.theItemInWorldManager.durabilityRemainingOnBlock = -1;
				if (stack != null)
					stack.getItem()
						 .onBlockDestroyed(stack, this.worldObj, block, coords[0], coords[1], coords[2], this.myFakePlayer);
			}
		}
		else
		{
			this.myFakePlayer.theItemInWorldManager.cancelDestroyingBlock(coords[0], coords[1], coords[2]);
			this.myFakePlayer.theItemInWorldManager.durabilityRemainingOnBlock = -1;
			List<Entity> entities = this.worldObj.selectEntitiesWithinAABB(Entity.class, BlockHelper.getAdjacentAABBForSide(this.xCoord, this.yCoord, this.zCoord, this.facing), selectAttackable);

			// TODO gamerforEA code start
			if (EventConfig.activatorEvent)
			{
				Iterator<Entity> iterator = entities.iterator();
				while (iterator.hasNext())
				{
					Entity entity = iterator.next();
					if (this.fake.cantDamage(entity))
						iterator.remove();
				}
			}
			// TODO gamerforEA code end

			if (entities.size() == 0)
				return false;

			player.attackTargetEntityWithCurrentItem(entities.get(entities.size() > 1 ? MathHelper.RANDOM.nextInt(entities.size()) : 0));
		}

		return true;
	}

	public boolean simRightClick(EntityPlayer player, ItemStack stack, int x, int y, int z, int side)
	{
		// TODO gamerforEA code start
		if (EventConfig.activatorNoContinuousUsing && ModUtils.isContinuousUsingItem(stack) || !ActivatorConfig.canInteract(stack, true))
			return false;
		// TODO gamerforEA code end

		if (player.itemInUse == null && !this.simRightClick2(player, stack, x, y, z, side) && stack != null)
		{
			List<Entity> entities = this.worldObj.getEntitiesWithinAABB(Entity.class, BlockHelper.getAdjacentAABBForSide(this.xCoord, this.yCoord, this.zCoord, this.facing));
			if (!entities.isEmpty() && player.interactWith(entities.get(entities.size() > 1 ? MathHelper.RANDOM.nextInt(entities.size() - 1) : 0)))
				return true;

			PlayerInteractEvent event = ForgeEventFactory.onPlayerInteract(player, Action.RIGHT_CLICK_AIR, 0, 0, 0, -1, this.worldObj);
			if (event.useItem == Result.DENY)
				return false;

			ItemStack result = stack.useItemRightClick(this.worldObj, player);
			player.inventory.setInventorySlotContents(this.myFakePlayer.inventory.currentItem, result != null && result.stackSize > 0 ? result : null);
		}

		return true;
	}

	public boolean simRightClick2(EntityPlayer player, ItemStack stack, int x, int y, int z, int side)
	{
		float var7 = 0.5F;
		float var8 = 0.5F;
		float var9 = 0.5F;
		int var10 = this.facing == 1 ? 1 : -1;
		if (this.facing > 1)
		{
			if (this.angle == 0)
				--y;

			if (this.angle == 2)
				++y;
		}

		// TODO gamerforEA code start
		if (EventConfig.activatorEvent && this.cantBreak(x, y, z))
			return false;
		if (!ActivatorConfig.canInteract(this.worldObj.getBlock(x, y, z), this.worldObj.getBlockMetadata(x, y, z), true))
			return false;
		// TODO gamerforEA code end

		PlayerInteractEvent event = ForgeEventFactory.onPlayerInteract(player, Action.RIGHT_CLICK_BLOCK, x, y, z, side, this.worldObj);
		if (event.isCanceled())
			return false;
		Block var12 = this.worldObj.getBlock(x, y, z);
		boolean var13 = var12.isAir(this.worldObj, x, y, z);
		if (stack != null && stack.getItem() != null && stack.getItem()
															 .onItemUseFirst(stack, player, this.worldObj, x, y, z, side, var7, var8, var9))
			return true;
		if ((!player.isSneaking() || player.getHeldItem() == null) && var12.onBlockActivated(this.worldObj, x, y, z, player, side, var7, var8, var9))
			return true;
		if (stack == null)
			return false;
		if (stack.getItem() instanceof ItemBlock)
		{
			if (!stack.tryPlaceItemIntoWorld(player, this.worldObj, x, y + var10, z, this.facing != 1 ? 1 : 0, var7, var8, var9))
				if (var13)
				{
					if (!stack.tryPlaceItemIntoWorld(player, this.worldObj, x, y, z, this.facing != 1 ? 1 : 0, var7, var8, var9))
						return false;
				}
				else if (!stack.tryPlaceItemIntoWorld(player, this.worldObj, x, y, z, 0, var7, var8, var9))
					return false;
		}
		else if (var13)
		{
			if (!stack.tryPlaceItemIntoWorld(player, this.worldObj, x, y, z, this.facing != 1 ? 1 : 0, var7, var8, var9) && !stack
					.tryPlaceItemIntoWorld(player, this.worldObj, x, y + var10, z, this.facing != 1 ? 1 : 0, var7, var8, var9))
				return false;
		}
		else if (!stack.tryPlaceItemIntoWorld(player, this.worldObj, x, y, z, 0, var7, var8, var9) && !stack.tryPlaceItemIntoWorld(player, this.worldObj, x, y + var10, z, this.facing != 1 ? 1 : 0, var7, var8, var9))
			return false;

		if (stack.stackSize <= 0)
		{
			MinecraftForge.EVENT_BUS.post(new PlayerDestroyItemEvent(player, stack));
			player.inventory.setInventorySlotContents(this.myFakePlayer.inventory.currentItem, null);
		}

		return true;
	}

	@Override
	protected boolean readPortableTagInternal(EntityPlayer var1, NBTTagCompound var2)
	{
		this.actsSneaking = var2.getBoolean("Sneaking");
		this.leftClick = var2.getBoolean("LeftClick");
		this.tickSlot = var2.getByte("TickSlot");
		this.angle = var2.getByte("Angle");
		return true;
	}

	@Override
	protected boolean writePortableTagInternal(EntityPlayer var1, NBTTagCompound var2)
	{
		var2.setBoolean("Sneaking", this.actsSneaking);
		var2.setBoolean("LeftClick", this.leftClick);
		var2.setByte("TickSlot", this.tickSlot);
		var2.setByte("Angle", this.angle);
		return true;
	}

	@Override
	public Object getGuiClient(InventoryPlayer var1)
	{
		return new GuiActivator(var1, this);
	}

	@Override
	public Object getGuiServer(InventoryPlayer var1)
	{
		return new ContainerActivator(var1, this);
	}

	@Override
	public int getInvSlotCount()
	{
		return MAX_SLOT;
	}

	@Override
	public void readFromNBT(NBTTagCompound var1)
	{
		super.readFromNBT(var1);
		this.actsSneaking = var1.getBoolean("Sneaking");
		this.leftClick = var1.getBoolean("LeftClick");
		this.tickSlot = var1.getByte("TickSlot");
		this.angle = var1.getByte("Angle");

		// TODO gamerforEA code start
		this.fake.readFromNBT(var1);
		// TODO gamerforEA code end
	}

	@Override
	public void writeToNBT(NBTTagCompound var1)
	{
		super.writeToNBT(var1);
		var1.setBoolean("Sneaking", this.actsSneaking);
		var1.setBoolean("LeftClick", this.leftClick);
		var1.setByte("TickSlot", this.tickSlot);
		var1.setByte("Angle", this.angle);

		// TODO gamerforEA code start
		this.fake.writeToNBT(var1);
		// TODO gamerforEA code end
	}

	@Override
	public PacketCoFHBase getPacket()
	{
		PacketCoFHBase var1 = super.getPacket();
		var1.addBool(this.leftClick);
		var1.addBool(this.actsSneaking);
		var1.addByte(this.tickSlot);
		var1.addByte(this.angle);
		return var1;
	}

	@Override
	public PacketCoFHBase getModePacket()
	{
		PacketCoFHBase var1 = super.getModePacket();
		var1.addBool(this.leftClick);
		var1.addBool(this.actsSneaking);
		var1.addByte(this.tickSlot);
		var1.addByte(this.angle);
		return var1;
	}

	@Override
	protected void handleModePacket(PacketCoFHBase var1)
	{
		super.handleModePacket(var1);
		this.leftClick = var1.getBool();
		this.actsSneaking = var1.getBool();
		this.tickSlot = var1.getByte();
		this.angle = var1.getByte();
	}

	@Override
	public void handleTilePacket(PacketCoFHBase var1, boolean var2)
	{
		super.handleTilePacket(var1, var2);
		this.leftClick = var1.getBool();
		this.actsSneaking = var1.getBool();
		this.tickSlot = var1.getByte();
		this.angle = var1.getByte();
	}

	@Override
	public boolean setFacing(int var1)
	{
		if (var1 >= 0 && var1 <= 5)
		{
			this.facing = (byte) var1;
			this.sideCache[this.facing] = 0;
			this.sideCache[this.facing ^ 1] = 2;
			this.markDirty();
			this.sendUpdatePacket(Side.CLIENT);
			return true;
		}
		return false;
	}
}
