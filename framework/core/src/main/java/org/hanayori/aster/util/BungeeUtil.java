package org.hanayori.aster.util;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import lombok.experimental.UtilityClass;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * BungeeCord plugin messaging. Call {@link #registerChannel(JavaPlugin)} once before anything else.
 */
@UtilityClass
public class BungeeUtil {

    /**
     * The BungeeCord plugin messaging channel.
     */
    public final String CHANNEL = "BungeeCord";

    private record ServerRequest<T>(String server, CompletableFuture<T> future) {
    }

    private final Queue<ServerRequest<Integer>> playerCountQueue = new ConcurrentLinkedQueue<>();
    private final Queue<ServerRequest<List<String>>> playerListQueue = new ConcurrentLinkedQueue<>();
    private final Queue<CompletableFuture<List<String>>> serversQueue = new ConcurrentLinkedQueue<>();
    private final Queue<CompletableFuture<String>> serverNameQueue = new ConcurrentLinkedQueue<>();
    private final Queue<CompletableFuture<String>> ipQueue = new ConcurrentLinkedQueue<>();
    private final Queue<CompletableFuture<UUID>> uuidQueue = new ConcurrentLinkedQueue<>();

    /**
     * Registers the BungeeCord channel for sending and for receiving replies to the {@code get} requests.
     *
     * @param plugin the plugin to register for
     */
    public void registerChannel(JavaPlugin plugin) {
        plugin.getServer().getMessenger().registerOutgoingPluginChannel(plugin, CHANNEL);
        plugin.getServer().getMessenger().registerIncomingPluginChannel(plugin, CHANNEL, (channel, player, message) -> {
            if (!channel.equals(CHANNEL)) return;
            handleIncomingMessage(message);
        });
    }

    /**
     * Sends a player to another server.
     *
     * @param plugin the registered plugin
     * @param player the player to send
     * @param server the target server name
     */
    public void connect(JavaPlugin plugin, Player player, String server) {
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF("Connect");
        out.writeUTF(server);
        send(plugin, player, out);
    }

    /**
     * Sends a player, on any server, to another server. Sent through {@code sender}, or any online player if it is offline or {@code null}; nothing is sent with nobody
     * online.
     *
     * @param plugin       the registered plugin
     * @param sender       the player to send the request through
     * @param targetPlayer the name of the player to send
     * @param server       the target server name
     */
    public void connectOther(JavaPlugin plugin, Player sender, String targetPlayer, String server) {
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF("ConnectOther");
        out.writeUTF(targetPlayer);
        out.writeUTF(server);
        send(plugin, sender, out);
    }

    /**
     * Sends a chat message to a player on any server. Sent through {@code sender}, or any online player if it is offline or {@code null}; nothing is sent with nobody
     * online.
     *
     * @param plugin       the registered plugin
     * @param sender       the player to send the request through
     * @param targetPlayer the name of the receiver
     * @param message      the legacy-formatted message
     */
    public void sendMessage(JavaPlugin plugin, Player sender, String targetPlayer, String message) {
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF("Message");
        out.writeUTF(targetPlayer);
        out.writeUTF(message);
        send(plugin, sender, out);
    }

    /**
     * Kicks a player on any server. Sent through {@code sender}, or any online player if it is offline or {@code null}; nothing is sent with nobody
     * online.
     *
     * @param plugin       the registered plugin
     * @param sender       the player to send the request through
     * @param targetPlayer the name of the player to kick
     * @param reason       the kick reason
     */
    public void kickPlayer(JavaPlugin plugin, Player sender, String targetPlayer, String reason) {
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF("KickPlayer");
        out.writeUTF(targetPlayer);
        out.writeUTF(reason);
        send(plugin, sender, out);
    }

    /**
     * Forwards a custom plugin message to another server. Sent through {@code sender}, or any online player if it is offline or {@code null}; nothing is sent with nobody
     * online.
     *
     * @param plugin  the registered plugin
     * @param sender  the player to send the request through
     * @param server  the target server, {@code ALL} or {@code ONLINE}
     * @param channel the custom subchannel
     * @param data    the payload, at most 65535 bytes
     */
    public void forward(JavaPlugin plugin, Player sender, String server, String channel, byte[] data) {
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF("Forward");
        out.writeUTF(server);
        out.writeUTF(channel);
        out.writeShort(data.length);
        out.write(data);
        send(plugin, sender, out);
    }

    /**
     * The request is sent through {@code player}, or any online player if it is offline or {@code null}; with nobody
     * online nothing is sent and the future never completes.
     *
     * @param plugin the registered plugin
     * @param player the player to send the request through
     * @param server the server name, or {@code ALL}
     * @return the number of players on the server
     */
    public CompletableFuture<Integer> getPlayerCount(JavaPlugin plugin, Player player, String server) {
        CompletableFuture<Integer> future = new CompletableFuture<>();
        playerCountQueue.add(new ServerRequest<>(server, future));

        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF("PlayerCount");
        out.writeUTF(server);
        send(plugin, player, out);

        return future;
    }

    /**
     * The request is sent through {@code player}, or any online player if it is offline or {@code null}; with nobody
     * online nothing is sent and the future never completes.
     *
     * @param plugin the registered plugin
     * @param player the player to send the request through
     * @param server the server name, or {@code ALL}
     * @return the names of the players on the server
     */
    public CompletableFuture<List<String>> getPlayerList(JavaPlugin plugin, Player player, String server) {
        CompletableFuture<List<String>> future = new CompletableFuture<>();
        playerListQueue.add(new ServerRequest<>(server, future));

        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF("PlayerList");
        out.writeUTF(server);
        send(plugin, player, out);

        return future;
    }

    /**
     * The request is sent through {@code player}, or any online player if it is offline or {@code null}; with nobody
     * online nothing is sent and the future never completes.
     *
     * @param plugin the registered plugin
     * @param player the player to send the request through
     * @return the names of every server on the proxy
     */
    public CompletableFuture<List<String>> getServers(JavaPlugin plugin, Player player) {
        CompletableFuture<List<String>> future = new CompletableFuture<>();
        serversQueue.add(future);

        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF("GetServers");
        send(plugin, player, out);

        return future;
    }

    /**
     * The request is sent through {@code player}, or any online player if it is offline or {@code null}; with nobody
     * online nothing is sent and the future never completes.
     *
     * @param plugin the registered plugin
     * @param player the player to send the request through
     * @return this server's name on the proxy
     */
    public CompletableFuture<String> getServerName(JavaPlugin plugin, Player player) {
        CompletableFuture<String> future = new CompletableFuture<>();
        serverNameQueue.add(future);

        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF("GetServer");
        send(plugin, player, out);

        return future;
    }

    /**
     * The request is sent through {@code player}, or any online player if it is offline or {@code null}; with nobody
     * online nothing is sent and the future never completes.
     *
     * @param plugin the registered plugin
     * @param player the player whose address to get
     * @return the player's real address as {@code ip:port}
     */
    public CompletableFuture<String> getPlayerIP(JavaPlugin plugin, Player player) {
        CompletableFuture<String> future = new CompletableFuture<>();
        ipQueue.add(future);

        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF("IP");
        send(plugin, player, out);

        return future;
    }

    /**
     * The request is sent through {@code player}, or any online player if it is offline or {@code null}; with nobody
     * online nothing is sent and the future never completes.
     *
     * @param plugin the registered plugin
     * @param player the player whose UUID to get
     * @return the player's UUID as the proxy sees it
     */
    public CompletableFuture<UUID> getUUID(JavaPlugin plugin, Player player) {
        CompletableFuture<UUID> future = new CompletableFuture<>();
        uuidQueue.add(future);

        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF("UUID");
        send(plugin, player, out);

        return future;
    }

    private void handleIncomingMessage(byte[] message) {
        ByteArrayDataInput in = ByteStreams.newDataInput(message);
        String subChannel = in.readUTF();

        switch (subChannel) {
            case "PlayerCount" -> {
                String server = in.readUTF();
                int count = in.readInt();
                completeMatchedServer(playerCountQueue, server, count);
            }
            case "PlayerList" -> {
                String server = in.readUTF();
                String rawList = in.readUTF();
                List<String> players = rawList.isEmpty() ? List.of() : Arrays.asList(rawList.split(", "));
                completeMatchedServer(playerListQueue, server, players);
            }
            case "GetServers" -> {
                String rawList = in.readUTF();
                List<String> servers = Arrays.asList(rawList.split(", "));
                completeNext(serversQueue, servers);
            }
            case "GetServer" -> {
                String serverName = in.readUTF();
                completeNext(serverNameQueue, serverName);
            }
            case "IP" -> {
                String ip = in.readUTF();
                int port = in.readInt();
                completeNext(ipQueue, ip + ":" + port);
            }
            case "UUID" -> {
                String uuidStr = in.readUTF();
                completeNext(uuidQueue, UUID.fromString(uuidStr));
            }
        }
    }

    private <T> void completeNext(Queue<CompletableFuture<T>> queue, T value) {
        CompletableFuture<T> future = queue.poll();
        if (future != null && !future.isDone()) {
            future.complete(value);
        }
    }

    private <T> void completeMatchedServer(Queue<ServerRequest<T>> queue, String server, T value) {
        Iterator<ServerRequest<T>> iterator = queue.iterator();
        while (iterator.hasNext()) {
            ServerRequest<T> req = iterator.next();
            if (req.server().equalsIgnoreCase(server)) {
                iterator.remove();
                if (!req.future().isDone()) {
                    req.future().complete(value);
                }
                break;
            }
        }
    }

    private void send(JavaPlugin plugin, Player player, ByteArrayDataOutput out) {
        Player sender = player;
        if (sender == null || !sender.isOnline()) {
            Collection<? extends Player> players = Bukkit.getOnlinePlayers();
            if (players.isEmpty()) return;
            sender = players.iterator().next();
        }
        sender.sendPluginMessage(plugin, CHANNEL, out.toByteArray());
    }
}
