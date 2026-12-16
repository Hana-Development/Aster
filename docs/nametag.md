# nametag

`compileOnly("org.hanayori:aster-nametag")`

Per-viewer name tags: what player A sees above player B can differ from what C sees. Uses client-side teams, so it
also handles player glow colours from [`GlowService`](core.md#glow--glowservice).

```java
@Service
public class RankTags extends NameTagAdapter {

    @Override
    public @Nullable NameTag fetch(Player viewer, Player target) {
        if (isTeammate(viewer, target)) {
            return NameTag.builder()
                .prefix("<green>[Team] ")
                .color(NamedTextColor.GREEN)
                .build();
        }
        return null;   // let the next adapter decide
    }

    @Override
    public @Nullable BelowName fetchBelowName(Player viewer, Player target) {
        return BelowName.of(Criteria.HEALTH, "<red><value> ❤");   // or BelowName.of("<gold><value> coins", getCoins(target))
    }
}
```

## NameTagAdapter

Both methods are abstract; return `null` to fall through to the next adapter (higher `weight` asks first).

- `fetch(viewer, target)` — the tag `viewer` sees on `target`.
- `fetchBelowName(viewer, target)` — the line `viewer` sees under `target`'s name. If no adapter returns one, the line
  is removed.

## NameTag

Built with `NameTag.builder()` or `NameTag.of(prefix, suffix)`.

- `prefix`, `suffix` — MiniMessage around the real name. PlaceholderAPI placeholders resolve against the wearer each time
  the tag is sent.
- `color` — name colour, `null` for white.
- `tagResolver(...)` / `tagResolvers(...)` — extra MiniMessage `TagResolver`s for prefix and suffix (and the below name).

`<player>` resolves to the wearer's name in all of them.

## BelowName

Shown in the vanilla below-name scoreboard slot, sent per viewer.

- `BelowName.of(text)` — MiniMessage + PlaceholderAPI (resolved against the wearer). Refreshed only by `update`.
- `BelowName.of(text, value)` — same, with `<value>` replaced by your number, e.g.
  `BelowName.of("<gold><value> coins", coins)`. Refreshed only by `update`.
- `BelowName.of(criteria, title)` — a live value plus a title. Supports `Criteria.HEALTH`, `FOOD`, `LEVEL`, `XP`,
  `ARMOR`, `AIR`; anything else throws. Refreshes automatically, one tick after the value changes.

```java
BelowName.of(Criteria.HEALTH, "<red>❤")              // 20 ❤   (white number, red heart)
BelowName.of(Criteria.HEALTH, "<red><value> ❤")      // 20 ❤   (all red, <value> places the number)
BelowName.of(Criteria.FOOD, "<gold>🍗 <value>")      // 🍗 20
BelowName.of("<gold><value> coins", coins)          // 150 coins (call update when coins change)
BelowName.of("<gray>%player_world%")                // world
```

`<value>` is replaced before MiniMessage parsing, so colour it like any text. In a criteria title without `<value>` the
number goes first, uncoloured; in `of(text, value)` without `<value>` the number isn't shown.

`HEALTH` is health + absorption rounded up, like vanilla. It is polled every tick per player (one comparison, packets
only when the number changes) instead of listening to events: no event fires for `setHealth`/`setAbsorptionAmount`
from plugins, absorption expiring, or max-health attribute changes. The other criteria refresh from their Bukkit events
(`FoodLevelChangeEvent`, `PlayerLevelChangeEvent`, `PlayerExpChangeEvent`, `PlayerArmorChangeEvent`,
`EntityAirChangeEvent`) and on respawn.

Limit: the slot is per viewer, not per target. While any player a viewer sees has a line, the others show an empty
line for that viewer.

## NameTagService

| Method | |
|--------|-|
| `register(adapter)` / `unregister(adapter)` | Manual registration (`@Service` adapters are automatic) |
| `getAdapters()` | |
| `update(player)` | Re-fetch tags `player` sees and the tags everyone sees on `player` |
| `update(viewer, target)` | Re-fetch one pair |
| `updateAll()` | |
| `findNameTag(viewer, target)` | Current resolved tag |
| `findBelowName(viewer, target)` | Current resolved below-name line |

Tags and text below names are not polled — call `update` when the data behind them changes (e.g. rank change,
placeholder values). Criteria below names refresh themselves.
