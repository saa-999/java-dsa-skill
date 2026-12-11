package dsa.casestudies;

import java.util.Collections;
import java.util.NoSuchElementException;
import java.util.PriorityQueue;

/**
 * Median of a stream of numbers, updated as each number arrives (latency monitoring, sensor smoothing).
 *
 * <h2>Design (see references/examples/design-case-studies.md §7)</h2>
 * <ul>
 *   <li>Keep a sorted list: O(n) insert, O(1) median.</li>
 *   <li>Keep everything, run quickselect per query: O(1) insert, O(n) expected median.</li>
 *   <li><b>Two heaps (chosen)</b>: a max-heap holds the lower half, a min-heap the upper half. The median is at
 *       the top of one or both. O(log n) insert, O(1) median.</li>
 *   <li>Bounded value range (for example milliseconds up to 10 000): a count array or Fenwick tree gives O(log R)
 *       and fixed memory. Better when the range is small; this class assumes it is not.</li>
 * </ul>
 * Invariants: every value in {@code lower} is {@code <=} every value in {@code upper};
 * {@code lower.size() == upper.size()} or {@code lower.size() == upper.size() + 1}.
 *
 * <p>Not thread-safe. Memory is O(n): for an unbounded stream, use a sliding window or an approximate sketch.
 */
public final class RunningMedian {

    private final PriorityQueue<Long> lower = new PriorityQueue<>(Collections.reverseOrder()); // max-heap
    private final PriorityQueue<Long> upper = new PriorityQueue<>();                           // min-heap

    /** O(log n). */
    public void add(long x) {
        if (lower.isEmpty() || x <= lower.peek()) {
            lower.add(x);
        } else {
            upper.add(x);
        }
        // Rebalance: at most one move, because sizes differed by at most 1 before the add.
        if (lower.size() > upper.size() + 1) {
            upper.add(lower.poll());
        } else if (upper.size() > lower.size()) {
            lower.add(upper.poll());
        }
    }

    /**
     * The median; for an even count, the mean of the two middle values. O(1).
     * Halves are added separately so {@code a + b} cannot overflow (CWE-190).
     */
    public double median() {
        if (lower.isEmpty()) {
            throw new NoSuchElementException("no values yet");
        }
        if (lower.size() > upper.size()) {
            return lower.peek();
        }
        return lower.peek() / 2.0 + upper.peek() / 2.0;
    }

    public int size() {
        return lower.size() + upper.size();
    }

    void checkInvariants() {
        int diff = lower.size() - upper.size();
        if (diff != 0 && diff != 1) {
            throw new IllegalStateException("halves unbalanced: " + lower.size() + " vs " + upper.size());
        }
        if (!lower.isEmpty() && !upper.isEmpty() && lower.peek() > upper.peek()) {
            throw new IllegalStateException("lower half has a value above the upper half");
        }
    }
}
