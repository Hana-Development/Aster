# command

`compileOnly("org.hanayori:aster-command")`

Annotation-based commands. Any `@Service` class with `@Command` (on the class or a method) or `@Subcommand`
methods is registered automatically by `CommandProcessor`; you can also call `CommandService.register(objects...)`.

## Example

```java
@Service
@Command({"party", "p"})                 // name + aliases
@CommandPermission("myplugin.party")
public class PartyCommand {

    @Command({"party", "p"})              // method @Command = full path; handles bare /party
    public void help(CommandActor actor) {
        actor.reply("<yellow>/party invite <player>");
    }

    @Subcommand("invite")
    @Cooldown(value = 5)                  // seconds by default
    public void invite(CommandActor actor, Player target) {
        Player self = actor.asPlayer();   // CommandException if console
        ...
    }

    @Subcommand("kick")
    public void kick(CommandActor actor, Player target,
                     @Flag @Optional String reason,      // --reason "x" / -r "x"
                     @Switch boolean silent) {            // --silent / -s
        ...
    }

    @Subcommand("disband")
    @CommandConfirmation(duration = 5000) // must be run twice within 5 s
    public void disband(CommandActor actor) { ... }
}
```

The first parameter may be a `CommandActor` or a `CommandSender`/`Player`.

## Annotations — `org.hanayori.aster.command.annotation`

| Annotation | Target | Meaning |
|------------|--------|---------|
| `@Command({"name", "alias"...})` | class / method | Root command |
| `@Subcommand({"path", ...})` | method | Appended to each class `@Command` name (spaces nest). Needs `@Command` on the class |
| `@CommandPermission("perm")` | class / method | Required permission |
| `@Cooldown(value, unit = SECONDS)` | method | Per-sender cooldown, started only on successful runs |
| `@Cooldown` | `CooldownHandle` param | Default duration for the handle |
| `@CommandConfirmation(message, expireMessage, duration = 5000)` | method | Require re-entering the command to confirm |
| `@Optional` | param | May be omitted (`null`) |
| `@Default("value")` | param | Input used when omitted, parsed like typed input. For `Player`: `me`, `@p`, `self` = sender |
| `@Flag(value = "", shorthand = '\0')` | param | `--name value` / `-n value`, anywhere after the path |
| `@Switch(value = "", shorthand = '\0')` | boolean param | `true` when `--name`/`-n` present; `-sp` = `-s -p` |
| `@Suggest({"a", "b"})` | param | Fixed tab-completion suggestions |

## Parameter types

Built-in: `String`, `int/Integer`, `long`, `double`, `float`, `boolean` (`true/yes/on`, `false/no/off`), `UUID`,
`Player`, `OfflinePlayer`, `World`, and any `enum`.

Custom types: implement `ParameterType<T>` as a `@Service` (registered automatically) or call
`CommandService.registerType(Class, ParameterType)`.

```java
@Service
public class ArenaType implements ParameterType<Arena> {
    public Arena parse(CommandSender sender, String input) {
        Arena a = arenas.get(input);
        if (a == null) throw new CommandException("Unknown arena " + input);
        return a;
    }
    public Collection<String> suggest(CommandSender sender) { return arenas.names(); }
}
```

## Errors and replies

- Throw `CommandException("message")` to show a message to the sender and stop.
- `CooldownException` (a `CommandException`) is thrown when on cooldown; `getRemainingMillis()`.
- `CommandActor`: `sender()`, `isPlayer()`, `isConsole()`, `asPlayer()`, `reply(Component)`, `reply(String miniMessage)`.

## CooldownHandle

Inject as a parameter for manual control. Shares the cooldown with the method's `@Cooldown`, per sender.

```java
@Subcommand("heal")
public void heal(CommandActor actor, @Cooldown(30) CooldownHandle cooldown) {
    cooldown.requireNotOnCooldown();   // throws CooldownException
    ...
    cooldown.cooldown();               // start it now
}
```

Methods: `withCooldown(duration, unit)`, `isOnCooldown()`, `remainingTime(unit)`, `elapsedMillis()`,
`requireNotOnCooldown()`, `cooldown()`, `removeCooldown()` (plus overloads taking an explicit duration).

Commands of a plugin are unregistered when it disables.
