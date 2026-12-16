package org.hanayori.aster.util;

import lombok.experimental.UtilityClass;
import org.bukkit.GameMode;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.hanayori.aster.schedule.Schedulers;
import org.jetbrains.annotations.NotNull;

/**
 * Common player state operations.
 */
@UtilityClass
public class PlayerUtil {

    /**
     * Resets the player and sets them to survival. See {@link #reset(Player, GameMode)}.
     *
     * @param player the player
     */
    public void reset(Player player) {
        reset(player, GameMode.SURVIVAL);
    }

    /**
     * Restores the player to a fresh state: 20 max health, healed, full hunger, no experience, empty inventory and
     * armor, no potion effects.
     *
     * @param player   the player
     * @param gameMode the game mode to set
     */
    public void reset(Player player, GameMode gameMode) {
        getAttribute(player, Attribute.MAX_HEALTH).setBaseValue(20);
        heal(player);
        player.setFoodLevel(20);
        player.setExp(0.0f);
        player.setTotalExperience(0);
        player.setLevel(0);
        player.getInventory().clear();
        player.getInventory().setArmorContents(new ItemStack[4]);
        player.setGameMode(gameMode);
        player.getActivePotionEffects().stream().map(PotionEffect::getType).forEach(player::removePotionEffect);
        updateInventory(player);
    }

    /**
     * Sets the player to max health and clears fire and fall distance.
     *
     * @param player the player
     */
    public void heal(Player player) {
        player.setFireTicks(0);
        player.setFallDistance(0);
        player.setHealth(getAttribute(player, Attribute.MAX_HEALTH).getBaseValue());
    }

    /**
     * @param player    the player
     * @param attribute the attribute
     * @return the player's instance of the attribute
     * @throws NullPointerException if the player doesn't have the attribute
     */
    public @NotNull AttributeInstance getAttribute(Player player, Attribute attribute) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            throw new NullPointerException("Cannot get an attribute " + attribute.translationKey() + " from " + player.getName());
        }

        return instance;
    }

    /**
     * Resends the player's inventory to the client on the player's scheduler, safe to call from any thread.
     *
     * @param player the player
     */
    public void updateInventory(Player player) {
        Schedulers.getEntityScheduler(player).run(player::updateInventory);
    }
}
