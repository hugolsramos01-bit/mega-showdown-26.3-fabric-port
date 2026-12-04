# Mega Showdown 26.3 audit resolution

Date: 2026-10-17
Branch: `codex/private-26.3-port`
Scope: resolve the four functional findings in the local October 2026 audit on the private Minecraft 26.3 port. TBCS is explicitly out of scope.

## Result

All four findings received code/data fixes and focused regression coverage. The Fabric server GameTest run passed all six required tests, and `:fabric:build` completed successfully. This is evidence for the tested paths and for loading the server registries; it is not a complete client, multiplayer, NeoForge, or external-installation sign-off.

## Changes

### Loot table schema and behavior

Updated the 33 generated Mega Showdown loot tables to Minecraft 26.3's loot format:

- Pool/entry `conditions` became `condition`; legacy condition arrays are represented by `minecraft:all_of` where needed.
- Pool/entry `functions` became `modifier`.
- Loot predicate `condition` and modifier `function` type fields became `type`.
- The removed `minecraft:block_state_property` predicate in Max Mushroom and Reassembly Unit drops became `minecraft:match_block` with the `state` field.

The conditions remain attached to the drops, preserving Silk Touch/Fortune/explosion rules and Max Mushroom age behavior. The runtime regression test evaluates loot directly: Keystone Ore with and without Silk Touch, Fire Meteorite Ore, and Max Mushroom at ages 0–3.

### Showdown patch freshness

`ShowdownPatcher` now validates a marker against the embedded Showdown version, the patch version, the expected SHA-256 for every packaged patch file, and the hashes of the installed files. It reapplies the patch if an old marker is present, the bundled base Showdown version changes, a target file is missing, or an installed patch file was altered. It writes the marker only after copying and verifying every resource.

The regression test covers migration from the old marker shape, a base-version update, and a modified patched file.

### Max Mushroom generation

Restored the former patch intent using Minecraft 26.3-supported worldgen:

- Ten origins per placed feature, with six attempts per origin.
- Per-attempt spread of X/Z ±3 and Y ±2.
- Air-only placement filter, so attempts do not replace arbitrary existing blocks.
- The simple-block feature still places age-3 Max Mushrooms and retains the block's moss support requirement.

Minecraft 26.3 no longer has the old `minecraft:random_patch` feature type. The replacement uses `minecraft:simple_block` plus placed-feature count/offset/filter modifiers. A GameTest checks the registered feature data's intended placement parameters. It does not perform a statistical survey of natural-world distribution.

### Liko Pendant duration

The config file remains expressed in seconds while the internal duration and item component use ticks. Loading converts seconds to ticks; saving converts ticks back to seconds, with safe clamping. New Pendants take the current configured duration when first ticked instead of baking the default into the registered item's component. Stacks created by older code with the untouched 72,000-tick default migrate to the current configured value; partially used stacks keep their remaining time.

GameTests cover seconds/ticks round trips, clamping, initialization from the config, migration of the old default, and preservation of consumed time.

### Fabric artifact packaging and battle UI coverage

An external server launch exposed a packaging defect that the Gradle development runtime concealed: the normal Fabric JAR included Fabric classes and common resources, but omitted the compiled Java/Kotlin classes from `common`. The development runtime has `common` on a separate classpath, so it did not reproduce the distributable behavior. The Fabric `jar` task now bundles the compiled common classes, and `verifyFabricJarMixins` (wired into `check`) verifies every class named in both mixin configs exists in the output JAR.

The client battle GameTest now exercises the advertised Mega, Ultra Burst, Z-Move, Dynamax, and Terastallization selectors and verifies each builds a move action with the correct gimmick ID. The existing server tests still verify actual Mega form change/reversion. The other four gimmicks have not yet been verified through server-side action resolution and battle completion.

## Verification performed

- `:fabric:compileGameTestJava --console=plain` — passed.
- `:fabric:runGameTest --console=plain` — passed; `All 6 required tests passed`.
- `:fabric:build --console=plain` — passed; this build also ran the same six GameTests successfully.
- Parsed all 33 generated loot-table JSON files and scanned the directory for legacy `conditions`, `functions`, `function`, `block_state_property`, and `properties` schema fields — valid JSON; no old fields remained.

The first GameTest attempt failed during registry loading because the initial loot migration still used the removed `block_state_property` predicate. The official 26.3 changelog identifies `minecraft:match_block` as its replacement; after that correction, both server test runs and the full Fabric build passed. [Minecraft Java Edition 26.3 changelog](https://www.minecraft.net/en-us/article/minecraft-java-edition-26-3).

The produced Fabric artifacts are under `fabric/build/libs/`, including `mega_showdown-fabric-1.3.1+1.8.2+26.3-private.jar`.

## Still unverified

- The first client smoke test in the original audit reached the expected battle state but Gradle exited with a failure. It was re-run with the expanded selector coverage; the assertions pass, but the separate shutdown-watchdog issue remains.
- The expanded client GameTest reaches its battle assertions and passes the five selector/action-ID checks, but Minecraft 26.3's client shutdown watchdog still terminates the process with exit `-8` 15 seconds after the client logs `Stopping!`. The crash report is at `fabric/build/run/clientGameTest/crash-reports/`; treat the Gradle client task as failed until shutdown completes cleanly.
- The Mega server test verifies battle form activation and reversion; it does not execute a full player-submitted turn through battle completion. Z-Moves, Dynamax/G-Max, Terastallization, Ultra Burst, and fusion still need actual server-side action/form scenarios.
- Natural-world Max Mushroom density/distribution has not been measured in generated worlds.
- A fresh standalone Fabric 26.3 server in a separate local installation loaded the packaged JAR with Java 25, Fabric Loader 0.19.5, and the user's Cobblemon 26.3 profile dependencies. It reached `Done`, created a disposable smoke world, then stopped cleanly. This validates server JAR loading outside Gradle, not client rendering or multiplayer.
- NeoForge and TBCS were not validated. TBCS was intentionally excluded from this work; multiplayer was not tested.

Treat this as a verified Fabric server/data-regression milestone, not a release-ready certification.
