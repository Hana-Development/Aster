# locale

`compileOnly("org.hanayori:aster-locale")`

Per-player translations from YAML, registered with Adventure's `GlobalTranslator`.

## Setup

Add a bundle to your plugin:

```java
@Service
public class Messages extends LocaleBundle {
    // default directory "locales"; or: public Messages() { super("lang"); }
}
```

Put files in your jar at `locales/<locale>.yml` (e.g. `en_US.yml`, `th_TH.yml`). They are copied to your data folder
when missing and loaded from there.

```yaml
welcome: "<green>Welcome, <player>!"
shop:
  title: "<gold>Shop"          # key: shop.title
lore:                          # keys: lore.0, lore.1
  - "<gray>Line one"
  - "<gray>Line two"
```

Override `defaultLocale()` to change the fallback (`en_US`). Lookup order: player locale → its language (`en` for
`en_GB`) → bundle default. Missing keys render as the key.

## Use

```java
Locales.send(player, "welcome", Placeholder.unparsed("player", player.getName()));
Component title = Locales.translate(player, "shop.title");
List<Component> lore = Locales.translateLines(player, "lore");
```

- `Locales` is a static facade over `LocaleService` for non-component code; inject `LocaleService` otherwise.
- `translate(sender, key, resolvers...)` renders now in the sender's locale — use it for packet-based text
  (holograms, name tags, scoreboards), which Paper doesn't translate.
- `translate(key, resolvers...)` (no sender) returns a translatable component Paper renders in the client language.

## Player locale

- Defaults to the client language.
- `setLocale(player, Locale|"en_US")` overrides it, persisted across rejoins and restarts; `resetLocale(player)` clears it.
- `getLocale(sender)`; console uses `getDefaultLocale()` (`en_US`).
- `LocaleService.parseLocale("en_US" | "en")`.
- `reload()` re-reads every bundle.
