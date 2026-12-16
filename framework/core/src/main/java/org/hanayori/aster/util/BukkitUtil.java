package org.hanayori.aster.util;

import lombok.experimental.UtilityClass;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.hanayori.aster.util.text.TextUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Small helpers for sending player UI and toggling player visibility.
 */
@UtilityClass
public class BukkitUtil {

    /**
     * Sends a MiniMessage action bar. Does nothing if {@code message} is {@code null}.
     *
     * @param player  the receiver
     * @param message the MiniMessage text
     */
    public void sendActionBar(@NotNull Player player, @Nullable String message) {
        if (message != null) {
            player.sendActionBar(TextUtil.colorize(message));
        }
    }

    /**
     * Shows a MiniMessage title with no fade in or out.
     *
     * @param player   the receiver
     * @param title    the title, or {@code null} for none
     * @param subTitle the subtitle, or {@code null} for none
     * @param duration how long it stays, in seconds
     */
    public void sendTitle(@NotNull Player player, @Nullable String title, @Nullable String subTitle, int duration) {
        player.showTitle(Title.title(TextUtil.colorize(title), TextUtil.colorize(subTitle), 0, duration * 20, 0));
    }

    /**
     * Builds a bar of {@code ■} characters, the completed share in one color and the rest in another.
     *
     * @param current           the progress so far
     * @param max               the progress when full; treated as 1 when not positive
     * @param totalBars         the number of characters in the bar
     * @param completedColor    the color of the completed part
     * @param notCompletedColor the color of the remaining part
     * @return the bar as MiniMessage text
     */
    public String getProgressBar(int current, int max, int totalBars, @NotNull TextColor completedColor, @NotNull TextColor notCompletedColor) {
        if (max <= 0) {
            max = 1;
        }

        float percent = (float) current / max;
        int progressBars = Math.round(totalBars * percent);
        int leftOver = totalBars - progressBars;

        return TextUtil.colorTag(completedColor) + "■".repeat(progressBars) + TextUtil.colorTag(notCompletedColor) + "■".repeat(leftOver);
    }

    /**
     * Hides every online player from every other online player.
     *
     * @param plugin the plugin owning the hide
     */
    public void hidePlayers(JavaPlugin plugin) {
        Bukkit.getOnlinePlayers().forEach(player -> {
            Bukkit.getOnlinePlayers().forEach(other -> {
                player.hidePlayer(plugin, other);
            });
        });
    }

    /**
     * Shows every online player to every other online player again.
     *
     * @param plugin the plugin that hid them
     */
    public void showPlayers(JavaPlugin plugin) {
        Bukkit.getOnlinePlayers().forEach(player -> {
            Bukkit.getOnlinePlayers().forEach(other -> {
                player.showPlayer(plugin, other);
            });
        });
    }
}
