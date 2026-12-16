package org.hanayori.aster.nametag;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BelowNameTest {

    @Test
    void textLines() {
        assertEquals("hi", BelowName.of("hi").render(null));
        assertEquals("<gold>5 coins", BelowName.of("<gold><value> coins", 5).render(null));
    }

    @Test
    void nameTagOf() {
        NameTag tag = NameTag.of("[A] ", " !");
        assertEquals("[A] ", tag.getPrefix());
        assertNull(tag.getColor());
        assertTrue(tag.getTagResolvers().isEmpty());
    }
}
