package org.hanayori.aster.nametag;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

@Getter
@RequiredArgsConstructor
public abstract class NameTagAdapter {

    private final String name;
    private final int weight;

    /**
     * @param player the player looking at the name tag
     * @param target the player wearing it
     * @return the name tag, or {@code null} to let the next adapter decide
     */
    public abstract @Nullable NameTag fetch(Player player, Player target);

    /**
     * @param player the player looking at the line
     * @param target the player wearing it
     * @return the line under {@code target}'s name, or {@code null} to let the next adapter decide
     */
    public abstract @Nullable BelowName fetchBelowName(Player player, Player target);
}
