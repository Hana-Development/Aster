package org.hanayori.aster.hologram;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.entity.type.EntityType;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityTeleport;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import io.github.retrooper.packetevents.util.SpigotReflectionUtil;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.hanayori.aster.util.text.TextUtil;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;

@Getter
@Setter
@Accessors(chain = true)
public class Hologram {

    public static final int LINE_WIDTH = 1000;
    public static final Color TRANSPARENT = Color.fromARGB(0);
    private static final int DEFAULT_BACKGROUND = 0x40000000;

    static final Set<Hologram> SPAWNED = ConcurrentHashMap.newKeySet();

    @Setter(AccessLevel.NONE)
    private final int entityId = SpigotReflectionUtil.generateEntityId();
    @Setter(AccessLevel.NONE)
    private final UUID uuid = UUID.randomUUID();
    @Setter(AccessLevel.NONE)
    private final Type type;
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private final Set<UUID> viewers = ConcurrentHashMap.newKeySet();
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    long nextRefresh;

    private @NonNull Location location;
    private @NonNull List<String> lines = List.of();
    private ItemStack item;
    private BlockData block;

    private @NonNull Display.Billboard billboard = Display.Billboard.CENTER;
    private @NonNull Vector3f scale = new Vector3f(1);
    private @NonNull Vector3f translation = new Vector3f();
    private Display.Brightness brightness;
    private float shadowRadius;
    private float shadowStrength = 1;
    private int viewDistance = 48;

    private Color background;
    private boolean textShadow;
    private boolean seeThrough;
    private @NonNull TextDisplay.TextAlignment alignment = TextDisplay.TextAlignment.CENTER;

    private long updateInterval;

    private @NonNull Predicate<Player> visibility = player -> true;
    private @NonNull Function<Player, List<TagResolver>> tagResolver = player -> List.of(Placeholder.parsed("player", player.getName()));

    private Hologram(Type type, Location location) {
        this.type = type;
        this.location = location.clone();
    }

    public static Hologram text(Location location, List<String> lines) {
        return new Hologram(Type.TEXT, location).setLines(lines);
    }

    public static Hologram text(Location location, String... lines) {
        return text(location, List.of(lines));
    }

    public static Hologram item(Location location, ItemStack item) {
        return new Hologram(Type.ITEM, location).setItem(item);
    }

    public static Hologram block(Location location, BlockData block) {
        return new Hologram(Type.BLOCK, location).setBlock(block);
    }

    public Location getLocation() {
        return this.location.clone();
    }

    public Hologram setLocation(@NonNull Location location) {
        this.location = location.clone();
        return this;
    }

    /**
     * Shows the hologram to players within {@code viewDistance} who pass the {@code visibility} check, until
     * {@link #remove()}.
     */
    public Hologram spawn() {
        SPAWNED.add(this);
        return this;
    }

    /**
     * Hides the hologram from everyone and stops showing it.
     */
    public void remove() {
        if (SPAWNED.remove(this)) {
            this.hideAll();
        }
    }

    public boolean isSpawned() {
        return SPAWNED.contains(this);
    }

    public Set<UUID> getViewers() {
        return Set.copyOf(this.viewers);
    }

    public boolean isViewer(Player player) {
        return this.viewers.contains(player.getUniqueId());
    }

    public void update() {
        for (UUID uuid : this.viewers) {
            Player player = Bukkit.getPlayer(uuid);
            if (player == null) {
                this.viewers.remove(uuid);
                continue;
            }

            if (!Objects.equals(player.getWorld(), this.location.getWorld())) {
                this.hide(player);
                continue;
            }

            send(player, new WrapperPlayServerEntityTeleport(this.entityId, SpigotConversionUtil.fromBukkitLocation(this.location), false));
            this.sendMetadata(player);
        }
    }

    void updateShownState(Player player) {
        boolean shouldShow = Objects.equals(player.getWorld(), this.location.getWorld())
            && player.getLocation().distanceSquared(this.location) <= (double) this.viewDistance * this.viewDistance
            && this.visibility.test(player);

        if (shouldShow) {
            this.show(player);
        } else {
            this.hide(player);
        }
    }

    void show(Player player) {
        if (!this.viewers.add(player.getUniqueId())) {
            return;
        }

        send(player, new WrapperPlayServerSpawnEntity(this.entityId, this.uuid, this.type.entityType,
            SpigotConversionUtil.fromBukkitLocation(this.location), this.location.getYaw(), 0, new Vector3d()));
        this.sendMetadata(player);
    }

    void hide(Player player) {
        if (this.viewers.remove(player.getUniqueId())) {
            send(player, new WrapperPlayServerDestroyEntities(this.entityId));
        }
    }

    void hideAll() {
        for (UUID uuid : this.viewers) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                this.hide(player);
            }
        }
        this.viewers.clear();
    }

    void forget(UUID uuid) {
        this.viewers.remove(uuid);
    }

    private void sendMetadata(Player player) {
        List<EntityData<?>> data = new ArrayList<>();
        data.add(new EntityData<>(11, EntityDataTypes.VECTOR3F, vector(this.translation)));
        data.add(new EntityData<>(12, EntityDataTypes.VECTOR3F, vector(this.scale)));
        data.add(new EntityData<>(15, EntityDataTypes.BYTE, (byte) this.billboard.ordinal()));
        data.add(new EntityData<>(16, EntityDataTypes.INT, this.brightness == null ? -1
            : this.brightness.getBlockLight() << 4 | this.brightness.getSkyLight() << 20));
        data.add(new EntityData<>(17, EntityDataTypes.FLOAT, Math.max(1f, this.viewDistance / 64f)));
        data.add(new EntityData<>(18, EntityDataTypes.FLOAT, this.shadowRadius));
        data.add(new EntityData<>(19, EntityDataTypes.FLOAT, this.shadowStrength));

        switch (this.type) {
            case TEXT -> {
                byte flags = 0;
                if (this.textShadow) flags |= 0x01;
                if (this.seeThrough) flags |= 0x02;
                if (this.alignment == TextDisplay.TextAlignment.LEFT) flags |= 0x08;
                if (this.alignment == TextDisplay.TextAlignment.RIGHT) flags |= 0x10;

                data.add(new EntityData<>(23, EntityDataTypes.ADV_COMPONENT,
                    TextUtil.colorize(TextUtil.joinLines(this.lines.toArray(String[]::new)), this.tagResolver.apply(player))));
                data.add(new EntityData<>(24, EntityDataTypes.INT, LINE_WIDTH));
                data.add(new EntityData<>(25, EntityDataTypes.INT, this.background == null ? DEFAULT_BACKGROUND : this.background.asARGB()));
                data.add(new EntityData<>(27, EntityDataTypes.BYTE, flags));
            }
            case ITEM ->
                data.add(new EntityData<>(23, EntityDataTypes.ITEMSTACK, SpigotConversionUtil.fromBukkitItemStack(this.item)));
            case BLOCK ->
                data.add(new EntityData<>(23, EntityDataTypes.BLOCK_STATE, SpigotConversionUtil.fromBukkitBlockData(this.block).getGlobalId()));
        }

        send(player, new WrapperPlayServerEntityMetadata(this.entityId, data));
    }

    private static com.github.retrooper.packetevents.util.Vector3f vector(Vector3f vector) {
        return new com.github.retrooper.packetevents.util.Vector3f(vector.x, vector.y, vector.z);
    }

    private static void send(Player player, PacketWrapper<?> packet) {
        PacketEvents.getAPI().getPlayerManager().sendPacket(player, packet);
    }

    @RequiredArgsConstructor
    public enum Type {
        TEXT(EntityTypes.TEXT_DISPLAY),
        ITEM(EntityTypes.ITEM_DISPLAY),
        BLOCK(EntityTypes.BLOCK_DISPLAY);

        private final EntityType entityType;
    }
}
