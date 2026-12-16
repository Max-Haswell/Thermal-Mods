package cofh.core.network;

import cofh.CoFHCore;
import cofh.core.RegistrySocial;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

import java.util.Collections;
import java.util.LinkedList;

public class PacketSocial extends PacketCoFHBase
{
	public static void initialize()
	{
		PacketHandler.instance.registerPacket(PacketSocial.class);
	}

	@Override
	public void handlePacket(EntityPlayer player, boolean isServer)
	{
		switch (PacketSocial.PacketTypes.values()[this.getByte()])
		{
			case FRIEND_LIST:
				int count = this.getInt();

				// TODO gamerforEA code start
				if (isServer)
				{
					for (int i = 0; i < count; ++i)
					{
						this.getString();
					}
					return;
				}
				// TODO gamerforEA code end

				RegistrySocial.clientPlayerFriends = new LinkedList<>();

				for (int i = 0; i < count; ++i)
				{
					RegistrySocial.clientPlayerFriends.add(this.getString());
				}

				Collections.sort(RegistrySocial.clientPlayerFriends);
				CoFHCore.proxy.updateFriendListGui();
				return;
			case ADD_FRIEND:
				RegistrySocial.addFriend(player.getGameProfile(), this.getString());
				RegistrySocial.sendFriendsToPlayer((EntityPlayerMP) player);
				return;
			case REMOVE_FRIEND:
				RegistrySocial.removeFriend(player.getGameProfile(), this.getString());
				RegistrySocial.sendFriendsToPlayer((EntityPlayerMP) player);
				return;
			default:
		}
	}

	public enum PacketTypes
	{
		FRIEND_LIST,
		ADD_FRIEND,
		REMOVE_FRIEND
	}
}
