# Build and release

The project targets Minecraft 1.7.10 and Java 8. It uses Gradle 2.14.1, the newest Gradle 2.x release for the legacy ForgeGradle 1.2 toolchain. Run the build with a JDK 8 installation:

```sh
./gradlew assembleRelease
```

The default Gradle task and `build`/`assemble` also create the release artifacts in `build/releases/`. Every `assembleRelease` run then verifies the eight filenames, manifests, coremod/AT metadata, client-only compatibility and update-notification classes, absence of a bundled EventHelper, and removal of the legacy updater worker classes, settings and URLs:

- `CoFHCore-v3.1.4-<build>-client.jar` and `CoFHCore-v3.1.4-<build>-server.jar`
- `Thermal.Foundation-v1.2.6-<build>-client.jar` and `Thermal.Foundation-v1.2.6-<build>-server.jar`
- `Thermal.Expansion-v4.1.5-<build>-client.jar` and `Thermal.Expansion-v4.1.5-<build>-server.jar`
- `Thermal.Dynamics-v1.2.1-<build>-client.jar` and `Thermal.Dynamics-v1.2.1-<build>-server.jar`

Each artifact is a complete JAR built from the matching checked-in upstream production JAR plus reobfuscated patch classes. The original manifest attributes and sections are preserved. The client build uses no-op compatibility classes for EventHelper protection hooks and has no EventHelper or Bukkit compile dependency. The server build compiles against EventHelper, does not bundle it, and adds `required-after:EventHelper` to CoFHCore's mod dependency metadata. The other three mods require CoFHCore, so this hard requirement applies to the server mod set. The legacy CoFH updater worker, notification settings and stale CoFH download/version endpoints are removed from all four products. CoFHCore keeps the old `UpdateManager` constructors and registration method for binary compatibility, but replaces the old updater implementation with the Thermal Mods GitHub release check. It makes one asynchronous request when a client first loads a world or when a dedicated server finishes starting, compares the release tag with the `ThermalMods-Release` manifest attribute, and notifies the client in chat or writes a warning to the server log when a newer release exists. It never downloads or installs files, and network failures do not block world loading or server startup. CoFH's version-range helper classes remain because they support Forge's separate client/server mod-version compatibility checks.

## Release numbering

Releases follow the existing `v1` convention: the GitHub tag is `vN` and the title is `Thermal Mods - vN`. The workflow automatically selects the next sequential tag from the published `vN` tags; an already-tagged commit reuses its tag when a workflow is retried. `release-changes.txt` retains the historical v1/v2 summaries. A local build defaults to the latest section in that file and can select another release number with `-PthermalModsReleaseNumber=N`. Version `v1` is the filename baseline: CoFHCore `3.1.4-329`, Foundation `1.2.6-118`, Expansion `4.1.5-248`, and Dynamics `1.2.1-172`. Each later release adds exactly one to the trailing build counter of all four components. Thus `v2` is `330`, `119`, `249`, and `173`, respectively. These counters identify this fork's packaged release; the manifest keeps the source JAR's upstream version separately from the fork component version.

## Automatic builds and releases

- `.github/workflows/release-build.yml` builds and verifies all eight JARs on every push and pull request, then uploads them as workflow artifacts. CI calculates the next release number from existing `vN` tags and passes it to Gradle so every component build counter advances together.
- After a successful push to the repository's configured default branch, the workflow automatically publishes that build as the next sequential GitHub Release, titled `Thermal Mods - vN`. Pull requests and non-default branches only build and verify; they never publish.
- Release notes are generated automatically in Russian with a comparison link to the previous release and installation links for the actual eight JARs. No manual release section is needed for each new version. Existing tags cannot be moved; retrying the same commit reuses its tag and refreshes its verified JAR assets.
- To build locally after each saved file change, start the watcher once:

  ```sh
  python3 scripts/watch_release.py
  ```

  The watcher runs an initial build, then watches repository inputs, waits for a short save burst to settle, and runs `./gradlew assembleRelease`. It ignores `.git`, Gradle caches, and generated output. The watcher requires Python 3 and JDK 8.
