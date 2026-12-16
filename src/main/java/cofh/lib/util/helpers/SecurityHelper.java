package cofh.lib.util.helpers;

import cofh.api.tileentity.ISecurable;
import com.google.common.base.Strings;
import com.mojang.authlib.GameProfile;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.network.EnumConnectionState;
import net.minecraft.network.INetHandler;
import net.minecraft.network.Packet;
import net.minecraft.network.PacketBuffer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.PreYggdrasilConverter;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class SecurityHelper
{
	public static final GameProfile UNKNOWN_GAME_PROFILE = new GameProfile(UUID.fromString("1ef1a6f0-87bc-4e78-0a0b-c6824eb787ea"), "[None]");
	private static boolean setup = false;
	private static UUID cachedId;

	public static void setup()
	{
		if (!setup)
		{
			EnumConnectionState.PLAY.func_150755_b().put(-26, SecurityHelper.Login.S__PacketSendUUID.class);
			Map var0 = ReflectionHelper.getPrivateValue(EnumConnectionState.class, null, new String[] { "field_150761_f" });
			var0.put(SecurityHelper.Login.S__PacketSendUUID.class, EnumConnectionState.PLAY);
			FMLCommonHandler.instance().bus().register(new SecurityHelper.Login.S__PacketSendUUID());
			setup = true;
		}
	}

	public static boolean isDefaultUUID(UUID var0)
	{
		return var0 == null || var0.version() == 4 && var0.variant() == 0;
	}

	public static UUID getID(EntityPlayer var0)
	{
		return MinecraftServer.getServer() != null && MinecraftServer.getServer().isServerRunning() ? var0.getGameProfile().getId() : getClientId(var0);
	}

	private static UUID getClientId(EntityPlayer var0)
	{
		if (var0 != Minecraft.getMinecraft().thePlayer)
			return var0.getGameProfile().getId();
		if (cachedId == null)
			cachedId = Minecraft.getMinecraft().thePlayer.getGameProfile().getId();

		return cachedId;
	}

	public static NBTTagCompound setItemStackTagSecure(NBTTagCompound var0, ISecurable var1)
	{
		if (var1 == null)
			return null;
		if (var0 == null)
			var0 = new NBTTagCompound();

		var0.setBoolean("Secure", true);
		var0.setByte("Access", (byte) var1.getAccess().ordinal());
		var0.setString("OwnerUUID", var1.getOwner().getId().toString());
		var0.setString("Owner", var1.getOwner().getName());
		return var0;
	}

	public static void addOwnerInformation(ItemStack var0, List<String> var1)
	{
		if (isSecure(var0))
		{
			boolean var2 = var0.stackTagCompound.hasKey("OwnerUUID");
			if (!var0.stackTagCompound.hasKey("Owner") && !var2)
				var1.add(StringHelper.localize("info.cofh.owner") + ": " + StringHelper.localize("info.cofh.none"));
			else if (var2 && var0.stackTagCompound.hasKey("Owner"))
				var1.add(StringHelper.localize("info.cofh.owner") + ": " + var0.stackTagCompound.getString("Owner") + " \u0378");
			else
				var1.add(StringHelper.localize("info.cofh.owner") + ": " + StringHelper.localize("info.cofh.anotherplayer"));
		}

	}

	public static void addAccessInformation(ItemStack var0, List<String> var1)
	{
		if (isSecure(var0))
		{
			String var2 = "";
			switch (var0.stackTagCompound.getByte("Access"))
			{
				case 0:
					var2 = StringHelper.localize("info.cofh.accessPublic");
					break;
				case 1:
					var2 = StringHelper.localize("info.cofh.accessRestricted");
					break;
				case 2:
					var2 = StringHelper.localize("info.cofh.accessPrivate");
			}

			var1.add(StringHelper.localize("info.cofh.access") + ": " + var2);
		}

	}

	public static boolean isSecure(ItemStack stack)
	{
		// TODO gamerforEA add condition [1]
		return stack != null && stack.stackTagCompound != null && stack.stackTagCompound.hasKey("Secure");
	}

	public static ItemStack setSecure(ItemStack var0)
	{
		if (isSecure(var0))
			return var0;
		if (var0.stackTagCompound == null)
			var0.setTagCompound(new NBTTagCompound());

		var0.stackTagCompound.setBoolean("Secure", true);
		var0.stackTagCompound.setByte("Access", (byte) 0);
		return var0;
	}

	public static ItemStack removeSecure(ItemStack var0)
	{
		if (!isSecure(var0))
			return var0;
		var0.stackTagCompound.removeTag("Secure");
		var0.stackTagCompound.removeTag("Access");
		var0.stackTagCompound.removeTag("OwnerUUID");
		var0.stackTagCompound.removeTag("Owner");
		if (var0.stackTagCompound.hasNoTags())
			var0.stackTagCompound = null;

		return var0;
	}

	public static boolean setAccess(ItemStack var0, ISecurable.AccessMode var1)
	{
		if (!isSecure(var0))
			return false;
		var0.stackTagCompound.setByte("Access", (byte) var1.ordinal());
		return true;
	}

	public static ISecurable.AccessMode getAccess(ItemStack var0)
	{
		return var0.stackTagCompound == null ? ISecurable.AccessMode.PUBLIC : ISecurable.AccessMode.values()[var0.stackTagCompound.getByte("Access")];
	}

	public static boolean setOwner(ItemStack var0, GameProfile var1)
	{
		if (!isSecure(var0))
			return false;
		var0.setTagInfo("OwnerUUID", new NBTTagString(var1.getId().toString()));
		var0.setTagInfo("Owner", new NBTTagString(var1.getName()));
		return true;
	}

	public static GameProfile getOwner(ItemStack var0)
	{
		if (var0.stackTagCompound != null)
		{
			NBTTagCompound var1 = var0.stackTagCompound;
			String var2 = var1.getString("OwnerUUID");
			String var3 = var1.getString("Owner");
			if (!Strings.isNullOrEmpty(var2))
				return new GameProfile(UUID.fromString(var2), var3);

			if (!Strings.isNullOrEmpty(var3))
				return new GameProfile(UUID.fromString(PreYggdrasilConverter.func_152719_a(var3)), var3);
		}

		return UNKNOWN_GAME_PROFILE;
	}

	public static GameProfile getProfile(UUID var0, String var1)
	{
		GameProfile var2 = MinecraftServer.getServer().func_152358_ax().func_152652_a(var0);
		if (var2 == null)
		{
			GameProfile var3 = new GameProfile(var0, var1);
			var2 = MinecraftServer.getServer().func_147130_as().fillProfileProperties(var3, true);
			if (var2 != var3)
				MinecraftServer.getServer().func_152358_ax().func_152649_a(var2);
		}

		return var2;
	}

	public static String getOwnerName(ItemStack var0)
	{
		NBTTagCompound var1 = var0.stackTagCompound;
		boolean var2;
		return var1 != null && ((var2 = var1.hasKey("OwnerUUID")) || var1.hasKey("Owner")) ? var2 ? var0.stackTagCompound.getString("Owner") : StringHelper.localize("info.cofh.anotherplayer") : "[None]";
	}

	static
	{
		setup();
	}

	private static class Login
	{
		public static class S__PacketSendUUID extends Packet
		{
			private UUID id;

			@SubscribeEvent
			public void login(PlayerLoggedInEvent var1)
			{
				((EntityPlayerMP) var1.player).playerNetServerHandler.sendPacket(new SecurityHelper.Login.S__PacketSendUUID(var1.player));
			}

			public S__PacketSendUUID()
			{
			}

			public S__PacketSendUUID(EntityPlayer var1)
			{
				this.id = var1.getGameProfile().getId();
			}

			@Override
			public void readPacketData(PacketBuffer var1)
			{
				this.id = new UUID(var1.readLong(), var1.readLong());
			}

			@Override
			public void writePacketData(PacketBuffer var1)
			{
				var1.writeLong(this.id.getMostSignificantBits());
				var1.writeLong(this.id.getLeastSignificantBits());
			}

			@Override
			public boolean hasPriority()
			{
				return true;
			}

			@Override
			public void processPacket(INetHandler var1)
			{
				SecurityHelper.cachedId = this.id;
			}
		}
	}
}
