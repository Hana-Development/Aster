package org.hanayori.aster.tab;

import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoRemove;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoUpdate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.hanayori.aster.test.AsterTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TabServiceTest extends AsterTest {

    static class Adapter extends TabAdapter {
        List<TabEntry> entries = List.of(TabEntry.of("Staff: <player>"));
        List<TabEntry> grid;
        String hidden;

        @Override
        public List<String> header(Player player) {
            return List.of("Welcome <player>");
        }

        @Override
        public List<String> footer(Player player) {
            return List.of("play.example.net");
        }

        @Override
        public String listName(Player player) {
            return "[VIP] <player>";
        }

        @Override
        public int listOrder(Player player) {
            return 5;
        }

        @Override
        public List<TabEntry> entries(Player viewer) {
            return this.entries;
        }

        @Override
        public boolean showInList(Player viewer, Player target) {
            return !target.getName().equals(this.hidden);
        }

        @Override
        public List<TabEntry> grid(Player viewer) {
            return this.grid;
        }
    }

    private TabService service;
    private Adapter adapter;
    private PlayerMock alice;
    private PlayerMock bob;

    @BeforeEach
    void setUp() {
        this.service = new TabService();
        this.adapter = new Adapter();
        this.service.process(null, this.adapter);
        this.alice = this.server.addPlayer("Alice");
        this.bob = this.server.addPlayer("Bob");
        this.service.addPlayer(this.alice);
    }

    private static String plain(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    private List<WrapperPlayServerPlayerInfoUpdate.PlayerInfo> added() {
        return packets(this.alice, WrapperPlayServerPlayerInfoUpdate.class).stream()
            .filter(packet -> packet.getActions().contains(WrapperPlayServerPlayerInfoUpdate.Action.ADD_PLAYER))
            .flatMap(packet -> packet.getEntries().stream()).toList();
    }

    @Test
    void setsListNameAndOrder() {
        tick(20);
        assertEquals("[VIP] Alice", plain(this.alice.playerListName()));
        assertEquals(5, this.alice.getPlayerListOrder());
    }

    @Test
    void addsFakeEntriesOnceAndUpdatesChanges() {
        tick(20);
        assertEquals(List.of("Staff: Alice"), this.added().stream().map(info -> plain(info.getDisplayName())).toList());

        clearPackets();
        tick(20);
        assertTrue(packets(this.alice).isEmpty(), "unchanged entries are not resent");

        this.adapter.entries = List.of();
        tick(20);
        assertEquals(1, packets(this.alice, WrapperPlayServerPlayerInfoRemove.class).size());
    }

    @Test
    void hidesPlayersFromTheList() {
        this.adapter.hidden = "Bob";
        tick(20);
        WrapperPlayServerPlayerInfoUpdate listed = packets(this.alice, WrapperPlayServerPlayerInfoUpdate.class).stream()
            .filter(packet -> packet.getActions().contains(WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_LISTED)
                && !packet.getActions().contains(WrapperPlayServerPlayerInfoUpdate.Action.ADD_PLAYER))
            .findFirst().orElseThrow();
        assertEquals(this.bob.getUniqueId(), listed.getEntries().getFirst().getProfileId());
        assertFalse(listed.getEntries().getFirst().isListed());
    }

    @Test
    void gridPadsToWholeColumns() {
        this.adapter.grid = List.of(TabEntry.of("a"), TabEntry.of("b"));
        tick(20);
        List<WrapperPlayServerPlayerInfoUpdate.PlayerInfo> added = this.added();
        assertEquals(20, added.size());
        assertEquals("a", plain(added.getFirst().getDisplayName()));
    }
}
