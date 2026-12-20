# Build and release

The project targets Minecraft 1.7.10 and Java 8. It uses Gradle 2.14.1, the newest Gradle 2.x release for the legacy ForgeGradle 1.2 toolchain. Run the build with a JDK 8 installation:

```sh
./gradlew assembleRelease
```

The default Gradle task and `build`/`assemble` also create the release artifacts in `build/releases/`. Every `assembleRelease` run then verifies the eight filenames, manifests, coremod/AT metadata, client-only compatibility and notification classes, the no-op `UpdateManager` shim and separate release checker, absence of a bundled EventHelper, and removal of legacy updater workers, settings and URLs:

- `CoFHCore-v3.1.4-<build>-client.jar` and `CoFHCore-v3.1.4-<build>-server.jar`
- `Thermal.Foundation-v1.2.6-<build>-client.jar` and `Thermal.Foundation-v1.2.6-<build>-server.jar`
- `Thermal.Expansion-v4.1.5-<build>-client.jar` and `Thermal.Expansion-v4.1.5-<build>-server.jar`
- `Thermal.Dynamics-v1.2.1-<build>-client.jar` and `Thermal.Dynamics-v1.2.1-<build>-server.jar`

Each artifact is a complete JAR built from the matching checked-in upstream production JAR plus reobfuscated patch classes. The original manifest attributes and sections are preserved. The client build uses no-op compatibility classes for EventHelper protection hooks and has no EventHelper or Bukkit compile dependency. The server build compiles against EventHelper, does not bundle it, and adds `required-after:EventHelper` to CoFHCore's mod dependency metadata. The other three mods require CoFHCore, so this hard requirement applies to the server mod set. The legacy CoFH updater worker, notification settings and stale CoFH download/version endpoints are removed from all four products. `UpdateManager` remains a no-op shim: it preserves the old constructors and `registerUpdater` method, along with inert methods retained for v3 binary compatibility, but never starts checks, registers listeners, notifies users or accesses the network. A separate `ThermalModsUpdateChecker` performs one asynchronous check when a client first loads a world; CoFHCore forwards `FMLServerStartedEvent` through its `@EventHandler` mod lifecycle callback to start the dedicated-server check, not through `@SubscribeEvent` on the Forge event bus. It compares the release tag with the `ThermalMods-Release` manifest attribute and notifies the client in chat or writes a warning to the server log when a newer release exists. It only checks the latest-release page; it does not download or install mod files, and network failures do not block world loading or server startup. CoFH's version-range helper classes remain because they support Forge's separate client/server mod-version compatibility checks.

## Release numbering

Releases use sequential GitHub tags `vN` and titles `Thermal Mods - vN`. The workflow selects the next tag after the latest published `vN`; a retry for an already-tagged commit reuses that tag. `release-changes.txt` records the Russian summaries through v5. A local build defaults to its latest recorded section; use `-PthermalModsReleaseNumber=N` to select the next release number explicitly (v6 for the current update). Version v1 is the filename baseline: CoFHCore `3.1.4-329`, Foundation `1.2.6-118`, Expansion `4.1.5-248`, and Dynamics `1.2.1-172`. Each later release adds exactly one to each trailing component build counter: v2 is `330`, `119`, `249`, `173`; v3 is `331`, `120`, `250`, `174`; v4 is `332`, `121`, `251`, `175`; v5 is `333`, `122`, `252`, `176`; and v6 is `334`, `123`, `253`, `177`. These counters identify this fork's packaged release; the manifest keeps the source JAR's upstream version separately from the fork component version.

## Automatic builds and releases

- `.github/workflows/release-build.yml` builds and verifies all eight JARs on every push and pull request, then uploads them as workflow artifacts. CI calculates the next release number from existing `vN` tags and passes it to Gradle so every component build counter advances together.
- After a successful push to the repository's configured default branch, the workflow automatically publishes that build as the next sequential GitHub Release, titled `Thermal Mods - vN`. Pull requests and non-default branches only build and verify; they never publish.
- The change table is generated from the non-merge commit subjects since the previous release, so it lists the changes actually included rather than a repeated generic description. Keep release commit subjects concise and in Russian; each row links to its commit. The notes also link the actual eight JARs for installation. No manual release section is needed for each new version. Existing tags cannot be moved; retrying the same commit reuses its tag and refreshes its verified JAR assets.
- To build locally after each saved file change, start the watcher once:

  ```sh
  python3 scripts/watch_release.py
  ```

  The watcher runs an initial build, then watches repository inputs, waits for a short save burst to settle, and runs `./gradlew assembleRelease`. It ignores `.git`, Gradle caches, and generated output. The watcher requires Python 3 and JDK 8.
