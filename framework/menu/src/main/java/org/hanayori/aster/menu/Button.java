package org.hanayori.aster.menu;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.hanayori.aster.item.ItemBuilder;
import org.hanayori.aster.schedule.Schedulers;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

public record Button(@Nullable ItemStack item, @Nullable Consumer<MenuView.Click> onClick) {

    public static Button of(@Nullable ItemStack item, @NotNull Consumer<MenuView.Click> onClick) {
        return new Button(item, onClick);
    }

    /**
     * A button that does nothing on click.
     */
    public static Button of(@Nullable ItemStack item) {
        return new Button(item, null);
    }

    /**
     * A {@code material} item with no tooltip that does nothing on click, to fill empty slots and borders.
     */
    public static Button filled(@NotNull Material material) {
        return of(ItemBuilder.of(material).hideTooltip(true).build());
    }

    /**
     * A gray stained glass pane {@link #filled(Material) filler}.
     */
    public static Button filled() {
        return filled(Material.GRAY_STAINED_GLASS_PANE);
    }

    /**
     * Moves the view to the next page on click.
     */
    public static Button nextPage(@Nullable ItemStack item) {
        return of(item, click -> click.view().nextPage());
    }

    /**
     * Moves the view to the previous page on click.
     */
    public static Button previousPage(@Nullable ItemStack item) {
        return of(item, click -> click.view().previousPage());
    }

    /**
     * Closes the menu on click, a tick later as Bukkit can't close an inventory during its click event.
     */
    public static Button close(@Nullable ItemStack item) {
        return of(item, click -> Schedulers.getEntityScheduler(click.player()).run(click.player()::closeInventory));
    }
}
