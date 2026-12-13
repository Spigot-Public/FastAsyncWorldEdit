# FastAsyncWorldEdit 1.0.0 for Minecraft 1.8.8

This Bukkit build is based on DawningW’s legacy FAWE build #1292 at commit `41c4ef8`. It pairs with WorldEdit Bukkit 6.1.7.2 and includes the WorldGuard, MassiveCraft Factions, and FactionsUUID integrations.

## Changes

- Keep live chunk section arrays independent of queued edits. Recalculate the height of affected columns after adding or removing opaque blocks using Minecraft 1.8.8 opacity rules.
- Restore inventory data to matching tile entities and remove replaced tile entities by instance. This lets an existing chest or hopper keep its identity and lets a different replacement tile survive cleanup.
- Use the current CurseForge CDN hostname for the same checksum-verified WorldEdit 6.1.7.2 dependency. FAWE itself uses manual updates. Metrics default to off for newly generated configurations.
- Reject directories during schematic format detection and skip unrecognized formats when loading a directory of schematics.
- Report invalid `//chunk` coordinates before changing the current selection.
- Use the world's full build height for MassiveCraft Factions claims. The 1.8.8 claim mask includes Y=0 through Y=255 and still follows the horizontal chunk boundary.
- Finish writing schematics before replacing their destinations. Save cancellation and write failures preserve an existing schematic.
- Keep concurrent block-light updates in a single pending queue, drain batches outside its lock, and send 1.8.8 chunk refresh packets from the server thread.
- Record spawned entity identities for undo and redo. Account for disk history before deleting it, clean up its sidecar files, and discard abandoned redo entries from disk.
- Apply chunks on the server thread in tick-budgeted slices. The budget is checked between chunks. Explicit flushes finish all queued work.

The chunk, tile entity, dependency download, and updater changes draw from [RefineDevelopment’s legacy branch](https://github.com/RefineDevelopment/FastAsyncWorldEdit-Legacy/tree/d4fd5a1), also published as [BlockStorm build #1335](https://github.com/BlockStormHU/mc-fastasyncworldedit-legacy-fork/releases/tag/build-2.1-83862fd). The schematic change adapts [IntellectualSites pull request #3730](https://github.com/IntellectualSites/FastAsyncWorldEdit/pull/3730).

## Build

Use Bash, a Java 8 JDK, and the `zip` and `unzip` utilities. Set `FAWE_JAVA8_HOME` to the JDK directory on systems without `/usr/libexec/java_home`.

```bash
./build-fawe-bukkit.sh \
  /path/to/FastAsyncWorldEdit-bukkit-22.05.11-41c4ef8-1292-22.5.2.jar \
  /path/to/spigot-1.8.8.jar \
  /path/to/worldedit-bukkit-6.1.7.2.jar \
  /path/to/MineageFactions.jar \
  /path/to/MassiveCore.jar \
  /path/to/FastAsyncWorldEdit-1.0.0.jar
```

The script verifies the original FAWE and WorldEdit SHA-256 digests. It compiles the modified source against those inputs, a Spigot 1.8.8 server JAR, Factions 2.13.7, and MassiveCore 2.14.0. It overlays the rebuilt classes on [the published DawningW Bukkit JAR](https://github.com/DawningW/FastAsyncWorldedit-Legacy/releases/tag/untagged-6b76f50b2720eef3be2f). The Factions and MassiveCore jars are compile-time inputs for the Factions integration. `bukkit-patch-sources.txt` lists the classes rebuilt by this script. The upstream source and license are included in this archive.
