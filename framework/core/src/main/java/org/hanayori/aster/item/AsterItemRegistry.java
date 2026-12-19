package org.hanayori.aster.item;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AsterItemRegistry implements Listener {

    private final Map<String, AsterItem> itemMap = new ConcurrentHashMap<>();
    private final Map<String, AsterItem.Action> actionMap = new ConcurrentHashMap<>();

    public AsterItemRegistry(@NotNull JavaPlugin plugin) {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    public void add(@NotNull AsterItem item) {
        this.itemMap.putIfAbsent(item.getName(), item);
    }

    public void addAction(@NotNull AsterItem.Action action) {
        this.actionMap.put(action.id(), action);
    }

    public @Nullable AsterItem.Action getAction(@NotNull String id) {
        return this.actionMap.get(id);
    }

    public @Nullable AsterItem getItem(@NotNull String name) {
        return this.itemMap.get(name);
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() == null || event.getHand() == EquipmentSlot.OFF_HAND) {
            return;
        }

        ItemStack item = event.getItem();
        if (item == null) {
            return;
        }

        String tag = AsterItem.ASTER_ITEM_KEY.get(item);
        if (!AsterItem.ASTER_ITEM_KEY.has(item) || tag == null) {
            return;
        }

        AsterItem asterItem = this.itemMap.get(tag);
        if (asterItem == null) {
            return;
        }

        event.setCancelled(true);

        if (asterItem.getEvent() != null) {
            asterItem.getEvent().accept(event);
            return;
        }

        Player player = event.getPlayer();
        String execute = asterItem.getExecute();

        if (execute != null && !execute.isBlank()) {
            if (execute.startsWith("action:")) {
                String actionKey = execute.substring(7).trim();
                AsterItem.Action action = this.actionMap.get(actionKey);

                if (action == null) {
                    player.sendRichMessage("<red>Cannot find this action. Please contact an administrator if you think this is an error!");
                    return;
                }

                action.consumer().accept(player);
            } else {
                String cmd = execute.startsWith("/") ? execute.substring(1) : execute;
                player.performCommand(cmd.trim());
            }
        }
    }
}
