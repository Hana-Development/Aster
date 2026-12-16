# menu

`compileOnly("org.hanayori:aster-menu")`

Inventory GUIs. A menu is a `@Service` extending `Menu`; each open creates a `MenuView` for that player.

```java
@Service
public class ShopMenu extends Menu {

    @Override
    public void onInit(MenuView view) {
        view.title("<gold>Shop")
            .layout(
                "#########",
                "#iiiiiii#",
                "#iiiiiii#",
                "#<##x##>#")
            .cancelAllInteractions()
            .set('#', Button.filled())
            .set('x', Button.close(ItemBuilder.of(Material.BARRIER).name("<red>Close").build()));
    }

    @Override
    public void render(MenuView view, Player player) {
        List<Button> items = products().stream()
            .map(p -> Button.of(p.icon(), click -> buy(click.player(), p)))
            .toList();
        view.pages('i', items)
            .set('<', Button.previousPage(arrow("Previous")))
            .set('>', Button.nextPage(arrow("Next")));
    }
}

// open it
menuService.getMenu(ShopMenu.class).open(player);
```

## Menu

| Method | When |
|--------|------|
| `onInit(view)` | Once, before the first open; no player. Set title, size/type, layout, cancel options. Default: untitled 3-row chest |
| `onOpen(view, player)` | Each open, before the inventory exists; per-player tweaks like title |
| `render(view, player)` | **Required.** Each open, fills the view |
| `onClose(player)` | Player closed it (including by opening another inventory) |
| `open(player)` | Opens a new view. On Folia call on the player's thread |

## MenuView

- Shape: `title(miniMessage)`, `rows(1..6)`, `type(InventoryType)`.
- Protection: `cancelOnClick`, `cancelOnPickup`, `cancelOnDrop`, `cancelOnDrag`, `cancelAllInteractions`. Buttons still run.
- Slots: `set(slot, item[, onClick])`, `set(slot, Button)`, `fill(item)` (empty slots).
- Layout: `layout(rows...)` one char per slot; `set(char, Button|item)`; unassigned chars (e.g. spaces) stay empty.
  Row width: 9 for chests/barrels/shulkers, 5 hopper, 3 dispenser/dropper/crafter.
- Pagination: `pages(char, List<Button>)`, `page()`, `page(n)`, `pageCount()`, `nextPage()`, `previousPage()`,
  `hasNextPage()`, `hasPreviousPage()`.
- `player()`, `menu()`, `getInventory()`.

`MenuView.Click` record: `player()`, `type()` (`ClickType`), `view()`, and the underlying event.

## Button

```java
Button.of(item, click -> ...)
Button.of(item)                 // does nothing
Button.filled()                 // gray glass pane, no tooltip
Button.filled(Material.BLACK_STAINED_GLASS_PANE)
Button.nextPage(item) / Button.previousPage(item)
Button.close(item)              // closes a tick later
```

## MenuService

`getMenu(Class)` returns the `@Service` menu instance. Throws `IllegalArgumentException` if none,
`IllegalStateException` if it doesn't override `render`. Open views are closed when the owning plugin disables.
