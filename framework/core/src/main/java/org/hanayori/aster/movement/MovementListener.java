package org.hanayori.aster.movement;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public interface MovementListener {

    default void onMove(@NotNull Player player, @NotNull Location from, @NotNull Location to) {

    }

    default void onHeadRotate(@NotNull Player player, @NotNull Location from, @NotNull Location to) {

    }

}
