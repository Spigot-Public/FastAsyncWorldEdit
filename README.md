# FastAsyncWorldEdit

FastAsyncWorldEdit with a bundled WorldEdit 1.0.0 for Minecraft 1.8.8.

## Supports

- Minecraft 1.8.8 on Spigot and compatible Bukkit server forks.
- First boot and restart were verified on Spigot, PaperSpigot, TacoSpigot, and WineSpigot 1.8.8.

## Features

- Queue large WorldEdit operations with edit limits, progress, and cancellation.
- Edit selections with block patterns, masks, brushes, and generation commands.
- Copy, paste, and manage schematics, with undo and redo for supported changes.
- Limit normal edits to allowed regions when a supported protection plugin is active.
- Install the included WorldEdit JAR on startup when WorldEdit is absent.

## Download and install

Download the [FastAsyncWorldEdit 1.0.0 release](https://github.com/MineagePvP-Spigot/FastAsyncWorldEdit/releases/tag/1.0.0). Stop the server and place one FAWE JAR in `plugins/`. If WorldEdit is missing, FAWE checks the bundled copy and installs it as `plugins/WorldEdit.jar` during startup. An installed WorldEdit takes precedence, including a JAR saved under another filename.

To switch to the bundled build, move the older WorldEdit JAR out of `plugins/` before starting. Keep `plugins/WorldEdit/` for your settings and schematics. If another plugin declares a hard dependency on WorldEdit and must load on the first boot of a fresh server, install `WorldEdit-1.0.0.jar` from the same release before starting.

## Commands

`/fawe`, `/we`, and `/worldedit` open the same administration commands. These tables cover common commands in the bundled setup. Run `//help [command]` for the full in-game reference, including brushes, masks, generators, snapshots, and Anvil commands.

| Command | Description | Permission |
| --- | --- | --- |
| `/fawe version` | Show the FAWE and WorldEdit versions. | Everyone |
| `/fawe help [command]` | Show command help. | `worldedit.help` |
| `/fawe reload` | Reload WorldEdit and FAWE settings. | `worldedit.reload` |
| `/fawe changelog` | Show where to find the backport changelog. | `worldedit.changelog` |
| `/fawe update` | Show the manual update instructions. | Everyone |
| `/fawe threads` | Print server thread stacks for diagnostics. | `worldedit.threads` |
| `/fcancel` or `//cancel` | Cancel your current FAWE operations. | `fawe.cancel` |
| `//wer` | Select the largest region in which you are allowed to edit. | `fawe.worldeditregion` |
| `//wea` | Toggle your FAWE region bypass. | `fawe.admin` |
| `//fast [on/off]` | Toggle fast mode and its undo behavior. | `worldedit.fast` |
| `//tips` | Toggle FAWE tips for yourself. | Everyone |
| `//wand` | Get the WorldEdit selection wand. | `worldedit.wand` |
| `//pos1 [coordinates]`, `//pos2 [coordinates]` | Set the selection corners. | `worldedit.selection.pos` |
| `//expand <amount> [direction]`, `//contract <amount> [direction]` | Resize the current selection. | `worldedit.selection.expand`, `worldedit.selection.contract` |
| `//set <pattern>` | Fill the selection with a block pattern. | `worldedit.region.set` |
| `//replace [from-mask] <to-pattern>` | Replace matching blocks in the selection. | `worldedit.region.replace` |
| `//move [count] [direction] [leave-block]` | Move blocks in the selection. | `worldedit.region.move` |
| `//copy`, `//cut [leave-block]`, `//paste` | Copy, cut, or paste your clipboard. | `worldedit.clipboard.copy`, `worldedit.clipboard.cut`, `worldedit.clipboard.paste` |
| `//undo [times] [player]`, `//redo [times] [player]` | Undo or redo changes in edit history. | `worldedit.history.undo`, `worldedit.history.redo` |
| `//schem load [format] <filename>` | Load a saved schematic into your clipboard. | `worldedit.schematic.load` |
| `//schem save [format] <filename>` | Save your clipboard as a schematic. | `worldedit.schematic.save` |
| `//schem list [filter] [page]` | List available schematics. | `worldedit.schematic.list` |
| `//sphere <pattern> <radius>` | Generate a sphere. | `worldedit.generation.sphere` |
| `//fixlighting` | Recalculate lighting in the selection or nearby chunks when no selection is active. | `worldedit.light.fix` |

## Permissions

FAWE adds the permissions below alongside the `worldedit.*` command permissions shown in the table. See the [Bukkit permission declarations](bukkit/src/main/resources/plugin.yml) for the full contents of the basic permission pack.

| Permission | Description | Default |
| --- | --- | --- |
| `fawe.permpack.basic` | Grants common editing, clipboard, schematic, history, region selection, and cancellation permissions. | Operator |
| `fawe.admin` | Includes access to `//wea` and other privileged FAWE actions. | Operator |
| `fawe.cancel` | Cancel your own edits. | Included in the basic pack |
| `fawe.worldeditregion` | Use `//wer` to select an allowed region. | Included in the basic pack |
| `fawe.bypass` | Bypass region restrictions and configured edit limits. | Explicit grant |
| `fawe.bypass.regions` | Bypass region restrictions. | Explicit grant or `fawe.bypass` |
| `fawe.limit.<group>` | Use a named limit configured on the server. | Configured group |
| `fawe.limit.*` | Bypass configured edit limits. | Explicit grant or `fawe.bypass` |
| `worldedit.history.undo.other`, `worldedit.history.redo.other` | Allow undo or redo against another player's edit history. | Additional access required |

## Placeholders

| Placeholder | Where to use it | Description |
| --- | --- | --- |
| `%s0`, `%s1`, and higher numbered tokens | FAWE `message.yml` | Values supplied by the specific message. Numbering starts at zero. |
| `%s` | FAWE `message.yml` | Shorthand for the first value supplied to the message. |

## Building from source

- [FastAsyncWorldEdit backport guide](BACKPORT.md) documents the Bukkit build and provenance.
- [WorldEdit source](worldedit/) and the [WorldEdit backport guide](worldedit/MINEAGE-BACKPORT.md) cover the bundled plugin and standalone build.
- [Upstream FAWE documentation](UPSTREAM-README.md) and [archived build workflows](legacy-ci/) are provided for reference.

## License

The source trees retain their original notices and licenses. See the [FastAsyncWorldEdit license](LICENSE) and the [WorldEdit license](worldedit/LICENSE.txt).
