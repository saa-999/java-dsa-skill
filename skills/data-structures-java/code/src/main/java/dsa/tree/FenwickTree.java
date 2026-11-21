package dsa.tree;

import java.util.Objects;

/**
 * Fenwick tree / binary indexed tree (Fenwick, 1994): prefix sums with point updates, both O(log n),
 * in a single array of n+1 longs.
 *
 * <h2>The trick</h2>
 * With 1-based indices, cell i stores the sum of the {@code lowbit(i)} elements ending at i, where
 * {@code lowbit(i) = i & -i} is the value of i's lowest set bit (two's complement makes -i flip every bit above it).
 * <ul>
 *   <li>Prefix sum up to i: add {@code tree[i]}, then strip the lowest bit {@code i -= i & -i}; at most log₂ n steps.</li>
 *   <li>Point update at i: add delta to {@code tree[i]}, then {@code i += i & -i} to reach every cell whose range
 *       contains i; at most log₂ n steps.</li>
 * </ul>
 *
 * <h2>Compared with a segment tree</h2>
 * Half the memory, about 3 lines per operation, faster in practice. But it needs an invertible operation
 * (range sum = prefix(r) − prefix(l−1)), so it cannot answer range min/max; use {@link SegmentTree} for those.
 */
public final class FenwickTree {

    private final long[] tree; // tree[0] unused; 1-based internally, 0-based public API

    public FenwickTree(int n) {
        if (n < 0) {
            throw new IllegalArgumentException("size must be non-negative");
        }
        tree = new long[n + 1];
    }

    /** O(n) build: each cell pushes its total to its parent once (better than n separate O(log n) adds). */
    public FenwickTree(long[] data) {
        Objects.requireNonNull(data, "data");
        tree = new long[data.length + 1];
        for (int i = 1; i <= data.length; i++) {
            tree[i] += data[i - 1];
            int parent = i + (i & -i);
            if (parent <= data.length) {
                tree[parent] += tree[i];
            }
        }
    }

    public int size() { return tree.length - 1; }

    /** data[index] += delta. */
    public void add(int index, long delta) {
        Objects.checkIndex(index, size());
        for (int i = index + 1; i < tree.length; i += i & -i) {
            tree[i] += delta;
        }
    }

    /** Sum of data[0 .. index] inclusive; index = -1 gives 0. */
    public long prefixSum(int index) {
        if (index < -1 || index >= size()) {
            throw new IndexOutOfBoundsException("index " + index);
        }
        long sum = 0;
        for (int i = index + 1; i > 0; i -= i & -i) {
            sum += tree[i];
        }
        return sum;
    }

    /** Sum of data[from .. to] inclusive. */
    public long rangeSum(int from, int to) {
        if (from > to) {
            throw new IllegalArgumentException("from > to");
        }
        return prefixSum(to) - prefixSum(from - 1);
    }

    /**
     * Smallest index whose prefix sum is ≥ target, or size() if none. Requires all values ≥ 0.
     * Binary lifting over powers of two: O(log n). Used for "find the k-th element" in frequency tables.
     */
    public int lowerBound(long target) {
        int pos = 0;
        long remaining = target;
        for (int step = Integer.highestOneBit(Math.max(1, size())); step > 0; step >>= 1) {
            int next = pos + step;
            if (next < tree.length && tree[next] < remaining) {
                pos = next;
                remaining -= tree[next];
            }
        }
        return pos; // pos is 1-based "last index with prefix < target", which equals the 0-based answer
    }
}
