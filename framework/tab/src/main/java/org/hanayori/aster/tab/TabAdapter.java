package org.hanayori.aster.tab;

import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;

public abstract class TabAdapter {

    public abstract List<String> header(Player player);

    public abstract List<String> footer(Player player);

    /**
     * The player's own entry in everyone's player list, or {@code null} to keep the default name.
     */
    public String listName(Player player) {
        return null;
    }

    /**
     * Higher values sort first in the player list. Players with equal order sort by name.
     */
    public int listOrder(Player player) {
        return 0;
    }

    /**
     * Fake entries added to this viewer's player list, in slot order. Return an empty list for none.
     */
    public List<TabEntry> entries(Player viewer) {
        return List.of();
    }

    /**
     * Whether {@code target} appears in {@code viewer}'s player list. Hidden players stay visible in the
     * world; only their list entry is removed. Called for every online pair each update, so keep it cheap.
     */
    public boolean showInList(Player viewer, Player target) {
        return true;
    }

    /**
     * A fixed layout replacing the whole player list, or {@code null} for the normal list. Slots fill each
     * column top to bottom (20 rows), then the next column, up to 4 columns (80 slots); {@code null} slots are
     * blank. The list is padded to whole columns. In grid mode every real player is hidden from the list and
     * {@link #entries}, {@link #showInList} and each entry's order are ignored.
     */
    public List<TabEntry> grid(Player viewer) {
        return null;
    }

    public boolean shouldDisplay(Player player) {
        return true;
    }

    /**
     * Each {@code <key>} in the text is replaced with its value before parsing, so the value may contain
     * MiniMessage tags. Escape untrusted values with {@code MiniMessage.miniMessage().escapeTags(value)}.
     * PlaceholderAPI {@code %placeholders%} are resolved afterwards when it is installed; their legacy
     * colour codes are kept.
     */
    public Map<String, String> placeholders(Player player) {
        return Map.of("player", player.getName());
    }
}
