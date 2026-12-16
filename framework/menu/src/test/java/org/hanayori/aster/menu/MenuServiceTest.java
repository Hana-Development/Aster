package org.hanayori.aster.menu;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.hanayori.aster.test.AsterTest;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class MenuServiceTest extends AsterTest {

    static class ShopMenu extends Menu {
        final List<String> events = new ArrayList<>();

        @Override
        public void onInit(@NotNull MenuView view) {
            view.title("Shop").rows(3).cancelOnClick().layout(
                "#########",
                "#xxxxxxx#",
                "#<#####>#");
        }

        @Override
        public void render(@NotNull MenuView view, @NotNull Player player) {
            view.set('#', Button.filled());
            view.set('<', Button.previousPage(new ItemStack(Material.ARROW)));
            view.set('>', Button.nextPage(new ItemStack(Material.ARROW)));
            view.pages('x', IntStream.range(0, 10)
                .mapToObj(i -> Button.of(new ItemStack(Material.DIAMOND, i + 1), click -> this.events.add("bought " + (i + 1))))
                .toList());
        }

        @Override
        public void onClose(@NotNull Player player) {
            this.events.add("closed");
        }
    }

    private MenuService service;
    private ShopMenu menu;

    @BeforeEach
    void setUp() {
        this.service = new MenuService();
        this.menu = new ShopMenu();
        this.service.process(null, this.menu);
    }

    private InventoryClickEvent click(Player player, int slot) {
        InventoryView view = player.getOpenInventory();
        InventoryClickEvent event = new InventoryClickEvent(view, InventoryType.SlotType.CONTAINER, slot, ClickType.LEFT, InventoryAction.PICKUP_ALL);
        this.service.onInventoryClick(event);
        return event;
    }

    @Test
    void getMenuFindsRegisteredMenus() {
        assertSame(this.menu, this.service.getMenu(ShopMenu.class));
        this.service.destroy(null, this.menu);
        assertThrows(IllegalArgumentException.class, () -> this.service.getMenu(ShopMenu.class));
    }

    @Test
    void layoutAndPagesFillTheInventory() {
        PlayerMock player = this.server.addPlayer();
        MenuView view = this.menu.open(player);

        assertSame(view, player.getOpenInventory().getTopInventory().getHolder(false));
        assertEquals(27, view.getInventory().getSize());
        assertEquals(Material.GRAY_STAINED_GLASS_PANE, view.getInventory().getItem(0).getType());
        assertEquals(1, view.getInventory().getItem(10).getAmount());
        assertEquals(2, view.pageCount());

        view.nextPage();
        assertEquals(8, view.getInventory().getItem(10).getAmount());
        assertNull(view.getInventory().getItem(13));
    }

    @Test
    void clicksRunButtonsAndAreCancelled() {
        PlayerMock player = this.server.addPlayer();
        MenuView view = this.menu.open(player);

        InventoryClickEvent event = this.click(player, 11);
        assertTrue(event.isCancelled());
        assertEquals(List.of("bought 2"), this.menu.events);

        this.click(player, 25);
        assertEquals(1, view.page());
        this.click(player, 10);
        assertEquals(List.of("bought 2", "bought 8"), this.menu.events);
    }

    @Test
    void closingCallsOnClose() {
        PlayerMock player = this.server.addPlayer();
        this.menu.open(player);
        this.service.onInventoryClose(new InventoryCloseEvent(player.getOpenInventory()));
        assertEquals(List.of("closed"), this.menu.events);
    }

    @Test
    void shutdownClosesOpenMenus() {
        PlayerMock player = this.server.addPlayer();
        this.menu.open(player);
        this.service.onPostDestroy();
        org.bukkit.inventory.Inventory top = player.getOpenInventory().getTopInventory();
        assertFalse(top != null && top.getHolder(false) instanceof MenuView);
    }
}
