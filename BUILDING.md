# Build and release

The project targets Minecraft 1.7.10 and Java 8. It uses Gradle 2.14.1, the newest Gradle 2.x release for the legacy ForgeGradle 1.2 toolchain. Run the build with a JDK 8 installation:

```sh
./gradlew assembleRelease
```

The default Gradle task and `build`/`assemble` also create the release artifacts in `build/releases/`. Every `assembleRelease` run verifies the eight filenames, manifests, coremod/AT metadata, client-only compatibility classes, the no-op `UpdateManager` shim, absence of Thermal Mods update-checker/notifier classes and a bundled EventHelper, and removal of legacy updater workers, settings and URLs:

- `CoFHCore-v3.1.4-<build>-client.jar` and `CoFHCore-v3.1.4-<build>-server.jar`
- `Thermal.Foundation-v1.2.6-<build>-client.jar` and `Thermal.Foundation-v1.2.6-<build>-server.jar`
- `Thermal.Expansion-v4.1.5-<build>-client.jar` and `Thermal.Expansion-v4.1.5-<build>-server.jar`
- `Thermal.Dynamics-v1.2.1-<build>-client.jar` and `Thermal.Dynamics-v1.2.1-<build>-server.jar`

Each artifact is a complete JAR built from the matching checked-in upstream production JAR plus reobfuscated patch classes. The original manifest attributes and sections are preserved, alongside the fork's component-version and side metadata. The client build uses no-op compatibility classes for EventHelper protection hooks and has no EventHelper or Bukkit compile dependency. The server build compiles against EventHelper, does not bundle it, and adds `required-after:EventHelper` to CoFHCore's mod dependency metadata. The other three mods require CoFHCore, so this hard requirement applies to the server mod set. The legacy CoFH updater worker, notification settings, stale CoFH download/version endpoints, and our Thermal Mods automatic update checker are absent from all four products. `UpdateManager` remains solely as a no-op compatibility shim for older add-ons; it preserves old constructors, `registerUpdater`, and inert v3 compatibility methods, but never starts checks, registers listeners, sends notifications, or accesses the network. No separate Thermal Mods updater service or client notifier is packaged or started. CoFHCore retains the 3.1.4-329 class-byte probe and client/development MCP behavior. On dedicated servers, its own shaded `ObfMapping` and access-transformer initialization are suppressed, while an early coremod transformer gates CodeChickenCore's separate, unrelocated `codechicken.lib.asm.ObfMapping` initializer; the optional `CCCDeobfPlugin` queue is also filtered. This covers launchers whose class-byte probe disagrees with Forge's runtime side. `-Dcofh.enableCodeChickenMcpRemapper=true` deliberately opts in. Thermal addon metadata requires CoFHCore `1.7.10R3.1.4` or newer with no upper version cap. ThermalDynamics uses reflection with safe defaults for optional `pipeBlackList`, `skipDuctTicksAmount`, and fast chunk-unload settings, and logs the runtime `EventConfig` source and field availability to help diagnose classpath collisions. CoFH's version-range helper classes remain because they support Forge's separate client/server mod-version compatibility checks.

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
