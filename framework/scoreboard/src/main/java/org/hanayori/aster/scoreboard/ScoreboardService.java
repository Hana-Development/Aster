package org.hanayori.aster.scoreboard;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.score.ScoreFormat;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDisplayScoreboard;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerResetScore;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerScoreboardObjective;
import com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerUpdateScore;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.ShadowColor;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
@DependsOn(PacketService.class)
public class ScoreboardService implements Listener, ComponentProcessor {

    private static final String OBJECTIVE = "aster_sidebar";
    private static final int SIDEBAR = 1;
    private static final Cache<String, Component> PARSED = Caffeine.newBuilder().maximumSize(10_000).build();
    private static final long UPDATE_PERIOD = 10L;

    private final Map<UUID, Board> boards = new ConcurrentHashMap<>();
    private final List<ScoreboardAdapter> adapters = new CopyOnWriteArrayList<>();

    @PostDestroy
    public void onPostDestroy() {
        this.boards.keySet().forEach(this::removePlayer);
    }

    @Override
    public void process(ComponentContainer container, Object component) {
        if (component instanceof ScoreboardAdapter adapter) {
            this.adapters.add(adapter);
        }
    }

    @Override
    public void destroy(ComponentContainer container, Object component) {
        this.adapters.remove(component);
    }

    public void removePlayer(Player player) {
        this.removePlayer(player.getUniqueId());
    }

    private void removePlayer(UUID uuid) {
        Board board = this.boards.remove(uuid);
        if (board != null) {
            if (board.task != null) {
                board.task.cancel();
            }
            board.close();
        }
    }

    public void addPlayer(Player player) {
        this.boards.computeIfAbsent(player.getUniqueId(), uuid -> {
            Board board = new Board(player);
            board.task = Schedulers.getEntityScheduler(player, () -> this.removePlayer(uuid)).runTimer(() -> this.updateBoard(board), UPDATE_PERIOD, UPDATE_PERIOD);
            return board;
        });
    }

    private void updateBoard(Board board) {
        Player player = board.player;
        ScoreboardAdapter adapter = this.adapters.stream().filter(candidate -> candidate.shouldDisplay(player)).findFirst().orElse(null);
        if (adapter == null) {
            board.hide();
            return;
        }

        Map<String, String> placeholders = adapter.placeholders(player);
        String title = Placeholders.resolve(player, adapter.title(player), placeholders);
        List<String> lines = adapter.lines(player).stream().map(line -> Placeholders.resolve(player, line, placeholders)).toList();

        board.show(title, lines, adapter.shadow(player));
    }

    private static Component parse(String text, ShadowColor shadow) {
        Component component = PARSED.get(text, TextUtil::colorize);
        return shadow == null ? component : component.shadowColorIfAbsent(shadow);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        this.addPlayer(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerQuit(PlayerQuitEvent event) {
        this.removePlayer(event.getPlayer());
    }

    /**
     * One player's sidebar, sent as packets: each line is a score whose display name is the text, with the
     * numbers hidden. Text is compared before parsing, so unchanged lines are neither parsed nor sent.
     */
    private static final class Board {

        private final Player player;
        private final List<String> lines = new ArrayList<>();
        private ScheduledTask task;
        private String title;
        private ShadowColor shadow;
        private boolean shown;
        private boolean closed;

        private Board(Player player) {
            this.player = player;
        }

        private synchronized void show(String title, List<String> lines, ShadowColor shadow) {
            if (this.closed) {
                return;
            }

            boolean resend = !Objects.equals(shadow, this.shadow);
            this.shadow = shadow;
            if (!this.shown) {
                this.send(new WrapperPlayServerScoreboardObjective(OBJECTIVE, WrapperPlayServerScoreboardObjective.ObjectiveMode.CREATE,
                    parse(title, shadow), WrapperPlayServerScoreboardObjective.RenderType.INTEGER, ScoreFormat.blankScore()));
                this.send(new WrapperPlayServerDisplayScoreboard(SIDEBAR, OBJECTIVE));
                this.shown = true;
                this.lines.clear();
            } else if (resend || !title.equals(this.title)) {
                this.send(new WrapperPlayServerScoreboardObjective(OBJECTIVE, WrapperPlayServerScoreboardObjective.ObjectiveMode.UPDATE,
                    parse(title, shadow), WrapperPlayServerScoreboardObjective.RenderType.INTEGER, ScoreFormat.blankScore()));
            }
            this.title = title;

            for (int i = 0; i < lines.size(); i++) {
                if (resend || i >= this.lines.size() || !lines.get(i).equals(this.lines.get(i))) {
                    this.send(new WrapperPlayServerUpdateScore(entry(i), WrapperPlayServerUpdateScore.Action.CREATE_OR_UPDATE_ITEM,
                        OBJECTIVE, -i, parse(lines.get(i), shadow), null));
                }
            }
            for (int i = lines.size(); i < this.lines.size(); i++) {
                this.send(new WrapperPlayServerResetScore(entry(i), OBJECTIVE));
            }

            this.lines.clear();
            this.lines.addAll(lines);
        }

        private synchronized void hide() {
            if (this.shown) {
                this.send(new WrapperPlayServerScoreboardObjective(OBJECTIVE, WrapperPlayServerScoreboardObjective.ObjectiveMode.REMOVE, null, null));
                this.shown = false;
            }
        }

        private synchronized void close() {
            this.closed = true;
            this.hide();
        }

        private void send(PacketWrapper<?> packet) {
            PacketEvents.getAPI().getPlayerManager().sendPacket(this.player, packet);
        }

        private static String entry(int index) {
            return "aster_line_" + index;
        }
    }
}
