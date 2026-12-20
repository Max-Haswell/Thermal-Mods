# Build and release

The project targets Minecraft 1.7.10 and Java 8. It uses Gradle 2.14.1, the newest Gradle 2.x release for the legacy ForgeGradle 1.2 toolchain. Run the build with a JDK 8 installation:

```sh
./gradlew assembleRelease
```

The default Gradle task and `build`/`assemble` also create the release artifacts in `build/releases/`. Every `assembleRelease` run then verifies the eight filenames, manifests, coremod/AT metadata, client no-op stub placement, absence of a bundled EventHelper, and removal of automatic-update classes, settings and URLs:

- `CoFHCore-v3.1.4-<build>-client.jar` and `CoFHCore-v3.1.4-<build>-server.jar`
- `Thermal.Foundation-v1.2.6-<build>-client.jar` and `Thermal.Foundation-v1.2.6-<build>-server.jar`
- `Thermal.Expansion-v4.1.5-<build>-client.jar` and `Thermal.Expansion-v4.1.5-<build>-server.jar`
- `Thermal.Dynamics-v1.2.1-<build>-client.jar` and `Thermal.Dynamics-v1.2.1-<build>-server.jar`

Each artifact is a complete JAR built from the matching checked-in upstream production JAR plus reobfuscated patch classes. The original manifest attributes and sections are preserved. The client build uses no-op compatibility classes for EventHelper protection hooks and has no EventHelper or Bukkit compile dependency. The server build compiles against EventHelper, does not bundle it, and adds `required-after:EventHelper` to CoFHCore's mod dependency metadata. The other three mods require CoFHCore, so this hard requirement applies to the server mod set. The legacy automatic update polling, notification settings, updater worker and CoFH download/version endpoints are removed from all four products. CoFHCore retains only a no-op `UpdateManager` API shim so older add-ons such as MineFactory Reloaded can link without crashing; it starts no threads, registers no listeners, sends no notifications, and makes no network requests. CoFH's version-range helper classes remain because they support Forge's separate client/server mod-version compatibility checks; no URL is substituted.

## Release numbering

Releases follow the existing `v1` convention: the GitHub tag is `vN` and the title is `Thermal Mods - vN`. Add a sequential `# Release vN` section to `release-changes.txt` for each release; the build rejects missing or out-of-order sections. Version `v1` is the filename baseline: CoFHCore `3.1.4-329`, Foundation `1.2.6-118`, Expansion `4.1.5-248`, and Dynamics `1.2.1-172`. Each later release adds exactly one to the trailing build counter of all four components. Thus `v2` is `330`, `119`, `249`, and `173`, respectively. These counters identify this fork's packaged release; the manifest keeps the source JAR's upstream version separately from the fork component version.

## Automatic builds and releases

- `.github/workflows/release-build.yml` builds and verifies all eight JARs on every push and pull request, then uploads them as workflow artifacts.
- After a successful push to the repository's configured default branch, the workflow automatically publishes a GitHub Release containing all eight JARs. It uses the `vN` tag and `Thermal Mods - vN` title; pull requests only build and verify, they do not publish.
- Add a new sequential `# Release vN` section to `release-changes.txt` for each intended release, with each change followed by its commit hash. The workflow refuses to move an existing tag to another commit. Re-running the same successful commit refreshes its verified JAR assets without moving the tag.
- The release notes generator formats the change table and installation links like `v1`, using the actual eight asset filenames from that build.
- To build locally after each saved file change, start the watcher once:

  ```sh
  python3 scripts/watch_release.py
  ```

  The watcher runs an initial build, then watches repository inputs, waits for a short save burst to settle, and runs `./gradlew assembleRelease`. It ignores `.git`, Gradle caches, and generated output. The watcher requires Python 3 and JDK 8.
