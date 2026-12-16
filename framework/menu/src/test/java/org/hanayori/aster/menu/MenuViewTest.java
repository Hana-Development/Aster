package org.hanayori.aster.menu;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MenuViewTest {

    static class Rendering extends Menu {
        @Override
        public void render(@NotNull MenuView view, @NotNull Player player) {
        }
    }

    @Test
    void menuMustOverrideRender() {
        assertThrows(IllegalStateException.class, () -> new Menu() {}.checkRender());
        assertDoesNotThrow(() -> new Rendering().checkRender());
    }
}
