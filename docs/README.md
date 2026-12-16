# Aster documentation

Aster is a Paper library plugin. Install the Aster jar on the server, depend on the modules you use as
`compileOnly`, and extend `org.hanayori.aster.plugin.Plugin`. See the [project README](../README.md) for setup.

| Module | Artifact | What it gives you |
|--------|----------|-------------------|
| [core](core.md) | `aster-core` (added automatically) | Plugin base class, component container (DI), configs, schedulers, items, dialogs, glow, utilities |
| [command](command.md) | `aster-command` | Annotation-based commands with flags, cooldowns, confirmations, tab completion |
| [database](database.md) | `aster-database` | Entity repositories (SQL/MongoDB), SQL query builder & migrations, Redis messaging |
| [scoreboard](scoreboard.md) | `aster-scoreboard` | Packet-based per-player sidebars |
| [tab](tab.md) | `aster-tab` | Header/footer, list names, fake entries, grid layouts |
| [nametag](nametag.md) | `aster-nametag` | Per-viewer name tag prefixes/suffixes/colours and below-name lines |
| [hologram](hologram.md) | `aster-hologram` | Packet text/item/block display holograms |
| [menu](menu.md) | `aster-menu` | Inventory menus with layouts, buttons and pagination |
| [timer](timer.md) | `aster-timer` | Server and per-player countdown timers |
| [locale](locale.md) | `aster-locale` | Per-player translations from YAML files |
| [gradle-plugin](gradle-plugin.md) | `org.hanayori.aster` | Versions, no-shade check, `@Inject` weaving |
| [plugin](plugin.md) | Aster jar | The server plugin that ships every module |

## How modules plug in

Every module is a set of `@Service` components. Most follow the same pattern: **extend an adapter, annotate it
`@Service`, done.** The module's service picks it up through a `ComponentProcessor` and unregisters it when your
plugin disables.

```java
@Service
public class MyBoard extends ScoreboardAdapter { ... }   // scoreboard
@Service
public class MyTab extends TabAdapter { ... }            // tab
@Service
public class MyTags extends NameTagAdapter { ... }       // nametag
@Service
public class ShopMenu extends Menu { ... }               // menu
@Service
@Command("spawn")
public class SpawnCommand { ... }                        // command
```

Text is MiniMessage everywhere. Where noted, `<key>` placeholders and PlaceholderAPI `%placeholders%` are resolved.
