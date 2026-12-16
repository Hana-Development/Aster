package org.hanayori.aster.util.position;

import com.google.common.base.Preconditions;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * A location stored by world name, so it stays valid while the world is unloaded. Serializes to and from
 * {@code world;x;y;z;yaw;pitch} with {@link #toString()} and {@link #fromString(String)}.
 *
 * @param worldName the world name
 * @param x         the x coordinate
 * @param y         the y coordinate
 * @param z         the z coordinate
 * @param yaw       the yaw in degrees
 * @param pitch     the pitch in degrees
 */
public record Position(@NotNull String worldName, double x, double y, double z, float yaw, float pitch) {

    /**
     * Creates a position.
     *
     * @throws NullPointerException if {@code worldName} is {@code null}
     */
    public Position {
        Preconditions.checkNotNull(worldName, "worldName cannot be null");
    }

    /**
     * @param worldName the world name
     * @param x         the x coordinate
     * @param y         the y coordinate
     * @param z         the z coordinate
     * @param yaw       the yaw in degrees
     * @param pitch     the pitch in degrees
     * @return the position
     */
    public static Position of(String worldName, double x, double y, double z, float yaw, float pitch) {
        return new Position(worldName, x, y, z, yaw, pitch);
    }

    /**
     * @param worldName the world name
     * @param x         the x coordinate
     * @param y         the y coordinate
     * @param z         the z coordinate
     * @return the position, with zero yaw and pitch
     */
    public static Position of(String worldName, double x, double y, double z) {
        return new Position(worldName, x, y, z, 0.0f, 0.0f);
    }

    /**
     * @param world the world
     * @param x     the x coordinate
     * @param y     the y coordinate
     * @param z     the z coordinate
     * @param yaw   the yaw in degrees
     * @param pitch the pitch in degrees
     * @return the position
     * @throws NullPointerException if {@code world} is {@code null}
     */
    public static Position of(World world, double x, double y, double z, float yaw, float pitch) {
        Preconditions.checkNotNull(world, "world cannot be null");
        return new Position(world.getName(), x, y, z, yaw, pitch);
    }

    /**
     * @param world the world
     * @param x     the x coordinate
     * @param y     the y coordinate
     * @param z     the z coordinate
     * @return the position, with zero yaw and pitch
     * @throws NullPointerException if {@code world} is {@code null}
     */
    public static Position of(World world, double x, double y, double z) {
        return of(world, x, y, z, 0.0f, 0.0f);
    }

    /**
     * @param location the location
     * @return the position of the location, rotation included
     * @throws NullPointerException if {@code location} or its world is {@code null}
     */
    public static Position of(Location location) {
        Preconditions.checkNotNull(location, "location cannot be null");
        World world = Preconditions.checkNotNull(location.getWorld(), "location world cannot be null");
        return new Position(
            world.getName(),
            location.getX(),
            location.getY(),
            location.getZ(),
            location.getYaw(),
            location.getPitch()
        );
    }

    /**
     * @param entity the entity
     * @return the entity's current position, rotation included
     * @throws NullPointerException if {@code entity} is {@code null}
     */
    public static Position of(Entity entity) {
        Preconditions.checkNotNull(entity, "entity cannot be null");
        return of(entity.getLocation());
    }

    /**
     * Parses the format written by {@link #toString()}.
     *
     * @param data the text, {@code world;x;y;z;yaw;pitch}
     * @return the position
     * @throws IllegalArgumentException if {@code data} is empty, has fewer than 6 parts, or a number is malformed
     */
    public static Position fromString(String data) {
        Preconditions.checkArgument(data != null && !data.isEmpty(), "Serialized position string cannot be null or empty.");

        String[] parts = data.split(";");
        Preconditions.checkArgument(parts.length >= 6, "Invalid serialized position format. Expected 6 tokens, got: %s", parts.length);

        return new Position(
            parts[0],
            Double.parseDouble(parts[1]),
            Double.parseDouble(parts[2]),
            Double.parseDouble(parts[3]),
            Float.parseFloat(parts[4]),
            Float.parseFloat(parts[5])
        );
    }

    /**
     * @return the world, or empty if it isn't loaded
     */
    public Optional<World> getWorld() {
        return Optional.ofNullable(Bukkit.getWorld(worldName));
    }

    /**
     * @return the location, or empty if the world isn't loaded
     */
    public Optional<Location> toLocation() {
        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return Optional.empty();
        }
        return Optional.of(new Location(world, x, y, z, yaw, pitch));
    }

    /**
     * @return the location
     * @throws IllegalStateException if the world isn't loaded
     */
    public Location toLocationOrThrow() {
        World world = Bukkit.getWorld(worldName);
        Preconditions.checkState(world != null, "World with Name %s is not currently loaded.", worldName);
        return new Location(world, x, y, z, yaw, pitch);
    }

    /**
     * @return the position for display, numbers to one decimal, e.g. {@code world, 1.5, 64.0, -3.0, 90.0, 0.0}
     */
    public String toReadable() {
        return String.format("%s, %.1f, %.1f, %.1f, %.1f, %.1f", worldName, x, y, z, yaw, pitch);
    }

    @Override
    public boolean equals(@Nullable Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof Position(
            String otherWorldName, double ox, double oy, double oz, float oyaw, float opitch
        ))) {
            return false;
        }

        return this.worldName.equals(otherWorldName)
            && Double.doubleToLongBits(this.x) == Double.doubleToLongBits(ox)
            && Double.doubleToLongBits(this.y) == Double.doubleToLongBits(oy)
            && Double.doubleToLongBits(this.z) == Double.doubleToLongBits(oz)
            && Float.floatToIntBits(this.yaw) == Float.floatToIntBits(oyaw)
            && Float.floatToIntBits(this.pitch) == Float.floatToIntBits(opitch);
    }

    @Override
    public int hashCode() {
        int result = worldName.hashCode();
        result = 31 * result + Double.hashCode(x);
        result = 31 * result + Double.hashCode(y);
        result = 31 * result + Double.hashCode(z);
        result = 31 * result + Float.hashCode(yaw);
        result = 31 * result + Float.hashCode(pitch);
        return result;
    }

    /**
     * @return the position as {@code world;x;y;z;yaw;pitch}, readable by {@link #fromString(String)}
     */
    @Override
    public @NotNull String toString() {
        return worldName + ";" + x + ";" + y + ";" + z + ";" + yaw + ";" + pitch;
    }
}
