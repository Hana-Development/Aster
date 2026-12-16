package org.hanayori.aster.nametag;

import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerScoreboardObjective;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateScore;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerQuitEvent;
import org.hanayori.aster.glow.GlowService;
import org.hanayori.aster.test.AsterTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NameTagServiceTest extends AsterTest {

    static class Adapter extends NameTagAdapter {
        String prefix = "[A] ";
        BelowName belowName;

        Adapter() {
            super("test", 0);
        }

        @Override
        public NameTag fetch(Player player, Player target) {
            return NameTag.builder().prefix(this.prefix).color(NamedTextColor.RED).build();
        }

        @Override
        public BelowName fetchBelowName(Player player, Player target) {
            return this.belowName;
        }
    }

    private NameTagService service;
    private Adapter adapter;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        this.player = this.server.addPlayer("Alice");
        this.service = new NameTagService(new GlowService());
        this.adapter = new Adapter();
        this.service.process(null, this.adapter);
    }

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    private List<WrapperPlayServerTeams> teams(WrapperPlayServerTeams.TeamMode mode) {
        return packets(this.player, WrapperPlayServerTeams.class).stream().filter(team -> team.getTeamMode() == mode).toList();
    }

    @Test
    void ownTagIsCreatedForOnlinePlayers() {
        WrapperPlayServerTeams created = this.teams(WrapperPlayServerTeams.TeamMode.CREATE).getFirst();
        assertEquals("aster_nt_" + this.player.getEntityId(), created.getTeamName());
        assertTrue(created.getPlayers().contains("Alice"));
    }

    @Test
    void updateResendsTheAdapterTag() {
        this.service.update(this.player).join();
        WrapperPlayServerTeams.ScoreBoardTeamInfo info = this.teams(WrapperPlayServerTeams.TeamMode.UPDATE).getLast().getTeamInfo().orElseThrow();
        assertEquals("[A] ", plain(info.getPrefix()));
        assertEquals(NamedTextColor.RED, info.getColor());

        this.adapter.prefix = "[B] ";
        this.service.update(this.player, this.player).join();
        assertEquals("[B] ", plain(this.teams(WrapperPlayServerTeams.TeamMode.UPDATE).getLast().getTeamInfo().orElseThrow().getPrefix()));
    }

    @Test
    void belowNameShowsTheObjectiveAndValue() {
        this.adapter.belowName = BelowName.of("<value> coins", 7);
        this.service.update(this.player).join();
        assertEquals(WrapperPlayServerScoreboardObjective.ObjectiveMode.CREATE,
            packets(this.player, WrapperPlayServerScoreboardObjective.class).getFirst().getMode());
        WrapperPlayServerUpdateScore score = packets(this.player, WrapperPlayServerUpdateScore.class).getLast();
        assertEquals("Alice", score.getEntityName());

        this.adapter.belowName = null;
        this.service.update(this.player).join();
        assertEquals(WrapperPlayServerScoreboardObjective.ObjectiveMode.REMOVE,
            packets(this.player, WrapperPlayServerScoreboardObjective.class).getLast().getMode());
    }

    @Test
    void quitAndUnregisterStopUpdates() {
        this.service.onPlayerQuit(new PlayerQuitEvent(this.player, Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));
        clearPackets();
        this.service.update(this.player).join();
        assertTrue(this.teams(WrapperPlayServerTeams.TeamMode.UPDATE).isEmpty());

        this.service.destroy(null, this.adapter);
        assertTrue(this.service.getAdapters().isEmpty());
    }
}
