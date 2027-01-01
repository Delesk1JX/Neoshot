package dev.delesk1jx.neoshot;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CaptureQueueTest {
    @Test
    void limitsInFlightCount() {
        CaptureQueue queue = new CaptureQueue("test", 2, 10_000_000L);
        try {
            CaptureQueue.Reservation first = queue.tryReserve(1920, 1080);
            CaptureQueue.Reservation second = queue.tryReserve(1920, 1080);
            assertNotNull(first);
            assertNotNull(second);
            assertNull(queue.tryReserve(640, 480));
            first.release();
            first.release();
            CaptureQueue.Reservation third = queue.tryReserve(640, 480);
            assertNotNull(third);
            assertEquals(2, queue.inFlightCount());
            second.release();
            third.release();
            assertEquals(0, queue.inFlightCount());
            assertEquals(0L, queue.reservedPixelCount());
        } finally {
            queue.shutdownAndAwait(1, TimeUnit.SECONDS);
        }
    }

    @Test
    void limitsReservedPixelBudget() {
        CaptureQueue queue = new CaptureQueue("test", 5, 10_000_000L);
        try {
            CaptureQueue.Reservation first = queue.tryReserve(3840, 2160);
            assertNotNull(first);
            assertNull(queue.tryReserve(1920, 1080));
            CaptureQueue.Reservation second = queue.tryReserve(1280, 720);
            assertNotNull(second);
            assertEquals(9_216_000L, queue.reservedPixelCount());
            first.release();
            second.release();
        } finally {
            queue.shutdownAndAwait(1, TimeUnit.SECONDS);
        }
    }

    @Test
    void runsSubmittedTaskAndReleasesReservation() throws Exception {
        CaptureQueue queue = new CaptureQueue("test", 2, 100_000_000L);
        CountDownLatch ran = new CountDownLatch(1);
        CaptureQueue.Reservation reservation = queue.tryReserve(1920, 1080);
        assertNotNull(reservation);
        assertTrue(queue.submit(reservation, ran::countDown, () -> {
        }));
        assertTrue(ran.await(2, TimeUnit.SECONDS));
        waitForRelease(reservation);
        assertEquals(0, queue.inFlightCount());
        assertEquals(0L, queue.reservedPixelCount());
        queue.shutdownAndAwait(1, TimeUnit.SECONDS);
    }

    @Test
    void shutdownCancelsPendingTaskAndRunsCleanup() throws Exception {
        CaptureQueue queue = new CaptureQueue("test", 2, 100_000_000L);
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch releaseWorker = new CountDownLatch(1);
        CountDownLatch cleanupRan = new CountDownLatch(1);
        AtomicBoolean secondRan = new AtomicBoolean(false);

        CaptureQueue.Reservation first = queue.tryReserve(1920, 1080);
        CaptureQueue.Reservation second = queue.tryReserve(1920, 1080);
        assertNotNull(first);
        assertNotNull(second);
        assertTrue(queue.submit(first, () -> {
            started.countDown();
            try {
                releaseWorker.await(2, TimeUnit.SECONDS);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
            }
        }, () -> {
        }));
        assertTrue(started.await(2, TimeUnit.SECONDS));
        assertTrue(queue.submit(second, () -> secondRan.set(true), cleanupRan::countDown));

        Thread shutdown = new Thread(() -> queue.shutdownAndAwait(50, TimeUnit.MILLISECONDS));
        shutdown.start();
        assertTrue(cleanupRan.await(3, TimeUnit.SECONDS));
        releaseWorker.countDown();
        shutdown.join(3000L);

        assertFalse(shutdown.isAlive());
        assertFalse(secondRan.get());
        assertTrue(second.isReleased());
        waitForRelease(first);
        assertEquals(0, queue.inFlightCount());
        assertNull(queue.tryReserve(640, 480));
    }

    private static void waitForRelease(CaptureQueue.Reservation reservation) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
        while (!reservation.isReleased() && System.nanoTime() < deadline) {
            Thread.sleep(10L);
        }
        assertTrue(reservation.isReleased(), "reservation was not released");
    }
}
