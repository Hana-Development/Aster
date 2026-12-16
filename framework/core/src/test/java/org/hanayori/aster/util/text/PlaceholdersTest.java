package org.hanayori.aster.util.text;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlaceholdersTest {

    @Test
    void apply() {
        Map<String, String> values = Map.of("player", "<red>Steve", "red", "x");
        assertEquals("Hi <red>Steve!", Placeholders.apply("Hi <player>!", values));
        assertEquals("<gold>Hi \\<player> x", Placeholders.apply("<gold>Hi \\<player> <red>", values));
        assertEquals("no tags", Placeholders.apply("no tags", values));
        assertEquals("<player", Placeholders.apply("<player", values));
    }
}
