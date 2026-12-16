package cofh.core.entity;

import cofh.lib.util.helpers.ItemHelper;
import com.mojang.authlib.GameProfile;
import cpw.mods.fml.common.FMLCommonHandler;
import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.ForgeEventFactory;

import java.util.UUID;

public class CoFHFakePlayer extends FakePlayer
{
	private static GameProfile NAME = new GameProfile(UUID.fromString("5ae51d0b-e8bc-5a02-09f4-b5dbb05963da"), "[CoFH]");
	public boolean isSneaking = false;
	public ItemStack previousItem = null;
	public String myName = "[CoFH]";

	public CoFHFakePlayer(WorldServer var1)
	{
		super(var1, NAME);
		this.playerNetServerHandler = new NetServerHandlerFake(FMLCommonHandler.instance().getMinecraftServerInstance(), this);
		this.addedToChunk = false;
	}

	// TODO gamerforEA code start
	public CoFHFakePlayer(WorldServer world, GameProfile profile)
	{
		super(world, profile == null ? NAME : profile);
		this.playerNetServerHandler = new NetServerHandlerFake(FMLCommonHandler.instance().getMinecraftServerInstance(), this);
		this.addedToChunk = false;
	}
	// TODO gamerforEA code end

	public static boolean isBlockBreakable(CoFHFakePlayer var0, World var1, int var2, int var3, int var4)
	{
		Block var5 = var1.getBlock(var2, var3, var4);
		return !var5.isAir(var1, var2, var3, var4) && (var0 == null ? var5.getBlockHardness(var1, var2, var3, var4) > -1.0F : var5.getPlayerRelativeBlockHardness(var0, var1, var2, var3, var4) > -1.0F);
	}

	public void setItemInHand(ItemStack var1)
	{
		this.inventory.currentItem = 0;
		this.inventory.setInventorySlotContents(0, var1);
	}

	public void setItemInHand(int var1)
	{
		this.inventory.currentItem = var1;
	}

	@Override
	public double getDistanceSq(double var1, double var3, double var5)
	{
		return 0.0D;
	}

	@Override
	public double getDistance(double var1, double var3, double var5)
	{
		return 0.0D;
	}

	@Override
	public boolean isSneaking()
	{
		return this.isSneaking;
	}

	@Override
	public void onUpdate()
	{
		ItemStack var1 = this.previousItem;
		ItemStack var2 = this.getHeldItem();
		if (!ItemStack.areItemStacksEqual(var2, var1))
		{
			if (var1 != null)
				this.getAttributeMap().removeAttributeModifiers(var1.getAttributeModifiers());

			if (var2 != null)
				this.getAttributeMap().applyAttributeModifiers(var2.getAttributeModifiers());

			this.myName = "[CoFH]" + (var2 != null ? " using " + var2.getDisplayName() : "");
		}

		this.previousItem = var2 == null ? null : var2.copy();
		this.theItemInWorldManager.updateBlockRemoving();
		if (this.itemInUse != null)
			;

	}

	public void tickItemInUse(ItemStack var1)
	{
		if (var1 != null && ItemHelper.itemsEqualWithMetadata(this.previousItem, this.itemInUse))
		{
			this.itemInUseCount = ForgeEventFactory.onItemUseTick(this, this.itemInUse, this.itemInUseCount);
			if (this.itemInUseCount <= 0)
				this.onItemUseFinish();
			else
			{
				this.itemInUse.getItem().onUsingTick(this.itemInUse, this, this.itemInUseCount);
				if (this.itemInUseCount <= 25 && this.itemInUseCount % 4 == 0)
					this.updateItemUse(var1, 5);

				if (--this.itemInUseCount == 0 && !this.worldObj.isRemote)
					this.onItemUseFinish();
			}
		}
		else
			this.clearItemInUse();

	}

	@Override
	protected void updateItemUse(ItemStack var1, int var2)
	{
		if (var1.getItemUseAction() == EnumAction.drink)
			this.playSound("random.drink", 0.5F, this.worldObj.rand.nextFloat() * 0.1F + 0.9F);

		if (var1.getItemUseAction() == EnumAction.eat)
			this.playSound("random.eat", 0.5F + 0.5F * this.rand.nextInt(2), (this.rand.nextFloat() - this.rand.nextFloat()) * 0.2F + 1.0F);

	}

	@Override
	public String getDisplayName()
	{
		return this.getCommandSenderName();
	}

	@Override
	public float getEyeHeight()
	{
		return 1.1F;
	}

	@Override
	public ItemStack getCurrentArmor(int var1)
	{
		return new ItemStack(Items.diamond_chestplate);
	}

	@Override
	public void addChatMessage(IChatComponent var1)
	{
	}

	@Override
	public void addChatComponentMessage(IChatComponent var1)
	{
	}
}
