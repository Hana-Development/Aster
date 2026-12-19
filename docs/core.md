# core

`aster-core` — added to your compile classpath automatically by the [Gradle plugin](gradle-plugin.md).

## Plugin

Your main class extends `org.hanayori.aster.plugin.Plugin` (a `JavaPlugin`). Don't override `onLoad/onEnable/onDisable`
(they're final); use the hooks:

| Hook | When |
|------|------|
| `onInitial()` | Server loads the plugin, before any plugin enables |
| `onPreEnable()` | On enable, before components exist; `@Inject` fields are still `null`. `close()` here aborts enabling |
| `onPluginEnable()` | Components created, `@Inject` fields filled |
| `onPluginDisable()` | On disable, components still alive |

Other methods: `get(Class)` (shortcut for `getContainer().get`), `bind(AutoCloseable)` (closed on disable, reverse
order), `close()` (disables the plugin; safe to call while enabling).

```java
public final class MyPlugin extends Plugin {
    @Inject private ConfigService configs;

    @Override
    public void onPluginEnable() {
        getComponentLogger().info("ready");
    }
}
```

## Components (dependency injection)

On enable, Aster scans your plugin's package (and below) in your jar. Each plugin has a `ComponentContainer` that
falls back to Aster's own container for types it doesn't define.

### Annotations — `org.hanayori.aster.component`

| Annotation | Meaning |
|------------|---------|
| `@Service` | Singleton created eagerly on enable. Use for listeners, commands, processors, repositories |
| `@Bean` | Lazy singleton, created the first time it's needed. On a `@Configuration` method, the return value is the bean |
| `@Singleton(binds = ...)` | Like `@Bean`, but injectable only as `binds` when given |
| `@Factory(binds = ...)` | New instance per injection; gets `@Inject` fields but no lifecycle/processors |
| `@Configuration` | Class whose `@Bean`/`@Singleton`/`@Factory` methods provide components (parameters are injected) |
| `@Inject` | On a field (instance or `static`): fill it with the component of its type. Static `@Inject` fields on any scanned class (such as `@UtilityClass`) are filled on enable and cleared on disable |
| `@Qualifier("name")` | Name a component, or request one by name at an injection point |
| `@Primary` | Picked when several components match |
| `@DependsOn({...})` | Create these first (and destroy them after) without taking them in the constructor |
| `@PluginDepend(plugins = {...})` | Skip the component unless all named plugins are enabled |
| `@PreInit` / `@PostInit` | No-arg method called after injection (before processors) / after everything is processed |
| `@PreDestroy` / `@PostDestroy` | No-arg method called on disable, before / after processors' `destroy` and listener unregistration |

Constructor parameters are injected; `JavaPlugin`/your plugin can be injected too. Components implementing
`Listener` are registered automatically.

```java
@Service
public class JoinListener implements Listener {
    private final ConfigService configs;

    public JoinListener(ConfigService configs) { this.configs = configs; }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) { ... }
}

@Configuration
public class Beans {
    @Bean
    public Gson gson() { return new Gson(); }
}
```

### ComponentContainer

- `get(type)`, `get(type, name)` — the component, created if needed (main thread only). Throws if missing/ambiguous.
- `find(type, name)` — `Optional`, e.g. for `@PluginDepend` components.
- `getAll(type)` / `createAll(type)` — every component of a type (created ones / creating missing singletons).
- `injectFields(instance)` — fill instance `@Inject` fields of an object you `new`'d.
- `injectStaticFields(type)` — fill static `@Inject` fields declared on a class.

### ComponentProcessor

Implement it on a component to observe every other component in the container (and child containers). This is how
the modules discover your adapters.

```java
void init(ComponentContainer c, Object component);     // right after construct+inject (default no-op)
void process(ComponentContainer c, Object component);  // once the container started, or right after creation
void destroy(ComponentContainer c, Object component);  // on disable, reverse order (default no-op)
```

### Injecting objects you create with `new`

`Aster.inject(this)` fills `@Inject` fields from the owning plugin's container. The Gradle plugin inserts this call
into every class with `@Inject` fields automatically.

## Config — `org.hanayori.aster.config`

Extend `ConfigFile` and make it a component. Fields map to YAML keys; on creation the file is loaded then saved
(missing keys get field defaults, unknown keys are dropped).

```java
@Service
public class Settings extends ConfigFile {
    @Comment("Spawn point")
    private Position spawn = Position.of("world", 0, 64, 0);
    private int maxPlayers = 16;          // key: max_players
    private List<String> motd = List.of("<gold>Welcome");

    public Settings() { super("settings"); } // settings.yml, KeyStyle.SNAKE_CASE
}
```

- `ConfigFile(fileName, KeyStyle)` — `CAMEL_CASE`, `SNAKE_CASE` (default), `KEBAB_CASE`, `SCREAMING_SNAKE_CASE`, `SCREAMING_KEBAB_CASE`.
- `load()` re-reads from disk; `save()` writes every field.
- `@Comment({"line", ...})` on a field writes YAML comments.
- `transient` fields are skipped.

### Serializers

Built-in: `ItemStack`, `ItemMeta`, `PotionMeta`, `PotionEffect` (missing duration = infinite), `Color` (`#RRGGBB`),
`GameRule`, `Position`, `Cuboid`, `Kit`, `AsterItem`. Nested objects, lists, maps and enums map automatically.

Add your own by implementing `Serializer<T>` as a `@Service` (or `ConfigService.addSerializer`):

```java
@Service
public class DurationSerializer implements Serializer<Duration> {
    public Class<Duration> type() { return Duration.class; }
    public void serialize(Duration d, SerializationData data) { data.setValue(d.toString()); }
    public Duration deserialize(DeserializationData data) { return Duration.parse(data.getValue(String.class)); }
}
```

`SerializationData.add(key, value)` writes keys; `setValue` writes a single scalar. `DeserializationData` offers
`has`, `get(key, type)`, `getAsMap`, `getValue(type)`. `Mapper` is the underlying converter (also used by the
database repositories).

## Scheduling — `org.hanayori.aster.schedule`

Folia-safe schedulers. Each `Scheduler` has `isCurrentThread()`, `schedule(Callable)` → `CompletableFuture`,
`run(Runnable)`, `execute(Runnable)`, `runLater(task, delayTicks)`, `runTimer(task, delay, interval)`.

`run` always queues the task. `execute` runs it immediately when the caller is already on the right thread, and queues
it otherwise.

```java
Schedulers.getGlobalScheduler()
Schedulers.getAsyncScheduler()
Schedulers.getEntityScheduler(entity[, retired])
Schedulers.getLocationScheduler(location)
Schedulers.getChunkScheduler(world, chunkX, chunkZ)
Schedulers.cancelAll()
```

## Items — `org.hanayori.aster.item`

```java
ItemStack sword = ItemBuilder.of(Material.DIAMOND_SWORD)
    .name("<red>Blade").lore("<gray>Sharp").enchant(Enchantment.SHARPNESS, 5)
    .unbreakable(true).flags(ItemFlag.HIDE_ENCHANTS)
    .tag(ItemKey.ofString("id"), "blade")
    .build();
```

Also: `amount`, `model`, `hideTooltip`, `addHiddenComponents`, `editItemMeta`, potions (`splash`, `lingering`,
`potionColor`, `basePotionType`, `addEffect`), skulls (`skullOwner`, `skullTexture(URL)`).

- `ItemKey<T>` — typed PDC key: `ofString/ofInt/ofDouble/ofBoolean/of(key, type)`, `get(item)`, `has(item)`.
- `AsterItem` + `AsterItemRegistry` — named hotbar items that run an action or command on interact.
- `Kit` — armour + inventory snapshot: `Kit.of(player)`, `kit.applyTo(player)`; config-serializable.

## Dialogs — `org.hanayori.aster.dialog`

Paper dialog builder. Button count picks the type: 0–1 notice, 2 confirmation, more a grid.

```java
DialogBuilder.of("<gold>Rename")
    .line("Pick a new name")
    .text("name", "Name")
    .button("Save", (player, response) -> rename(player, response.getText("name")))
    .button("Cancel")
    .open(player);
```

Inputs: `text`, `bool`, `range`, `options`, `input(DialogInput)`. Options: `externalTitle`, `canCloseWithEscape`,
`afterAction`, `columns`. Clickable text: `line(DialogLine.of("...").onClick(p -> ...))`.

## Glow — `GlowService`

Per-viewer glowing via packet rewriting.

```java
glow.setGlowing(entity, viewer);                       // current name colour
glow.setGlowing(entity, viewer, NamedTextColor.RED);
glow.unsetGlowing(entity, viewer);
glow.isGlowing(entity, viewer); glow.getColor(entity, viewer);
```

When the [nametag](nametag.md) module is present it applies player glow colours in its own team.

## Movement — `MovementService`

Implement `MovementListener` on a component; `onMove(player, from, to)` fires on block/position changes,
`onHeadRotate` on look changes.

## Packets — `PacketService`

Initializes PacketEvents; modules depend on it via `@DependsOn(PacketService.class)`.

## Collections

- `PlayerList` — set of players by UUID: `add/remove/contains/random/forEach/filter/stream/purgeOffline`.
- `PlayerMap<T>` — map keyed by player UUID with the usual map operations plus `random`, `filter`, `purgeOffline`.
  Values can't be `null`.

Both are safe to use from several threads.

## Utilities — `org.hanayori.aster.util`

| Class | Highlights |
|-------|-----------|
| `TextUtil` | `colorize` (MiniMessage → Component), `toMiniMessage`, `toPlainText`, `joinLines`, `colorTag` |
| `Placeholders` | `apply(text, map)` for `<key>`, `papi(player, text)`, `resolve` (both) |
| `BroadcastUtil` | `message`, `sound`, `actionBar`, `showBossBar/hideBossBar`, `title` to everyone / audience / `PlayerList` / collection |
| `BukkitUtil` | `sendActionBar`, `sendTitle`, `getProgressBar`, `hidePlayers/showPlayers` |
| `PlayerUtil` | `reset`, `heal`, `getAttribute`, `updateInventory` |
| `WorldUtil` | `dropItem`, `removeEntities`, `createVoidWorld`, `deleteWorld` |
| `BungeeUtil` | `registerChannel` first, then `connect`, `connectOther`, `sendMessage`, `kickPlayer`, `forward`, async `getPlayerCount/getPlayerList/getServers/getServerName/getPlayerIP/getUUID` |
| `TimeFormatUtil` | `format(duration, unit, pattern)`, `words`, `largest` |
| `DateUtil` | `getDate(DateFormat)`, `getTime(TimeFormat)` |
| `NumberUtil` | `isNumber`, `fromString`, `getInt/getDouble` with default, `toRoman/fromRoman` |
| `DirectionUtil` | `getDirection(player, target)` → which way to turn |
| `FileUtil` | `deleteFile`, `deleteDirectory` (return `false` on failure) |
| `Log` | `debug/info/warn/error` with `String.format` args and optional source class |
| `Position` | World-name-based location record; `of(...)`, `toLocation()`, `fromString`, `toReadable` |
| `Cuboid` | Inclusive block box; `contains(...)`, sizes, `getCenter`, `getPlayers`, `getChunks` |
