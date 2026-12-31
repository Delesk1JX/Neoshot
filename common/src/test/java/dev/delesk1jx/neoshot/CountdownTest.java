package dev.delesk1jx.neoshot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CountdownTest {
    private static final long SECOND = 1_000_000_000L;
    private static final long STEP = Countdown.MAX_STEP_NANOS;

    @Test
    void countsDownToZeroInSteps() {
        Countdown countdown = new Countdown(3);
        assertEquals(3, countdown.secondsRemaining());

        countdown.advance(100_000_000L);
        assertEquals(3, countdown.secondsRemaining());
        countdown.advance(150_000_000L);
        assertEquals(3, countdown.secondsRemaining());

        // 0.25 s already elapsed, so three more steps pass the one-second mark.
        for (int i = 0; i < 3; i++) {
            countdown.advance(STEP);
        }
        assertEquals(2, countdown.secondsRemaining());
        assertFalse(countdown.finished());

        for (int i = 0; i < 4; i++) {
            countdown.advance(STEP);
        }
        assertEquals(1, countdown.secondsRemaining());

        for (int i = 0; i < 4; i++) {
            countdown.advance(STEP);
        }
        assertTrue(countdown.finished());
        assertEquals(0, countdown.secondsRemaining());
    }

    @Test
    void largeGapAdvancesByAtMostOneStep() {
        Countdown countdown = new Countdown(2);
        countdown.advance(60 * SECOND);
        assertFalse(countdown.finished());
        assertEquals(2, countdown.secondsRemaining());
        countdown.advance(STEP);
        assertEquals(2, countdown.secondsRemaining());
    }

    @Test
    void finishesAfterFullDurationInSteps() {
        Countdown countdown = new Countdown(1);
        for (int i = 0; i < 3; i++) {
            countdown.advance(STEP);
            assertFalse(countdown.finished());
        }
        countdown.advance(STEP);
        assertTrue(countdown.finished());
        assertEquals(0, countdown.secondsRemaining());
    }

    @Test
    void rejectsNonPositiveDuration() {
        assertThrows(IllegalArgumentException.class, () -> new Countdown(0));
    }
}
