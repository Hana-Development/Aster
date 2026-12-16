package org.hanayori.aster.scoreboard;

import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDisplayScoreboard;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerResetScore;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerScoreboardObjective;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateScore;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.hanayori.aster.test.AsterTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScoreboardServiceTest extends AsterTest {

    static class Adapter extends ScoreboardAdapter {
        List<String> lines = List.of("Hi <player>", "Coins: 5");
        boolean display = true;

        @Override
        public String title(Player player) {
            return "<gold>Server";
        }

        @Override
        public List<String> lines(Player player) {
            return this.lines;
        }

        @Override
        public boolean shouldDisplay(Player player) {
            return this.display;
        }
    }

    private ScoreboardService service;
    private Adapter adapter;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        this.service = new ScoreboardService();
        this.adapter = new Adapter();
        this.service.process(null, this.adapter);
        this.player = this.server.addPlayer("Alice");
        this.service.addPlayer(this.player);
    }

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    @Test
    void showsTheSidebarWithResolvedLines() {
        tick(10);
        WrapperPlayServerScoreboardObjective objective = packets(this.player, WrapperPlayServerScoreboardObjective.class).getFirst();
        assertEquals(WrapperPlayServerScoreboardObjective.ObjectiveMode.CREATE, objective.getMode());
        assertEquals("Server", plain(objective.getDisplayName()));
        assertEquals(1, packets(this.player, WrapperPlayServerDisplayScoreboard.class).size());

        List<String> lines = packets(this.player, WrapperPlayServerUpdateScore.class).stream()
            .map(score -> plain(score.getEntityDisplayName())).toList();
        assertEquals(List.of("Hi Alice", "Coins: 5"), lines);
    }

    @Test
    void onlyChangedLinesAreResent() {
        tick(10);
        clearPackets();
        this.adapter.lines = List.of("Hi <player>");
        tick(10);
        assertTrue(packets(this.player, WrapperPlayServerUpdateScore.class).isEmpty());
        assertEquals(1, packets(this.player, WrapperPlayServerResetScore.class).size());
    }

    @Test
    void hiddenWhenNoAdapterDisplaysAndRemovedOnQuit() {
        tick(10);
        clearPackets();
        this.adapter.display = false;
        tick(10);
        assertEquals(WrapperPlayServerScoreboardObjective.ObjectiveMode.REMOVE,
            packets(this.player, WrapperPlayServerScoreboardObjective.class).getFirst().getMode());

        this.service.removePlayer(this.player);
        clearPackets();
        this.adapter.display = true;
        tick(20);
        assertTrue(packets(this.player).isEmpty());
    }
}
