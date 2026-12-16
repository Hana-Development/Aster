package org.hanayori.aster.menu;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.hanayori.aster.util.text.TextUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

public final class MenuView implements InventoryHolder {

    private final Menu menu;
    private final @Nullable Player player;
    private String title = "";
    private InventoryType type = InventoryType.CHEST;
    private int size = InventoryType.CHEST.getDefaultSize();
    private final Map<Integer, Button> slots = new HashMap<>();
    private final Map<Character, Button> keys = new HashMap<>();
    private final List<Button> pageButtons = new ArrayList<>();
    private Button[] rendered;
    private char[] layout;
    private String[] layoutRows = new String[0];
    private boolean cancelOnClick;
    private boolean cancelOnPickup;
    private boolean cancelOnDrop;
    private boolean cancelOnDrag;
    private char pageKey;
    private int page;
    private @Nullable ItemStack fill;
    private Inventory inventory;

    MenuView(Menu menu) {
        this.menu = menu;
        this.player = null;
    }

    MenuView(MenuView config, @NotNull Player player) {
        this.menu = config.menu;
        this.player = player;
        this.title = config.title;
        this.type = config.type;
        this.size = config.size;
        this.layoutRows = config.layoutRows;
        this.cancelOnClick = config.cancelOnClick;
        this.cancelOnPickup = config.cancelOnPickup;
        this.cancelOnDrop = config.cancelOnDrop;
        this.cancelOnDrag = config.cancelOnDrag;
    }

    public @NotNull Menu menu() {
        return this.menu;
    }

    /**
     * @throws IllegalStateException in {@code onInit}, which runs once for every player
     */
    public @NotNull Player player() {
        if (this.player == null) {
            throw new IllegalStateException("onInit has no player, use onOpen");
        }
        return this.player;
    }

    /**
     * @param title MiniMessage title, empty by default
     */
    public MenuView title(@NotNull String title) {
        this.checkInit();
        this.title = title;
        return this;
    }

    /**
     * Makes the menu a chest of {@code rows} rows, 1 to 6; a 3 row chest is the default.
     */
    public MenuView rows(int rows) {
        this.checkInit();
        if (rows < 1 || rows > 6) {
            throw new IllegalArgumentException("rows must be 1 to 6, got " + rows);
        }
        this.type = InventoryType.CHEST;
        this.size = rows * 9;
        return this;
    }

    /**
     * Makes the menu any inventory a plugin can create, like a hopper or a dispenser.
     */
    public MenuView type(@NotNull InventoryType type) {
        this.checkInit();
        if (!type.isCreatable()) {
            throw new IllegalArgumentException(type + " inventories can't be created");
        }
        this.type = type;
        this.size = type.getDefaultSize();
        return this;
    }

    /**
     * Cancels clicks on the menu's slots, and shift-clicks moving items into it. Buttons still run.
     */
    public MenuView cancelOnClick() {
        this.checkInit();
        this.cancelOnClick = true;
        return this;
    }

    /**
     * Cancels taking items out of the menu.
     */
    public MenuView cancelOnPickup() {
        this.checkInit();
        this.cancelOnPickup = true;
        return this;
    }

    /**
     * Cancels dropping items while the menu is open.
     */
    public MenuView cancelOnDrop() {
        this.checkInit();
        this.cancelOnDrop = true;
        return this;
    }

    /**
     * Cancels dragging items over the menu's slots.
     */
    public MenuView cancelOnDrag() {
        this.checkInit();
        this.cancelOnDrag = true;
        return this;
    }

    /**
     * Same as {@link #cancelOnClick()}, {@link #cancelOnPickup()}, {@link #cancelOnDrop()} and
     * {@link #cancelOnDrag()} together: the menu's items can't be moved at all.
     */
    public MenuView cancelAllInteractions() {
        return this.cancelOnClick().cancelOnPickup().cancelOnDrop().cancelOnDrag();
    }

    public MenuView set(int slot, @Nullable ItemStack item) {
        return this.set(slot, new Button(item, null));
    }

    public MenuView set(int slot, @Nullable ItemStack item, @NotNull Consumer<Click> onClick) {
        return this.set(slot, new Button(item, onClick));
    }

    /**
     * Puts {@code button} in {@code slot}, over anything the layout puts there; {@code null} clears it.
     */
    public MenuView set(int slot, @Nullable Button button) {
        Objects.checkIndex(slot, this.size);
        if (button == null) {
            this.slots.remove(slot);
        } else {
            this.slots.put(slot, button);
        }
        return this.render();
    }

    /**
     * Draws the menu with one character per slot, a row per string, each as wide as the inventory: 9 for chests,
     * barrels and shulker boxes, 5 for hoppers, 3 for dispensers, droppers and crafters, every slot in one row for
     * the rest. Fill characters with {@link #set(char, Button)} and {@link #pages(char, List)}; unassigned ones, like
     * spaces, stay empty. Call it in {@code onInit}, {@code onOpen} or {@code render}.
     */
    public MenuView layout(@NotNull String... rows) {
        this.layoutRows = rows;
        if (this.inventory == null) {
            return this;
        }
        this.applyLayout();
        return this.render();
    }

    private void applyLayout() {
        String[] rows = this.layoutRows;
        int columns = switch (this.type) {
            case CHEST, BARREL, ENDER_CHEST, SHULKER_BOX -> 9;
            case HOPPER -> 5;
            case DISPENSER, DROPPER, CRAFTER -> 3;
            default -> this.size;
        };
        if (rows.length > this.size / columns) {
            throw new IllegalArgumentException("layout has " + rows.length + " rows, the menu " + this.size / columns);
        }
        for (String row : rows) {
            if (row.length() != columns) {
                throw new IllegalArgumentException("layout row \"" + row + "\" is not " + columns + " characters");
            }
        }
        Arrays.fill(this.layout, (char) 0);
        for (int slot = 0; slot < rows.length * columns; slot++) {
            this.layout[slot] = rows[slot / columns].charAt(slot % columns);
        }
    }

    public MenuView set(char key, @Nullable ItemStack item) {
        return this.set(key, new Button(item, null));
    }

    public MenuView set(char key, @Nullable ItemStack item, @NotNull Consumer<Click> onClick) {
        return this.set(key, new Button(item, onClick));
    }

    /**
     * Puts {@code button} in every layout slot marked {@code key}.
     */
    public MenuView set(char key, @NotNull Button button) {
        this.keys.put(key, button);
        return this.render();
    }

    /**
     * Spreads {@code buttons} over the layout slots marked {@code key}, a page at a time. Bind arrows to
     * {@link #previousPage()} and {@link #nextPage()} to move between pages.
     */
    public MenuView pages(char key, @NotNull List<Button> buttons) {
        this.pageKey = key;
        this.pageButtons.clear();
        this.pageButtons.addAll(buttons);
        this.page = Math.min(this.page, this.pageCount() - 1);
        return this.render();
    }

    /**
     * Puts {@code item} in every slot left empty.
     */
    public MenuView fill(@Nullable ItemStack item) {
        this.fill = item;
        return this.render();
    }

    public int page() {
        return this.page;
    }

    public int pageCount() {
        int perPage = this.pageSlots().size();
        return perPage == 0 ? 1 : Math.max(1, (this.pageButtons.size() + perPage - 1) / perPage);
    }

    public boolean hasNextPage() {
        return this.page + 1 < this.pageCount();
    }

    public boolean hasPreviousPage() {
        return this.page > 0;
    }

    /**
     * Shows page {@code page}, clamped to the existing pages.
     */
    public MenuView page(int page) {
        this.page = Math.clamp(page, 0, this.pageCount() - 1);
        return this.render();
    }

    public MenuView nextPage() {
        return this.page(this.page + 1);
    }

    public MenuView previousPage() {
        return this.page(this.page - 1);
    }

    @Override
    public @NotNull Inventory getInventory() {
        this.checkCreated();
        return this.inventory;
    }

    void create() {
        this.rendered = new Button[this.size];
        this.layout = new char[this.size];
        this.applyLayout();
        this.inventory = this.type == InventoryType.CHEST
            ? Bukkit.createInventory(this, this.size, TextUtil.colorize(this.title))
            : Bukkit.createInventory(this, this.type, TextUtil.colorize(this.title));
    }

    boolean cancelsClick() {
        return this.cancelOnClick;
    }

    boolean cancelsPickup() {
        return this.cancelOnPickup;
    }

    boolean cancelsDrop() {
        return this.cancelOnDrop;
    }

    boolean cancelsDrag() {
        return this.cancelOnDrag;
    }

    private void checkInit() {
        if (this.inventory != null) {
            throw new IllegalStateException("set the title, rows, type and cancelOn options in onInit or onOpen");
        }
    }

    private void checkCreated() {
        if (this.inventory == null) {
            throw new IllegalStateException("fill the menu in render, not onInit");
        }
    }

    void click(InventoryClickEvent event) {
        Button button = this.rendered[event.getSlot()];
        if (button != null && button.onClick() != null) {
            button.onClick().accept(new Click(this.player(), event.getClick(), this, event));
        }
    }

    private List<Integer> pageSlots() {
        this.checkCreated();
        List<Integer> result = new ArrayList<>();
        if (this.pageKey == 0) {
            return result;
        }
        for (int slot = 0; slot < this.size; slot++) {
            if (this.layout[slot] == this.pageKey) {
                result.add(slot);
            }
        }
        return result;
    }

    private MenuView render() {
        this.checkCreated();
        Button[] buttons = new Button[this.size];
        for (int slot = 0; slot < this.size; slot++) {
            buttons[slot] = this.keys.get(this.layout[slot]);
        }

        List<Integer> pageSlots = this.pageSlots();
        int start = this.page * pageSlots.size();
        for (int i = 0; i < pageSlots.size(); i++) {
            buttons[pageSlots.get(i)] = start + i < this.pageButtons.size() ? this.pageButtons.get(start + i) : null;
        }

        this.slots.forEach((slot, button) -> buttons[slot] = button);
        for (int slot = 0; slot < this.size; slot++) {
            if (this.fill != null && (buttons[slot] == null || buttons[slot].item() == null)) {
                buttons[slot] = new Button(this.fill, null);
            }
        }

        this.rendered = buttons;
        for (int slot = 0; slot < this.size; slot++) {
            this.inventory.setItem(slot, buttons[slot] == null ? null : buttons[slot].item());
        }
        return this;
    }

    /**
     * @param event the click event, cancelled if the menu {@link #cancelOnClick() cancels clicks}
     */
    public record Click(@NotNull Player player, @NotNull ClickType type, @NotNull MenuView view,
                        @NotNull InventoryClickEvent event) {
    }
}
