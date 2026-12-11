package dsa.casestudies;

import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * Token bucket: the bucket holds up to {@code capacity} tokens, one token is added every {@code refillNanos},
 * and each request takes one token.
 *
 * <p>O(1) time and O(1) memory whatever the rate, which is why gateways use it. It allows bursts of up to
 * {@code capacity} requests after a quiet period; that is a feature (absorbs spikes) or a flaw (edge bursts),
 * depending on the requirement. Compare {@link SlidingWindowRateLimiter}.
 *
 * <p>Refill is computed lazily on each call from the elapsed time, so no background thread is needed.
 * Only whole tokens are added and {@code lastRefill} advances by exactly the time they cost, so fractional
 * progress is never lost.
 *
 * <p>Invariant: {@code 0 <= tokens <= capacity}.
 *
 * <p>Thread-safe: every public method is {@code synchronized}.
 */
public final class TokenBucketRateLimiter implements RateLimiter {

    private final long capacity;
    private final long refillNanos;
    private final LongSupplier clock;
    private long tokens;
    private long lastRefill;

    public TokenBucketRateLimiter(long capacity, long refillNanos, LongSupplier clock) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        if (refillNanos <= 0) {
            throw new IllegalArgumentException("refill period must be positive");
        }
        this.capacity = capacity;
        this.refillNanos = refillNanos;
        this.clock = Objects.requireNonNull(clock, "clock");
        this.tokens = capacity; // start full
        this.lastRefill = clock.getAsLong();
    }

    @Override
    public synchronized boolean tryAcquire() {
        refill();
        if (tokens == 0) {
            return false;
        }
        tokens--;
        return true;
    }

    synchronized long availableTokens() {
        refill();
        return tokens;
    }

    private void refill() {
        long now = clock.getAsLong();
        long elapsed = now - lastRefill;
        if (elapsed <= 0) {
            return; // clock did not move (or moved backwards): add nothing
        }
        long earned = elapsed / refillNanos;
        if (earned == 0) {
            return;
        }
        // min() before adding: earned can be huge after a long idle period, and tokens + earned must not overflow.
        long room = capacity - tokens;
        if (earned >= room) {
            tokens = capacity;
            lastRefill = now; // bucket is full: the leftover time cannot be banked
        } else {
            tokens += earned;
            lastRefill += earned * refillNanos; // earned * refillNanos <= elapsed, so no overflow
        }
    }
}
