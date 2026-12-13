# FastAsyncWorldEdit 1.0.0

A MineagePvP-Spigot build of legacy FastAsyncWorldEdit with a bundled WorldEdit 1.0.0 backport for Minecraft 1.8.8.

## Download and install

Download the tested [FastAsyncWorldEdit 1.0.0 release](https://github.com/MineagePvP-Spigot/FastAsyncWorldEdit/releases/tag/1.0.0). Stop the server and place one FAWE JAR in `plugins/`. If WorldEdit is missing, FAWE checks the bundled copy and installs it as `plugins/WorldEdit.jar` during startup. An installed WorldEdit takes precedence, including a JAR saved under another filename.

To switch from an older WorldEdit to the bundled build, move the older JAR out of `plugins/` before starting. Keep the `plugins/WorldEdit/` data directory for your settings and schematics. If a plugin declares a hard dependency on WorldEdit and must load on the first boot of a fresh server, put the standalone `WorldEdit-1.0.0.jar` from the same release in `plugins/` before starting.

First boot and restart were verified on Spigot, PaperSpigot, TacoSpigot, and WineSpigot 1.8.8. The WineSpigot test enabled both editors and WorldGuard and verified edits and undo/redo after restart.

## Source and build

- [FastAsyncWorldEdit backport guide](BACKPORT.md) documents the Bukkit build and provenance.
- [WorldEdit source](worldedit/) and the [WorldEdit backport guide](worldedit/MINEAGE-BACKPORT.md) cover the bundled plugin and standalone build.
- [Upstream FAWE documentation](UPSTREAM-README.md) and [archived build workflows](legacy-ci/) are provided for reference.

The source trees retain their original notices and licenses. See the [FastAsyncWorldEdit license](LICENSE) and the [WorldEdit license](worldedit/LICENSE.txt).
