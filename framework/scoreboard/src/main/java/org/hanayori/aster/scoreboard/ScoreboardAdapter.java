package org.hanayori.aster.scoreboard;

import net.kyori.adventure.text.format.ShadowColor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;

public abstract class ScoreboardAdapter {

    public abstract String title(Player player);

    public abstract List<String> lines(Player player);

    /**
     * Default shadow for the title and every line, or {@code null} for none (the sidebar has no shadow by
     * default). Text with its own {@code <shadow:color>} tag keeps that colour.
     * For example {@code ShadowColor.shadowColor(0xFF3F3F3F)} for the vanilla look.
     */
    public ShadowColor shadow(Player player) {
        return null;
    }

    public boolean shouldDisplay(Player player) {
        return true;
    }

    /**
     * Each {@code <key>} in the text is replaced with its value before parsing, so the value may contain
     * MiniMessage tags. Escape untrusted values with {@code MiniMessage.miniMessage().escapeTags(value)}.
     * PlaceholderAPI {@code %placeholders%} are resolved afterwards when it is installed.
     */
    public Map<String, String> placeholders(Player player) {
        return Map.of("player", player.getName());
    }
}
