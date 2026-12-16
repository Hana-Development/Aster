package org.hanayori.aster.util;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.UtilityClass;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Tells which way a player has to turn to face a location.
 */
@UtilityClass
public class DirectionUtil {

    /**
     * Compares where the player looks with where the target is, ignoring height.
     *
     * @param player         the player
     * @param targetLocation the location to point at
     * @return {@link Direction#UP} if the target is within 45° ahead, {@link Direction#DOWN} if within 45° behind,
     * otherwise {@link Direction#LEFT} or {@link Direction#RIGHT}
     */
    public Direction getDirection(final Player player, final Location targetLocation) {
        Vector playerDirection = player.getEyeLocation().getDirection().setY(0).normalize();
        Vector toTarget = targetLocation.toVector().subtract(player.getLocation().toVector()).setY(0).normalize();

        double angle = Math.toDegrees(playerDirection.angle(toTarget));
        double crossY = playerDirection.crossProduct(toTarget).getY();

        if (angle <= 45.0) {
            return Direction.UP;
        } else if (angle >= 135.0) {
            return Direction.DOWN;
        } else {
            return (crossY > 0) ? Direction.RIGHT : Direction.LEFT;
        }
    }

    /**
     * A relative direction with an arrow symbol for display.
     */
    @Getter
    @RequiredArgsConstructor
    public enum Direction {
        DOWN("↓"),
        UP("↑"),
        RIGHT("→"),
        LEFT("←");

        private final String symbol;
    }
}
