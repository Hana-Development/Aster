package org.hanayori.aster.timer;

import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public interface Timer {

    Timer onStart(Consumer<Timer> consumer);

    Timer onTick(Consumer<Timer> consumer);

    Timer onPause(Consumer<Timer> consumer);

    Timer onResume(Consumer<Timer> consumer);

    Timer onEnd(Consumer<Timer> consumer);

    Timer onCancel(Consumer<Timer> consumer);

    Timer tickInterval(long interval, TimeUnit timeUnit);

    long getTimeRemaining();

    long getTimeRemaining(TimeUnit unit);

    void setTimeRemaining(long duration);

    void setTimeRemaining(long duration, TimeUnit timeUnit);

    String getFormattedTimeRemaining();

    boolean isRunning();

    boolean isPause();

    void pause();

    void resume();

    Timer start(boolean async);

    void cancel();
}
