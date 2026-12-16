# tab

`compileOnly("org.hanayori:aster-tab")`

Player list (tab) header/footer, list names and ordering, per-viewer visibility, fake entries and fixed grid layouts.
Everything is diffed, so only changes are sent.

```java
@Service
public class MyTab extends TabAdapter {

    @Override
    public List<String> header(Player player) {
        return List.of("<gold><bold>MY SERVER", "<gray>Online: <white>%server_online%");
    }

    @Override
    public List<String> footer(Player player) {
        return List.of("<gray>play.example.com");
    }

    @Override
    public String listName(Player player) {
        return player.isOp() ? "<red>[Admin] <player>" : null;   // null keeps the default name
    }

    @Override
    public int listOrder(Player player) {
        return player.isOp() ? 100 : 0;                           // higher sorts first
    }
}
```

## TabAdapter

| Method | Default | Notes |
|--------|---------|-------|
| `header(player)` / `footer(player)` | required | MiniMessage lines |
| `listName(player)` | `null` | Player's own entry in everyone's list |
| `listOrder(player)` | `0` | Higher first; ties sort by name |
| `entries(viewer)` | empty | Fake entries appended for this viewer |
| `showInList(viewer, target)` | `true` | Hide from list only (still visible in world). Called per online pair each update — keep it cheap |
| `grid(viewer)` | `null` | Fixed layout replacing the list: columns of 20 rows, up to 4 columns (80 slots). `null` slots are blank. Real players are hidden; `entries`, `showInList` and order are ignored |
| `shouldDisplay(player)` | `true` | |
| `placeholders(player)` | `{player: name}` | `<key>` substitution, then PlaceholderAPI |

## TabEntry

```java
record TabEntry(String text, int order, int latency, String skinValue, String skinSignature)

TabEntry.of("<yellow>Stats");
TabEntry.of("<gray>Kills: 10", 5);
entry.withText("...");
TabEntry.BLANK            // empty slot with a blank head
```

`latency` sets the signal bars; `skinValue`/`skinSignature` set the head (base64 texture), `null` for default.

## TabService

`addPlayer` / `removePlayer` — handled automatically on join/quit.
