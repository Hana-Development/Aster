package org.hanayori.aster.database.credential;

import lombok.Builder;
import lombok.Getter;
import org.jetbrains.annotations.Nullable;

/**
 * <pre>{@code
 * RedisCredentials.builder()
 *     .host("127.0.0.1")
 *     .channel("my_network:channel")
 *     .password("secret")
 *     .build();
 * }</pre>
 */
@Getter
@Builder
public class RedisCredentials {

    @Builder.Default
    private String host = "127.0.0.1";

    @Builder.Default
    private int port = 6379;

    /**
     * Servers sharing a channel receive each other's packets.
     */
    @Builder.Default
    private String channel = "hana_network:channel";

    /**
     * {@code null} for the default user.
     */
    private @Nullable String username;

    /**
     * {@code null} to connect without authentication.
     */
    private @Nullable String password;
}
