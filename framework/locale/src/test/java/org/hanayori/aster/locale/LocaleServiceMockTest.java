package org.hanayori.aster.locale;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.translation.MiniMessageTranslationStore;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.translation.GlobalTranslator;
import org.bukkit.event.player.PlayerJoinEvent;
import org.hanayori.aster.test.AsterTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LocaleServiceMockTest extends AsterTest {

    private static final Locale THAI = Locale.of("th", "TH");

    private LocaleService service;
    private MiniMessageTranslationStore store;

    @BeforeEach
    void setUp() {
        this.service = new LocaleService();
        this.service.onPostInit();
        this.store = MiniMessageTranslationStore.create(Key.key("aster", "test"));
        this.store.defaultLocale(Locale.US);
        this.store.registerAll(Locale.US, Map.of("greet", "Hello <name>", "rules.0", "Be nice", "rules.1", "Have fun"));
        this.store.registerAll(THAI, Map.of("greet", "สวัสดี <name>"));
        GlobalTranslator.translator().addSource(this.store);
    }

    @AfterEach
    void tearDown() {
        GlobalTranslator.translator().removeSource(this.store);
        this.service.onPostDestroy();
    }

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    @Test
    void consoleUsesDefaultLocale() {
        assertEquals(Locale.US, this.service.getLocale(this.server.getConsoleSender()));
        assertEquals("Hello A", plain(this.service.translate(this.server.getConsoleSender(), "greet", Placeholder.parsed("name", "A"))));
    }

    @Test
    void overrideIsUsedAndSurvivesRejoin() {
        PlayerMock player = this.server.addPlayer();
        this.service.setLocale(player, "th_TH");
        assertEquals(THAI, this.service.getLocale(player));
        assertEquals("สวัสดี B", plain(this.service.translate(player, "greet", Placeholder.parsed("name", "B"))));

        LocaleService restarted = new LocaleService();
        restarted.onPlayerJoin(new PlayerJoinEvent(player, Component.empty()));
        assertEquals(THAI, restarted.getLocale(player));

        this.service.resetLocale(player);
        assertEquals(player.locale(), this.service.getLocale(player));
    }

    @Test
    void translateLinesStopsAtTheFirstMissingIndex() {
        PlayerMock player = this.server.addPlayer();
        List<String> lines = this.service.translateLines(player, "rules").stream().map(LocaleServiceMockTest::plain).toList();
        assertEquals(List.of("Be nice", "Have fun"), lines);
    }

    @Test
    void sendAndStaticAccess() {
        PlayerMock player = this.server.addPlayer();
        Locales.send(player, "greet", Placeholder.parsed("name", "C"));
        assertEquals("Hello C", plain(player.nextComponentMessage()));
        assertEquals(Locale.US, Locales.getDefaultLocale());
    }
}
