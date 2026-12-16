package org.hanayori.aster.util.cuboid;

import com.google.common.base.Preconditions;
import lombok.Getter;
import lombok.ToString;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.hanayori.aster.collection.PlayerList;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A box of blocks in one world, both corners inclusive. Stores the world by name, so it stays valid while the
 * world is unloaded; methods that need the world return {@code null} or nothing then.
 */
@Getter
@ToString
public class Cuboid implements Cloneable {

    /**
     * The name of the world.
     *
     * @return the name of the world
     */
    protected String worldName;
    /**
     * The smallest x, inclusive.
     *
     * @return the smallest x, inclusive
     */
    protected int x1;
    /**
     * The smallest y, inclusive.
     *
     * @return the smallest y, inclusive
     */
    protected int y1;
    /**
     * The smallest z, inclusive.
     *
     * @return the smallest z, inclusive
     */
    protected int z1;
    /**
     * The largest x, inclusive.
     *
     * @return the largest x, inclusive
     */
    protected int x2;
    /**
     * The largest y, inclusive.
     *
     * @return the largest y, inclusive
     */
    protected int y2;
    /**
     * The largest z, inclusive.
     *
     * @return the largest z, inclusive
     */
    protected int z2;

    /**
     * Creates the cuboid between the blocks of two locations, in any order.
     *
     * @param first  one corner
     * @param second the opposite corner
     * @throws IllegalArgumentException if the locations are in different worlds
     */
    public Cuboid(@NotNull Location first, @NotNull Location second) {
        Preconditions.checkArgument(first.getWorld().equals(second.getWorld()), "Locations must be on the same world");

        this.worldName = first.getWorld().getName();
        this.x1 = Math.min(first.getBlockX(), second.getBlockX());
        this.y1 = Math.min(first.getBlockY(), second.getBlockY());
        this.z1 = Math.min(first.getBlockZ(), second.getBlockZ());
        this.x2 = Math.max(first.getBlockX(), second.getBlockX());
        this.y2 = Math.max(first.getBlockY(), second.getBlockY());
        this.z2 = Math.max(first.getBlockZ(), second.getBlockZ());
    }

    /**
     * Creates the cuboid between two corners, in any order.
     *
     * @param worldName the world name
     * @param x1        the x of one corner
     * @param y1        the y of one corner
     * @param z1        the z of one corner
     * @param x2        the x of the opposite corner
     * @param y2        the y of the opposite corner
     * @param z2        the z of the opposite corner
     */
    public Cuboid(@NotNull String worldName, int x1, int y1, int z1, int x2, int y2, int z2) {
        this.worldName = worldName;
        this.x1 = Math.min(x1, x2);
        this.y1 = Math.min(y1, y2);
        this.z1 = Math.min(z1, z2);
        this.x2 = Math.max(x1, x2);
        this.y2 = Math.max(y1, y2);
        this.z2 = Math.max(z1, z2);
    }

    /**
     * Creates the cuboid between two corners, in any order.
     *
     * @param world the world
     * @param x1    the x of one corner
     * @param y1    the y of one corner
     * @param z1    the z of one corner
     * @param x2    the x of the opposite corner
     * @param y2    the y of the opposite corner
     * @param z2    the z of the opposite corner
     */
    public Cuboid(@NotNull World world, int x1, int y1, int z1, int x2, int y2, int z2) {
        this(world.getName(), x1, y1, z1, x2, y2, z2);
    }

    /**
     * Copies a cuboid.
     *
     * @param cuboid the cuboid to copy
     */
    public Cuboid(@NotNull Cuboid cuboid) {
        this(cuboid.worldName, cuboid.x1, cuboid.y1, cuboid.z1, cuboid.x2, cuboid.y2, cuboid.z2);
    }

    /**
     * @return the exact center of the box, or {@code null} if the world isn't loaded
     */
    public Location getCenter() {
        World world = getWorld();
        if (world == null) {
            return null;
        }

        return new Location(world, (this.x1 + this.x2 + 1) / 2.0D, (this.y1 + this.y2 + 1) / 2.0D, (this.z1 + this.z2 + 1) / 2.0D);
    }

    /**
     * @return the players whose block is inside, empty if the world isn't loaded
     */
    public PlayerList getPlayers() {
        PlayerList players = new PlayerList();
        World world = getWorld();
        if (world == null) {
            return players;
        }

        for (Player player : world.getPlayers()) {
            Location loc = player.getLocation();
            if (this.contains(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ())) {
                players.add(player);
            }
        }
        return players;
    }

    /**
     * @return the world, or {@code null} if it isn't loaded
     */
    public @Nullable World getWorld() {
        return this.worldName != null ? Bukkit.getWorld(this.worldName) : null;
    }

    /**
     * @return the number of blocks along x
     */
    public int getSizeX() {
        return (this.x2 - this.x1) + 1;
    }

    /**
     * @return the number of blocks along y
     */
    public int getSizeY() {
        return (this.y2 - this.y1) + 1;
    }

    /**
     * @return the number of blocks along z
     */
    public int getSizeZ() {
        return (this.z2 - this.z1) + 1;
    }

    /**
     * @return the number of blocks inside
     */
    public int getVolume() {
        return getSizeX() * getSizeY() * getSizeZ();
    }

    /**
     * @return the number of blocks along x, same as {@link #getSizeX()}
     */
    public int getWidth() {
        return getSizeX();
    }

    /**
     * @return the number of blocks along y, same as {@link #getSizeY()}
     */
    public int getHeight() {
        return getSizeY();
    }

    /**
     * @return the number of blocks along z, same as {@link #getSizeZ()}
     */
    public int getLength() {
        return getSizeZ();
    }

    /**
     * Checks for overlap, not full containment: true if the two boxes share at least one block.
     *
     * @param cuboid the other cuboid, or {@code null}
     * @return {@code true} if they are in the same world and overlap
     */
    public boolean contains(@Nullable Cuboid cuboid) {
        if (cuboid == null || !Objects.equals(this.worldName, cuboid.worldName)) {
            return false;
        }
        return this.x1 <= cuboid.x2 && this.x2 >= cuboid.x1
            && this.y1 <= cuboid.y2 && this.y2 >= cuboid.y1
            && this.z1 <= cuboid.z2 && this.z2 >= cuboid.z1;
    }

    /**
     * @param entity the entity, or {@code null}
     * @return {@code true} if the entity's block is inside
     */
    public boolean contains(@Nullable Entity entity) {
        if (entity == null || !Objects.equals(this.worldName, entity.getWorld().getName())) {
            return false;
        }
        Location loc = entity.getLocation();
        return contains(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
    }

    /**
     * @param block the block, or {@code null}
     * @return {@code true} if the block is inside
     */
    public boolean contains(@Nullable Block block) {
        if (block == null || !Objects.equals(this.worldName, block.getWorld().getName())) {
            return false;
        }
        return contains(block.getX(), block.getY(), block.getZ());
    }

    /**
     * @param location the location, or {@code null}
     * @return {@code true} if the location's block is inside
     */
    public boolean contains(@Nullable Location location) {
        if (location == null || location.getWorld() == null || !Objects.equals(this.worldName, location.getWorld().getName())) {
            return false;
        }
        return contains(location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }

    /**
     * Checks a column, ignoring height.
     *
     * @param world the world, or {@code null}
     * @param x     the block x
     * @param z     the block z
     * @return {@code true} if the column is inside
     */
    public boolean contains(@Nullable World world, int x, int z) {
        if (world == null || !Objects.equals(this.worldName, world.getName())) {
            return false;
        }
        return (x >= this.x1) && (x <= this.x2) && (z >= this.z1) && (z <= this.z2);
    }

    /**
     * Checks a block, ignoring the world.
     *
     * @param x the block x
     * @param y the block y
     * @param z the block z
     * @return {@code true} if the block is inside
     */
    public boolean contains(int x, int y, int z) {
        return (x >= this.x1) && (x <= this.x2) && (y >= this.y1) && (y <= this.y2) && (z >= this.z1) && (z <= this.z2);
    }

    /**
     * @return the corner with the smallest coordinates, or {@code null} if the world isn't loaded
     */
    public Location getMinimumPoint() {
        World world = getWorld();
        return world != null ? new Location(world, this.x1, this.y1, this.z1) : null;
    }

    /**
     * @return the corner with the largest coordinates, or {@code null} if the world isn't loaded
     */
    public Location getMaximumPoint() {
        World world = getWorld();
        return world != null ? new Location(world, this.x2, this.y2, this.z2) : null;
    }

    /**
     * Gets every chunk the box touches, loading any that aren't loaded.
     *
     * @return the chunks, empty if the world isn't loaded
     */
    public List<Chunk> getChunks() {
        World world = getWorld();
        if (world == null) return Collections.emptyList();

        int minChunkX = this.x1 >> 4;
        int maxChunkX = this.x2 >> 4;
        int minChunkZ = this.z1 >> 4;
        int maxChunkZ = this.z2 >> 4;

        int capacity = (maxChunkX - minChunkX + 1) * (maxChunkZ - minChunkZ + 1);
        List<Chunk> result = new ArrayList<>(capacity);

        for (int cx = minChunkX; cx <= maxChunkX; cx++) {
            for (int cz = minChunkZ; cz <= maxChunkZ; cz++) {
                result.add(world.getChunkAt(cx, cz));
            }
        }
        return result;
    }

    /**
     * @return a copy of this cuboid
     */
    @Override
    public Cuboid clone() {
        try {
            return (Cuboid) super.clone();
        } catch (CloneNotSupportedException e) {
            return new Cuboid(this);
        }
    }
}
