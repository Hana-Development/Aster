package org.hanayori.aster.command;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Expiry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.hanayori.aster.AsterLoader;
import org.hanayori.aster.command.annotation.Command;
import org.hanayori.aster.command.annotation.CommandConfirmation;
import org.hanayori.aster.command.annotation.CommandPermission;
import org.hanayori.aster.command.annotation.Cooldown;
import org.hanayori.aster.command.annotation.Default;
import org.hanayori.aster.command.annotation.Flag;
import org.hanayori.aster.command.annotation.Optional;
import org.hanayori.aster.command.annotation.Subcommand;
import org.hanayori.aster.command.annotation.Suggest;
import org.hanayori.aster.command.annotation.Switch;
import org.hanayori.aster.component.PostDestroy;
import org.hanayori.aster.component.Service;
import org.hanayori.aster.schedule.Schedulers;
import org.jetbrains.annotations.NotNull;

import java.lang.invoke.MethodType;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.logging.Level;

@Service
public class CommandService implements Listener {

    /**
     * Player inputs that resolve to the sender, e.g. {@code @Default("me") Player target}.
     */
    private static final Set<String> SELF_ALIASES = Set.of("me", "@p", "self");

    private final Map<Class<?>, ParameterType<?>> types = new ConcurrentHashMap<>();
    private final Map<Plugin, Map<String, Root>> roots = new ConcurrentHashMap<>();
    private final Set<String> pendingConfirmations = ConcurrentHashMap.newKeySet();

    public CommandService() {
        this.registerType(String.class, (sender, input) -> input);
        this.registerType(Integer.class, number(Integer::parseInt));
        this.registerType(Long.class, number(Long::parseLong));
        this.registerType(Double.class, number(Double::parseDouble));
        this.registerType(Float.class, number(Float::parseFloat));
        this.registerType(Boolean.class, ParameterType.of((sender, input) -> switch (input.toLowerCase(Locale.ROOT)) {
            case "true", "yes", "on" -> true;
            case "false", "no", "off" -> false;
            default -> throw new CommandException("'" + input + "' is not true or false.");
        }, sender -> List.of("true", "false")));
        this.registerType(UUID.class, (sender, input) -> {
            try {
                return UUID.fromString(input);
            } catch (IllegalArgumentException e) {
                throw new CommandException("'" + input + "' is not a valid UUID.");
            }
        });
        this.registerType(Player.class, ParameterType.of((sender, input) -> {
            if (SELF_ALIASES.contains(input.toLowerCase(Locale.ROOT))) {
                if (sender instanceof Player self) {
                    return self;
                }
                throw new CommandException("'" + input + "' only works when run by a player.");
            }
            Player player = Bukkit.getPlayerExact(input);
            if (player == null) {
                throw new CommandException("Player '" + input + "' is not online.");
            }
            return player;
        }, CommandService::playerNames));
        this.registerType(OfflinePlayer.class, ParameterType.of((sender, input) -> {
            OfflinePlayer player = Bukkit.getOfflinePlayerIfCached(input);
            if (player == null) {
                throw new CommandException("Player '" + input + "' has never joined.");
            }
            return player;
        }, CommandService::playerNames));
        this.registerType(World.class, ParameterType.of((sender, input) -> {
            World world = Bukkit.getWorld(input);
            if (world == null) {
                throw new CommandException("World '" + input + "' does not exist.");
            }
            return world;
        }, sender -> Bukkit.getWorlds().stream().map(World::getName).toList()));
    }

    /**
     * Registers a parameter type, replacing any existing one. Primitives and their wrappers share a type; enums work
     * without registering.
     */
    public <T> void registerType(Class<T> type, ParameterType<? extends T> parameterType) {
        this.types.put(wrap(type), parameterType);
    }

    public void register(Object... commands) {
        for (Object command : commands) {
            JavaPlugin plugin = AsterLoader.getPlugin(command.getClass());
            Class<?> type = command.getClass();
            Command classCommand = type.getAnnotation(Command.class);
            CommandPermission classPermission = type.getAnnotation(CommandPermission.class);

            for (Method method : type.getDeclaredMethods()) {
                List<String> paths = paths(type, method, classCommand);
                if (paths.isEmpty()) {
                    continue;
                }
                Handler handler = this.handler(command, method, classPermission);
                Root root = this.root(plugin, paths.getFirst().split(" ")[0]);
                for (String path : paths) {
                    String[] words = path.split(" ");
                    this.alias(plugin, words[0], root);
                    Node node = root.node;
                    for (int i = 1; i < words.length; i++) {
                        node = node.children.computeIfAbsent(words[i], key -> new Node());
                    }
                    node.handler = handler;
                }
            }
        }
    }

    private static List<String> paths(Class<?> type, Method method, Command classCommand) {
        List<String> paths = new ArrayList<>();
        Command command = method.getAnnotation(Command.class);
        Subcommand subcommand = method.getAnnotation(Subcommand.class);
        if (command != null) {
            paths.addAll(Arrays.asList(command.value()));
        } else if (subcommand != null) {
            if (classCommand == null) {
                throw new IllegalStateException("@Subcommand " + method + " needs @Command on " + type.getName());
            }
            for (String root : classCommand.value()) {
                for (String sub : subcommand.value()) {
                    paths.add(root + " " + sub);
                }
            }
        }
        return paths.stream().map(path -> path.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ")).toList();
    }

    private Handler handler(Object instance, Method method, CommandPermission classPermission) {
        method.setAccessible(true);
        CommandPermission permission = method.isAnnotationPresent(CommandPermission.class) ? method.getAnnotation(CommandPermission.class) : classPermission;
        Parameter[] parameters = method.getParameters();
        Class<?> senderType = parameters.length > 0 && (CommandSender.class.isAssignableFrom(parameters[0].getType())
            || parameters[0].getType() == CommandActor.class) ? parameters[0].getType() : null;

        int lastPositional = -1;
        for (int i = 0; i < parameters.length; i++) {
            if (!parameters[i].isAnnotationPresent(Flag.class) && !parameters[i].isAnnotationPresent(Switch.class)
                && parameters[i].getType() != CooldownHandle.class) {
                lastPositional = i;
            }
        }

        List<Param> params = new ArrayList<>();
        Set<String> names = new HashSet<>();
        for (int i = senderType == null ? 0 : 1; i < parameters.length; i++) {
            Parameter parameter = parameters[i];
            if (parameter.getType() == CooldownHandle.class) {
                Cooldown cooldown = parameter.getAnnotation(Cooldown.class);
                params.add(new Param(parameter.getName(), CooldownHandle.class, true, null, false, null, null, '\0',
                    false, true, cooldown == null ? millis(method.getAnnotation(Cooldown.class)) : millis(cooldown)));
                continue;
            }
            Flag flag = parameter.getAnnotation(Flag.class);
            Switch toggle = parameter.getAnnotation(Switch.class);
            if (flag != null && toggle != null) {
                throw new IllegalStateException(parameter + " of " + method + " can't be both @Flag and @Switch");
            }
            if (toggle != null && wrap(parameter.getType()) != Boolean.class) {
                throw new IllegalStateException("@Switch " + parameter + " of " + method + " must be boolean");
            }
            String name = flag != null ? flag.value() : toggle != null ? toggle.value() : null;
            char shorthand = flag != null ? flag.shorthand() : toggle != null ? toggle.shorthand() : '\0';
            if (name != null) {
                name = (name.isEmpty() ? parameter.getName() : name).toLowerCase(Locale.ROOT);
                shorthand = shorthand == '\0' ? name.charAt(0) : shorthand;
                if (!names.add("--" + name) || !names.add("-" + shorthand)) {
                    throw new IllegalStateException("Duplicate flag --" + name + " or -" + shorthand + " in " + method
                        + "; set a different shorthand");
                }
            }

            Default def = parameter.getAnnotation(Default.class);
            boolean optional = toggle != null || def != null || parameter.isAnnotationPresent(Optional.class);
            if (optional && toggle == null && def == null && parameter.getType().isPrimitive()) {
                throw new IllegalStateException("@Optional primitive " + parameter + " of " + method + " needs @Default");
            }
            Suggest suggest = parameter.getAnnotation(Suggest.class);
            params.add(new Param(parameter.getName(), parameter.getType(), optional, def == null ? null : def.value(),
                i == lastPositional && parameter.getType() == String.class,
                suggest == null ? null : List.of(suggest.value()), name, shorthand, toggle != null, false, 0));
        }
        List<Param> ordered = params.stream().filter(param -> !param.handle).toList();
        for (int i = 1; i < ordered.size(); i++) {
            if (ordered.get(i - 1).optional && !ordered.get(i).optional) {
                throw new IllegalStateException("Found a non-optional parameter (" + ordered.get(i).name
                    + ") sitting between optional parameters in " + method);
            }
        }
        return new Handler(instance, method, permission == null ? null : permission.value(), senderType, params,
            method.getAnnotation(CommandConfirmation.class), millis(method.getAnnotation(Cooldown.class)),
            Caffeine.newBuilder()
                .expireAfter(Expiry.writing((String key, CooldownHandle.Stamp stamp) ->
                    Duration.ofMillis(Math.max(0, stamp.expires() - System.currentTimeMillis()))))
                .build()
                .asMap());
    }

    private static long millis(Cooldown cooldown) {
        return cooldown == null ? 0 : cooldown.unit().toMillis(cooldown.value());
    }

    private Root root(JavaPlugin plugin, String label) {
        Map<String, Root> pluginRoots = this.roots.computeIfAbsent(plugin, key -> new HashMap<>());
        Root root = pluginRoots.get(label);
        if (root == null) {
            root = new Root(plugin, label);
            this.alias(plugin, label, root);
        }
        return root;
    }

    private void alias(JavaPlugin plugin, String label, Root root) {
        if (this.roots.get(plugin).putIfAbsent(label, root) == null) {
            Bukkit.getCommandMap().register(label, plugin.getName().toLowerCase(Locale.ROOT), root);
        }
    }

    private ParameterType<?> type(Class<?> type) {
        ParameterType<?> parameterType = this.types.get(wrap(type));
        if (parameterType == null && type.isEnum()) {
            parameterType = this.types.computeIfAbsent(type, key -> enumType(type));
        }
        if (parameterType == null) {
            throw new IllegalStateException("No ParameterType registered for " + type.getName());
        }
        return parameterType;
    }

    @EventHandler
    public void onPluginDisable(PluginDisableEvent event) {
        this.unregister(event.getPlugin());
    }

    @PostDestroy
    public void onPostDestroy() {
        new ArrayList<>(this.roots.keySet()).forEach(this::unregister);
    }

    private void unregister(Plugin plugin) {
        Map<String, Root> pluginRoots = this.roots.remove(plugin);
        if (pluginRoots == null) {
            return;
        }
        Set<org.bukkit.command.Command> commands = new HashSet<>(pluginRoots.values());
        CommandMap commandMap = Bukkit.getCommandMap();
        // by key: values().removeIf doesn't remove from Paper's Brigadier-forwarding command map
        Map<String, org.bukkit.command.Command> known = commandMap.getKnownCommands();
        known.entrySet().stream().filter(entry -> commands.contains(entry.getValue())).map(Map.Entry::getKey).toList()
            .forEach(known::remove);
        commands.forEach(command -> command.unregister(commandMap));
    }

    private static Class<?> wrap(Class<?> type) {
        return MethodType.methodType(type).wrap().returnType();
    }

    private static <T> ParameterType<T> number(Function<String, T> parse) {
        return (sender, input) -> {
            try {
                return parse.apply(input);
            } catch (NumberFormatException e) {
                throw new CommandException("'" + input + "' is not a valid number.");
            }
        };
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ParameterType<?> enumType(Class<?> type) {
        Enum<?>[] constants = ((Class<? extends Enum>) type).getEnumConstants();
        List<String> names = Arrays.stream(constants).map(constant -> constant.name().toLowerCase(Locale.ROOT)).toList();
        return ParameterType.of((sender, input) -> Arrays.stream(constants)
                .filter(constant -> constant.name().equalsIgnoreCase(input))
                .findFirst()
                .orElseThrow(() -> new CommandException("'" + input + "' is not one of " + String.join(", ", names) + ".")),
            sender -> names);
    }

    private static Collection<String> playerNames(CommandSender sender) {
        return Bukkit.getOnlinePlayers().stream()
            .filter(player -> !(sender instanceof Player viewer) || viewer.canSee(player))
            .map(Player::getName)
            .toList();
    }

    private static final class Node {
        final Map<String, Node> children = new LinkedHashMap<>();
        Handler handler;

        List<String> visibleChildren(CommandSender sender) {
            return this.children.entrySet().stream()
                .filter(entry -> entry.getValue().handler == null || entry.getValue().handler.permitted(sender))
                .map(Map.Entry::getKey)
                .toList();
        }
    }

    private record Param(String name, Class<?> type, boolean optional, String def, boolean greedy,
                         List<String> suggestions, String flag, char shorthand, boolean isSwitch,
                         boolean handle, long cooldown) {

        boolean positional() {
            return this.flag == null && !this.handle;
        }

        @Override
        public @NotNull String toString() {
            String text = this.isSwitch ? "--" + this.flag
                : this.flag != null ? "--" + this.flag + " <" + this.name + ">" : this.name;
            return this.optional ? "[" + text + "]" : this.flag != null ? text : "<" + text + ">";
        }
    }

    /**
     * Arguments split into positionals and flag values; {@code pending} is a trailing flag missing its value.
     */
    private record Parsed(List<String> positionals, Map<Param, String> flags, Param pending) {
    }

    private record Handler(Object instance, Method method, String permission, Class<?> senderType, List<Param> params,
                           CommandConfirmation confirmation, long cooldown,
                           Map<String, CooldownHandle.Stamp> cooldowns) {

        CooldownHandle cooldownHandle(CommandSender sender, long duration) {
            return new CooldownHandle(this.cooldowns,
                sender instanceof Entity entity ? entity.getUniqueId().toString() : sender.getName(), duration);
        }

        boolean permitted(CommandSender sender) {
            return this.permission == null || sender.hasPermission(this.permission);
        }

        Param paramAt(int index) {
            List<Param> positionals = this.params.stream().filter(Param::positional).toList();
            if (index < positionals.size()) {
                return positionals.get(index);
            }
            Param last = positionals.isEmpty() ? null : positionals.getLast();
            return last != null && last.greedy ? last : null;
        }

        /**
         * The flags an argument names ({@code --name}, or {@code -abc} for shorthands), or null if it is a value.
         */
        List<Param> flags(String arg) {
            if (arg.startsWith("--") && arg.length() > 2) {
                String name = arg.substring(2).toLowerCase(Locale.ROOT);
                return this.params.stream().filter(param -> name.equals(param.flag)).findFirst().map(List::of).orElse(null);
            }
            if (!arg.startsWith("-") || arg.length() < 2) {
                return null;
            }
            List<Param> matched = new ArrayList<>();
            for (char shorthand : arg.substring(1).toCharArray()) {
                Param param = this.params.stream()
                    .filter(candidate -> candidate.flag != null && candidate.shorthand == shorthand)
                    .findFirst().orElse(null);
                if (param == null) {
                    return null; // not ours, e.g. a negative number
                }
                matched.add(param);
            }
            return matched;
        }

        Parsed parse(String[] args) {
            List<String> positionals = new ArrayList<>();
            Map<Param, String> flags = new HashMap<>();
            for (int i = 0; i < args.length; i++) {
                List<Param> matched = this.flags(args[i]);
                if (matched == null) {
                    positionals.add(args[i]);
                    continue;
                }
                for (Param param : matched) {
                    if (param.isSwitch) {
                        flags.put(param, "true");
                        continue;
                    }
                    if (++i >= args.length) {
                        return new Parsed(positionals, flags, param);
                    }
                    String value = args[i];
                    if (value.startsWith("\"")) {
                        StringBuilder quoted = new StringBuilder(value.substring(1));
                        while (!quoted.toString().endsWith("\"") && i + 1 < args.length) {
                            quoted.append(' ').append(args[++i]);
                        }
                        value = quoted.toString().endsWith("\"") ? quoted.substring(0, quoted.length() - 1) : quoted.toString();
                    }
                    flags.put(param, value);
                }
            }
            return new Parsed(positionals, flags, null);
        }
    }

    private final class Root extends org.bukkit.command.Command {

        private final JavaPlugin plugin;
        private final Node node = new Node();

        Root(JavaPlugin plugin, String label) {
            super(label);
            this.plugin = plugin;
        }

        @Override
        public boolean execute(@NotNull CommandSender sender, @NotNull String label, @NotNull String @NotNull [] args) {
            Node node = this.node;
            int i = 0;
            while (i < args.length && node.children.containsKey(args[i].toLowerCase(Locale.ROOT))) {
                node = node.children.get(args[i++].toLowerCase(Locale.ROOT));
            }
            String path = String.join(" ", "/" + label, String.join(" ", Arrays.copyOf(args, i))).trim();
            try {
                if (node.handler == null) {
                    throw new CommandException("Usage: " + path + " <" + String.join("|", node.visibleChildren(sender)) + ">");
                }
                this.invoke(sender, path, node.handler, Arrays.copyOfRange(args, i, args.length));
            } catch (CommandException e) {
                sender.sendMessage(Component.text(e.getMessage(), NamedTextColor.RED));
            }
            return true;
        }

        private void invoke(CommandSender sender, String path, Handler handler, String[] args) {
            if (!handler.permitted(sender)) {
                throw new CommandException("You don't have permission to use this command.");
            }
            Object[] values = new Object[handler.method.getParameterCount()];
            int offset = 0;
            if (handler.senderType == CommandActor.class) {
                values[offset++] = new CommandActor(sender);
            } else if (handler.senderType != null) {
                if (!handler.senderType.isInstance(sender)) {
                    throw new CommandException(handler.senderType == Player.class
                        ? "Only players can use this command." : "You can't use this command.");
                }
                values[offset++] = sender;
            }

            String usage = "Usage: " + path + handler.params.stream().filter(param -> !param.handle).map(param -> " " + param).reduce("", String::concat);
            Parsed parsed = handler.parse(args);
            if (parsed.pending != null) {
                throw new CommandException("Missing value for --" + parsed.pending.flag + ". " + usage);
            }
            List<String> positionals = parsed.positionals;
            int arg = 0;
            for (Param param : handler.params) {
                String input;
                if (param.handle) {
                    values[offset++] = handler.cooldownHandle(sender, param.cooldown);
                    continue;
                }
                if (param.isSwitch) {
                    values[offset++] = parsed.flags.containsKey(param);
                    continue;
                }
                if (!param.positional() && parsed.flags.containsKey(param)) {
                    input = parsed.flags.get(param);
                } else if (param.positional() && arg < positionals.size()) {
                    input = param.greedy ? String.join(" ", positionals.subList(arg, positionals.size())) : positionals.get(arg);
                    arg = param.greedy ? positionals.size() : arg + 1;
                } else if (param.def != null) {
                    input = param.def;
                } else if (param.optional) {
                    offset++;
                    continue;
                } else {
                    throw new CommandException(usage);
                }
                values[offset++] = CommandService.this.type(param.type).parse(sender, input);
            }
            if (arg < positionals.size()) {
                throw new CommandException(usage);
            }

            CooldownHandle cooldown = handler.cooldownHandle(sender, handler.cooldown);
            if (handler.cooldown > 0) {
                cooldown.requireNotOnCooldown();
            }
            if (handler.confirmation != null && !this.confirmed(sender, path, handler.confirmation)) {
                throw new CommandException(handler.confirmation.message());
            }

            try {
                handler.method.invoke(handler.instance, values);
                if (handler.cooldown > 0) {
                    cooldown.cooldown();
                }
            } catch (InvocationTargetException e) {
                if (e.getCause() instanceof CommandException commandException) {
                    throw commandException;
                }
                this.plugin.getLogger().log(Level.SEVERE, "Failed to execute " + path, e.getCause());
                throw new CommandException("An internal error occurred while executing this command.");
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }

        private boolean confirmed(CommandSender sender, String path, CommandConfirmation confirmation) {
            String key = sender.getName() + ':' + path;
            if (CommandService.this.pendingConfirmations.remove(key)) {
                return true;
            }
            CommandService.this.pendingConfirmations.add(key);
            Schedulers.getAsyncScheduler().runLater(() -> {
                if (CommandService.this.pendingConfirmations.remove(key) && !confirmation.expireMessage().isEmpty()) {
                    sender.sendMessage(Component.text(confirmation.expireMessage(), NamedTextColor.RED));
                }
            }, Math.max(1L, confirmation.duration() / 50L));
            return false;
        }

        @Override
        public @NotNull List<String> tabComplete(@NotNull CommandSender sender, @NotNull String alias, @NotNull String @NotNull [] args) {
            Node node = this.node;
            int i = 0;
            while (i < args.length - 1 && node.children.containsKey(args[i].toLowerCase(Locale.ROOT))) {
                node = node.children.get(args[i++].toLowerCase(Locale.ROOT));
            }
            List<String> suggestions = new ArrayList<>();
            if (i == args.length - 1) {
                suggestions.addAll(node.visibleChildren(sender));
            }
            String last = args[args.length - 1].toLowerCase(Locale.ROOT);
            if (node.handler != null && node.handler.permitted(sender)) {
                Parsed parsed = node.handler.parse(Arrays.copyOfRange(args, i, args.length - 1));
                Param param = parsed.pending != null ? parsed.pending
                    : last.startsWith("-") ? null : node.handler.paramAt(parsed.positionals.size());
                if (parsed.pending == null && last.startsWith("-")) {
                    for (Param flag : node.handler.params) {
                        if (flag.flag != null && !parsed.flags.containsKey(flag)) {
                            suggestions.add(last.startsWith("--") ? "--" + flag.flag : "-" + flag.shorthand);
                        }
                    }
                }
                if (param != null) {
                    suggestions.addAll(param.suggestions != null ? param.suggestions
                        : CommandService.this.type(param.type).suggest(sender));
                }
            }
            return suggestions.stream().filter(suggestion -> suggestion.toLowerCase(Locale.ROOT).startsWith(last)).toList();
        }
    }
}
