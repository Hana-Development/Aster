package org.hanayori.aster.tab;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.player.GameMode;
import com.github.retrooper.packetevents.protocol.player.TextureProperty;
import com.github.retrooper.packetevents.protocol.player.UserProfile;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoRemove;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerPlayerInfoUpdate;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.hanayori.aster.component.ComponentContainer;
import org.hanayori.aster.component.ComponentProcessor;
import org.hanayori.aster.component.DependsOn;
import org.hanayori.aster.component.PostDestroy;
import org.hanayori.aster.component.Service;
import org.hanayori.aster.packet.PacketService;
import org.hanayori.aster.schedule.Schedulers;
import org.hanayori.aster.util.text.Placeholders;
import org.hanayori.aster.util.text.TextUtil;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Objects;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

@Service
@DependsOn(PacketService.class)
public class TabService implements Listener, ComponentProcessor {

    private static final long UPDATE_PERIOD = 20L;
    private static final int GRID_ROWS = 20;
    private static final int GRID_SLOTS = 80;

    private final Map<UUID, Tab> tabs = new ConcurrentHashMap<>();
    private final List<TabAdapter> adapters = new CopyOnWriteArrayList<>();

    @PostDestroy
    public void onPostDestroy() {
        this.tabs.keySet().forEach(this::removePlayer);
    }

    @Override
    public void process(ComponentContainer container, Object component) {
        if (component instanceof TabAdapter adapter) {
            this.adapters.add(adapter);
        }
    }

    @Override
    public void destroy(ComponentContainer container, Object component) {
        this.adapters.remove(component);
    }

    public void addPlayer(Player player) {
        this.tabs.computeIfAbsent(player.getUniqueId(), uuid -> {
            Tab tab = new Tab(player);
            tab.task = Schedulers.getEntityScheduler(player, () -> this.removePlayer(uuid)).runTimer(() -> this.update(tab), UPDATE_PERIOD, UPDATE_PERIOD);
            return tab;
        });
    }

    public void removePlayer(Player player) {
        this.removePlayer(player.getUniqueId());
    }

    private void removePlayer(UUID uuid) {
        Tab tab = this.tabs.remove(uuid);
        if (tab != null) {
            if (tab.task != null) {
                tab.task.cancel();
            }
            tab.show("", "");
            tab.list(null, 0);
            tab.entries(List.of());
            tab.hidden(Set.of());
        }
        // The server relists a player when they rejoin, so forget them; the next update hides them again.
        this.tabs.values().forEach(other -> other.forget(uuid));
    }

    private void update(Tab tab) {
        Player player = tab.player;
        TabAdapter adapter = this.adapters.stream().filter(candidate -> candidate.shouldDisplay(player)).findFirst().orElse(null);
        if (adapter == null) {
            tab.show("", "");
            tab.entries(List.of());
            tab.hidden(Set.of());
            return;
        }
        Map<String, String> placeholders = adapter.placeholders(player);
        tab.show(join(player, adapter.header(player), placeholders), join(player, adapter.footer(player), placeholders));

        String listName = adapter.listName(player);
        tab.list(listName == null ? null : resolve(player, listName, placeholders), adapter.listOrder(player));

        List<TabEntry> grid = adapter.grid(player);
        Set<UUID> hidden = new HashSet<>();
        for (Player target : Bukkit.getOnlinePlayers()) {
            // In grid mode the viewer is unlisted too, so their own entry doesn't push a slot out of place.
            if (grid != null || (target != player && !adapter.showInList(player, target))) {
                hidden.add(target.getUniqueId());
            }
        }
        tab.hidden(hidden);

        if (grid != null) {
            tab.entries(layout(player, grid, placeholders));
        } else {
            tab.entries(adapter.entries(player).stream().map(entry -> entry.withText(resolve(player, entry.text(), placeholders))).toList());
        }
    }

    // Equal order everywhere, so the client sorts by profile name, which follows the slot index.
    private static List<TabEntry> layout(Player player, List<TabEntry> grid, Map<String, String> placeholders) {
        int size = Math.min(GRID_SLOTS, Math.max(GRID_ROWS, (grid.size() + GRID_ROWS - 1) / GRID_ROWS * GRID_ROWS));
        List<TabEntry> slots = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            TabEntry entry = i < grid.size() ? grid.get(i) : null;
            slots.add(entry == null ? TabEntry.BLANK
                : new TabEntry(resolve(player, entry.text(), placeholders), 0, entry.latency(), entry.skinValue(), entry.skinSignature()));
        }
        return slots;
    }

    private static String join(Player player, List<String> lines, Map<String, String> placeholders) {
        return lines.stream().map(line -> resolve(player, line, placeholders)).collect(Collectors.joining("\n"));
    }

    private static String resolve(Player player, String text, Map<String, String> placeholders) {
        return Placeholders.resolve(player, text, placeholders);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        this.addPlayer(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerQuit(PlayerQuitEvent event) {
        this.removePlayer(event.getPlayer());
    }

    /** Text is compared before parsing, so an unchanged header/footer is neither parsed nor sent. */
    private static final class Tab {

        private final Player player;
        private ScheduledTask task;
        private String header = "";
        private String footer = "";
        private String listName;
        private int listOrder;
        private List<TabEntry> entries = List.of();
        private Set<UUID> hidden = new HashSet<>();

        private Tab(Player player) {
            this.player = player;
        }

        private synchronized void show(String header, String footer) {
            if (header.equals(this.header) && footer.equals(this.footer)) {
                return;
            }
            this.header = header;
            this.footer = footer;
            Component h = header.isEmpty() ? Component.empty() : TextUtil.colorize(header);
            Component f = footer.isEmpty() ? Component.empty() : TextUtil.colorize(footer);
            this.player.sendPlayerListHeaderAndFooter(h, f);
        }

        private synchronized void list(String name, int order) {
            if (!Objects.equals(name, this.listName)) {
                this.listName = name;
                this.player.playerListName(name == null ? null : TextUtil.colorize(name));
            }
            if (order != this.listOrder) {
                this.listOrder = order;
                this.player.setPlayerListOrder(order);
            }
        }

        private synchronized void hidden(Set<UUID> hidden) {
            List<WrapperPlayServerPlayerInfoUpdate.PlayerInfo> changed = new ArrayList<>();
            for (UUID uuid : hidden) {
                if (!this.hidden.contains(uuid)) {
                    changed.add(listed(uuid, false));
                }
            }
            for (UUID uuid : this.hidden) {
                if (!hidden.contains(uuid)) {
                    changed.add(listed(uuid, true));
                }
            }
            if (!changed.isEmpty()) {
                PacketEvents.getAPI().getPlayerManager().sendPacket(this.player,
                    new WrapperPlayServerPlayerInfoUpdate(WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_LISTED, changed));
            }
            this.hidden = new HashSet<>(hidden);
        }

        private synchronized void forget(UUID uuid) {
            this.hidden.remove(uuid);
        }

        private static WrapperPlayServerPlayerInfoUpdate.PlayerInfo listed(UUID uuid, boolean listed) {
            WrapperPlayServerPlayerInfoUpdate.PlayerInfo info = new WrapperPlayServerPlayerInfoUpdate.PlayerInfo(uuid);
            info.setListed(listed);
            return info;
        }

        private synchronized void entries(List<TabEntry> entries) {
            if (!entries.equals(this.entries)) {
                FakeEntries.sync(this.player, this.entries, entries);
                this.entries = entries;
            }
        }
    }

    /**
     * Fake entries diffed by slot: each slot keeps a fixed profile id, so only changed slots are sent,
     * and a slot is re-added only when its skin changes (skins can't be updated in place).
     */
    private static final class FakeEntries {

        private static final EnumSet<WrapperPlayServerPlayerInfoUpdate.Action> ADD = EnumSet.of(
            WrapperPlayServerPlayerInfoUpdate.Action.ADD_PLAYER, WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_LISTED,
            WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_GAME_MODE, WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_LATENCY,
            WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_DISPLAY_NAME, WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_LIST_ORDER);
        private static final EnumSet<WrapperPlayServerPlayerInfoUpdate.Action> UPDATE = EnumSet.of(
            WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_LATENCY, WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_DISPLAY_NAME,
            WrapperPlayServerPlayerInfoUpdate.Action.UPDATE_LIST_ORDER);

        private static void sync(Player viewer, List<TabEntry> sent, List<TabEntry> entries) {
            List<UUID> remove = new ArrayList<>();
            List<WrapperPlayServerPlayerInfoUpdate.PlayerInfo> add = new ArrayList<>();
            List<WrapperPlayServerPlayerInfoUpdate.PlayerInfo> update = new ArrayList<>();

            for (int i = 0; i < entries.size(); i++) {
                TabEntry entry = entries.get(i);
                TabEntry old = i < sent.size() ? sent.get(i) : null;
                if (old == null) {
                    add.add(info(i, entry));
                } else if (!Objects.equals(old.skinValue(), entry.skinValue()) || !Objects.equals(old.skinSignature(), entry.skinSignature())) {
                    remove.add(id(i));
                    add.add(info(i, entry));
                } else if (!old.equals(entry)) {
                    update.add(info(i, entry));
                }
            }
            for (int i = entries.size(); i < sent.size(); i++) {
                remove.add(id(i));
            }

            if (!remove.isEmpty()) {
                send(viewer, new WrapperPlayServerPlayerInfoRemove(remove));
            }
            if (!add.isEmpty()) {
                send(viewer, new WrapperPlayServerPlayerInfoUpdate(ADD, add));
            }
            if (!update.isEmpty()) {
                send(viewer, new WrapperPlayServerPlayerInfoUpdate(UPDATE, update));
            }
        }

        private static WrapperPlayServerPlayerInfoUpdate.PlayerInfo info(int slot, TabEntry entry) {
            List<TextureProperty> textures = entry.skinValue() == null ? List.of()
                : List.of(new TextureProperty("textures", entry.skinValue(), entry.skinSignature()));
            // Name is hidden behind the display name; it only breaks ties in sorting, so pad to keep slot order.
            UserProfile profile = new UserProfile(id(slot), String.format("~aster%04d", slot), textures);
            return new WrapperPlayServerPlayerInfoUpdate.PlayerInfo(profile, true, entry.latency(), GameMode.SURVIVAL,
                TextUtil.colorize(entry.text()), null, entry.order());
        }

        private static UUID id(int slot) {
            return UUID.nameUUIDFromBytes(("aster_tab_" + slot).getBytes(StandardCharsets.UTF_8));
        }

        private static void send(Player viewer, PacketWrapper<?> packet) {
            PacketEvents.getAPI().getPlayerManager().sendPacket(viewer, packet);
        }
    }
}
