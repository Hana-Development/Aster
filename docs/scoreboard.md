# scoreboard

`compileOnly("org.hanayori:aster-scoreboard")`

Packet-based sidebar, one per player, updated every 10 ticks. Unchanged lines are neither re-parsed nor re-sent.

```java
@Service
public class LobbyBoard extends ScoreboardAdapter {

    @Override
    public String title(Player player) {
        return "<gradient:gold:yellow><bold>LOBBY";
    }

    @Override
    public List<String> lines(Player player) {
        return List.of(
            "",
            "<gray>Player: <white><player>",
            "<gray>Coins: <yellow><coins>",
            "<gray>Online: <green>%server_online%"   // PlaceholderAPI, if installed
        );
    }

    @Override
    public Map<String, String> placeholders(Player player) {
        return Map.of("player", player.getName(), "coins", String.valueOf(coins(player)));
    }

    @Override
    public boolean shouldDisplay(Player player) {
        return player.getWorld().getName().equals("lobby");
    }
}
```

## ScoreboardAdapter

| Method | Default |
|--------|---------|
| `title(player)` | required, MiniMessage |
| `lines(player)` | required, MiniMessage |
| `placeholders(player)` | `{player: name}`; values substituted for `<key>` before parsing (may contain tags — escape untrusted input with `MiniMessage.miniMessage().escapeTags`) |
| `shadow(player)` | `null` (no shadow); e.g. `ShadowColor.shadowColor(0xFF3F3F3F)` for vanilla look |
| `shouldDisplay(player)` | `true` |

With several adapters, the first whose `shouldDisplay` is true is used.

## ScoreboardService

`addPlayer(player)` / `removePlayer(player)` — handled automatically on join/quit.
