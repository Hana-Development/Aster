package org.hanayori.aster.tab;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TabEntryTest {

    @Test
    void withTextKeepsTheRest() {
        TabEntry entry = new TabEntry("a", 3, 50, "skin", "sig").withText("b");
        assertEquals(new TabEntry("b", 3, 50, "skin", "sig"), entry);
        assertEquals(new TabEntry("x", 2, 0, null, null), TabEntry.of("x", 2));
        assertNotNull(TabEntry.BLANK.skinValue());
    }
}
