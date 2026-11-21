package dsa.hash;

import java.util.BitSet;

/**
 * Bloom filter (Bloom, 1970): a set that answers "definitely not present" or "probably present", using a few bits
 * per element instead of storing the elements.
 *
 * <h2>How it works</h2>
 * An array of m bits and k hash functions. {@code add(x)} sets the k bits {@code g_1(x) .. g_k(x)}.
 * {@code mightContain(x)} checks those bits: if any is 0, x was never added (no false negatives); if all are 1,
 * x was probably added — other elements may have set those bits (false positive).
 *
 * <h2>Math</h2>
 * After n insertions, the chance a given bit is still 0 is (1 - 1/m)^(kn) ≈ e^(-kn/m), so the false-positive rate is
 * p ≈ (1 - e^(-kn/m))^k. It is minimised at k = (m/n)·ln 2, and the bits needed for a target p are
 * m = -n·ln(p) / (ln 2)². For p = 1 % that is about 9.6 bits per element, whatever the element size.
 *
 * <h2>k hash functions from two</h2>
 * Kirsch &amp; Mitzenmacher (2006): {@code g_i(x) = h1(x) + i·h2(x) mod m} gives the same asymptotic false-positive
 * rate as k independent hashes. We derive h1 and h2 from one 64-bit mix of {@code hashCode()}.
 *
 * <h2>Limits</h2>
 * No deletion (clearing a bit could erase other elements; a counting Bloom filter solves this). Quality depends on
 * {@code hashCode()}: if many distinct elements share a hashCode, they share all k bits. Production filters hash
 * the element's bytes with a strong 64- or 128-bit hash. If attackers choose the elements, they can also aim for
 * false positives; use a keyed hash in that case.
 *
 * @param <T> element type
 */
public final class BloomFilter<T> {

    private final BitSet bits;
    private final int m;      // number of bits
    private final int k;      // number of hash functions

    /**
     * @param expectedInsertions n, the number of elements you plan to add
     * @param falsePositiveRate  target p in (0, 1)
     */
    public BloomFilter(int expectedInsertions, double falsePositiveRate) {
        if (expectedInsertions <= 0) {
            throw new IllegalArgumentException("expectedInsertions must be positive");
        }
        if (!(falsePositiveRate > 0.0 && falsePositiveRate < 1.0)) { // also rejects NaN (CERT NUM07-J)
            throw new IllegalArgumentException("falsePositiveRate must be in (0, 1)");
        }
        long bitsNeeded = optimalBits(expectedInsertions, falsePositiveRate);
        if (bitsNeeded > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("filter too large for a BitSet: " + bitsNeeded + " bits");
        }
        this.m = (int) Math.max(64, bitsNeeded);
        this.k = optimalHashes(expectedInsertions, m);
        this.bits = new BitSet(m);
    }

    /** m = ceil(-n ln p / (ln 2)^2). */
    public static long optimalBits(long n, double p) {
        return (long) Math.ceil(-n * Math.log(p) / (Math.log(2) * Math.log(2)));
    }

    /** k = round((m / n) ln 2), at least 1. */
    public static int optimalHashes(long n, long m) {
        return Math.max(1, (int) Math.round((double) m / n * Math.log(2)));
    }

    /** Predicted false-positive rate after {@code n} insertions: (1 - e^(-kn/m))^k. */
    public double expectedFalsePositiveRate(long n) {
        return Math.pow(1 - Math.exp(-(double) k * n / m), k);
    }

    public void add(T element) {
        long h = mix64(requireElement(element).hashCode());
        int h1 = (int) h;
        int h2 = (int) (h >>> 32);
        for (int i = 0; i < k; i++) {
            bits.set(bitIndex(h1, h2, i));
        }
    }

    public boolean mightContain(T element) {
        long h = mix64(requireElement(element).hashCode());
        int h1 = (int) h;
        int h2 = (int) (h >>> 32);
        for (int i = 0; i < k; i++) {
            if (!bits.get(bitIndex(h1, h2, i))) {
                return false; // one zero bit proves absence
            }
        }
        return true;
    }

    private int bitIndex(int h1, int h2, int i) {
        int combined = h1 + i * h2;             // int overflow here is intended: it is modular arithmetic
        return Math.floorMod(combined, m);       // floorMod: never negative, unlike %
    }

    /** SplitMix64 finalizer: spreads a 32-bit hashCode over 64 well-mixed bits. */
    private static long mix64(long z) {
        z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
        z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
        return z ^ (z >>> 31);
    }

    private static <T> T requireElement(T element) {
        if (element == null) {
            throw new IllegalArgumentException("element must not be null");
        }
        return element;
    }

    public int bitCount() { return m; }

    public int hashCount() { return k; }
}
