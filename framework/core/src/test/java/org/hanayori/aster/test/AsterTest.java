package org.hanayori.aster.test;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.PacketEventsAPI;
import com.github.retrooper.packetevents.event.EventManager;
import com.github.retrooper.packetevents.manager.player.PlayerManager;
import com.github.retrooper.packetevents.manager.server.ServerManager;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.settings.PacketEventsSettings;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import io.github.retrooper.packetevents.util.SpigotReflectionUtil;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.hanayori.aster.AsterLoader;
import org.hanayori.aster.component.ComponentContainer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

/**
 * Base for service tests: a MockBukkit server with a plugin named Aster (used by
 * {@link org.hanayori.aster.schedule.Schedulers} outside a plugin classloader) and a fake PacketEvents API that
 * records sent packets instead of writing them.
 */
public abstract class AsterTest {

    protected ServerMock server;
    protected JavaPlugin plugin;
    private final Map<UUID, List<PacketWrapper<?>>> packets = new ConcurrentHashMap<>();
    private final List<MockedStatic<?>> statics = new ArrayList<>();

    @BeforeEach
    void startServer() {
        MockBukkitPatches.install();
        this.server = MockBukkit.mock();
        this.plugin = MockBukkit.createMockPlugin("Aster");
        this.installPacketEvents();

        AtomicInteger ids = new AtomicInteger(1_000_000);
        MockedStatic<SpigotReflectionUtil> reflection = Mockito.mockStatic(SpigotReflectionUtil.class, Mockito.CALLS_REAL_METHODS);
        reflection.when(SpigotReflectionUtil::generateEntityId).thenAnswer(invocation -> ids.incrementAndGet());
        this.statics.add(reflection);
    }

    @AfterEach
    void stopServer() {
        this.statics.forEach(MockedStatic::close);
        this.statics.clear();
        this.unregisterAster();
        MockBukkit.unmock();
        PacketEvents.setAPI(null);
    }

    @SuppressWarnings("unchecked")
    private void installPacketEvents() {
        PacketEventsAPI<Object> api = Mockito.mock(PacketEventsAPI.class);
        PlayerManager players = Mockito.mock(PlayerManager.class);
        ServerManager serverManager = Mockito.mock(ServerManager.class);
        EventManager events = new EventManager();

        doAnswer(invocation -> {
            Player player = invocation.getArgument(0);
            this.packets.computeIfAbsent(player.getUniqueId(), uuid -> Collections.synchronizedList(new ArrayList<>()))
                .add(invocation.getArgument(1));
            return null;
        }).when(players).sendPacket(any(), any(PacketWrapper.class));
        when(serverManager.getVersion()).thenReturn(ServerVersion.V_1_21_11);
        when(api.getPlayerManager()).thenReturn(players);
        when(api.getServerManager()).thenReturn(serverManager);
        when(api.getEventManager()).thenReturn(events);
        when(api.isInitialized()).thenReturn(true);
        when(api.getSettings()).thenReturn(new PacketEventsSettings());
        PacketEvents.setAPI(api);
    }

    /**
     * Packets sent to {@code player} so far, oldest first.
     */
    protected List<PacketWrapper<?>> packets(Player player) {
        List<PacketWrapper<?>> sent = this.packets.get(player.getUniqueId());
        return sent == null ? List.of() : List.copyOf(sent);
    }

    protected <T extends PacketWrapper<?>> List<T> packets(Player player, Class<T> type) {
        return this.packets(player).stream().filter(type::isInstance).map(type::cast).toList();
    }

    protected void clearPackets() {
        this.packets.clear();
    }

    /**
     * Makes {@link AsterLoader#getPlugin} return the test plugin for every class, on the test thread only.
     */
    protected void registerAster() {
        try {
            Constructor<ComponentContainer> constructor = ComponentContainer.class.getDeclaredConstructor(
                org.hanayori.aster.plugin.Plugin.class, ComponentContainer.class, List.class);
            constructor.setAccessible(true);
            containers().put(this.plugin, constructor.newInstance(null, null, List.of()));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        MockedStatic<JavaPlugin> providing = Mockito.mockStatic(JavaPlugin.class, Mockito.CALLS_REAL_METHODS);
        providing.when(() -> JavaPlugin.getProvidingPlugin(any())).thenReturn(this.plugin);
        this.statics.add(providing);
    }

    private void unregisterAster() {
        containers().remove(this.plugin);
    }

    @SuppressWarnings("unchecked")
    private static Map<Object, ComponentContainer> containers() {
        try {
            Field field = AsterLoader.class.getDeclaredField("containers");
            field.setAccessible(true);
            return (Map<Object, ComponentContainer>) field.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Runs {@code ticks} server ticks. Async tasks run on their own threads; wait for their results.
     */
    protected void tick(int ticks) {
        for (int i = 0; i < ticks; i++) {
            this.server.getScheduler().performOneTick();
        }
    }
}
