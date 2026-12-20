package cofh.mod.updater;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

@SideOnly(Side.CLIENT)
public final class ClientUpdateNotifier {
	private static final ClientUpdateNotifier INSTANCE = new ClientUpdateNotifier();
	private static boolean registered;

	private ClientUpdateNotifier() {
	}

	public static void register() {
		if (!registered) {
			FMLCommonHandler.instance().bus().register(INSTANCE);
			registered = true;
		}
	}

	@SubscribeEvent
	public void onClientTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END) {
			return;
		}

		Minecraft minecraft = Minecraft.getMinecraft();
		if (minecraft.thePlayer == null) {
			return;
		}

		String notification;
		while ((notification = ThermalModsUpdateChecker.pollClientNotification()) != null) {
			minecraft.thePlayer.addChatMessage(new ChatComponentText(EnumChatFormatting.GOLD + "[Thermal Mods] " + EnumChatFormatting.YELLOW + notification));
		}
	}
}
