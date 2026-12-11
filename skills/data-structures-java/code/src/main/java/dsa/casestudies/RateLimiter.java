package dsa.casestudies;

/**
 * Decides whether one more request may pass now.
 *
 * <p>Design note: the interface is one method so callers never depend on the algorithm (Strategy pattern, DIP).
 * Implementations take a clock as a {@link java.util.function.LongSupplier} instead of calling
 * {@link System#nanoTime()} directly: time is an input, and tests can drive it by hand.
 * See references/examples/design-case-studies.md §2.
 */
public interface RateLimiter {

    /** @return true if the request is allowed (and is counted), false if it must be rejected */
    boolean tryAcquire();
}
