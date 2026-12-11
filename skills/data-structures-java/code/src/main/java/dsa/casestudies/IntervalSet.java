package dsa.casestudies;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * A set of integers stored as disjoint half-open ranges {@code [start, end)}: booked time slots, free memory
 * blocks, IP ranges, covered lines of a file.
 *
 * <h2>Design (see references/examples/design-case-studies.md §5)</h2>
 * <ul>
 *   <li>Bit set over the whole domain: O(1) per point but O(domain) memory and O(length) per range add.
 *       Wrong when the domain is all longs.</li>
 *   <li>Sorted list of ranges: O(log n) search, but O(n) insert/delete shifting.</li>
 *   <li><b>TreeMap start → end (chosen)</b>: O(log n) to find neighbours; an add that swallows m ranges costs
 *       O((m + 1) log n). Each range is created once and removed at most once, so a sequence of operations
 *       costs O(log n) amortized per created range.</li>
 * </ul>
 * Half-open ranges make adjacency simple: {@code [1,3)} and {@code [3,5)} touch, and are merged into
 * {@code [1,5)}; length is {@code end - start} with no +1.
 *
 * <p>Domain: values in {@code [0, Long.MAX_VALUE]} (offsets, timestamps, IPv4 addresses), so lengths cannot
 * overflow.
 *
 * <p>Representation invariant: for consecutive entries a, b: {@code a.start < a.end < b.start}
 * (non-empty, sorted, not touching). The cached total length equals the sum of all lengths.
 *
 * <p>Not thread-safe.
 */
public final class IntervalSet {

    private final TreeMap<Long, Long> ranges = new TreeMap<>();
    private long covered;

    /** Adds every integer in {@code [start, end)}. Empty ranges are ignored. */
    public void add(long start, long end) {
        checkRange(start, end);
        if (start == end) {
            return;
        }
        // A range that starts at or before `start` may overlap or touch the new one: absorb it.
        Map.Entry<Long, Long> left = ranges.floorEntry(start);
        if (left != null && left.getValue() >= start) {
            start = left.getKey();
            end = Math.max(end, left.getValue());
            removeEntry(left.getKey());
        }
        // Absorb every range that starts inside or right at the end of the new one.
        Map.Entry<Long, Long> next = ranges.ceilingEntry(start);
        while (next != null && next.getKey() <= end) {
            end = Math.max(end, next.getValue());
            removeEntry(next.getKey());
            next = ranges.ceilingEntry(start);
        }
        ranges.put(start, end);
        covered += end - start;
    }

    /** Removes every integer in {@code [start, end)}. */
    public void remove(long start, long end) {
        checkRange(start, end);
        if (start == end) {
            return;
        }
        Map.Entry<Long, Long> left = ranges.lowerEntry(start);
        if (left != null && left.getValue() > start) {
            // A range sticks into [start, end) from the left: cut it at `start`, keep any part past `end`.
            long leftEnd = left.getValue();
            removeEntry(left.getKey());
            putEntry(left.getKey(), start);
            if (leftEnd > end) {
                putEntry(end, leftEnd);
                return;
            }
        }
        Map.Entry<Long, Long> next = ranges.ceilingEntry(start);
        while (next != null && next.getKey() < end) {
            long nextEnd = next.getValue();
            removeEntry(next.getKey());
            if (nextEnd > end) {
                putEntry(end, nextEnd);
                break;
            }
            next = ranges.ceilingEntry(start);
        }
    }

    public boolean contains(long x) {
        Map.Entry<Long, Long> e = ranges.floorEntry(x);
        return e != null && x < e.getValue();
    }

    /** How many integers are in the set. O(1). */
    public long coveredLength() {
        return covered;
    }

    /** The ranges in order, as {start, end} pairs. */
    public List<long[]> ranges() {
        List<long[]> out = new ArrayList<>(ranges.size());
        ranges.forEach((s, e) -> out.add(new long[] {s, e}));
        return out;
    }

    public int rangeCount() {
        return ranges.size();
    }

    private void removeEntry(long start) {
        long end = ranges.remove(start);
        covered -= end - start;
    }

    private void putEntry(long start, long end) {
        ranges.put(start, end);
        covered += end - start;
    }

    private static void checkRange(long start, long end) {
        // Domain is [0, Long.MAX_VALUE]: then every length, and the sum of disjoint lengths, fits in a long.
        // Allowing negative values would let [MIN, -1) merged with [-1, MAX) overflow end - start (CWE-190).
        if (start < 0 || start > end) {
            throw new IllegalArgumentException("need 0 <= start <= end: [" + start + ", " + end + ")");
        }
    }

    void checkInvariants() {
        long sum = 0;
        Long prevEnd = null;
        for (Map.Entry<Long, Long> e : ranges.entrySet()) {
            if (e.getKey() >= e.getValue()) {
                throw new IllegalStateException("empty or reversed range at " + e.getKey());
            }
            if (prevEnd != null && prevEnd >= e.getKey()) {
                throw new IllegalStateException("ranges overlap or touch at " + e.getKey());
            }
            sum += e.getValue() - e.getKey();
            prevEnd = e.getValue();
        }
        if (sum != covered) {
            throw new IllegalStateException("covered length cache is " + covered + ", real " + sum);
        }
    }
}
