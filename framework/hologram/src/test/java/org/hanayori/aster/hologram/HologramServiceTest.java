package org.hanayori.aster.hologram;

import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.player.User;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.World;
import org.hanayori.aster.test.AsterTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockito.Mockito;

import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

class HologramServiceTest extends AsterTest {

    private HologramService service;
    private World world;
    private PlayerMock player;
    private Hologram hologram;

    @BeforeEach
    void setUp() {
        this.service = new HologramService();
        this.world = this.server.addSimpleWorld("world");
        this.player = this.server.addPlayer("Alice");
        this.player.teleport(new Location(this.world, 0, 64, 0));
        this.hologram = Hologram.text(new Location(this.world, 5, 66, 5), "Hello <player>", "line 2");
    }

    @AfterEach
    void tearDown() {
        this.service.onPostDestroy();
    }

    // the service ticks on the async scheduler, which MockBukkit runs on real threads
    private void await(BooleanSupplier condition) {
        long deadline = System.currentTimeMillis() + 3000;
        while (!condition.getAsBoolean()) {
            assertTrue(System.currentTimeMillis() < deadline, "timed out");
            tick(5);
        }
    }

    @Test
    void spawnsForNearbyPlayersWithTheirText() {
        this.hologram.spawn();
        await(() -> !packets(this.player, WrapperPlayServerEntityMetadata.class).isEmpty());

        WrapperPlayServerSpawnEntity spawn = packets(this.player, WrapperPlayServerSpawnEntity.class).getFirst();
        assertEquals(this.hologram.getEntityId(), spawn.getEntityId());
        Component text = (Component) packets(this.player, WrapperPlayServerEntityMetadata.class).getFirst()
            .getEntityMetadata().stream().filter(data -> data.getIndex() == 23).findFirst().orElseThrow().getValue();
        assertEquals("Hello Alice\nline 2", PlainTextComponentSerializer.plainText().serialize(text));
    }

    @Test
    void hiddenWhenOutOfRangeOrNotVisible() {
        this.hologram.spawn();
        await(() -> !packets(this.player, WrapperPlayServerEntityMetadata.class).isEmpty());

        this.player.teleport(new Location(this.world, 500, 64, 500));
        await(() -> !packets(this.player, WrapperPlayServerDestroyEntities.class).isEmpty());
        assertFalse(this.hologram.isViewer(this.player));
        assertEquals(1, packets(this.player, WrapperPlayServerDestroyEntities.class).size());

        this.hologram.setVisibility(p -> false);
        this.player.teleport(new Location(this.world, 0, 64, 0));
        tick(20);
        assertFalse(this.hologram.isViewer(this.player));
    }

    @Test
    void spawnsAgainAfterARespawnPacket() {
        this.hologram.spawn();
        await(() -> packets(this.player, WrapperPlayServerSpawnEntity.class).size() == 1);

        User user = Mockito.mock(User.class);
        Mockito.when(user.getUUID()).thenReturn(this.player.getUniqueId());
        PacketSendEvent event = Mockito.mock(PacketSendEvent.class);
        Mockito.when(event.getPacketType()).thenReturn(PacketType.Play.Server.RESPAWN);
        Mockito.when(event.getUser()).thenReturn(user);
        this.service.onPacketSend(event);
        await(() -> packets(this.player, WrapperPlayServerSpawnEntity.class).size() == 2);
    }

    @Test
    void removeDestroysForViewers() {
        this.hologram.spawn();
        await(() -> !packets(this.player, WrapperPlayServerEntityMetadata.class).isEmpty());
        this.hologram.remove();
        assertFalse(this.hologram.isSpawned());
        assertTrue(this.hologram.getViewers().isEmpty());
        assertEquals(1, packets(this.player, WrapperPlayServerDestroyEntities.class).size());
    }
}
