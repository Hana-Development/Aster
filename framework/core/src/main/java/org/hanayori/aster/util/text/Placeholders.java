package org.hanayori.aster.util.text;

import lombok.experimental.UtilityClass;
import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.regex.Matcher;

/**
 * Fills placeholders into MiniMessage text before it is parsed.
 */
@UtilityClass
public class Placeholders {

    /**
     * Replaces {@code <key>} placeholders, then PlaceholderAPI {@code %placeholders%} when it is installed.
     *
     * @param player       the player PlaceholderAPI placeholders resolve against
     * @param text         the MiniMessage text
     * @param placeholders values for {@code <key>}; they may contain MiniMessage tags
     * @return the text with every placeholder filled in
     */
    public @NotNull String resolve(@NotNull Player player, @NotNull String text, @NotNull Map<String, String> placeholders) {
        return papi(player, apply(text, placeholders));
    }

    /**
     * Each {@code <key>} in the text is replaced with its value, in a single pass (no regex, callers run this
     * for every line every update): values are never substituted again, and escaped tags ({@code \<key>}) are
     * left alone. Escape untrusted values with {@code MiniMessage.miniMessage().escapeTags(value)}.
     *
     * @param text         the MiniMessage text
     * @param placeholders values for {@code <key>}
     * @return the text with known keys replaced
     */
    public @NotNull String apply(@NotNull String text, @NotNull Map<String, String> placeholders) {
        int open = text.indexOf('<');
        if (open < 0 || placeholders.isEmpty()) {
            return text;
        }
        StringBuilder out = null;
        int last = 0;
        while (open >= 0) {
            int close = text.indexOf('>', open + 1);
            if (close < 0) {
                break;
            }
            String value = open > 0 && text.charAt(open - 1) == '\\' ? null : placeholders.get(text.substring(open + 1, close));
            if (value != null) {
                if (out == null) {
                    out = new StringBuilder(text.length() + 16);
                }
                out.append(text, last, open).append(value);
                last = close + 1;
            }
            open = text.indexOf('<', open + 1);
        }
        return out == null ? text : out.append(text, last, text.length()).toString();
    }

    /**
     * Resolves PlaceholderAPI {@code %placeholders%} when it is installed, otherwise returns the text unchanged.
     * Legacy colour codes in the values are converted to MiniMessage.
     *
     * @param player the player the placeholders resolve against
     * @param text   the MiniMessage text
     * @return the text with PlaceholderAPI placeholders filled in
     */
    public @NotNull String papi(@NotNull Player player, @NotNull String text) {
        return text.indexOf('%') >= 0 && Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI") ? Papi.apply(player, text) : text;
    }

    /** Only loaded when PlaceholderAPI is enabled, so its classes are never touched without it. */
    private static final class Papi {

        private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character('&').hexColors().useUnusualXRepeatedCharacterHexFormat().build();

        // Each %placeholder% is resolved on its own and its legacy colours converted to MiniMessage,
        // so the surrounding MiniMessage text is never re-serialized.
        private static String apply(Player player, String text) {
            Matcher matcher = PlaceholderAPI.getPlaceholderPattern().matcher(text);
            return matcher.replaceAll(match -> {
                String value = PlaceholderAPI.setPlaceholders(player, match.group()).replace('§', '&');
                return Matcher.quoteReplacement(MiniMessage.miniMessage().serialize(LEGACY.deserialize(value)));
            });
        }
    }
}
