package cofh.mod.updater;

/**
 * No-op compatibility shim for the legacy CoFH updater API. Public constructors
 * and registration methods remain available for old add-ons, but this class
 * never starts checks, registers listeners, sends notifications, or performs
 * network requests. Thermal Mods release checking is implemented separately in
 * {@link ThermalModsUpdateChecker}.
 */
public final class UpdateManager {
	/** Retained for binaries compiled against the temporary v3 implementation. */
	public static final String RELEASES_URL = "https://github.com/Max-Haswell/Thermal-Mods/releases";

	private UpdateManager() {
	}

	public UpdateManager(IUpdatableMod mod) {
	}

	public UpdateManager(IUpdatableMod mod, String releaseUrl) {
	}

	public UpdateManager(IUpdatableMod mod, String releaseUrl, String downloadUrl) {
	}

	public static void registerUpdater(UpdateManager updater) {
	}

	/** Retained as a no-op for binaries compiled against the v3 implementation. */
	public static void initialize() {
	}

	/** Retained as an inert compatibility method; no notification is produced. */
	public static String pollClientNotification() {
		return null;
	}
}
