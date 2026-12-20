package cofh.mod.updater;

import cofh.CoFHCore;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;

import java.io.File;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.CodeSource;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Replacement for CoFH's legacy updater. The public API signatures are kept
 * for binary compatibility, but all checks use the Thermal Mods GitHub release
 * page and run at world/server lifecycle events instead of using CoFH URLs.
 */
public final class UpdateManager {
	public static final String RELEASES_URL = "https://github.com/Max-Haswell/Thermal-Mods/releases";
	private static final String LATEST_RELEASE_URL = RELEASES_URL + "/latest";
	private static final String CLIENT_NOTIFIER_CLASS = "cofh.mod.updater.ClientUpdateNotifier";
	private static final Pattern RELEASE_TAG_PATH = Pattern.compile("^/Max-Haswell/Thermal-Mods/releases/tag/(v[1-9][0-9]*)/?$");
	private static final int CONNECT_TIMEOUT_MILLIS = 5000;
	private static final int READ_TIMEOUT_MILLIS = 5000;

	private static final UpdateManager INSTANCE = new UpdateManager();
	private static final AtomicBoolean CLIENT_CHECK_STARTED = new AtomicBoolean();
	private static final AtomicBoolean SERVER_CHECK_STARTED = new AtomicBoolean();
	private static final ConcurrentLinkedQueue<String> CLIENT_NOTIFICATIONS = new ConcurrentLinkedQueue<String>();
	private static boolean initialized;

	private UpdateManager() {
	}

	public UpdateManager(IUpdatableMod mod) {
	}

	public UpdateManager(IUpdatableMod mod, String releaseUrl) {
	}

	public UpdateManager(IUpdatableMod mod, String releaseUrl, String downloadUrl) {
	}

	/**
	 * Kept for old add-ons. Their URL arguments are intentionally ignored; the
	 * one Thermal Mods check is registered once and always targets our Releases page.
	 */
	public static void registerUpdater(UpdateManager updater) {
		initialize();
	}

	public static synchronized void initialize() {
		if (initialized) {
			return;
		}

		FMLCommonHandler.instance().bus().register(INSTANCE);
		MinecraftForge.EVENT_BUS.register(INSTANCE);
		if (FMLCommonHandler.instance().getSide().isClient()) {
			registerClientNotifier();
		}
		initialized = true;
	}

	private static void registerClientNotifier() {
		try {
			Class<?> notifier = Class.forName(CLIENT_NOTIFIER_CLASS, true, UpdateManager.class.getClassLoader());
			notifier.getMethod("register").invoke(null);
		} catch (Exception exception) {
			CoFHCore.log.error("Не удалось подключить уведомления об обновлениях Thermal Mods", exception);
		} catch (LinkageError error) {
			CoFHCore.log.error("Не удалось загрузить клиентские уведомления об обновлениях Thermal Mods", error);
		}
	}

	@SubscribeEvent
	public void onClientWorldLoaded(WorldEvent.Load event) {
		if (event.world != null && event.world.isRemote) {
			startCheck(CLIENT_CHECK_STARTED, true);
		}
	}

	@SubscribeEvent
	public void onDedicatedServerStarted(FMLServerStartedEvent event) {
		if (event.getServer() != null && event.getServer().isDedicatedServer()) {
			startCheck(SERVER_CHECK_STARTED, false);
		}
	}

	private static void startCheck(final AtomicBoolean started, final boolean client) {
		if (!started.compareAndSet(false, true)) {
			return;
		}

		Thread checker = new Thread(new Runnable() {
			@Override
			public void run() {
				checkForUpdate(client);
			}
		}, "Thermal Mods update check");
		checker.setDaemon(true);
		checker.start();
	}

	private static void checkForUpdate(boolean client) {
		try {
			String installedRelease = readInstalledRelease();
			int installedNumber = releaseNumber(installedRelease);
			if (installedNumber < 1) {
				CoFHCore.log.debug("Не удалось определить версию Thermal Mods из манифеста CoFHCore; проверка обновлений пропущена");
				return;
			}

			String latestRelease = readLatestRelease();
			int latestNumber = releaseNumber(latestRelease);
			if (latestNumber < 1) {
				throw new IOException("GitHub вернул некорректный тег релиза: " + latestRelease);
			}

			if (latestNumber > installedNumber) {
				String message = "Доступно обновление Thermal Mods " + latestRelease + " (установлена " + installedRelease + "). Подробнее: " + RELEASES_URL;
				if (client) {
					CLIENT_NOTIFICATIONS.offer(message);
				} else {
					CoFHCore.log.warn(message);
				}
			}
		} catch (Exception exception) {
			CoFHCore.log.debug("Не удалось проверить обновления Thermal Mods: " + exception.getMessage());
		}
	}

	private static String readInstalledRelease() throws Exception {
		if (UpdateManager.class.getProtectionDomain() == null) {
			return null;
		}
		CodeSource codeSource = UpdateManager.class.getProtectionDomain().getCodeSource();
		if (codeSource == null || codeSource.getLocation() == null || !"file".equalsIgnoreCase(codeSource.getLocation().getProtocol())) {
			return null;
		}

		File source = new File(codeSource.getLocation().toURI());
		if (!source.isFile()) {
			return null;
		}

		JarFile jar = new JarFile(source);
		try {
			Manifest manifest = jar.getManifest();
			return manifest == null ? null : manifest.getMainAttributes().getValue("ThermalMods-Release");
		} finally {
			jar.close();
		}
	}

	private static String readLatestRelease() throws IOException {
		HttpURLConnection connection = null;
		try {
			connection = (HttpURLConnection) new URL(LATEST_RELEASE_URL).openConnection();
			connection.setRequestMethod("GET");
			connection.setInstanceFollowRedirects(true);
			connection.setConnectTimeout(CONNECT_TIMEOUT_MILLIS);
			connection.setReadTimeout(READ_TIMEOUT_MILLIS);
			connection.setRequestProperty("User-Agent", "ThermalMods-UpdateChecker");
			connection.setRequestProperty("Accept", "text/html");

			int responseCode = connection.getResponseCode();
			if (responseCode < HttpURLConnection.HTTP_OK || responseCode >= HttpURLConnection.HTTP_BAD_REQUEST) {
				throw new IOException("GitHub ответил кодом HTTP " + responseCode);
			}

			URL finalUrl = connection.getURL();
			if (!"https".equalsIgnoreCase(finalUrl.getProtocol()) || !"github.com".equalsIgnoreCase(finalUrl.getHost())) {
				throw new IOException("GitHub перенаправил запрос на неизвестный адрес");
			}

			Matcher matcher = RELEASE_TAG_PATH.matcher(finalUrl.getPath());
			if (!matcher.matches()) {
				throw new IOException("Не удалось определить тег последнего релиза по адресу " + finalUrl);
			}
			return matcher.group(1);
		} finally {
			if (connection != null) {
				connection.disconnect();
			}
		}
	}

	private static int releaseNumber(String releaseTag) {
		if (releaseTag == null || !releaseTag.matches("v[1-9][0-9]*")) {
			return -1;
		}
		try {
			return Integer.parseInt(releaseTag.substring(1));
		} catch (NumberFormatException exception) {
			return -1;
		}
	}

	public static String pollClientNotification() {
		return CLIENT_NOTIFICATIONS.poll();
	}
}
