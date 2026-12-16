package org.hanayori.aster.menu;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.hanayori.aster.component.ComponentContainer;
import org.hanayori.aster.component.ComponentProcessor;
import org.hanayori.aster.component.PostDestroy;
import org.hanayori.aster.component.Service;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class MenuService implements Listener, ComponentProcessor {

    private static final Set<InventoryAction> PICKUPS = EnumSet.of(InventoryAction.PICKUP_ALL, InventoryAction.PICKUP_HALF,
        InventoryAction.PICKUP_ONE, InventoryAction.PICKUP_SOME, InventoryAction.MOVE_TO_OTHER_INVENTORY,
        InventoryAction.HOTBAR_SWAP, InventoryAction.SWAP_WITH_CURSOR, InventoryAction.CLONE_STACK,
        InventoryAction.DROP_ALL_SLOT, InventoryAction.DROP_ONE_SLOT);
    private static final Set<InventoryAction> DROPS = EnumSet.of(InventoryAction.DROP_ALL_CURSOR,
        InventoryAction.DROP_ONE_CURSOR, InventoryAction.DROP_ALL_SLOT, InventoryAction.DROP_ONE_SLOT);

    private final Map<Class<?>, Menu> menus = new ConcurrentHashMap<>();

    @Override
    public void process(ComponentContainer container, Object component) {
        if (component instanceof Menu menu) {
            this.menus.put(menu.getClass(), menu);
        }
    }

    @Override
    public void destroy(ComponentContainer container, Object component) {
        if (component instanceof Menu menu) {
            this.menus.remove(menu.getClass(), menu);
        }
    }

    /**
     * @return the {@code @Service} menu of class {@code type}
     * @throws IllegalArgumentException if there is none
     * @throws IllegalStateException    if it doesn't override {@link Menu#render(MenuView, org.bukkit.entity.Player)}
     */
    public <T extends Menu> @NotNull T getMenu(@NotNull Class<T> type) {
        Menu menu = this.menus.get(type);
        if (menu == null) {
            throw new IllegalArgumentException("No menu " + type.getName() + ", is it @Service?");
        }
        menu.checkRender();
        return type.cast(menu);
    }

    @PostDestroy
    public void onPostDestroy() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof MenuView) {
                player.closeInventory();
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof MenuView view)) {
            return;
        }

        boolean top = event.getClickedInventory() == event.getView().getTopInventory();
        InventoryAction action = event.getAction();
        if (view.cancelsClick() && (top || action == InventoryAction.MOVE_TO_OTHER_INVENTORY)
            || view.cancelsPickup() && (top && PICKUPS.contains(action) || action == InventoryAction.COLLECT_TO_CURSOR)
            || view.cancelsDrop() && DROPS.contains(action)) {
            event.setCancelled(true);
        }

        if (top) {
            view.click(event);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInventoryDrag(InventoryDragEvent event) {
        int size = event.getView().getTopInventory().getSize();
        if (event.getView().getTopInventory().getHolder(false) instanceof MenuView view && view.cancelsDrag()
            && event.getRawSlots().stream().anyMatch(slot -> slot < size)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder(false) instanceof MenuView view && event.getPlayer() instanceof Player player) {
            view.menu().onClose(player);
        }
    }
}
