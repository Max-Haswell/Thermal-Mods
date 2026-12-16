# Build and release

The project targets Minecraft 1.7.10 and Java 8. It uses Gradle 2.14.1, the newest Gradle 2.x release for the legacy ForgeGradle 1.2 toolchain. Run the build with a JDK 8 installation:

```sh
./gradlew assembleRelease
```

The default Gradle task and `build`/`assemble` also create the release artifacts in `build/releases/`. Every `assembleRelease` run then verifies the eight filenames, manifests, coremod/AT metadata, client no-op stub placement, absence of a bundled EventHelper, and removal of automatic-update classes, settings and URLs:

- `CoFHCore-<release>-client.jar` and `CoFHCore-<release>-server.jar`
- `ThermalFoundation-<release>-client.jar` and `ThermalFoundation-<release>-server.jar`
- `ThermalExpansion-<release>-client.jar` and `ThermalExpansion-<release>-server.jar`
- `ThermalDynamics-<release>-client.jar` and `ThermalDynamics-<release>-server.jar`

Each artifact is a complete JAR built from the matching checked-in upstream production JAR plus reobfuscated patch classes. The original manifest attributes and sections are preserved. The client build uses no-op compatibility classes for EventHelper protection hooks and has no EventHelper or Bukkit compile dependency. The server build compiles against EventHelper, does not bundle it, and adds `required-after:EventHelper` to CoFHCore's mod dependency metadata. The other three mods require CoFHCore, so this hard requirement applies to the server mod set. The legacy automatic update polling, notification settings, updater worker and CoFH download/version endpoints are removed from all four products. CoFHCore retains only a no-op `UpdateManager` API shim so older add-ons such as MineFactory Reloaded can link without crashing; it starts no threads, registers no listeners, sends no notifications, and makes no network requests. CoFH's version-range helper classes remain because they support Forge's separate client/server mod-version compatibility checks; no URL is substituted.

## Release numbering

The shared stable release identifier is `1.7.10.N`. `N` is the count of non-empty, non-comment lines in `release-changes.txt`. Add one line per distinct logical fix or feature; adding two lines advances all eight artifacts by two. The build calculates this version and uses it consistently in artifact names and manifest attributes. This is based on declared logical changes, not changed-file or commit count.

## Automatic builds and releases

- `.github/workflows/release-build.yml` builds and verifies all eight JARs on every push and pull request, then uploads them as workflow artifacts.
- After a successful push to the repository's configured default branch, the workflow automatically publishes a GitHub Release containing all eight JARs. The tag and release title use the version calculated from `release-changes.txt`; pull requests only build and verify, they do not publish.
- Add one `release-changes.txt` line for each logical release. The workflow refuses to move an existing version tag to a different commit, so every logical release gets a new version. Re-running the same successful commit is safe: it refreshes that release's JAR assets from the verified build without moving the tag.
- To build locally after each saved file change, start the watcher once:

  ```sh
  python3 scripts/watch_release.py
  ```

  The watcher runs an initial build, then watches repository inputs, waits for a short save burst to settle, and runs `./gradlew assembleRelease`. It ignores `.git`, Gradle caches, and generated output. The watcher requires Python 3 and JDK 8.
