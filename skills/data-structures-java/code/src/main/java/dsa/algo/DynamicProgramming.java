package dsa.algo;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Classic dynamic programming problems, each chosen to show one shape of DP table.
 *
 * <h2>The method in four steps</h2>
 * <ol>
 *   <li>Define the state: what one table cell means, in words ("best[a] = fewest coins that make amount a").</li>
 *   <li>Write the recurrence: how a cell is computed from smaller cells.</li>
 *   <li>Fix the base cases and an evaluation order in which every cell's inputs are ready before it.</li>
 *   <li>Read the answer, and if needed walk the table backwards to rebuild the actual solution.</li>
 * </ol>
 * Cost is always (number of states) × (work per state). That one line justifies every bound below.
 *
 * <h2>Shapes shown here</h2>
 * <ul>
 *   <li>1D over a value: {@link #fibBottomUp}, {@link #minCoins}, {@link #countCoinCombinations}.</li>
 *   <li>2D over a prefix and a capacity: {@link #knapsack}, {@link #knapsackItems}.</li>
 *   <li>2D over two prefixes: {@link #lcs}, {@link #editDistance}.</li>
 *   <li>Intervals [i, j]: {@link #matrixChainCost}.</li>
 *   <li>DP plus binary search: {@link #longestIncreasingSubsequence}.</li>
 * </ul>
 *
 * <h2>Security</h2>
 * A DP table is sized by the input (an amount, a capacity, two string lengths). An attacker who controls those
 * numbers controls our memory. Every table allocation goes through {@link #checkTableSize}, and every sum or
 * product that can grow without bound uses {@code Math.addExact} / {@code Math.multiplyExact}, so the answer is
 * either right or an exception, never a silent wrap-around.
 */
public final class DynamicProgramming {

    /**
     * Largest table we agree to allocate. 50 million cells is 200 MB of ints: enough for teaching-size problems,
     * small enough that a hostile "capacity = 2_000_000_000" fails fast instead of exhausting the heap.
     */
    static final long MAX_TABLE_CELLS = 50_000_000L;

    /** fib(92) is the largest Fibonacci number that fits in a long; fib(93) overflows. */
    public static final int MAX_FIB_N = 92;

    /** The naive version takes about fib(n) calls; past 40 that is hundreds of millions, so we refuse. */
    public static final int MAX_NAIVE_FIB_N = 40;

    private DynamicProgramming() { }

    private static void checkTableSize(long cells, String what) {
        if (cells > MAX_TABLE_CELLS) {
            throw new IllegalArgumentException(
                what + " needs " + cells + " table cells; the limit is " + MAX_TABLE_CELLS);
        }
    }

    // ---------------------------------------------------------------- Fibonacci: why DP exists

    /**
     * Plain recursion. T(n) = T(n-1) + T(n-2) + O(1), which solves to Θ(φ^n), φ ≈ 1.618: the same subproblems are
     * solved again and again. Kept only to compare with the two versions below.
     */
    public static long fibNaive(int n) {
        if (n < 0 || n > MAX_NAIVE_FIB_N) {
            throw new IllegalArgumentException("n must be in [0, " + MAX_NAIVE_FIB_N + "], was " + n);
        }
        return n < 2 ? n : fibNaive(n - 1) + fibNaive(n - 2);
    }

    /**
     * Top-down DP (memoization): the same recursion, but each answer is stored the first time.
     * n + 1 states × O(1) work = O(n) time, O(n) memory, recursion depth n.
     */
    public static long fibMemo(int n) {
        checkFibN(n);
        long[] memo = new long[n + 1];
        Arrays.fill(memo, -1); // -1 means "not computed"; 0 is a real answer (fib(0))
        return fibMemo(n, memo);
    }

    private static long fibMemo(int n, long[] memo) {
        if (n < 2) {
            return n;
        }
        if (memo[n] < 0) {
            memo[n] = fibMemo(n - 1, memo) + fibMemo(n - 2, memo);
        }
        return memo[n];
    }

    /**
     * Bottom-up DP (tabulation) with the table shrunk to the two cells the recurrence reads.
     * O(n) time, O(1) memory, no recursion.
     */
    public static long fibBottomUp(int n) {
        checkFibN(n);
        long prev = 0;
        long cur = n == 0 ? 0 : 1;
        for (int i = 2; i <= n; i++) {
            long next = prev + cur; // cannot overflow: n <= MAX_FIB_N was checked
            prev = cur;
            cur = next;
        }
        return cur;
    }

    private static void checkFibN(int n) {
        if (n < 0 || n > MAX_FIB_N) {
            throw new IllegalArgumentException("n must be in [0, " + MAX_FIB_N + "], was " + n);
        }
    }

    // ---------------------------------------------------------------- Coins: 1D over an amount

    /**
     * Fewest coins that sum to {@code amount}, each coin usable any number of times; -1 if impossible.
     * State best[a] = fewest coins for amount a. Recurrence best[a] = 1 + min over coins c ≤ a of best[a - c].
     * (amount + 1) states × k coins = O(amount · k) time, O(amount) memory.
     * Greedy (always take the largest coin) is wrong in general: coins {1, 3, 4}, amount 6 → greedy 4+1+1, best 3+3.
     */
    public static int minCoins(int[] coins, int amount) {
        checkCoins(coins, amount);
        checkTableSize(amount + 1L, "minCoins");
        final int impossible = Integer.MAX_VALUE;
        int[] best = new int[amount + 1];
        Arrays.fill(best, impossible);
        best[0] = 0;
        for (int a = 1; a <= amount; a++) {
            for (int c : coins) {
                if (c <= a && best[a - c] != impossible) {
                    best[a] = Math.min(best[a], best[a - c] + 1); // + 1 is safe: best[a - c] <= amount
                }
            }
        }
        return best[amount] == impossible ? -1 : best[amount];
    }

    /**
     * Number of different multisets of coins that sum to amount: {1,2} for 3 counts 1+1+1 and 1+2 (2 ways).
     * Coins are the OUTER loop, so each coin is considered once and 1+2 and 2+1 are the same combination.
     * O(amount · k) time, O(amount) memory. Throws ArithmeticException if the count exceeds a long.
     * Duplicate coin values are rejected: they would count the same combination twice.
     */
    public static long countCoinCombinations(int[] coins, int amount) {
        checkCoins(coins, amount);
        checkDistinct(coins);
        checkTableSize(amount + 1L, "countCoinCombinations");
        long[] ways = new long[amount + 1];
        ways[0] = 1; // one way to make 0: take nothing
        for (int c : coins) {
            for (int a = c; a <= amount; a++) {
                ways[a] = Math.addExact(ways[a], ways[a - c]);
            }
        }
        return ways[amount];
    }

    /**
     * Number of ordered sequences of coins that sum to amount: {1,2} for 3 counts 1+1+1, 1+2, 2+1 (3 ways).
     * The only change from {@link #countCoinCombinations} is that the AMOUNT is the outer loop. Swapping two loops
     * changes the question being answered: a classic DP trap. O(amount · k) time, O(amount) memory.
     */
    public static long countCoinSequences(int[] coins, int amount) {
        checkCoins(coins, amount);
        checkDistinct(coins);
        checkTableSize(amount + 1L, "countCoinSequences");
        long[] ways = new long[amount + 1];
        ways[0] = 1;
        for (int a = 1; a <= amount; a++) {
            for (int c : coins) {
                if (c <= a) {
                    ways[a] = Math.addExact(ways[a], ways[a - c]);
                }
            }
        }
        return ways[amount];
    }

    private static void checkCoins(int[] coins, int amount) {
        Objects.requireNonNull(coins, "coins");
        if (amount < 0) {
            throw new IllegalArgumentException("amount must be non-negative, was " + amount);
        }
        for (int c : coins) {
            if (c <= 0) {
                throw new IllegalArgumentException("coin values must be positive, found " + c);
            }
        }
    }

    private static void checkDistinct(int[] coins) {
        Set<Integer> seen = new HashSet<>();
        for (int c : coins) {
            if (!seen.add(c)) {
                throw new IllegalArgumentException("duplicate coin value " + c);
            }
        }
    }

    // ---------------------------------------------------------------- 0/1 knapsack: prefix × capacity

    /**
     * Best total value of items whose weights fit in capacity; each item taken at most once.
     * State best[i][w] = best value using the first i items with capacity w;
     * best[i][w] = max(best[i-1][w], values[i-1] + best[i-1][w - weights[i-1]]).
     * n · (capacity + 1) states × O(1) = O(n · capacity) time. Row i reads only row i-1, so one row is enough:
     * O(capacity) memory, provided w runs DOWNWARD (see the comment in the loop).
     *
     * <p>Note O(n · capacity) is "pseudo-polynomial": polynomial in the VALUE of capacity, exponential in the number
     * of bits needed to write it. The problem is NP-hard; this is fast only while capacity is small.
     */
    public static long knapsack(int[] weights, int[] values, int capacity) {
        checkItems(weights, values, capacity);
        checkTableSize(capacity + 1L, "knapsack");
        long[] best = new long[capacity + 1];
        for (int i = 0; i < weights.length; i++) {
            // Downward: best[w - weight] still holds the value WITHOUT item i. Going upward would read a cell that
            // already includes item i and take it twice, which silently solves the unbounded knapsack instead.
            for (int w = capacity; w >= weights[i]; w--) {
                best[w] = Math.max(best[w], best[w - weights[i]] + values[i]); // sum of ints fits in a long
            }
        }
        return best[capacity];
    }

    /**
     * Same problem, but returns the chosen item indices (ascending). Rebuilding the choice needs every row, so
     * this keeps the full (n + 1) × (capacity + 1) table: O(n · capacity) time and memory.
     */
    public static int[] knapsackItems(int[] weights, int[] values, int capacity) {
        checkItems(weights, values, capacity);
        int n = weights.length;
        checkTableSize((n + 1L) * (capacity + 1L), "knapsackItems");
        long[][] best = new long[n + 1][capacity + 1];
        for (int i = 1; i <= n; i++) {
            int wi = weights[i - 1];
            for (int w = 0; w <= capacity; w++) {
                best[i][w] = best[i - 1][w];
                if (wi <= w) {
                    best[i][w] = Math.max(best[i][w], best[i - 1][w - wi] + values[i - 1]);
                }
            }
        }
        // Walk back: if the value changed between rows i-1 and i, item i-1 was taken.
        int[] chosen = new int[n];
        int count = 0;
        int w = capacity;
        for (int i = n; i >= 1; i--) {
            if (best[i][w] != best[i - 1][w]) {
                chosen[count++] = i - 1;
                w -= weights[i - 1];
            }
        }
        int[] result = new int[count];
        for (int k = 0; k < count; k++) {
            result[k] = chosen[count - 1 - k];
        }
        return result;
    }

    private static void checkItems(int[] weights, int[] values, int capacity) {
        Objects.requireNonNull(weights, "weights");
        Objects.requireNonNull(values, "values");
        if (weights.length != values.length) {
            throw new IllegalArgumentException(
                "weights and values differ in length: " + weights.length + " vs " + values.length);
        }
        if (capacity < 0) {
            throw new IllegalArgumentException("capacity must be non-negative, was " + capacity);
        }
        for (int i = 0; i < weights.length; i++) {
            if (weights[i] < 0 || values[i] < 0) {
                throw new IllegalArgumentException("item " + i + " has a negative weight or value");
            }
        }
    }

    // ---------------------------------------------------------------- Two strings: prefix × prefix

    /**
     * Length of the longest common subsequence (not necessarily contiguous). "ABCBDAB" and "BDCABA" → 4.
     * State len[i][j] = LCS of a's first i chars and b's first j chars;
     * equal last chars → len[i-1][j-1] + 1, otherwise max(len[i-1][j], len[i][j-1]).
     * (m+1)(n+1) states × O(1) = O(m · n) time; only the previous row is read, so O(min(m, n)) memory.
     * Compares UTF-16 chars: a character outside the BMP (an emoji) counts as two.
     */
    public static int lcsLength(String a, String b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        if (b.length() > a.length()) {
            String t = a;
            a = b;
            b = t; // keep the row as short as possible
        }
        int[] prev = new int[b.length() + 1];
        int[] cur = new int[b.length() + 1];
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                cur[j] = a.charAt(i - 1) == b.charAt(j - 1)
                    ? prev[j - 1] + 1
                    : Math.max(prev[j], cur[j - 1]);
            }
            int[] t = prev;
            prev = cur;
            cur = t;
        }
        return prev[b.length()];
    }

    /** One longest common subsequence itself. Needs the full table to walk back: O(m · n) time and memory. */
    public static String lcs(String a, String b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        int m = a.length();
        int n = b.length();
        checkTableSize((m + 1L) * (n + 1L), "lcs");
        int[][] len = new int[m + 1][n + 1];
        for (int i = 1; i <= m; i++) {
            for (int j = 1; j <= n; j++) {
                len[i][j] = a.charAt(i - 1) == b.charAt(j - 1)
                    ? len[i - 1][j - 1] + 1
                    : Math.max(len[i - 1][j], len[i][j - 1]);
            }
        }
        char[] out = new char[len[m][n]];
        int k = out.length;
        int i = m;
        int j = n;
        while (i > 0 && j > 0) {
            if (a.charAt(i - 1) == b.charAt(j - 1)) {
                out[--k] = a.charAt(i - 1);
                i--;
                j--;
            } else if (len[i - 1][j] >= len[i][j - 1]) {
                i--;
            } else {
                j--;
            }
        }
        return new String(out);
    }

    /**
     * Levenshtein distance: fewest single-char inserts, deletes and substitutions turning a into b.
     * "kitten" → "sitting" = 3. State d[i][j] for the two prefixes;
     * d[i][j] = d[i-1][j-1] if the last chars match, else 1 + min(d[i-1][j], d[i][j-1], d[i-1][j-1]).
     * Base cases: d[i][0] = i (delete everything), d[0][j] = j (insert everything).
     * O(m · n) time, O(min(m, n)) memory.
     */
    public static int editDistance(String a, String b) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        if (b.length() > a.length()) {
            String t = a;
            a = b;
            b = t; // distance is symmetric, so swapping is free and keeps the row short
        }
        int[] prev = new int[b.length() + 1];
        int[] cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                if (a.charAt(i - 1) == b.charAt(j - 1)) {
                    cur[j] = prev[j - 1];
                } else {
                    cur[j] = 1 + Math.min(prev[j - 1], Math.min(prev[j], cur[j - 1]));
                }
            }
            int[] t = prev;
            prev = cur;
            cur = t;
        }
        return prev[b.length()];
    }

    // ---------------------------------------------------------------- LIS: DP plus binary search

    /**
     * Length of the longest strictly increasing subsequence, the direct O(n²) DP.
     * len[i] = 1 + max len[j] over j &lt; i with a[j] &lt; a[i]. n states × O(n) work = O(n²).
     */
    public static int lisLengthQuadratic(int[] a) {
        Objects.requireNonNull(a, "a");
        checkTableSize(a.length, "lisLengthQuadratic");
        int[] len = new int[a.length];
        int best = 0;
        for (int i = 0; i < a.length; i++) {
            len[i] = 1;
            for (int j = 0; j < i; j++) {
                if (a[j] < a[i]) {
                    len[i] = Math.max(len[i], len[j] + 1);
                }
            }
            best = Math.max(best, len[i]);
        }
        return best;
    }

    /**
     * One longest strictly increasing subsequence, in O(n log n).
     * tail[k] = index of the smallest possible last value of an increasing subsequence of length k + 1.
     * Those last values are increasing in k, so the place for a[i] is found by binary search (a lower bound,
     * as in {@link Searching#lowerBound}). n elements × O(log n) search = O(n log n); O(n) memory.
     */
    public static int[] longestIncreasingSubsequence(int[] a) {
        Objects.requireNonNull(a, "a");
        int n = a.length;
        checkTableSize(2L * n, "longestIncreasingSubsequence");
        int[] tail = new int[n];
        int[] parent = new int[n]; // parent[i] = previous index in the best subsequence ending at i
        int length = 0;
        for (int i = 0; i < n; i++) {
            int lo = 0;
            int hi = length;
            while (lo < hi) { // first k with a[tail[k]] >= a[i]; ">=" makes the result STRICTLY increasing
                int mid = (lo + hi) >>> 1;
                if (a[tail[mid]] < a[i]) {
                    lo = mid + 1;
                } else {
                    hi = mid;
                }
            }
            parent[i] = lo > 0 ? tail[lo - 1] : -1;
            tail[lo] = i;
            if (lo == length) {
                length++;
            }
        }
        int[] result = new int[length];
        int k = length == 0 ? -1 : tail[length - 1];
        for (int j = length - 1; j >= 0; j--) {
            result[j] = a[k];
            k = parent[k];
        }
        return result;
    }

    // ---------------------------------------------------------------- Intervals: matrix chain order

    /**
     * Fewest scalar multiplications to compute A1 · A2 · ... · An, where Ai is dims[i-1] × dims[i].
     * State cost[i][j] = cheapest way to multiply Ai..Aj; try every split point k:
     * cost[i][j] = min over k of cost[i][k] + cost[k+1][j] + dims[i-1] · dims[k] · dims[j].
     * Cells are filled by increasing interval length so both halves are ready.
     * About n²/2 states × O(n) splits = O(n³) time, O(n²) memory.
     * Throws ArithmeticException if a cost does not fit in a long.
     */
    public static long matrixChainCost(int[] dims) {
        Objects.requireNonNull(dims, "dims");
        if (dims.length < 2) {
            throw new IllegalArgumentException("need at least one matrix, i.e. two dimensions");
        }
        for (int d : dims) {
            if (d <= 0) {
                throw new IllegalArgumentException("dimensions must be positive, found " + d);
            }
        }
        int n = dims.length - 1;
        checkTableSize((n + 1L) * (n + 1L), "matrixChainCost");
        long[][] cost = new long[n + 1][n + 1]; // 1-based to match the formula; cost[i][i] = 0
        for (int span = 2; span <= n; span++) {
            for (int i = 1; i + span - 1 <= n; i++) {
                int j = i + span - 1;
                long best = Long.MAX_VALUE;
                for (int k = i; k < j; k++) {
                    long mult = Math.multiplyExact(Math.multiplyExact((long) dims[i - 1], dims[k]), dims[j]);
                    long total = Math.addExact(Math.addExact(cost[i][k], cost[k + 1][j]), mult);
                    best = Math.min(best, total);
                }
                cost[i][j] = best;
            }
        }
        return cost[1][n];
    }

    // ---------------------------------------------------------------- Kadane: the smallest useful DP

    /**
     * Largest sum of a non-empty contiguous subarray. State endingHere = best sum of a subarray that ends at i;
     * either extend the previous one or start fresh: max(a[i], endingHere + a[i]). O(n) time, O(1) memory.
     * Uses long so that sums of many large ints cannot overflow.
     */
    public static long maxSubarraySum(int[] a) {
        Objects.requireNonNull(a, "a");
        if (a.length == 0) {
            throw new IllegalArgumentException("array must not be empty");
        }
        long endingHere = a[0];
        long best = a[0];
        for (int i = 1; i < a.length; i++) {
            endingHere = Math.max(a[i], endingHere + a[i]);
            best = Math.max(best, endingHere);
        }
        return best;
    }
}
