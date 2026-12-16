package org.hanayori.aster.command;

import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Manual cooldown control, injected into a command method parameter. Shares its cooldown with the method's
 * {@link org.hanayori.aster.command.annotation.Cooldown}, per sender. The no-duration methods need a duration from
 * {@code @Cooldown} (on the parameter or method) or {@link #withCooldown}.
 * <p>
 * An entry is forgotten once the duration it was started with has passed, so checking with a longer duration than
 * {@code cooldown()} used may report no cooldown.
 */
public final class CooldownHandle {

    private final Map<String, Stamp> cooldowns;
    private final String key;
    private final long durationMillis;

    CooldownHandle(Map<String, Stamp> cooldowns, String key, long durationMillis) {
        this.cooldowns = cooldowns;
        this.key = key;
        this.durationMillis = durationMillis;
    }

    public CooldownHandle withCooldown(long duration, TimeUnit unit) {
        return new CooldownHandle(this.cooldowns, this.key, unit.toMillis(duration));
    }

    /**
     * Milliseconds since the cooldown started, or -1 if it never did.
     */
    public long elapsedMillis() {
        Stamp stamp = this.cooldowns.get(this.key);
        return stamp == null ? -1 : System.currentTimeMillis() - stamp.start;
    }

    public boolean isOnCooldown() {
        return this.isOnCooldown(this.duration(), TimeUnit.MILLISECONDS);
    }

    public boolean isOnCooldown(long duration, TimeUnit unit) {
        return this.remainingMillis(unit.toMillis(duration)) > 0;
    }

    public long remainingTime(TimeUnit unit) {
        return this.remainingTime(this.duration(), TimeUnit.MILLISECONDS, unit);
    }

    public long remainingTime(long duration, TimeUnit unit, TimeUnit outputUnit) {
        return outputUnit.convert(this.remainingMillis(unit.toMillis(duration)), TimeUnit.MILLISECONDS);
    }

    public void requireNotOnCooldown() {
        this.requireNotOnCooldown(this.duration(), TimeUnit.MILLISECONDS);
    }

    public void requireNotOnCooldown(long duration, TimeUnit unit) {
        long remaining = this.remainingMillis(unit.toMillis(duration));
        if (remaining > 0) {
            throw new CooldownException(remaining);
        }
    }

    /**
     * Starts the cooldown now.
     */
    public void cooldown() {
        long now = System.currentTimeMillis();
        this.cooldowns.put(this.key, new Stamp(now, now + this.duration()));
    }

    public void cooldown(long duration, TimeUnit unit) {
        this.withCooldown(duration, unit).cooldown();
    }

    public void removeCooldown() {
        this.cooldowns.remove(this.key);
    }

    private long remainingMillis(long durationMillis) {
        long elapsed = this.elapsedMillis();
        return elapsed < 0 ? 0 : Math.max(0, durationMillis - elapsed);
    }

    private long duration() {
        if (this.durationMillis <= 0) {
            throw new IllegalStateException("CooldownHandle has no duration; add @Cooldown or use withCooldown()");
        }
        return this.durationMillis;
    }

    record Stamp(long start, long expires) {
    }
}
