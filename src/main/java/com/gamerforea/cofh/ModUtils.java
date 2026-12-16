package com.gamerforea.cofh;

import cofh.thermaldynamics.block.Attachment;
import cofh.thermaldynamics.gui.container.ContainerAttachmentBase;
import cofh.thermalexpansion.gui.container.ContainerTEBase;
import com.mojang.authlib.GameProfile;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.UUID;

public final class ModUtils
{
	public static final Logger LOGGER = LogManager.getLogger("CoFH");
	public static final GameProfile profile = new GameProfile(UUID.fromString("5ae51d0b-e8bc-5a02-09f4-b5dbb05963da"), "[CoFH]");
	private static FakePlayer player = null;

	public static FakePlayer getModFake(World world)
	{
		if (!(world instanceof WorldServer))
			return null;
		if (player == null)
			player = FakePlayerFactory.get((WorldServer) world, profile);
		else
			player.worldObj = world;

		return player;
	}

	public static boolean isContinuousUsingItem(ItemStack stack)
	{
		if (stack != null)
		{
			if (EventConfig.inList(EventConfig.activatorContinuousWhiteList, stack))
				return false;

			Item item = stack.getItem();
			return item != null && (item.getItemUseAction(stack) != EnumAction.none || item.getMaxItemUseDuration(stack) > 0);
		}
		return false;
	}

	public static boolean hasPermission(EntityPlayer player, String permission)
	{
		try
		{
			Class<?> convertUtils = Class.forName("com.gamerforea.eventhelper.util.ConvertUtils");
			Object bukkitPlayer = convertUtils.getMethod("toBukkitEntity", EntityPlayer.class).invoke(null, player);
			return Boolean.TRUE.equals(bukkitPlayer.getClass().getMethod("hasPermission", String.class).invoke(bukkitPlayer, permission));
		}
		catch (Exception ignored)
		{
			return false;
		}
		catch (LinkageError ignored)
		{
			return false;
		}
	}

	public static boolean isOpenedTile(EntityPlayer player, Attachment attachment)
	{
		if (attachment == null)
			return false;
		Container openContainer = player.openContainer;
		if (openContainer instanceof ContainerAttachmentBase)
		{
			ContainerAttachmentBase container = (ContainerAttachmentBase) openContainer;
			return container.baseTile == attachment;
		}
		else if (openContainer instanceof ContainerTEBase)
		{
			ContainerTEBase container = (ContainerTEBase) openContainer;
			return container.baseTile == attachment.tile;
		}
		return false;
	}

	public static boolean isOpenedTile(EntityPlayer player, TileEntity tile)
	{
		if (tile == null)
			return false;
		Container openContainer = player.openContainer;
		if (openContainer instanceof ContainerTEBase)
		{
			ContainerTEBase container = (ContainerTEBase) openContainer;
			return container.baseTile == tile;
		}
		else if (openContainer instanceof ContainerAttachmentBase)
		{
			ContainerAttachmentBase container = (ContainerAttachmentBase) openContainer;
			return container.baseTile.tile == tile;
		}
		return false;
	}
}
