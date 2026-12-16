package org.hanayori.aster.locale;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.translation.Argument;
import net.kyori.adventure.translation.GlobalTranslator;
import net.kyori.adventure.translation.Translator;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;
import org.hanayori.aster.component.PostDestroy;
import org.hanayori.aster.component.PostInit;
import org.hanayori.aster.component.Service;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Picks each player's locale and renders translations from every {@link LocaleBundle}. Lookup order: the
 * locale, its language ({@code en} for {@code en_GB}), then the bundle's default locale; a missing key stays a
 * translatable component showing the key.
 */
@Service
public class LocaleService implements Listener {

    // stored with the player's data on this server, so it survives rejoining and restarts
    private static final NamespacedKey LOCALE_KEY = new NamespacedKey("aster", "locale");

    private final Set<LocaleBundle> bundles = ConcurrentHashMap.newKeySet();
    // cache of online players' stored overrides: getLocale runs on every render, also off the main thread
    private final Map<UUID, Locale> overrides = new ConcurrentHashMap<>();

    /**
     * @param name {@code en_US} or {@code en}
     */
    public static @NotNull Locale parseLocale(@NotNull String name) {
        Locale locale = Translator.parseLocale(name);
        if (locale == null) {
            throw new IllegalArgumentException("Invalid locale '" + name + "'");
        }
        return locale;
    }

    /**
     * {@code en_US}, used for the console.
     */
    public @NotNull Locale getDefaultLocale() {
        return Locale.US;
    }

    /**
     * Re-reads every registered {@link LocaleBundle}.
     */
    public void reload() {
        List.copyOf(this.bundles).forEach(LocaleBundle::load);
    }

    public @NotNull Locale getLocale(@NotNull CommandSender sender) {
        if (!(sender instanceof Player player)) {
            return this.getDefaultLocale();
        }
        Locale override = this.overrides.get(player.getUniqueId());
        return override != null ? override : player.locale();
    }

    /**
     * Uses {@code locale} for {@code player} instead of their client language until {@link #resetLocale}, kept
     * across rejoins and restarts.
     * Only applies to text rendered by this service; Paper renders plain translatable components in the client language.
     */
    public void setLocale(@NotNull Player player, @NotNull Locale locale) {
        this.overrides.put(player.getUniqueId(), locale);
        player.getPersistentDataContainer().set(LOCALE_KEY, PersistentDataType.STRING, locale.toString());
    }

    /**
     * @param name {@code en_US} or {@code en}
     */
    public void setLocale(@NotNull Player player, @NotNull String name) {
        this.setLocale(player, parseLocale(name));
    }

    public void resetLocale(@NotNull Player player) {
        this.overrides.remove(player.getUniqueId());
        player.getPersistentDataContainer().remove(LOCALE_KEY);
    }

    /**
     * Renders {@code key} in the sender's locale. Use this rather than {@code Component.translatable} for text sent
     * through packets (holograms, name tags, scoreboards), which Paper does not translate.
     */
    public @NotNull Component translate(@NotNull CommandSender sender, @NotNull String key, @NotNull TagResolver... resolvers) {
        return render(key, this.getLocale(sender), resolvers);
    }

    /**
     * Renders each line of a YAML list, for lore and scoreboards.
     */
    public @NotNull List<Component> translateLines(@NotNull CommandSender sender, @NotNull String key, @NotNull TagResolver... resolvers) {
        Locale locale = this.getLocale(sender);
        List<Component> lines = new ArrayList<>();
        for (int i = 0; ; i++) {
            String line = key + "." + i;
            Component rendered = render(line, locale, resolvers);
            if (rendered instanceof TranslatableComponent translatable && translatable.key().equals(line)) {
                return lines;
            }
            lines.add(rendered);
        }
    }

    public void send(@NotNull CommandSender sender, @NotNull String key, @NotNull TagResolver... resolvers) {
        sender.sendMessage(this.translate(sender, key, resolvers));
    }

    @PostInit
    public void onPostInit() {
        Locales.service = this;
        // players already online after a reload
        Bukkit.getOnlinePlayers().forEach(this::loadOverride);
    }

    @PostDestroy
    public void onPostDestroy() {
        Locales.service = null;
    }

    void register(LocaleBundle bundle) {
        this.bundles.add(bundle);
    }

    void unregister(LocaleBundle bundle) {
        this.bundles.remove(bundle);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        this.loadOverride(event.getPlayer());
    }

    private void loadOverride(Player player) {
        String stored = player.getPersistentDataContainer().get(LOCALE_KEY, PersistentDataType.STRING);
        Locale locale = stored == null ? null : Translator.parseLocale(stored);
        if (locale != null) {
            this.overrides.put(player.getUniqueId(), locale);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        this.overrides.remove(event.getPlayer().getUniqueId());
    }

    private static Component render(String key, Locale locale, TagResolver... resolvers) {
        return GlobalTranslator.render(Component.translatable(key, Argument.tagResolver(resolvers)), locale);
    }
}
