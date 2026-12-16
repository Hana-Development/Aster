package org.hanayori.aster.nametag;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.protocol.score.ScoreFormat;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDisplayScoreboard;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerResetScore;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerScoreboardObjective;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateScore;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import com.destroystokyo.paper.event.player.PlayerArmorChangeEvent;
import org.bukkit.event.entity.EntityAirChangeEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerExpChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLevelChangeEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.hanayori.aster.component.ComponentContainer;
import org.hanayori.aster.component.ComponentProcessor;
import org.hanayori.aster.component.DependsOn;
import org.hanayori.aster.component.PostDestroy;
import org.hanayori.aster.component.Service;
import org.hanayori.aster.glow.GlowService;
import org.hanayori.aster.packet.PacketService;
import org.hanayori.aster.schedule.Schedulers;
import org.hanayori.aster.util.text.Placeholders;
import org.hanayori.aster.util.text.TextUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
@DependsOn({PacketService.class, GlowService.class})
public class NameTagService implements Listener, ComponentProcessor, PacketListener {

    private static final String TEAM = "aster_nt_";
    private static final String BELOW_NAME = "aster_bn";
    private static final int BELOW_NAME_SLOT = 2;

    private final List<NameTagAdapter> adapters = new CopyOnWriteArrayList<>();
    private final Map<Integer, Player> targets = new ConcurrentHashMap<>();
    private final Map<UUID, Set<Integer>> viewers = new ConcurrentHashMap<>();
    /**
     * Per viewer, the targets currently showing a below-name line. The client draws the slot for every player while
     * the objective exists, so it is only sent while this set is non-empty.
     */
    private final Map<UUID, Set<Integer>> belowNames = new ConcurrentHashMap<>();
    private final Map<UUID, ScheduledTask> healthWatchers = new ConcurrentHashMap<>();
    private final PacketListenerCommon listener;
    private final GlowService glowService;

    public NameTagService(GlowService glowService) {
        this.glowService = glowService;
        Bukkit.getOnlinePlayers().forEach(this::track);
        this.listener = PacketEvents.getAPI().getEventManager().registerListener(this, PacketListenerPriority.NORMAL);
    }

    @PostDestroy
    public void onPostDestroy() {
        PacketEvents.getAPI().getEventManager().unregisterListener(this.listener);
        this.glowService.setPlayerColorHandler(null);
        this.healthWatchers.values().forEach(ScheduledTask::cancel);
        this.healthWatchers.clear();
        this.clear();
    }

    @Override
    public void process(ComponentContainer container, Object component) {
        if (component instanceof NameTagAdapter adapter) {
            this.register(adapter);
        }
    }

    @Override
    public void destroy(ComponentContainer container, Object component) {
        if (component instanceof NameTagAdapter adapter) {
            this.unregister(adapter);
        }
    }

    public void register(NameTagAdapter adapter) {
        this.adapters.add(adapter);
        this.glowService.setPlayerColorHandler(this::update);
        this.adapters.sort(Comparator.comparingInt(NameTagAdapter::getWeight).reversed());
    }

    public void unregister(NameTagAdapter adapter) {
        if (this.adapters.remove(adapter) && this.adapters.isEmpty()) {
            this.glowService.setPlayerColorHandler(null);
            this.clear();
        }
    }

    public Collection<NameTagAdapter> getAdapters() {
        return Collections.unmodifiableList(this.adapters);
    }

    /**
     * Re-fetches the tags {@code player} sees and the tag everyone sees on {@code player}.
     */
    public CompletableFuture<Void> update(Player player) {
        return Schedulers.getAsyncScheduler().run(() -> {
            for (Player other : Bukkit.getOnlinePlayers()) {
                this.updateInternal(player, other);
                this.updateInternal(other, player);
            }
        });
    }

    /**
     * Re-fetches the tag {@code player} sees on {@code target}.
     */
    public CompletableFuture<Void> update(Player player, Player target) {
        return Schedulers.getAsyncScheduler().run(() -> this.updateInternal(player, target));
    }

    public CompletableFuture<Void> updateAll() {
        return Schedulers.getAsyncScheduler().run(() -> {
            Collection<? extends Player> players = Bukkit.getOnlinePlayers();
            for (Player player : players) {
                for (Player target : players) {
                    this.updateInternal(player, target);
                }
            }
        });
    }

    public @Nullable NameTag findNameTag(Player player, Player target) {
        for (NameTagAdapter adapter : this.adapters) {
            NameTag nameTag = adapter.fetch(player, target);
            if (nameTag != null) {
                return nameTag;
            }
        }
        return null;
    }

    public @Nullable BelowName findBelowName(Player player, Player target) {
        for (NameTagAdapter adapter : this.adapters) {
            BelowName belowName = adapter.fetchBelowName(player, target);
            if (belowName != null) {
                return belowName;
            }
        }
        return null;
    }

    private void updateInternal(Player player, Player target) {
        Set<Integer> shown = this.viewers.get(player.getUniqueId());
        if (shown != null && shown.contains(target.getEntityId())) {
            this.render(player, target, this.findNameTag(player, target), WrapperPlayServerTeams.TeamMode.UPDATE);
        }
    }

    @Override
    public void onPacketSend(@NotNull PacketSendEvent event) {
        if (this.adapters.isEmpty() || !(event.getPlayer() instanceof Player viewer)) {
            return;
        }

        if (event.getPacketType() == PacketType.Play.Server.SPAWN_ENTITY) {
            WrapperPlayServerSpawnEntity packet = new WrapperPlayServerSpawnEntity(event);
            Player target = this.targets.get(packet.getEntityId());
            if (target != null && packet.getEntityType() == EntityTypes.PLAYER) {
                event.getTasksAfterSend().add(() -> this.spawn(viewer, target));
            }
        } else if (event.getPacketType() == PacketType.Play.Server.DESTROY_ENTITIES) {
            Set<Integer> shown = this.viewers.get(viewer.getUniqueId());
            if (shown == null) {
                return;
            }
            for (int id : new WrapperPlayServerDestroyEntities(event).getEntityIds()) {
                if (shown.remove(id)) {
                    Player target = this.targets.get(id);
                    event.getTasksAfterSend().add(() -> {
                        send(viewer, removeTeam(id));
                        if (target != null) {
                            this.hideBelowName(viewer, target);
                        }
                    });
                }
            }
        }
    }

    private void spawn(Player viewer, Player target) {
        this.viewers.computeIfAbsent(viewer.getUniqueId(), uuid -> ConcurrentHashMap.newKeySet()).add(target.getEntityId());
        this.render(viewer, target, this.findNameTag(viewer, target), WrapperPlayServerTeams.TeamMode.CREATE);
    }

    private void render(Player viewer, Player target, @Nullable NameTag nameTag, WrapperPlayServerTeams.TeamMode mode) {
        List<TagResolver> resolvers = resolvers(target, nameTag);

        WrapperPlayServerTeams.ScoreBoardTeamInfo info = new WrapperPlayServerTeams.ScoreBoardTeamInfo(
            Component.empty(),
            colorize(target, nameTag == null ? null : nameTag.getPrefix(), resolvers),
            colorize(target, nameTag == null ? null : nameTag.getSuffix(), resolvers),
            WrapperPlayServerTeams.NameTagVisibility.ALWAYS,
            WrapperPlayServerTeams.CollisionRule.ALWAYS,
            this.glowService.getColor(target, viewer)
                .orElse(nameTag != null && nameTag.getColor() != null ? nameTag.getColor() : NamedTextColor.WHITE),
            WrapperPlayServerTeams.OptionData.NONE);
        send(viewer, mode == WrapperPlayServerTeams.TeamMode.CREATE
            ? new WrapperPlayServerTeams(team(target.getEntityId()), mode, info, target.getName())
            : new WrapperPlayServerTeams(team(target.getEntityId()), mode, info));
        this.renderBelowName(viewer, target, this.findBelowName(viewer, target), resolvers);
    }

    private void renderBelowName(Player viewer, Player target, @Nullable BelowName belowName, List<TagResolver> resolvers) {
        if (belowName == null) {
            this.hideBelowName(viewer, target);
            return;
        }
        Set<Integer> shown = this.belowNames.computeIfAbsent(viewer.getUniqueId(), uuid -> ConcurrentHashMap.newKeySet());
        if (shown.isEmpty()) {
            send(viewer, new WrapperPlayServerScoreboardObjective(BELOW_NAME, WrapperPlayServerScoreboardObjective.ObjectiveMode.CREATE,
                Component.empty(), WrapperPlayServerScoreboardObjective.RenderType.INTEGER, ScoreFormat.blankScore()));
            send(viewer, new WrapperPlayServerDisplayScoreboard(BELOW_NAME_SLOT, BELOW_NAME));
        }
        shown.add(target.getEntityId());
        send(viewer, new WrapperPlayServerUpdateScore(target.getName(), WrapperPlayServerUpdateScore.Action.CREATE_OR_UPDATE_ITEM,
            BELOW_NAME, 0, null, ScoreFormat.fixedScore(colorize(target, belowName.render(target), resolvers))));
    }

    /**
     * Re-renders the criteria lines on {@code target} next tick, once the changed value is applied.
     */
    private void refreshBelowName(Player target, String criteria) {
        if (this.adapters.isEmpty()) {
            return;
        }
        Schedulers.getEntityScheduler(target).runLater(() -> this.renderBelowNames(target, criteria), 1);
    }

    private void renderBelowNames(Player target, String criteria) {
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            Set<Integer> shown = this.viewers.get(viewer.getUniqueId());
            if (shown == null || !shown.contains(target.getEntityId())) {
                continue;
            }
            BelowName belowName = this.findBelowName(viewer, target);
            if (belowName != null && belowName.getCriteria() != null && belowName.getCriteria().getName().equals(criteria)) {
                this.renderBelowName(viewer, target, belowName, resolvers(target, this.findNameTag(viewer, target)));
            }
        }
    }

    /**
     * Health has no event for max health / absorption changes, so it's polled each tick like vanilla does.
     */
    private void watchHealth(Player player) {
        int[] last = {BelowName.value(player, "health")};
        ScheduledTask task = Schedulers.getEntityScheduler(player).runTimer(() -> {
            int health = BelowName.value(player, "health");
            if (health != last[0]) {
                last[0] = health;
                if (!this.adapters.isEmpty()) {
                    this.renderBelowNames(player, "health");
                }
            }
        }, 1, 1);
        if (task != null) {
            this.healthWatchers.put(player.getUniqueId(), task);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        for (String criteria : List.of("health", "food", "level", "xp", "armor", "air")) {
            this.refreshBelowName(event.getPlayer(), criteria);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFoodChange(FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player player) {
            this.refreshBelowName(player, "food");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLevelChange(PlayerLevelChangeEvent event) {
        this.refreshBelowName(event.getPlayer(), "level");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onExpChange(PlayerExpChangeEvent event) {
        this.refreshBelowName(event.getPlayer(), "xp");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onArmorChange(PlayerArmorChangeEvent event) {
        this.refreshBelowName(event.getPlayer(), "armor");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAirChange(EntityAirChangeEvent event) {
        if (event.getEntity() instanceof Player player) {
            this.refreshBelowName(player, "air");
        }
    }

    // While any target has a line, the others show an empty one: the vanilla slot is per viewer, not per target.
    private void hideBelowName(Player viewer, Player target) {
        Set<Integer> shown = this.belowNames.get(viewer.getUniqueId());
        if (shown == null || !shown.remove(target.getEntityId())) {
            return;
        }
        if (shown.isEmpty()) {
            send(viewer, removeBelowName());
        } else {
            send(viewer, new WrapperPlayServerResetScore(target.getName(), BELOW_NAME));
        }
    }

    private void clear() {
        this.viewers.forEach((uuid, shown) -> {
            Player viewer = Bukkit.getPlayer(uuid);
            if (viewer != null) {
                shown.forEach(id -> send(viewer, removeTeam(id)));
            }
        });
        this.viewers.clear();
        this.belowNames.forEach((uuid, shown) -> {
            Player viewer = Bukkit.getPlayer(uuid);
            if (viewer != null && !shown.isEmpty()) {
                send(viewer, removeBelowName());
            }
        });
        this.belowNames.clear();
    }

    /**
     * Clients never get a spawn packet for themselves, so the own tag (seen in third person) is created here.
     */
    private void track(Player player) {
        this.targets.put(player.getEntityId(), player);
        this.spawn(player, player);
        this.watchHealth(player);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        this.track(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        this.targets.remove(player.getEntityId());
        this.viewers.remove(player.getUniqueId());
        this.belowNames.remove(player.getUniqueId());
        ScheduledTask watcher = this.healthWatchers.remove(player.getUniqueId());
        if (watcher != null) {
            watcher.cancel();
        }
        this.viewers.forEach((uuid, shown) -> {
            Player viewer = Bukkit.getPlayer(uuid);
            if (shown.remove(player.getEntityId()) && viewer != null) {
                send(viewer, removeTeam(player.getEntityId()));
                this.hideBelowName(viewer, player);
            }
        });
    }

    private static List<TagResolver> resolvers(Player target, @Nullable NameTag nameTag) {
        List<TagResolver> resolvers = new ArrayList<>();
        if (nameTag != null) {
            resolvers.addAll(nameTag.getTagResolvers());
        }
        resolvers.add(Placeholder.parsed("player", target.getName()));
        return resolvers;
    }

    // PlaceholderAPI placeholders resolve against the wearer, not the viewer.
    private static Component colorize(Player target, @Nullable String text, List<TagResolver> resolvers) {
        return text == null ? Component.empty() : TextUtil.colorize(Placeholders.papi(target, text), resolvers);
    }

    private static String team(int entityId) {
        return TEAM + entityId;
    }

    private static WrapperPlayServerTeams removeTeam(int entityId) {
        return new WrapperPlayServerTeams(team(entityId), WrapperPlayServerTeams.TeamMode.REMOVE, (WrapperPlayServerTeams.ScoreBoardTeamInfo) null);
    }

    private static WrapperPlayServerScoreboardObjective removeBelowName() {
        return new WrapperPlayServerScoreboardObjective(BELOW_NAME, WrapperPlayServerScoreboardObjective.ObjectiveMode.REMOVE, Component.empty(), null);
    }

    private static void send(Player player, PacketWrapper<?> packet) {
        PacketEvents.getAPI().getPlayerManager().sendPacket(player, packet);
    }
}
