package org.hanayori.aster.locale;

import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class LocaleServiceTest {

    @Test
    void parseLocale() {
        assertEquals(Locale.US, LocaleService.parseLocale("en_US"));
        assertEquals(Locale.of("th"), LocaleService.parseLocale("th"));
    }

    @Test
    void localesWithoutServiceFails() {
        assertThrows(IllegalStateException.class, Locales::getDefaultLocale);
    }
}
