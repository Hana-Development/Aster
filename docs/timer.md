# timer

`compileOnly("org.hanayori:aster-timer")`

Countdown timers with lifecycle callbacks, global or tied to a player. Created through `TimerService`, keyed by id.

```java
@Service
public class GameCountdown {
    private final TimerService timers;

    public GameCountdown(TimerService timers) { this.timers = timers; }

    public void start() {
        timers.createServerTimer("game-start", 30, TimeUnit.SECONDS)
            .onTick(t -> BroadcastUtil.actionBar("<yellow>Starting in " + t.getFormattedTimeRemaining()))
            .onEnd(t -> startGame())
            .start(false);   // false = sync
    }
}
```

## TimerService

| Method | |
|--------|-|
| `createServerTimer(id, duration[, unit])` | Default unit milliseconds |
| `getServerTimer(id)` / `removeServerTimer(id)` | |
| `createPlayerTimer(id, player, duration[, unit])` | Runs on the player's scheduler (Folia-safe) |
| `getPlayerTimer(id, player)` / `removePlayerTimer(id, uuid)` | |

Timers whose callbacks come from a disabling plugin are cancelled; all timers are cancelled on shutdown.

## Timer

- Callbacks (chainable): `onStart`, `onTick`, `onPause`, `onResume`, `onEnd`, `onCancel` — each `Consumer<Timer>`.
- `tickInterval(interval, unit)` — default 1 second.
- `start(async)`, `pause()`, `resume()`, `cancel()`.
- `getTimeRemaining([unit])`, `setTimeRemaining(duration[, unit])`, `getFormattedTimeRemaining()`.
- `isRunning()`, `isPause()`.

`PlayerTimer.getPlayer()` returns the owning player.
