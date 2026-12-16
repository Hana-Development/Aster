package org.hanayori.aster.menu;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public abstract class Menu {

    private MenuView config;

    /**
     * Sets the menu's {@link MenuView#title(String) title}, {@link MenuView#rows(int) rows} or
     * {@link MenuView#type(org.bukkit.event.inventory.InventoryType) type}, {@link MenuView#layout(String...) layout}
     * and cancelOn options, called once before the first open. {@code view} has no player. Without it, the menu is an
     * untitled 3 row chest.
     */
    public void onInit(@NotNull MenuView view) {
    }

    /**
     * Changes what {@link #onInit(MenuView)} set for {@code player}, like {@code view.title(player.getName())},
     * called each time the menu is opened, before its inventory exists.
     */
    public void onOpen(@NotNull MenuView view, @NotNull Player player) {
    }

    /**
     * Fills {@code view} for {@code player}, called each time the menu is opened, after
     * {@link #onOpen(MenuView, Player)}. Every menu must override it.
     */
    public void render(@NotNull MenuView view, @NotNull Player player) {
    }

    /**
     * Called when a player closes the menu, including by opening another inventory.
     */
    public void onClose(@NotNull Player player) {
    }

    /**
     * Opens a new view of the menu for {@code player}. On Folia, call it on the player's thread.
     */
    public @NotNull MenuView open(@NotNull Player player) {
        this.checkRender();
        if (this.config == null) {
            MenuView config = new MenuView(this);
            this.onInit(config);
            this.config = config;
        }
        MenuView view = new MenuView(this.config, player);
        this.onOpen(view, player);
        view.create();
        this.render(view, player);
        player.openInventory(view.getInventory());
        return view;
    }

    /**
     * @throws IllegalStateException if the menu doesn't override {@link #render(MenuView, Player)}
     */
    void checkRender() {
        try {
            if (this.getClass().getMethod("render", MenuView.class, Player.class).getDeclaringClass() == Menu.class) {
                throw new IllegalStateException(this.getClass().getName() + " does not override render(MenuView, Player)");
            }
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }
}
