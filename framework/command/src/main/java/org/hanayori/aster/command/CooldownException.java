package org.hanayori.aster.command;

/**
 * Thrown when a sender is on cooldown; shown to them like any {@link CommandException}.
 */
public class CooldownException extends CommandException {

    private final long remainingMillis;

    public CooldownException(long remainingMillis) {
        super("You must wait " + format(remainingMillis) + " before using this command again.");
        this.remainingMillis = remainingMillis;
    }

    public long getRemainingMillis() {
        return this.remainingMillis;
    }

    private static String format(long millis) {
        long seconds = Math.max(1, (millis + 999) / 1000);
        long hours = seconds / 3600, minutes = seconds / 60 % 60;
        seconds %= 60;
        StringBuilder text = new StringBuilder();
        if (hours > 0) text.append(hours).append("h ");
        if (minutes > 0) text.append(minutes).append("m ");
        if (seconds > 0) text.append(seconds).append('s');
        return text.toString().trim();
    }
}
