# Yet Another Reward System

Minecraft mod that provides a KubeJS extension point for reward systems.

Includes Creative-only manual and automatic debug shops with built-in example trades.
See [the debug shop guide](docs/debug-shops.md) for acquisition, trade details, and a manual testing checklist, and [the scripting guide](docs/reward-shop-kubejs.md) for custom shops.

## Building the Stonecutter tree

Run the wrapper on JDK 25 with Java 17 and 21 toolchains available. `projects/core` contains the shared game code. The `forge` tree selects Forge or NeoForge by Minecraft version. All controllers use **1.20.1** in Git. Edit shared `src` or version-local `versions/<game>/src`, never generated sources.

| Minecraft | Loader | Gradle leaf | Production task | Runtime |
| --- | --- | --- | --- | --- |
| 1.20.1 | Fabric | `:fabric:1.20.1` | `remapJar` | KubeJS 6, Java 17 |
| 1.20.1 | Forge | `:forge:1.20.1` | `reobfJar` | KubeJS 6, Java 17 |
| 1.21.1 | NeoForge | `:forge:1.21.1` | `jar` | KubeJS 7, Java 21 |
| 1.21.1 | Fabric | `:fabric:1.21.1` | **Blocked** | No official Fabric KubeJS 7 runtime |

Install Broccolium and the matching Kotlin runtime, KubeJS and its loader dependencies. Fabric also needs Fabric API and Forge Config API Port. Jade is optional. Do not use a 1.20.1 mod on 1.21.1 or upgrade a saved world without a backup. Inventory matching uses item components on 1.21.1; the history key and shop/trade IDs are unchanged.

**Fabric 1.21.1 remains required.** [Upstream support](https://kubejs.com/wiki/other/source-code) ends at Fabric 1.20.1, and the [official Fabric Maven index](https://maven.latvian.dev/releases/dev/latvian/mods/kubejs-fabric/maven-metadata.xml) has no 2101 build. The maintainer needs to identify an official coordinate with compatible loader and Rhino requirements or wait for upstream. `:fabric:1.21.1:build` fails at `requireKubeJS` before packaging. The isolated leaf is not a working port: when a runtime exists, replace the blocked script and setup exclusion, adapt the Fabric dependencies, entrypoints and metadata to that API, and add its build and GameTests to CI.

PR checks cover the three available targets. `./gradlew --no-daemon build --continue` requires all four. `./gradlew --no-daemon :verifyReleaseAssets` checks the four production JAR paths without publishing; it must fail while a target is missing. NeoForge retains the `yars-forge-1.21.1` filename prefix. To build and test the available leaves:

```sh
./gradlew --no-daemon projects tasks --all
./gradlew --no-daemon :spotlessCheck :core:1.20.1:build :core:1.21.1:build :fabric:1.20.1:build :forge:1.20.1:build :forge:1.21.1:build
xvfb-run -a ./gradlew --no-daemon :fabric:1.20.1:runClientGameTest :forge:1.20.1:runClientGameTest :forge:1.21.1:runClientGameTest
```

Run `./gradlew --no-daemon "Set active project to 1.21.1"` separately from compilation. Restore with `./gradlew --no-daemon "Reset active project"` before committing. Each leaf writes its own `build/libs`, `build/test-results` and `run` under `projects/<module>/versions/<game>`. For fresh unit reports run `./gradlew --no-daemon :core:1.20.1:cleanTest :core:1.21.1:cleanTest :core:1.20.1:test :core:1.21.1:test`.

Use a fresh `run/client-gametest` for every GameTest run: it edits the test world and player inventory. Require five passing cases in each `build/test-results/client-gametest.xml` and both `YARS_SAVED_BOX_AND_HISTORY PASS` and `YARS_SECOND_INTEGRATED_WORLD PASS` in its log. The runner reopens the same save after the XML is written and checks the offline owner, detached trade selection, token stack, output and shared history. This does not test upgrading an existing installation.

For dedicated tests use the same leaf with `:runServer` in an isolated `run/server` bound to loopback (`server-ip=127.0.0.1`), with the operator's Minecraft EULA approval. Put startup and server probes in that directory's `kubejs/startup_scripts` and `kubejs/server_scripts`. Check for `Done`, zero script errors and actual trade registration, then stop the server. Never commit game directories.
