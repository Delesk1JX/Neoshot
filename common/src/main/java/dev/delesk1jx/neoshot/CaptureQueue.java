package dev.delesk1jx.neoshot;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Bounded single-thread queue for screenshot encoding and clipboard work.
 * A slot is reserved before a capture starts and released when its IO task finishes,
 * so queued images can never grow without limit.
 */
public final class CaptureQueue {
    public static final int DEFAULT_MAX_IN_FLIGHT = 2;
    public static final long DEFAULT_MAX_PIXELS = CaptureResolution.MAX_PIXELS;

    private final ExecutorService executor;
    private final int maxInFlight;
    private final long maxPixels;
    private int inFlight;
    private long reservedPixels;
    private boolean accepting = true;

    public CaptureQueue(String threadName) {
        this(threadName, DEFAULT_MAX_IN_FLIGHT, DEFAULT_MAX_PIXELS);
    }

    public CaptureQueue(String threadName, int maxInFlight, long maxPixels) {
        if (maxInFlight < 1) {
            throw new IllegalArgumentException("maxInFlight must be positive");
        }
        if (maxPixels < 1) {
            throw new IllegalArgumentException("maxPixels must be positive");
        }
        this.maxInFlight = maxInFlight;
        this.maxPixels = maxPixels;
        this.executor = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, threadName);
            thread.setDaemon(true);
            return thread;
        });
    }

    /** Reserves one in-flight slot for an image of the given pixel area, or returns null when full. */
    public synchronized Reservation tryReserve(int width, int height) {
        if (!accepting || width <= 0 || height <= 0) {
            return null;
        }
        long pixels = (long) width * (long) height;
        if (inFlight >= maxInFlight || reservedPixels + pixels > maxPixels) {
            return null;
        }
        inFlight++;
        reservedPixels += pixels;
        return new Reservation(pixels);
    }

    /**
     * Queues a task for a reservation. Returns false when the queue no longer accepts work or execution was rejected;
     * the caller must then close the image, clean up its file and release the reservation.
     */
    public boolean submit(Reservation reservation, Runnable task, Runnable cleanup) {
        synchronized (this) {
            if (!accepting || reservation.submitted) {
                return false;
            }
            reservation.submitted = true;
        }
        QueuedTask queued = new QueuedTask(reservation, task, cleanup);
        try {
            executor.execute(queued);
            return true;
        } catch (RejectedExecutionException rejected) {
            synchronized (this) {
                reservation.submitted = false;
            }
            return false;
        }
    }

    public void installShutdownHook(long timeout, TimeUnit unit) {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> shutdownAndAwait(timeout, unit), "Neoshot shutdown"));
    }

    /** Stops accepting work, lets already queued work finish, then cancels anything still waiting. */
    public void shutdownAndAwait(long timeout, TimeUnit unit) {
        synchronized (this) {
            accepting = false;
        }
        executor.shutdown();
        try {
            if (!executor.awaitTermination(timeout, unit)) {
                cancelPending(executor.shutdownNow());
                executor.awaitTermination(1L, TimeUnit.SECONDS);
            }
        } catch (InterruptedException interrupted) {
            cancelPending(executor.shutdownNow());
            Thread.currentThread().interrupt();
        }
    }

    private void cancelPending(List<Runnable> pending) {
        for (Runnable runnable : pending) {
            if (runnable instanceof QueuedTask queued) {
                queued.cancel();
            }
        }
    }

    private void release(Reservation reservation) {
        synchronized (this) {
            if (reservation.released) {
                return;
            }
            reservation.released = true;
            inFlight--;
            reservedPixels -= reservation.pixels;
        }
    }

    synchronized int inFlightCount() {
        return inFlight;
    }

    synchronized long reservedPixelCount() {
        return reservedPixels;
    }

    public final class Reservation {
        private final long pixels;
        private volatile boolean released;
        private boolean submitted;

        private Reservation(long pixels) {
            this.pixels = pixels;
        }

        /** Releases the slot; calling this more than once is safe. */
        public void release() {
            CaptureQueue.this.release(this);
        }

        public boolean isReleased() {
            return released;
        }
    }

    private final class QueuedTask implements Runnable {
        private final Reservation reservation;
        private final Runnable task;
        private final Runnable cleanup;
        private final AtomicBoolean started = new AtomicBoolean(false);

        private QueuedTask(Reservation reservation, Runnable task, Runnable cleanup) {
            this.reservation = reservation;
            this.task = task;
            this.cleanup = cleanup;
        }

        @Override
        public void run() {
            if (!started.compareAndSet(false, true)) {
                return;
            }
            try {
                task.run();
            } finally {
                release(reservation);
            }
        }

        private void cancel() {
            if (started.compareAndSet(false, true)) {
                try {
                    cleanup.run();
                } catch (RuntimeException ignored) {
                    // The image and file are best-effort cleanup during shutdown.
                } finally {
                    release(reservation);
                }
            }
        }
    }
}
