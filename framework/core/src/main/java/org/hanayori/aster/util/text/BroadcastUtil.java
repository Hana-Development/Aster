package org.hanayori.aster.util.text;

import lombok.experimental.UtilityClass;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.Player;
import org.hanayori.aster.collection.PlayerList;
import org.hanayori.aster.util.BukkitUtil;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.Collection;

/**
 * Sends messages, sounds, action bars, boss bars and titles to many receivers at once. Overloads
 * without a receiver target the whole server.
 */
@UtilityClass
public class BroadcastUtil {

    /**
     * Sends a chat message to everyone online.
     *
     * @param component the message
     */
    public void message(@NonNull Component component) {
        Bukkit.getServer().broadcast(component);
    }

    /**
     * Sends a chat message to everyone online, parsing {@code text} as MiniMessage.
     *
     * @param text the MiniMessage text
     */
    public void message(@NonNull String text) {
        message(TextUtil.colorize(text));
    }

    /**
     * Sends a chat message to {@code audience}.
     *
     * @param audience  the receiver
     * @param component the message
     */
    public void message(@NonNull Audience audience, @NonNull Component component) {
        audience.sendMessage(component);
    }

    /**
     * Sends a chat message to {@code audience}, parsing {@code text} as MiniMessage.
     *
     * @param audience the receiver
     * @param text     the MiniMessage text
     */
    public void message(@NonNull Audience audience, @NonNull String text) {
        message(audience, TextUtil.colorize(text));
    }

    /**
     * Sends a chat message to every player in {@code players}.
     *
     * @param players   the receivers
     * @param component the message
     */
    public void message(@NonNull PlayerList players, @NonNull Component component) {
        players.forEach(player -> player.sendMessage(component));
    }

    /**
     * Sends a chat message to every player in {@code players}, parsing {@code text} as MiniMessage.
     *
     * @param players the receivers
     * @param text    the MiniMessage text
     */
    public void message(@NonNull PlayerList players, @NonNull String text) {
        message(players, TextUtil.colorize(text));
    }

    /**
     * Sends a chat message to every audience in {@code audiences}.
     *
     * @param audiences the receivers
     * @param component the message
     */
    public void message(@NonNull Collection<? extends Audience> audiences, @NonNull Component component) {
        Audience.audience(audiences).sendMessage(component);
    }

    /**
     * Sends a chat message to every audience in {@code audiences}, parsing {@code text} as MiniMessage.
     *
     * @param audiences the receivers
     * @param text      the MiniMessage text
     */
    public void message(@NonNull Collection<? extends Audience> audiences, @NonNull String text) {
        message(audiences, TextUtil.colorize(text));
    }

    /**
     * Plays a sound to everyone online.
     *
     * @param sound the sound, played at normal volume and pitch
     */
    public void sound(org.bukkit.Sound sound) {
        sound(Bukkit.getServer(), sound);
    }

    /**
     * Plays a sound to {@code audience}.
     *
     * @param audience the receiver
     * @param sound    the sound, played at normal volume and pitch
     */
    public void sound(@NonNull Audience audience, org.bukkit.Sound sound) {
        NamespacedKey namespacedKey = Registry.SOUNDS.getKey(sound);
        if (namespacedKey != null) {
            audience.playSound(Sound.sound(Key.key(namespacedKey.getKey()), Sound.Source.NEUTRAL, 1F, 1F));
        }
    }

    /**
     * Plays a sound to every player in {@code players}.
     *
     * @param players the receivers
     * @param sound   the sound, played at normal volume and pitch
     */
    public void sound(@NonNull PlayerList players, org.bukkit.Sound sound) {
        sound(players.toList(), sound);
    }

    /**
     * Plays a sound to every audience in {@code audiences}.
     *
     * @param audiences the receivers
     * @param sound     the sound, played at normal volume and pitch
     */
    public void sound(@NonNull Collection<? extends Audience> audiences, org.bukkit.Sound sound) {
        sound(Audience.audience(audiences), sound);
    }

    /**
     * Sends an action bar to everyone online.
     *
     * @param component the message
     */
    public void actionBar(@NonNull Component component) {
        actionBar(Bukkit.getServer(), component);
    }

    /**
     * Sends an action bar to everyone online, parsing {@code text} as MiniMessage.
     *
     * @param text the MiniMessage text
     */
    public void actionBar(@NonNull String text) {
        actionBar(TextUtil.colorize(text));
    }

    /**
     * Sends an action bar to {@code audience}.
     *
     * @param audience  the receiver
     * @param component the message
     */
    public void actionBar(@NonNull Audience audience, @NonNull Component component) {
        audience.sendActionBar(component);
    }

    /**
     * Sends an action bar to {@code audience}, parsing {@code text} as MiniMessage.
     *
     * @param audience the receiver
     * @param text     the MiniMessage text
     */
    public void actionBar(@NonNull Audience audience, @NonNull String text) {
        actionBar(audience, TextUtil.colorize(text));
    }

    /**
     * Sends an action bar to every player in {@code players}.
     *
     * @param players   the receivers
     * @param component the message
     */
    public void actionBar(@NonNull PlayerList players, @NonNull Component component) {
        actionBar(players.toList(), component);
    }

    /**
     * Sends an action bar to every player in {@code players}, parsing {@code text} as MiniMessage.
     *
     * @param players the receivers
     * @param text    the MiniMessage text
     */
    public void actionBar(@NonNull PlayerList players, @NonNull String text) {
        actionBar(players.toList(), TextUtil.colorize(text));
    }

    /**
     * Sends an action bar to every audience in {@code audiences}.
     *
     * @param audiences the receivers
     * @param component the message
     */
    public void actionBar(@NonNull Collection<? extends Audience> audiences, @NonNull Component component) {
        actionBar(Audience.audience(audiences), component);
    }

    /**
     * Sends an action bar to every audience in {@code audiences}, parsing {@code text} as MiniMessage.
     *
     * @param audiences the receivers
     * @param text      the MiniMessage text
     */
    public void actionBar(@NonNull Collection<? extends Audience> audiences, @NonNull String text) {
        actionBar(audiences, TextUtil.colorize(text));
    }

    /**
     * Shows a boss bar to everyone online.
     *
     * @param bar the boss bar
     */
    public void showBossBar(@NonNull BossBar bar) {
        showBossBar(Bukkit.getServer(), bar);
    }

    /**
     * Shows a boss bar to {@code audience}.
     *
     * @param audience the receiver
     * @param bar      the boss bar
     */
    public void showBossBar(@NonNull Audience audience, @NonNull BossBar bar) {
        audience.showBossBar(bar);
    }

    /**
     * Shows a boss bar to every player in {@code players}.
     *
     * @param players the receivers
     * @param bar     the boss bar
     */
    public void showBossBar(@NonNull PlayerList players, @NonNull BossBar bar) {
        showBossBar(players.toList(), bar);
    }

    /**
     * Shows a boss bar to every audience in {@code audiences}.
     *
     * @param audiences the receivers
     * @param bar       the boss bar
     */
    public void showBossBar(@NonNull Collection<? extends Audience> audiences, @NonNull BossBar bar) {
        showBossBar(Audience.audience(audiences), bar);
    }

    /**
     * Hides a boss bar from everyone online.
     *
     * @param bar the boss bar
     */
    public void hideBossBar(@NonNull BossBar bar) {
        hideBossBar(Bukkit.getServer(), bar);
    }

    /**
     * Hides a boss bar from {@code audience}.
     *
     * @param audience the receiver
     * @param bar      the boss bar
     */
    public void hideBossBar(@NonNull Audience audience, @NonNull BossBar bar) {
        audience.hideBossBar(bar);
    }

    /**
     * Hides a boss bar from every player in {@code players}.
     *
     * @param players the receivers
     * @param bar     the boss bar
     */
    public void hideBossBar(@NonNull PlayerList players, @NonNull BossBar bar) {
        hideBossBar(players.toList(), bar);
    }

    /**
     * Hides a boss bar from every audience in {@code audiences}.
     *
     * @param audiences the receivers
     * @param bar       the boss bar
     */
    public void hideBossBar(@NonNull Collection<? extends Audience> audiences, @NonNull BossBar bar) {
        hideBossBar(Audience.audience(audiences), bar);
    }

    /**
     * Shows a MiniMessage title with no fade to everyone online.
     *
     * @param title    the title, or {@code null} for none
     * @param subTitle the subtitle, or {@code null} for none
     * @param duration how long it stays, in seconds
     */
    public void title(@Nullable String title, @Nullable String subTitle, int duration) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            BukkitUtil.sendTitle(player, title, subTitle, duration);
        }
    }

    /**
     * Shows a MiniMessage title with no fade to every player in {@code players}.
     *
     * @param players  the receivers
     * @param title    the title, or {@code null} for none
     * @param subTitle the subtitle, or {@code null} for none
     * @param duration how long it stays, in seconds
     */
    public void title(@NonNull PlayerList players, @Nullable String title, @Nullable String subTitle, int duration) {
        title(players.toList(), title, subTitle, duration);
    }

    /**
     * Shows a MiniMessage title with no fade to every player in {@code players}.
     *
     * @param players  the receivers
     * @param title    the title, or {@code null} for none
     * @param subTitle the subtitle, or {@code null} for none
     * @param duration how long it stays, in seconds
     */
    public void title(@NonNull Collection<? extends Player> players, @Nullable String title, @Nullable String subTitle, int duration) {
        for (Player player : players) {
            BukkitUtil.sendTitle(player, title, subTitle, duration);
        }
    }
}
