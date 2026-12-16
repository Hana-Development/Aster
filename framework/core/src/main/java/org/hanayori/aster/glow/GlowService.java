package org.hanayori.aster.glow;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListener;
import com.github.retrooper.packetevents.event.PacketListenerCommon;
import com.github.retrooper.packetevents.event.PacketListenerPriority;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerTeams;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.hanayori.aster.component.DependsOn;
import org.hanayori.aster.component.PostDestroy;
import org.hanayori.aster.component.Service;
import org.hanayori.aster.packet.PacketService;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;

/**
 * Per-viewer glowing: makes an entity glow for one player only, optionally in a color.
 * <p>
 * Glow is applied by rewriting the entity flags byte in outgoing metadata packets, so it survives the server
 * resending metadata. Color uses a client-side team per entity; for players, a registered
 * {@link #setPlayerColorHandler player color handler} (the nametag module) applies the color in its own team instead.
 */
@Service
@DependsOn(PacketService.class)
public class GlowService implements Listener, PacketListener {

    private static final String TEAM = "aster_gl_";
    private static final byte GLOWING = 0x40;

    private final Map<UUID, Map<Integer, Glow>> glowing = new ConcurrentHashMap<>();
    private volatile @Nullable BiConsumer<Player, Player> playerColorHandler;
    private final PacketListenerCommon listener;

    public GlowService() {
        this.listener = PacketEvents.getAPI().getEventManager().registerListener(this, PacketListenerPriority.NORMAL);
    }

    @PostDestroy
    public void onPostDestroy() {
        PacketEvents.getAPI().getEventManager().unregisterListener(this.listener);
        this.glowing.forEach((uuid, entities) -> {
            Player viewer = Bukkit.getPlayer(uuid);
            if (viewer != null) {
                entities.forEach((id, glow) -> {
                    if (glow.ownTeam()) send(viewer, removeTeam(id));
                });
            }
        });
        this.glowing.clear();
    }

    /**
     * Makes {@code entity} glow for {@code viewer} in its current name color (white if it has none).
     */
    public void setGlowing(@NotNull Entity entity, @NotNull Player viewer) {
        this.setGlowing(entity, viewer, null);
    }

    /**
     * Makes {@code entity} glow for {@code viewer} in {@code color} ({@code null} = current name color for players with nametags, else white).
     * Calling again with another color changes it.
     */
    public void setGlowing(@NotNull Entity entity, @NotNull Player viewer, @Nullable NamedTextColor color) {
        NamedTextColor resolved = color == null ? NamedTextColor.WHITE : color;
        int id = entity.getEntityId();
        Map<Integer, Glow> entities = this.glowing.computeIfAbsent(viewer.getUniqueId(), uuid -> new ConcurrentHashMap<>());
        Glow previous = entities.get(id);
        boolean ownTeam = previous != null ? previous.ownTeam() : !(entity instanceof Player && this.playerColorHandler != null);
        entities.put(id, new Glow(resolved, ownTeam));

        if (previous == null) {
            send(viewer, metadata(entity, true));
        } else if (previous.color() == resolved) {
            return;
        }
        if (!ownTeam) {
            this.notifyColor(viewer, entity);
        } else if (previous == null) {
            send(viewer, new WrapperPlayServerTeams(team(id), WrapperPlayServerTeams.TeamMode.CREATE, info(resolved), entry(entity)));
        } else {
            send(viewer, new WrapperPlayServerTeams(team(id), WrapperPlayServerTeams.TeamMode.UPDATE, info(resolved)));
        }
    }

    /**
     * Restores {@code entity}'s real glow state for {@code viewer}.
     */
    public void unsetGlowing(@NotNull Entity entity, @NotNull Player viewer) {
        Map<Integer, Glow> entities = this.glowing.get(viewer.getUniqueId());
        Glow glow = entities == null ? null : entities.remove(entity.getEntityId());
        if (glow == null) {
            return;
        }
        if (glow.ownTeam()) {
            send(viewer, removeTeam(entity.getEntityId()));
        } else {
            this.notifyColor(viewer, entity);
        }
        send(viewer, metadata(entity, entity.isGlowing()));
    }

    public boolean isGlowing(@NotNull Entity entity, @NotNull Player viewer) {
        Map<Integer, Glow> entities = this.glowing.get(viewer.getUniqueId());
        return entities != null && entities.containsKey(entity.getEntityId());
    }

    public Optional<NamedTextColor> getColor(@NotNull Entity entity, @NotNull Player viewer) {
        Map<Integer, Glow> entities = this.glowing.get(viewer.getUniqueId());
        Glow glow = entities == null ? null : entities.get(entity.getEntityId());
        return Optional.ofNullable(glow == null ? null : glow.color());
    }

    /**
     * Lets another team owner (the nametag module) apply glow colors of players itself, since a player can only be
     * in one team per client. The handler gets {@code (viewer, target)} whenever the target's color for that viewer
     * changes and should re-render with {@link #getColor}. Pass {@code null} to go back to glow's own teams.
     */
    public void setPlayerColorHandler(@Nullable BiConsumer<Player, Player> handler) {
        this.playerColorHandler = handler;
        // Move glows already on players to whoever now owns their color.
        Map<Integer, Player> players = new HashMap<>();
        Bukkit.getOnlinePlayers().forEach(player -> players.put(player.getEntityId(), player));
        this.glowing.forEach((uuid, entities) -> {
            Player viewer = Bukkit.getPlayer(uuid);
            if (viewer == null) {
                return;
            }
            entities.replaceAll((id, glow) -> {
                Player target = players.get(id);
                if (target == null || glow.ownTeam() == (handler == null)) {
                    return glow;
                }
                if (handler == null) {
                    send(viewer, new WrapperPlayServerTeams(team(id), WrapperPlayServerTeams.TeamMode.CREATE, info(glow.color()), entry(target)));
                } else {
                    send(viewer, removeTeam(id));
                    handler.accept(viewer, target);
                }
                return new Glow(glow.color(), handler == null);
            });
        });
    }

    private void notifyColor(Player viewer, Entity entity) {
        BiConsumer<Player, Player> handler = this.playerColorHandler;
        if (handler != null) {
            handler.accept(viewer, (Player) entity);
        }
    }

    private record Glow(@Nullable NamedTextColor color, boolean ownTeam) {
    }

    @Override
    @SuppressWarnings("unchecked")
    public void onPacketSend(@NotNull PacketSendEvent event) {
        if (event.getPacketType() != PacketType.Play.Server.ENTITY_METADATA || this.glowing.isEmpty()) {
            return;
        }
        UUID uuid = event.getUser().getUUID();
        Map<Integer, Glow> entities = this.glowing.get(uuid);
        if (entities == null) {
            return;
        }

        WrapperPlayServerEntityMetadata packet = new WrapperPlayServerEntityMetadata(event);
        if (!entities.containsKey(packet.getEntityId())) {
            return;
        }
        for (EntityData<?> data : packet.getEntityMetadata()) {
            if (data.getIndex() == 0 && data.getValue() instanceof Byte flags) {
                ((EntityData<Byte>) data).setValue((byte) (flags | GLOWING));
                event.markForReEncode(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        this.glowing.remove(event.getPlayer().getUniqueId());
    }

    private static WrapperPlayServerEntityMetadata metadata(Entity entity, boolean glow) {
        byte flags = 0;
        if (entity.getFireTicks() > 0) flags |= 0x01;
        if (entity.isSneaking()) flags |= 0x02;
        if (entity instanceof Player player && player.isSprinting()) flags |= 0x08;
        if (entity instanceof LivingEntity living) {
            if (living.isSwimming()) flags |= 0x10;
            if (living.isInvisible()) flags |= 0x20;
            if (living.isGliding()) flags |= (byte) 0x80;
        }
        if (glow) flags |= GLOWING;
        return new WrapperPlayServerEntityMetadata(entity.getEntityId(), List.of(new EntityData<>(0, EntityDataTypes.BYTE, flags)));
    }

    private static WrapperPlayServerTeams.ScoreBoardTeamInfo info(@Nullable NamedTextColor color) {
        return new WrapperPlayServerTeams.ScoreBoardTeamInfo(
            Component.empty(), Component.empty(), Component.empty(),
            WrapperPlayServerTeams.NameTagVisibility.ALWAYS,
            WrapperPlayServerTeams.CollisionRule.ALWAYS,
            color == null ? NamedTextColor.WHITE : color,
            WrapperPlayServerTeams.OptionData.NONE);
    }

    private static String entry(Entity entity) {
        return entity instanceof Player player ? player.getName() : entity.getUniqueId().toString();
    }

    private static String team(int entityId) {
        return TEAM + entityId;
    }

    private static WrapperPlayServerTeams removeTeam(int entityId) {
        return new WrapperPlayServerTeams(team(entityId), WrapperPlayServerTeams.TeamMode.REMOVE, (WrapperPlayServerTeams.ScoreBoardTeamInfo) null);
    }

    private static void send(Player player, PacketWrapper<?> packet) {
        PacketEvents.getAPI().getPlayerManager().sendPacket(player, packet);
    }
}
