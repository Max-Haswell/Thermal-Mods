package cofh.mod.updater;

/**
 * Binary-compatibility shim for legacy CoFH API consumers that still register
 * an updater during mod initialization. Update checking and notifications are
 * intentionally disabled; this class performs no network or event-bus work.
 */
public final class UpdateManager {
	public UpdateManager(IUpdatableMod mod) {
	}

	public UpdateManager(IUpdatableMod mod, String releaseUrl) {
	}

	public UpdateManager(IUpdatableMod mod, String releaseUrl, String downloadUrl) {
	}

	public static void registerUpdater(UpdateManager updater) {
	}
}
