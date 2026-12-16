package org.hanayori.aster.scoreboard;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScoreboardAdapterTest {

    @Test
    void defaults() {
        ScoreboardAdapter adapter = new ScoreboardAdapter() {
            public String title(Player player) { return "t"; }
            public List<String> lines(Player player) { return List.of(); }
        };
        assertNull(adapter.shadow(null));
        assertTrue(adapter.shouldDisplay(null));
    }
}
