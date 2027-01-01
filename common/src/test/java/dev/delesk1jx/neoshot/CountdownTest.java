package dev.delesk1jx.neoshot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CountdownTest {
    private static final long SECOND = 1_000_000_000L;

    @Test
    void countsDownToZeroInSteps() {
        Countdown countdown = new Countdown(3);
        assertEquals(3, countdown.secondsRemaining());

        countdown.advance(100_000_000L);
        assertEquals(3, countdown.secondsRemaining());
        countdown.advance(900_000_000L);
        assertEquals(2, countdown.secondsRemaining());
        assertFalse(countdown.finished());

        countdown.advance(SECOND);
        assertEquals(1, countdown.secondsRemaining());
        countdown.advance(SECOND);
        assertTrue(countdown.finished());
        assertEquals(0, countdown.secondsRemaining());
    }

    @Test
    void largeGapAdvancesByAtMostOneSecond() {
        Countdown countdown = new Countdown(2);
        countdown.advance(60 * SECOND);
        assertFalse(countdown.finished());
        assertEquals(1, countdown.secondsRemaining());
        countdown.advance(SECOND);
        assertTrue(countdown.finished());
    }

    @Test
    void twoFpsCountsInRealTime() {
        Countdown countdown = new Countdown(3);
        for (int i = 0; i < 5; i++) {
            countdown.advance(500_000_000L);
            assertFalse(countdown.finished());
        }
        assertEquals(1, countdown.secondsRemaining());
        countdown.advance(500_000_000L);
        assertTrue(countdown.finished());
    }

    @Test
    void finishesAfterFullDurationInSteps() {
        Countdown countdown = new Countdown(1);
        for (int i = 0; i < 3; i++) {
            countdown.advance(250_000_000L);
            assertFalse(countdown.finished());
        }
        countdown.advance(250_000_000L);
        assertTrue(countdown.finished());
        assertEquals(0, countdown.secondsRemaining());
    }

    @Test
    void rejectsNonPositiveDuration() {
        assertThrows(IllegalArgumentException.class, () -> new Countdown(0));
    }
}
