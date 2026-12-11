package dsa.casestudies;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * Exact sliding-window limiter: at most {@code limit} accepted requests in any window of {@code windowNanos}.
 *
 * <p>Structure: a FIFO queue of the accept times still inside the window. Times arrive in increasing order,
 * so expired ones are always at the head. Each time is added once and removed once, so
 * {@link #tryAcquire()} is O(1) amortized; memory is O(limit).
 *
 * <p>Trade-off against {@link TokenBucketRateLimiter}: exact (no burst at window edges) but memory grows with
 * {@code limit}. Use it when limits are small and fairness at the edges matters.
 *
 * <p>Thread-safe: every public method is {@code synchronized}; the critical section is short.
 */
public final class SlidingWindowRateLimiter implements RateLimiter {

    private final int limit;
    private final long windowNanos;
    private final LongSupplier clock;
    private final ArrayDeque<Long> accepted;

    /**
     * @param clock monotonic time in nanoseconds; use {@code System::nanoTime} in production
     */
    public SlidingWindowRateLimiter(int limit, long windowNanos, LongSupplier clock) {
        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be positive");
        }
        if (windowNanos <= 0) {
            throw new IllegalArgumentException("window must be positive");
        }
        this.limit = limit;
        this.windowNanos = windowNanos;
        this.clock = Objects.requireNonNull(clock, "clock");
        this.accepted = new ArrayDeque<>(Math.min(limit, 1 << 16));
    }

    @Override
    public synchronized boolean tryAcquire() {
        long now = clock.getAsLong();
        // Compare differences, not absolute values: nanoTime may be negative and may wrap (System.nanoTime docs).
        while (!accepted.isEmpty() && now - accepted.peekFirst() >= windowNanos) {
            accepted.pollFirst();
        }
        if (accepted.size() >= limit) {
            return false;
        }
        accepted.addLast(now);
        return true;
    }

    /** Requests accepted inside the current window (as of the last call). */
    synchronized int inWindow() {
        return accepted.size();
    }
}
