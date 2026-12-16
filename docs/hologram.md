# hologram

`compileOnly("org.hanayori:aster-hologram")`

Packet-only display-entity holograms (text, item or block). Nothing exists server-side; viewers within range who pass
the visibility check see it.

```java
Hologram holo = Hologram.text(location, "<gold><bold>Welcome", "<gray>Hello <player>")
    .setBillboard(Display.Billboard.CENTER)
    .setViewDistance(32)
    .setUpdateInterval(20)                         // ticks; re-render lines periodically
    .setVisibility(p -> p.hasPermission("vip"))
    .spawn();

holo.setLines(List.of("<red>Changed")).update();
holo.remove();
```

## Creating

- `Hologram.text(location, String... lines)` / `text(location, List<String>)` — MiniMessage lines.
- `Hologram.item(location, ItemStack)`
- `Hologram.block(location, BlockData)`

## Properties (chained setters / getters)

| Property | Default |
|----------|---------|
| `location` | — |
| `lines` / `item` / `block` | per type |
| `billboard` | `CENTER` |
| `scale`, `translation` | `(1,1,1)`, `(0,0,0)` |
| `brightness` | `null` (world light) |
| `shadowRadius`, `shadowStrength` | `0`, `1` |
| `viewDistance` | `48` blocks |
| `background` | semi-transparent black; `Hologram.TRANSPARENT` for none |
| `textShadow`, `seeThrough` | `false` |
| `alignment` | `CENTER` |
| `updateInterval` | `0` (no periodic refresh) |
| `visibility` | `Predicate<Player>`, everyone |
| `tagResolver` | `Function<Player, List<TagResolver>>`, default `<player>` = viewer name |

`Hologram.LINE_WIDTH` is the text line width used.

## Lifecycle

- `spawn()` — start showing.
- `update()` — re-send after changing properties.
- `remove()` — hide from everyone and stop.
- `isSpawned()`, `getViewers()`, `isViewer(player)`.

`HologramService` tracks viewers on quit, world change and respawn, and removes all holograms on shutdown.
