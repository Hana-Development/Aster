package org.hanayori.aster.locale;

import lombok.experimental.UtilityClass;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.translation.Argument;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 * Static access to {@link LocaleService}, for code that isn't a component.
 */
@UtilityClass
public class Locales {

    static LocaleService service;

    private LocaleService service() {
        if (service == null) {
            throw new IllegalStateException("LocaleService is not running");
        }
        return service;
    }

    public @NotNull Locale getDefaultLocale() {
        return service().getDefaultLocale();
    }

    public @NotNull Locale getLocale(@NotNull CommandSender sender) {
        return service().getLocale(sender);
    }

    public void setLocale(@NotNull Player player, @NotNull Locale locale) {
        service().setLocale(player, locale);
    }

    public void setLocale(@NotNull Player player, @NotNull String name) {
        service().setLocale(player, name);
    }

    public void resetLocale(@NotNull Player player) {
        service().resetLocale(player);
    }

    /**
     * A translatable component Paper renders in the client language when sent, see {@link LocaleService#translate}
     * for text sent through packets.
     */
    public @NotNull Component translate(@NotNull String key, @NotNull TagResolver... resolvers) {
        return Component.translatable(key, Argument.tagResolver(resolvers));
    }

    public @NotNull Component translate(@NotNull CommandSender sender, @NotNull String key, @NotNull TagResolver... resolvers) {
        return service().translate(sender, key, resolvers);
    }

    public @NotNull List<Component> translateLines(@NotNull CommandSender sender, @NotNull String key, @NotNull TagResolver... resolvers) {
        return service().translateLines(sender, key, resolvers);
    }

    public void send(@NotNull CommandSender sender, @NotNull String key, @NotNull TagResolver... resolvers) {
        service().send(sender, key, resolvers);
    }

    public void reload() {
        service().reload();
    }
}
