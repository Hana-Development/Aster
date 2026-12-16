package org.hanayori.aster.util;

import lombok.experimental.UtilityClass;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.Arrays;
import java.util.List;

/**
 * World and entity helpers.
 */
@UtilityClass
public class WorldUtil {

    /**
     * Drops an item at the center of a block. Shifts {@code location} by 0.5 on each axis.
     *
     * @param location the block corner
     * @param item     the item to drop
     */
    public void dropItem(Location location, ItemStack item) {
        location.getWorld().dropItem(location.add(0.5, 0.5, 0.5), item);
    }

    /**
     * Removes every living entity, players included, except the given types.
     *
     * @param world  the world
     * @param except the types to keep
     */
    public void removeEntities(World world, EntityType... except) {
        removeEntities(world, Arrays.stream(except).toList());
    }

    /**
     * Removes every living entity, players included, except the given types.
     *
     * @param world  the world
     * @param except the types to keep
     */
    public void removeEntities(World world, List<EntityType> except) {
        world.getEntities().forEach(entity -> {
            if (entity instanceof LivingEntity && !except.contains(entity.getType())) {
                entity.remove();
            }
        });
    }

    /**
     * Creates, or loads if it exists, an empty world with no terrain or structures.
     *
     * @param name the world name
     * @return the world, or {@code null} if it could not be created
     */
    public World createVoidWorld(@NotNull String name) {
        return new WorldCreator(name)
            .generator(new VoidGenerator())
            .generateStructures(false)
            .createWorld();
    }

    /**
     * Unloads the world without saving and deletes its folder.
     *
     * @param world the world
     * @return {@code true} if it was unloaded and deleted
     */
    public boolean deleteWorld(@NotNull World world) {
        boolean unloaded = Bukkit.unloadWorld(world, false);
        if (!unloaded) {
            return false;
        }

        File worldFolder = new File(Bukkit.getWorldContainer(), world.getName());
        return FileUtil.deleteDirectory(worldFolder);
    }

    /**
     * A chunk generator that generates nothing.
     */
    public static class VoidGenerator extends ChunkGenerator {
    }
}
