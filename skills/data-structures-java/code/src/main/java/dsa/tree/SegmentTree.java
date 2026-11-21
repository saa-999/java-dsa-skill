package dsa.tree;

import java.util.Objects;
import java.util.function.LongBinaryOperator;

/**
 * Iterative (bottom-up) segment tree over an associative operation: point update and range query in O(log n).
 *
 * <h2>Layout</h2>
 * An array {@code t} of size 2n. Leaves are {@code t[n .. 2n-1]} (the input). Internal node i covers its children
 * {@code 2i} and {@code 2i+1}: {@code t[i] = op(t[2i], t[2i+1])}. The root is {@code t[1]}. This compact form
 * works for any n (not only powers of two) and needs no recursion.
 *
 * <h2>Requirements on the operation (it is a Strategy, injected by the caller)</h2>
 * <ul>
 *   <li>Associative: op(op(a, b), c) == op(a, op(b, c)). Sum, min, max, gcd, bitwise and/or/xor all qualify.</li>
 *   <li>{@code identity} with op(identity, x) == x: 0 for sum, Long.MAX_VALUE for min, Long.MIN_VALUE for max.</li>
 *   <li>It need not be commutative: the query keeps left and right partial results separate and joins them in order.</li>
 * </ul>
 *
 * <h2>When to use what</h2>
 * Static array, sum queries only → prefix sums (O(1) query). Sums with point updates → {@link FenwickTree}
 * (simpler, smaller). Min/max/any associative op with updates → segment tree. Range <i>updates</i> → segment tree
 * with lazy propagation (recursive form; see references/structures/range-query-trees.md).
 */
public final class SegmentTree {

    private final int n;
    private final long[] t;
    private final LongBinaryOperator op;
    private final long identity;

    /** Builds in O(n): fill the leaves, then each internal node from its children, bottom-up. */
    public SegmentTree(long[] data, LongBinaryOperator op, long identity) {
        Objects.requireNonNull(data, "data");
        this.op = Objects.requireNonNull(op, "op");
        this.identity = identity;
        this.n = data.length;
        this.t = new long[Math.max(2, 2 * n)];
        System.arraycopy(data, 0, t, n, n);
        for (int i = n - 1; i >= 1; i--) {
            t[i] = op.applyAsLong(t[2 * i], t[2 * i + 1]);
        }
    }

    public static SegmentTree forSum(long[] data) {
        return new SegmentTree(data, Long::sum, 0L);
    }

    public static SegmentTree forMin(long[] data) {
        return new SegmentTree(data, Math::min, Long.MAX_VALUE);
    }

    public static SegmentTree forMax(long[] data) {
        return new SegmentTree(data, Math::max, Long.MIN_VALUE);
    }

    /** Sets data[index] = value and recomputes the O(log n) ancestors. */
    public void set(int index, long value) {
        Objects.checkIndex(index, n);
        int i = index + n;
        t[i] = value;
        for (i >>= 1; i >= 1; i >>= 1) {
            t[i] = op.applyAsLong(t[2 * i], t[2 * i + 1]);
        }
    }

    /**
     * op over data[from .. to] inclusive.
     * Invariant: the answer = leftAcc ⊕ op(t[l..r] leaves still to cover) ⊕ rightAcc. When l is a right child,
     * its parent covers elements outside the range, so take t[l] alone and move l right; symmetrically for r.
     */
    public long query(int from, int to) {
        if (from < 0 || to >= n || from > to) {
            throw new IndexOutOfBoundsException("bad range [" + from + ", " + to + "] for size " + n);
        }
        long leftAcc = identity;
        long rightAcc = identity;
        int l = from + n;
        int r = to + n + 1; // half-open [l, r)
        while (l < r) {
            if ((l & 1) == 1) {
                leftAcc = op.applyAsLong(leftAcc, t[l++]);
            }
            if ((r & 1) == 1) {
                rightAcc = op.applyAsLong(t[--r], rightAcc);
            }
            l >>= 1;
            r >>= 1;
        }
        return op.applyAsLong(leftAcc, rightAcc);
    }

    public int size() { return n; }
}
