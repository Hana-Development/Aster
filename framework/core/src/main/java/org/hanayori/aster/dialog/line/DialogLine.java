package org.hanayori.aster.dialog.line;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

public record DialogLine(@NotNull List<String> lines, @Nullable Consumer<Player> onClick) {

    /**
     * @param lines MiniMessage text, one entry per line
     */
    public static DialogLine of(@NotNull String... lines) {
        return new DialogLine(List.of(lines), null);
    }

    /**
     * Runs {@code action} each time a player clicks this line's text.
     */
    public DialogLine onClick(@NotNull Consumer<Player> action) {
        return new DialogLine(this.lines, action);
    }
}
