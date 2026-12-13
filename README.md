# FastAsyncWorldEdit 1.0.0

A MineagePvP-Spigot build of legacy FastAsyncWorldEdit for Minecraft 1.8.8, based on DawningW build #1292. The release pairs with **WorldEdit Bukkit 6.1.7.2**.

## Download and install

Get `FastAsyncWorldEdit-1.0.0.jar` from the [GitHub release](https://github.com/MineagePvP-Spigot/FastAsyncWorldEdit/releases/tag/1.0.0). Place one FAWE JAR alongside WorldEdit 6.1.7.2 in your Bukkit server's `plugins/` folder during a normal server shutdown.

The latest release was tested with WineSpigot and PaperSpigot 1.8.8. Its Factions integration was also tested on WineSpigot with compatible MassiveCore and Factions builds. For WorldGuard, ordinary bounded owner and member edits were verified with the Mineage WorldGuard 1.0.0 build. FAWE's legacy region integration has limited enforcement of nested WorldGuard priorities.

## Source and build

[BACKPORT.md](BACKPORT.md) explains the build inputs, changes, and reproducible Bukkit packaging. The original build workflows are archived in [legacy-ci](legacy-ci). [UPSTREAM-README.md](UPSTREAM-README.md) contains the inherited project documentation.

This is a community legacy build. Credits and project history are available through [DawningW's source](https://github.com/DawningW/FastAsyncWorldedit-Legacy/tree/41c4ef8) and the [original FastAsyncWorldEdit project](https://github.com/IntellectualSites/FastAsyncWorldedit-Legacy). The [license](LICENSE) and source notices accompany the release.
