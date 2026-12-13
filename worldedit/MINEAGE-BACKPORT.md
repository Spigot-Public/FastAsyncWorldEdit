# WorldEdit 1.0.0 for Spigot 1.8.8

This build starts from WorldEdit Bukkit 6.1.7.2 and the corresponding EngineHub [legacy source commit](https://github.com/EngineHub/WorldEdit/commit/dd00bb13c61a42460e91e78ad8923c2a5b43526d). It preserves WorldEdit's original license and legacy Bukkit API. Install one WorldEdit JAR in the server's `plugins/` folder during a normal shutdown. A server using FAWE still needs a separate WorldEdit JAR.

## Backports

- Retain spaces inside quoted command arguments and handle escaped quotes and backslashes. [7.4.7 Beta 1 command parsing](https://github.com/EngineHub/WorldEdit/pull/2655)
- Make the legacy session tracker a daemon thread. The existing persistence executor continues to handle writes. [7.4.7 Beta 1 thread fix](https://github.com/EngineHub/WorldEdit/pull/3062)
- Count the blocks in polygon selections, including edges and both endpoint heights. [7.4.3 polygon count fix](https://github.com/EngineHub/WorldEdit/pull/2811)
- Initialize both corners when an extending cuboid selector is created through the API. [7.4.3 selector fix](https://github.com/EngineHub/WorldEdit/pull/2936)
- Use the standard permission denial message when no detail was supplied. [7.4.3 permission fix](https://github.com/EngineHub/WorldEdit/pull/2938)
- Save schematics to a sibling temporary file and replace the destination after a successful close. Failed reads identify the schematic and leave the player's clipboard available. Check paths and legacy block-array lengths, close detection streams, and eliminate the extra empty page when the schematic count is a multiple of nine. [Modern schematic diagnostics](https://github.com/EngineHub/WorldEdit/pull/2976)
- Fix inverse affine transforms, vector hash consistency, and the offsets of repeated entity copies. [Affine inversion](https://github.com/EngineHub/WorldEdit/commit/5c64cf2f), [vector hashes](https://github.com/EngineHub/WorldEdit/commit/ad7fdd19), [entity transforms](https://github.com/EngineHub/WorldEdit/commit/6a8ff1f4)
- Fix `//snow` handling of both legacy leaf block types, `/ascend` and `/descend` counts, and `//naturalize` reporting for blocks that already match. [Snow](https://github.com/EngineHub/WorldEdit/commit/099987d4), [navigation](https://github.com/EngineHub/WorldEdit/commit/030a07b1), [naturalize](https://github.com/EngineHub/WorldEdit/commit/8b5e4c50)

The modern 26.4 adapters, Paper fallbacks, side-effect scheduler, and mask completions depend on APIs introduced after WorldEdit 6. With legacy FAWE installed, FAWE supplies its own versions of several WorldEdit command, editing, clipboard and session classes. The WorldEdit-only fixes apply to the standalone paths. The polygon counter is shared by both stacks.

## Build

Use a Java 8 JDK, Bash, `zip`, and `unzip`. Set `WORLDEDIT_JAVA8_HOME` to the JDK directory on systems without `/usr/libexec/java_home`. Build against an official Spigot 1.8.8 server JAR.

```bash
./build-worldedit-bukkit.sh \
  /path/to/worldedit-bukkit-6.1.7.2.jar \
  /path/to/spigot-1.8.8.jar \
  /path/to/WorldEdit-1.0.0.jar
```

The script verifies the [official WorldEdit 6.1.7.2 Bukkit JAR](https://dev.bukkit.org/projects/worldedit/files/2431372), recompiles the files in `bukkit-patch-sources.txt`, and overlays them on the original distribution. This retains the bundled libraries, legacy Bukkit adapters, and other release classes.

## Follow-up reliability fixes

- Reject malformed reload files before applying them. A bad config at startup reports the reason and disables WorldEdit cleanly.
- Preserve the selection when a signed or oversized contraction is invalid. Correct polygon vertex limits, count crossing polygons the same way the block iterator selects them, and scan the occupied row spans.
- Preserve final writes at the same coordinate when standalone buffered edits are flushed. Turning queueing off flushes pending work. Mirrored selections report ordered bounds and chunk coverage.
- Preserve rotated clipboard geometry outside the source world's height. The legacy MCEdit save API stages changes the same way as the schematic command. Readers validate gzip completion and unsigned schematic dimensions. Listing and deletion handle files and directories without following recursive directory links.
- Flush preferences during normal shutdown, retain failed session writes for retry, and recover from empty or malformed session files.
- Detect off-hand API availability once on 1.8.8. The legacy interaction path avoids throwing a linkage exception on normal eligible interactions.

For the combined stack, use the companion FastAsyncWorldEdit build from the same follow-up. It supplies its own edit selections, schematic commands, and session manager. Both plugins still report version 1.0.0.
