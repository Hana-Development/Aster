package org.hanayori.aster.database;

import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.SetArgs;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.async.RedisAsyncCommands;
import io.lettuce.core.codec.ByteArrayCodec;
import io.lettuce.core.codec.StringCodec;
import io.lettuce.core.pubsub.RedisPubSubAdapter;
import io.lettuce.core.pubsub.StatefulRedisPubSubConnection;
import io.lettuce.core.pubsub.api.async.RedisPubSubAsyncCommands;
import org.bukkit.plugin.java.JavaPlugin;
import org.hanayori.aster.Aster;
import org.hanayori.aster.database.credential.RedisCredentials;
import org.hanayori.aster.database.packet.RedisPacket;
import org.hanayori.aster.database.wrapper.PacketWrapper;
import org.hanayori.aster.schedule.Schedulers;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

public class RedisService {

    private final RedisClient client;
    private final Logger logger;
    private final byte[] networkChannel;

    private final RedisAsyncCommands<String, String> asyncCommands;

    private final RedisPubSubAsyncCommands<byte[], byte[]> pubCommands;
    private final StatefulRedisPubSubConnection<byte[], byte[]> pubConnection;
    private StatefulRedisPubSubConnection<byte[], byte[]> subConnection;

    private final Map<String, Class<? extends RedisPacket>> packetRegistry = new ConcurrentHashMap<>();

    public RedisService(JavaPlugin plugin, RedisCredentials credentials) {
        this.logger = plugin.getLogger();
        this.networkChannel = credentials.getChannel().getBytes(StandardCharsets.UTF_8);

        RedisURI.Builder uriBuilder = RedisURI.builder()
            .withHost(credentials.getHost())
            .withPort(credentials.getPort());

        if (credentials.getPassword() != null) {
            if (credentials.getUsername() != null) {
                uriBuilder.withAuthentication(credentials.getUsername(), credentials.getPassword());
            } else {
                uriBuilder.withPassword(credentials.getPassword().toCharArray());
            }
        }

        this.client = RedisClient.create(uriBuilder.build());

        StatefulRedisConnection<String, String> dataConnection = this.client.connect(StringCodec.UTF8);
        this.asyncCommands = dataConnection.async();

        this.pubConnection = this.client.connectPubSub(ByteArrayCodec.INSTANCE);
        this.pubCommands = this.pubConnection.async();
    }

    public boolean isConnected() {
        return this.client != null && this.pubConnection != null && this.pubConnection.isOpen();
    }

    public CompletableFuture<String> get(String key) {
        if (!this.isConnected()) {
            return CompletableFuture.completedFuture(null);
        }
        return this.asyncCommands.get(key).toCompletableFuture();
    }

    public CompletableFuture<String> set(String key, String value) {
        if (!this.isConnected()) {
            return CompletableFuture.completedFuture(null);
        }
        return this.asyncCommands.set(key, value).toCompletableFuture();
    }

    public CompletableFuture<String> set(String key, String value, long expireSeconds) {
        if (!this.isConnected()) {
            return CompletableFuture.completedFuture(null);
        }
        return this.asyncCommands.set(key, value, SetArgs.Builder.ex(expireSeconds)).toCompletableFuture();
    }

    public void registerPacket(Class<? extends RedisPacket> clazz) {
        try {
            RedisPacket tempInstance = clazz.getDeclaredConstructor().newInstance();
            String packetId = tempInstance.getPacketId();

            if (packetId == null || packetId.isEmpty()) {
                this.logger.warning("Attempted to register " + clazz.getSimpleName() + " with null or empty packet ID!");
                return;
            }

            this.packetRegistry.put(packetId, clazz);
        } catch (Exception e) {
            this.logger.log(Level.SEVERE, "Failed to register BinaryPacket class: " + clazz.getName() + ". Ensure it has a public no-arg constructor.", e);
        }
    }

    public void sendPacket(RedisPacket packet) {
        if (this.isConnected()) {
            Schedulers.getAsyncScheduler().run(() -> {
                try {
                    byte[] payloadBytes = PacketWrapper.writePacket(packet);
                    this.pubCommands.publish(networkChannel, payloadBytes);
                } catch (Exception e) {
                    this.logger.log(Level.SEVERE, "Failed to publish BinaryPacket: " + packet.getPacketId(), e);
                }
            });
        } else {
            Aster.inject(packet).execute();
        }
    }

    public void startListening() {
        if (!this.isConnected()) {
            return;
        }

        this.subConnection = this.client.connectPubSub(ByteArrayCodec.INSTANCE);
        this.subConnection.addListener(new RedisPubSubAdapter<>() {
            @Override
            public void message(byte[] channel, byte[] message) {
                if (!Arrays.equals(channel, networkChannel)) {
                    return;
                }

                try {
                    String packetId = PacketWrapper.readPacketId(message);
                    if (packetId == null) {
                        return;
                    }

                    Class<? extends RedisPacket> packetClass = packetRegistry.get(packetId);
                    if (packetClass == null) {
                        return;
                    }

                    RedisPacket packet = Aster.inject(packetClass.getDeclaredConstructor().newInstance());
                    PacketWrapper.readPacketData(message, packet);
                    packet.execute();

                    Runnable onComplete = packet.getOnComplete();
                    if (onComplete != null) {
                        Schedulers.getGlobalScheduler().run(onComplete);
                    }
                } catch (Exception e) {
                    logger.log(Level.SEVERE, "Failed to handle incoming BinaryPacket", e);
                }
            }
        });

        this.subConnection.async().subscribe(networkChannel);
    }

    public void close() {
        if (this.subConnection != null) {
            this.subConnection.close();
        }
        if (this.pubConnection != null) {
            this.pubConnection.close();
        }
        if (this.client != null) {
            this.client.shutdown();
        }
    }
}
