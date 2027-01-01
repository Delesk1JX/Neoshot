package dev.delesk1jx.neoshot;

import java.util.concurrent.TimeUnit;

/**
 * Countdown state for delayed captures. Time advances only when {@link #advance(long)} is called.
 * Callers pause updates while the window is minimized; a single step is still capped so a long
 * frame gap cannot swallow the whole countdown at once.
 */
public final class Countdown {
    public static final long MAX_STEP_NANOS = 1_000_000_000L;

    private long remainingNanos;

    public Countdown(int seconds) {
        if (seconds <= 0) {
            throw new IllegalArgumentException("Countdown length must be positive");
        }
        this.remainingNanos = TimeUnit.SECONDS.toNanos(seconds);
    }

    public void advance(long elapsedNanos) {
        if (elapsedNanos <= 0L) {
            return;
        }
        remainingNanos -= Math.min(elapsedNanos, MAX_STEP_NANOS);
    }

    public boolean finished() {
        return remainingNanos <= 0L;
    }

    /** Whole seconds still shown to the player: 3, 2, 1, then 0 when finished. */
    public int secondsRemaining() {
        if (remainingNanos <= 0L) {
            return 0;
        }
        return (int) ((remainingNanos + 999_999_999L) / 1_000_000_000L);
    }
}
