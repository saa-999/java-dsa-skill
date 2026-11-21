package dsa.algo;

import java.util.Objects;
import java.util.function.LongPredicate;

/**
 * Binary search and its variants. Write them all with the same half-open template and the same invariant, and
 * off-by-one errors disappear.
 *
 * <h2>The famous bug</h2>
 * {@code int mid = (lo + hi) / 2;} overflows when {@code lo + hi > Integer.MAX_VALUE} (arrays over 2^30
 * elements), giving a negative index. It sat in the JDK's {@code Arrays.binarySearch} and in a widely copied
 * textbook version for years before Joshua Bloch reported it in 2006. Use {@code lo + (hi - lo) / 2} or
 * {@code (lo + hi) >>> 1}.
 *
 * <h2>Template: lower bound on [lo, hi)</h2>
 * Invariant: every index &lt; lo has a[i] &lt; key, every index ≥ hi has a[i] ≥ key. The range [lo, hi) shrinks by
 * half each step and the loop ends with lo == hi, which is the answer. O(log n).
 */
public final class Searching {

    private Searching() { }

    /** Classic search: index of key, or -1. Requires a sorted array. */
    public static int binarySearch(int[] a, int key) {
        Objects.requireNonNull(a, "a");
        int i = lowerBound(a, key);
        return (i < a.length && a[i] == key) ? i : -1;
    }

    /** First index with a[i] ≥ key (a.length if none). Also = number of elements &lt; key. */
    public static int lowerBound(int[] a, int key) {
        Objects.requireNonNull(a, "a");
        int lo = 0;
        int hi = a.length;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1; // unsigned shift: correct even if lo + hi overflows int
            if (a[mid] < key) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    /** First index with a[i] &gt; key (a.length if none). */
    public static int upperBound(int[] a, int key) {
        Objects.requireNonNull(a, "a");
        int lo = 0;
        int hi = a.length;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (a[mid] <= key) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    /** How many times key occurs: O(log n) even with millions of duplicates. */
    public static int count(int[] a, int key) {
        return upperBound(a, key) - lowerBound(a, key);
    }

    /**
     * Search in a sorted array that was rotated (e.g. [4,5,6,7,0,1,2]); distinct values.
     * At each step one half is sorted; check whether the key lies inside that sorted half.
     */
    public static int searchRotated(int[] a, int key) {
        Objects.requireNonNull(a, "a");
        int lo = 0;
        int hi = a.length - 1;
        while (lo <= hi) {
            int mid = lo + (hi - lo) / 2;
            if (a[mid] == key) {
                return mid;
            }
            if (a[lo] <= a[mid]) { // left half sorted
                if (a[lo] <= key && key < a[mid]) {
                    hi = mid - 1;
                } else {
                    lo = mid + 1;
                }
            } else {               // right half sorted
                if (a[mid] < key && key <= a[hi]) {
                    lo = mid + 1;
                } else {
                    hi = mid - 1;
                }
            }
        }
        return -1;
    }

    /**
     * Binary search on the answer: smallest x in [lo, hi] for which {@code ok(x)} is true, given that ok is
     * monotone (false ... false true ... true). Returns hi + 1 if ok is never true.
     * Used for "minimum capacity", "maximum speed", scheduling, and integer roots.
     */
    public static long firstTrue(long lo, long hi, LongPredicate ok) {
        Objects.requireNonNull(ok, "ok");
        if (lo > hi) {
            throw new IllegalArgumentException("lo > hi");
        }
        long l = lo;
        long h = hi + 1; // half-open [l, h); hi + 1 cannot overflow for the ranges we accept below
        if (hi == Long.MAX_VALUE) {
            throw new IllegalArgumentException("hi must be < Long.MAX_VALUE");
        }
        while (l < h) {
            long mid = l + (h - l) / 2;
            if (ok.test(mid)) {
                h = mid;
            } else {
                l = mid + 1;
            }
        }
        return l;
    }

    /** floor(sqrt(n)) for n ≥ 0 using firstTrue; avoids floating-point rounding errors on large longs. */
    public static long integerSqrt(long n) {
        if (n < 0) {
            throw new IllegalArgumentException("n must be non-negative");
        }
        // first x with x*x > n, minus one. Compare via division to avoid overflow of x*x.
        long firstTooBig = firstTrue(1, 3_037_000_500L, x -> x > n / x);
        return firstTooBig - 1;
    }

    /**
     * Exponential search: for sorted data of unknown or huge length, double the bound until it passes the key,
     * then binary search inside. O(log p) where p is the key's position — fast when the key is near the front.
     */
    public static int exponentialSearch(int[] a, int key) {
        Objects.requireNonNull(a, "a");
        if (a.length == 0) {
            return -1;
        }
        int bound = 1;
        while (bound < a.length && a[bound] < key) {
            bound = (bound > a.length / 2) ? a.length : bound * 2; // never overflow when doubling
        }
        int lo = bound / 2;
        int hi = Math.min(bound + 1, a.length);
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (a[mid] < key) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return (lo < a.length && a[lo] == key) ? lo : -1;
    }
}
