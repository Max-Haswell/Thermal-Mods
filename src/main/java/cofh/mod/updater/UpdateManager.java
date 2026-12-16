package cofh.mod.updater;

import cofh.core.CoFHProps;
import com.gamerforea.cofh.EventConfig;
import com.google.common.base.Strings;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent.Phase;
import cpw.mods.fml.common.gameevent.TickEvent.PlayerTickEvent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.event.ClickEvent;
import net.minecraft.event.HoverEvent;
import net.minecraft.event.HoverEvent.Action;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.*;

public final class UpdateManager
{
	private static transient int pollOffset = 0;
	private static final ChatStyle description = new ChatStyle();
	private static final ChatStyle version = new ChatStyle();
	private static final ChatStyle modname = new ChatStyle();
	private static final ChatStyle download = new ChatStyle();
	private static final ChatStyle white = new ChatStyle();
	private boolean _notificationDisplayed;
	private final IUpdatableMod _mod;
	private final UpdateCheckThread _updateThread;
	private final String _downloadUrl;
	private int lastPoll;

	public static void registerUpdater(UpdateManager var0)
	{
		// TODO gamerforEA code start
		if (!EventConfig.updateCheck)
			return;
		// TODO gamerforEA code end

		FMLCommonHandler.instance().bus().register(var0);
	}

	public UpdateManager(IUpdatableMod var1)
	{
		this(var1, null);
	}

	public UpdateManager(IUpdatableMod var1, String var2)
	{
		this(var1, var2, null);
	}

	public UpdateManager(IUpdatableMod var1, String var2, String var3)
	{
		this.lastPoll = 400;
		this._mod = var1;
		this._updateThread = new UpdateCheckThread(var1, var2, var3);

		// TODO gamerforEA code start
		if (EventConfig.updateCheck)
			// TODO gamerforEA code end
			this._updateThread.start();

		this._downloadUrl = var3;
		this.lastPoll += pollOffset += 140;
	}

	@SubscribeEvent
	public void tickStart(PlayerTickEvent var1)
	{
		// TODO gamerforEA code start
		if (!EventConfig.updateCheck)
			return;
		// TODO gamerforEA code end

		if (var1.phase == Phase.START)
			if (MinecraftServer.getServer() == null || !MinecraftServer.getServer().isServerRunning() || MinecraftServer.getServer().getConfigurationManager().func_152596_g(var1.player.getGameProfile()))
				if (this.lastPoll > 0)
					--this.lastPoll;
				else
				{
					this.lastPoll = 400;
					if (!this._notificationDisplayed && this._updateThread.checkComplete())
					{
						this._notificationDisplayed = true;
						FMLCommonHandler.instance().bus().unregister(this);
						if (this._updateThread.newVersionAvailable())
						{
							if (!CoFHProps.enableUpdateNotice && !this._updateThread.isCriticalUpdate())
								return;

							ModVersion var2 = this._updateThread.newVersion();
							EntityPlayer var3 = var1.player;
							ChatComponentText var4 = new ChatComponentText("");
							ChatStyle var5 = modname.createShallowCopy();
							IChatComponent var6 = new ChatComponentText(var2.modVersion().toString()).setChatStyle(version);
							var5.setChatHoverEvent(new HoverEvent(Action.SHOW_TEXT, var6));
							var4.appendSibling(new ChatComponentText("[" + this._mod.getModName() + "] ").setChatStyle(var5));
							var4.appendSibling(new ChatComponentTranslation("info.cofh.updater.version").setChatStyle(white));
							var4.appendText(EnumChatFormatting.GOLD + ":");
							var3.addChatMessage(var4);
							var4 = new ChatComponentText("");
							if (!Strings.isNullOrEmpty(this._downloadUrl))
							{
								var4.appendText(EnumChatFormatting.WHITE + "[");
								var5 = download.createShallowCopy();
								var5.setChatClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, this._downloadUrl));
								var4.appendSibling(new ChatComponentTranslation("info.cofh.updater.download").setChatStyle(var5));
								var4.appendText(EnumChatFormatting.WHITE + "] ");
							}

							var4.appendSibling(new ChatComponentText(var2.description()).setChatStyle(description));
							var3.addChatMessage(var4);
						}
					}

				}
	}

	static
	{
		description.setColor(EnumChatFormatting.GRAY);
		version.setColor(EnumChatFormatting.AQUA);
		modname.setColor(EnumChatFormatting.GOLD);
		download.setColor(EnumChatFormatting.GREEN);
		white.setColor(EnumChatFormatting.WHITE);
		ChatStyle var0 = new ChatStyle();
		var0.setColor(EnumChatFormatting.YELLOW);
		IChatComponent var1 = new ChatComponentTranslation("info.cofh.updater.tooltip").setChatStyle(var0);
		download.setChatHoverEvent(new HoverEvent(Action.SHOW_TEXT, var1));
	}
}
