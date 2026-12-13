# FastAsyncWorldEdit 1.0.0 for Minecraft 1.8.8

This Bukkit build is based on DawningW’s legacy FAWE build #1292 at commit `41c4ef8`. It bundles the Mineage WorldEdit 1.0.0 backport and includes the WorldGuard, MassiveCraft Factions, and FactionsUUID integrations.

## Changes

- Keep live chunk section arrays independent of queued edits. Recalculate the height of affected columns after adding or removing opaque blocks using Minecraft 1.8.8 opacity rules.
- Restore inventory data to matching tile entities and remove replaced tile entities by instance. This lets an existing chest or hopper keep its identity and lets a different replacement tile survive cleanup.
- Install the checksum-verified WorldEdit 1.0.0 backport from inside the FAWE JAR if missing. FAWE uses manual updates. Metrics default to off for newly generated configurations.
- Reject directories during schematic format detection and skip unrecognized formats when loading a directory of schematics.
- Report invalid `//chunk` coordinates before changing the current selection.
- Use the world's full build height for MassiveCraft Factions claims. The 1.8.8 claim mask includes Y=0 through Y=255 and still follows the horizontal chunk boundary.
- Finish writing schematics before replacing their destinations. Save cancellation and write failures preserve an existing schematic.
- Keep concurrent block-light updates in a single pending queue, drain batches outside its lock, and send 1.8.8 chunk refresh packets from the server thread.
- Record spawned entity identities for undo and redo. Account for disk history before deleting it, clean up its sidecar files, and discard abandoned redo entries from disk.
- Apply chunks on the server thread in tick-budgeted slices. The budget is checked between chunks. Explicit flushes finish all queued work.

The chunk, tile entity, and updater changes draw from [RefineDevelopment’s legacy branch](https://github.com/RefineDevelopment/FastAsyncWorldEdit-Legacy/tree/d4fd5a1), also published as [BlockStorm build #1335](https://github.com/BlockStormHU/mc-fastasyncworldedit-legacy-fork/releases/tag/build-2.1-83862fd). The schematic change adapts [IntellectualSites pull request #3730](https://github.com/IntellectualSites/FastAsyncWorldEdit/pull/3730).

## Build

Use Bash, a Java 8 JDK, and the `zip` and `unzip` utilities. Set `FAWE_JAVA8_HOME` to the JDK directory on systems without `/usr/libexec/java_home`.

```bash
./build-fawe-bukkit.sh \
  /path/to/FastAsyncWorldEdit-bukkit-22.05.11-41c4ef8-1292-22.5.2.jar \
  /path/to/spigot-1.8.8.jar \
  /path/to/WorldEdit-1.0.0.jar \
  /path/to/MineageFactions.jar \
  /path/to/MassiveCore.jar \
  /path/to/WorldGuard-1.0.0.jar \
  /path/to/FastAsyncWorldEdit-1.0.0.jar
```

The script verifies the original FAWE and the matching Mineage WorldEdit 1.0.0 SHA-256 digests. It embeds the exact WorldEdit JAR and compiles the modified source against those inputs, a Spigot 1.8.8 server JAR, Factions 2.13.7, MassiveCore 2.14.0, and WorldGuard 6 using the Mineage WorldGuard 1.0.0 JAR. It overlays the rebuilt classes on [the published DawningW Bukkit JAR](https://github.com/DawningW/FastAsyncWorldedit-Legacy/releases/tag/untagged-6b76f50b2720eef3be2f). The Factions and MassiveCore jars are compile-time inputs for the Factions integration. `bukkit-patch-sources.txt` lists the classes rebuilt by this script. The upstream source and license are included in this archive.

## Follow-up reliability fixes

- Validate schematic and structure data before replacing the current clipboard. A successful disk-backed load replaces the player's persisted clipboard and can be restored after reconnecting.
- Move preview files alongside their schematics, keep the clipboard's source path current, and roll back the primary move if the preview step fails.
- Reject invalid cuboid, ellipsoid, or cylinder contractions before changing the selection. Enforce the configured polygon vertex limit.
- Preserve active WorldEdit settings when reload validation fails. Retry failed FAWE session writes even after the player disconnects.
- Preserve the first new edit's undo history after a restart when the previous session had redo entries.
- Apply WorldGuard's effective build decision to each claimed coordinate in normal FAWE editing, including higher-priority regions inside an ordinary claim.

The matching WorldEdit 1.0.0 backport supplies the shared reload and session store fixes. FAWE and WorldEdit both retain plugin version 1.0.0.

## Install

Place the FAWE JAR in the plugins directory during a normal server shutdown. When there is no WorldEdit plugin JAR in the startup scan, FAWE verifies and installs the bundled backport as `plugins/WorldEdit.jar`. Bukkit loads it as a separate plugin. An installed WorldEdit takes precedence even when its filename differs. To switch to the bundled build, move an older WorldEdit JAR out of the plugins directory before starting the server.

On a fresh Bukkit 1.8.8 server, plugins that declare a hard dependency on WorldEdit may need a second startup after the bundle is extracted. You can place the matching standalone WorldEdit JAR in the plugins directory before the first startup to satisfy those dependencies during Bukkit's scan. WorldGuard 1.0.0 uses a soft dependency.
