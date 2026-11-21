package dsa.linear;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * The array techniques that solve most array problems. Each method documents the pattern, its invariant and its cost.
 *
 * <p>All methods validate their inputs and return new data instead of mutating arguments, unless the name says
 * otherwise ({@code reverseInPlace}, {@code partitionThreeWay}, {@code rotateRightInPlace}).
 */
public final class ArrayPatterns {

    private ArrayPatterns() { } // static utility class: no instances (Effective Java item 4)

    // ------------------------------------------------------------------ prefix sums

    /**
     * Prefix sums: {@code p[i] = a[0] + ... + a[i-1]}, with {@code p[0] = 0}.
     * After O(n) preprocessing, any range sum is O(1): {@code sum(a[l..r]) = p[r+1] - p[l]}.
     * Uses {@code long} because summing ints can overflow int (CWE-190).
     */
    public static long[] prefixSums(int[] a) {
        Objects.requireNonNull(a, "a");
        long[] p = new long[a.length + 1];
        for (int i = 0; i < a.length; i++) {
            p[i + 1] = p[i] + a[i];
        }
        return p;
    }

    /** O(1) range sum over the inclusive range [l, r] given prefix sums from {@link #prefixSums}. */
    public static long rangeSum(long[] prefix, int l, int r) {
        Objects.requireNonNull(prefix, "prefix");
        if (l < 0 || r < l || r + 1 >= prefix.length) {
            throw new IndexOutOfBoundsException("bad range [" + l + ", " + r + "]");
        }
        return prefix[r + 1] - prefix[l];
    }

    // ------------------------------------------------------------------ two pointers

    /**
     * Two pointers on a sorted array: indices {i, j} with a[i] + a[j] == target, or null.
     * Invariant: no pair outside [lo, hi] can be the answer. If the sum is too small, a[lo] cannot pair with
     * anything (a[hi] is already the largest candidate), so lo++. Symmetrically for hi--. O(n) time, O(1) space.
     */
    public static int[] pairWithSum(int[] sorted, long target) {
        Objects.requireNonNull(sorted, "sorted");
        int lo = 0;
        int hi = sorted.length - 1;
        while (lo < hi) {
            long sum = (long) sorted[lo] + sorted[hi]; // long: two ints can overflow when added
            if (sum == target) {
                return new int[] {lo, hi};
            } else if (sum < target) {
                lo++;
            } else {
                hi--;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ sliding window

    /** Fixed-size window: maximum sum of any k consecutive elements. O(n): each step adds one, removes one. */
    public static long maxWindowSum(int[] a, int k) {
        Objects.requireNonNull(a, "a");
        if (k <= 0 || k > a.length) {
            throw new IllegalArgumentException("k must be in [1, " + a.length + "]");
        }
        long window = 0;
        for (int i = 0; i < k; i++) {
            window += a[i];
        }
        long best = window;
        for (int i = k; i < a.length; i++) {
            window += a[i] - a[i - k];
            best = Math.max(best, window);
        }
        return best;
    }

    /**
     * Variable-size window: length of the longest substring without repeated characters.
     * Invariant: s[left..right] has no repeats. Each index enters and leaves the window at most once,
     * so the total work is O(n) even though there is a loop inside a loop in spirit.
     */
    public static int longestUniqueSubstring(String s) {
        Objects.requireNonNull(s, "s");
        Map<Character, Integer> lastSeen = new HashMap<>();
        int best = 0;
        int left = 0;
        for (int right = 0; right < s.length(); right++) {
            char c = s.charAt(right);
            Integer prev = lastSeen.get(c);
            if (prev != null && prev >= left) {
                left = prev + 1; // jump past the previous copy; never move left backwards
            }
            lastSeen.put(c, right);
            best = Math.max(best, right - left + 1);
        }
        return best;
    }

    // ------------------------------------------------------------------ Kadane

    /**
     * Kadane's algorithm: maximum sum of a non-empty contiguous subarray. O(n), O(1) space.
     * Invariant: {@code bestEndingHere} is the best sum of a subarray that ends exactly at i.
     * Either extend the previous best subarray or start fresh at i — whichever is larger.
     */
    public static long maxSubarraySum(int[] a) {
        Objects.requireNonNull(a, "a");
        if (a.length == 0) {
            throw new IllegalArgumentException("array must not be empty");
        }
        long bestEndingHere = a[0];
        long best = a[0];
        for (int i = 1; i < a.length; i++) {
            bestEndingHere = Math.max(a[i], bestEndingHere + a[i]);
            best = Math.max(best, bestEndingHere);
        }
        return best;
    }

    // ------------------------------------------------------------------ partitioning

    /**
     * Dutch national flag (Dijkstra): rearranges in place so that values &lt; pivot come first, then == pivot,
     * then &gt; pivot. One pass, O(n), O(1) space. This is the partition step of 3-way quick sort.
     * Invariant: a[0..lt-1] &lt; pivot, a[lt..i-1] == pivot, a[gt+1..n-1] &gt; pivot, a[i..gt] unknown.
     */
    public static void partitionThreeWay(int[] a, int pivot) {
        Objects.requireNonNull(a, "a");
        int lt = 0;
        int i = 0;
        int gt = a.length - 1;
        while (i <= gt) {
            if (a[i] < pivot) {
                swap(a, lt++, i++);
            } else if (a[i] > pivot) {
                swap(a, i, gt--); // do not advance i: the element swapped in from gt is still unknown
            } else {
                i++;
            }
        }
    }

    // ------------------------------------------------------------------ reversal tricks

    /** Reverses a[from..to] inclusive in place. */
    public static void reverseInPlace(int[] a, int from, int to) {
        Objects.requireNonNull(a, "a");
        Objects.checkFromToIndex(from, to + 1, a.length);
        while (from < to) {
            swap(a, from++, to--);
        }
    }

    /**
     * Rotates right by k in place using three reversals: reverse all, reverse first k, reverse the rest.
     * O(n) time, O(1) space — better than allocating a copy or rotating one step k times (O(nk)).
     */
    public static void rotateRightInPlace(int[] a, int k) {
        Objects.requireNonNull(a, "a");
        if (a.length == 0) {
            return;
        }
        int shift = Math.floorMod(k, a.length); // floorMod handles negative k and avoids a negative index
        if (shift == 0) {
            return;
        }
        reverseInPlace(a, 0, a.length - 1);
        reverseInPlace(a, 0, shift - 1);
        reverseInPlace(a, shift, a.length - 1);
    }

    // ------------------------------------------------------------------ merging

    /** Merges two sorted arrays into a new sorted array. O(n + m). Stable: ties take from {@code a} first. */
    public static int[] mergeSorted(int[] a, int[] b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        int[] out = new int[Math.addExact(a.length, b.length)]; // addExact: fail loudly on overflow
        int i = 0;
        int j = 0;
        int k = 0;
        while (i < a.length && j < b.length) {
            out[k++] = (a[i] <= b[j]) ? a[i++] : b[j++];
        }
        while (i < a.length) {
            out[k++] = a[i++];
        }
        while (j < b.length) {
            out[k++] = b[j++];
        }
        return out;
    }

    // ------------------------------------------------------------------ 2D arrays

    /**
     * Rotates a square matrix 90 degrees clockwise into a new matrix: out[c][n-1-r] = m[r][c].
     * Validates that the matrix is square and not jagged — Java 2D arrays are arrays of arrays, so rows can
     * have different lengths, and code that assumes otherwise throws ArrayIndexOutOfBoundsException.
     */
    public static int[][] rotateClockwise(int[][] m) {
        Objects.requireNonNull(m, "m");
        int n = m.length;
        for (int[] row : m) {
            if (row == null || row.length != n) {
                throw new IllegalArgumentException("matrix must be square and non-jagged");
            }
        }
        int[][] out = new int[n][n];
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                out[c][n - 1 - r] = m[r][c];
            }
        }
        return out;
    }

    private static void swap(int[] a, int i, int j) {
        int t = a[i];
        a[i] = a[j];
        a[j] = t;
    }
}
