package dsa.algo;

import dsa.tests.Check;

import java.util.Random;

/**
 * DP answers are checked against brute force: plain exhaustive search that is obviously correct and too slow for
 * anything but small inputs. There is no JDK class to compare with, so brute force is the reference.
 */
final class DynamicProgrammingTests {

    private DynamicProgrammingTests() { }

    static void run() {
        fibonacci();
        coins();
        knapsack();
        strings();
        lis();
        matrixChain();
        kadane();
        validation();
    }

    // ---------------------------------------------------------------- Fibonacci

    private static void fibonacci() {
        for (int n = 0; n <= 25; n++) {
            long naive = DynamicProgramming.fibNaive(n);
            Check.assertEquals(naive, DynamicProgramming.fibMemo(n), "fibMemo(" + n + ") equals naive");
            Check.assertEquals(naive, DynamicProgramming.fibBottomUp(n), "fibBottomUp(" + n + ") equals naive");
        }
        for (int n = 2; n <= DynamicProgramming.MAX_FIB_N; n++) {
            long f = DynamicProgramming.fibBottomUp(n);
            Check.assertEquals(DynamicProgramming.fibBottomUp(n - 1) + DynamicProgramming.fibBottomUp(n - 2), f,
                "fib recurrence holds at " + n);
            Check.assertEquals(f, DynamicProgramming.fibMemo(n), "memo and bottom-up agree at " + n);
        }
        Check.assertEquals(7_540_113_804_746_346_429L, DynamicProgramming.fibBottomUp(92), "fib(92), largest in a long");
        Check.assertThrows(IllegalArgumentException.class, () -> DynamicProgramming.fibBottomUp(93),
            "fib(93) would overflow a long, so it is refused");
        Check.assertThrows(IllegalArgumentException.class, () -> DynamicProgramming.fibMemo(-1), "negative n");
        Check.assertThrows(IllegalArgumentException.class, () -> DynamicProgramming.fibNaive(41),
            "naive fib refuses inputs that would take seconds");
    }

    // ---------------------------------------------------------------- Coins

    private static void coins() {
        Check.assertEquals(2, DynamicProgramming.minCoins(new int[] {1, 3, 4}, 6), "3+3 beats greedy 4+1+1");
        Check.assertEquals(-1, DynamicProgramming.minCoins(new int[] {2}, 3), "odd amount from even coins");
        Check.assertEquals(0, DynamicProgramming.minCoins(new int[] {5}, 0), "amount 0 needs no coins");
        Check.assertEquals(-1, DynamicProgramming.minCoins(new int[] {}, 1), "no coins, positive amount");
        Check.assertEquals(0, DynamicProgramming.minCoins(new int[] {}, 0), "no coins, amount 0");
        Check.assertEquals(2, DynamicProgramming.minCoins(new int[] {3, 3, 1}, 6), "duplicate coins are harmless here");
        Check.assertEquals(2L, DynamicProgramming.countCoinCombinations(new int[] {1, 2}, 3), "{1,2} -> 3: 2 multisets");
        Check.assertEquals(3L, DynamicProgramming.countCoinSequences(new int[] {1, 2}, 3), "{1,2} -> 3: 3 sequences");
        Check.assertEquals(1L, DynamicProgramming.countCoinCombinations(new int[] {}, 0), "empty set makes 0 once");
        Check.assertEquals(0L, DynamicProgramming.countCoinCombinations(new int[] {7}, 3), "coin larger than amount");

        Random rnd = new Random(42);
        for (int trial = 0; trial < 300; trial++) {
            int[] coins = distinctRandom(rnd, 1 + rnd.nextInt(4), 1, 9);
            int amount = rnd.nextInt(25);
            Check.assertEquals(minCoinsBrute(coins, amount), DynamicProgramming.minCoins(coins, amount),
                "minCoins matches brute force");
            Check.assertEquals(combinationsBrute(coins, 0, amount),
                DynamicProgramming.countCoinCombinations(coins, amount), "combinations match brute force");
            Check.assertEquals(sequencesBrute(coins, amount),
                DynamicProgramming.countCoinSequences(coins, amount), "sequences match brute force");
        }
        // Sequences with coin 1 and 2 are Fibonacci numbers: ways(n) = fib(n + 1). At n = 92 that is fib(93),
        // which overflows a long, so the exact arithmetic must throw instead of returning a negative count.
        Check.assertEquals(DynamicProgramming.fibBottomUp(91),
            DynamicProgramming.countCoinSequences(new int[] {1, 2}, 90), "sequences of 1s and 2s are Fibonacci");
        Check.assertThrows(ArithmeticException.class,
            () -> DynamicProgramming.countCoinSequences(new int[] {1, 2}, 92), "count overflow is detected");
    }

    private static int minCoinsBrute(int[] coins, int amount) {
        if (amount == 0) {
            return 0;
        }
        int best = -1;
        for (int c : coins) {
            if (c <= amount) {
                int rest = minCoinsBrute(coins, amount - c);
                if (rest >= 0 && (best < 0 || rest + 1 < best)) {
                    best = rest + 1;
                }
            }
        }
        return best;
    }

    /** Count multisets by deciding, coin by coin, how many of coin i to take. */
    private static long combinationsBrute(int[] coins, int i, int amount) {
        if (i == coins.length) {
            return amount == 0 ? 1 : 0;
        }
        long total = 0;
        for (int used = 0; used * coins[i] <= amount; used++) {
            total += combinationsBrute(coins, i + 1, amount - used * coins[i]);
        }
        return total;
    }

    private static long sequencesBrute(int[] coins, int amount) {
        if (amount == 0) {
            return 1;
        }
        long total = 0;
        for (int c : coins) {
            if (c <= amount) {
                total += sequencesBrute(coins, amount - c);
            }
        }
        return total;
    }

    // ---------------------------------------------------------------- Knapsack

    private static void knapsack() {
        int[] w = {1, 3, 4, 5};
        int[] v = {1, 4, 5, 7};
        Check.assertEquals(9L, DynamicProgramming.knapsack(w, v, 7), "classic small knapsack");
        int[] items = DynamicProgramming.knapsackItems(w, v, 7);
        Check.assertEquals(9L, valueOf(items, v), "chosen items reach the optimum");
        Check.assertTrue(weightOf(items, w) <= 7, "chosen items fit");
        Check.assertEquals(0L, DynamicProgramming.knapsack(new int[] {}, new int[] {}, 10), "no items");
        Check.assertEquals(0L, DynamicProgramming.knapsack(new int[] {5}, new int[] {9}, 4), "one item too heavy");
        Check.assertEquals(9L, DynamicProgramming.knapsack(new int[] {5}, new int[] {9}, 5), "one item fits exactly");
        Check.assertEquals(0, DynamicProgramming.knapsackItems(new int[] {}, new int[] {}, 0).length, "empty choice");
        // Each item at most once: two copies of the same item may both be taken, but not a third.
        Check.assertEquals(20L, DynamicProgramming.knapsack(new int[] {2, 2}, new int[] {10, 10}, 100),
            "0/1: every item used at most once");
        Check.assertEquals(7L, DynamicProgramming.knapsack(new int[] {0, 3}, new int[] {2, 5}, 3),
            "zero-weight item is taken once");

        Random rnd = new Random(7);
        for (int trial = 0; trial < 300; trial++) {
            int n = rnd.nextInt(11);
            int[] ws = new int[n];
            int[] vs = new int[n];
            for (int i = 0; i < n; i++) {
                ws[i] = rnd.nextInt(10);
                vs[i] = rnd.nextInt(20);
            }
            int cap = rnd.nextInt(30);
            long expected = knapsackBrute(ws, vs, cap);
            Check.assertEquals(expected, DynamicProgramming.knapsack(ws, vs, cap), "knapsack matches brute force");
            int[] chosen = DynamicProgramming.knapsackItems(ws, vs, cap);
            Check.assertEquals(expected, valueOf(chosen, vs), "knapsackItems value matches brute force");
            Check.assertTrue(weightOf(chosen, ws) <= cap, "knapsackItems respects capacity");
            Check.assertTrue(strictlyIncreasing(chosen), "knapsackItems indices are ascending and distinct");
        }
        // Large values: the total exceeds an int but must not overflow the long answer.
        int[] big = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE};
        Check.assertEquals(3L * Integer.MAX_VALUE, DynamicProgramming.knapsack(new int[] {1, 1, 1}, big, 3),
            "values summing past Integer.MAX_VALUE");
    }

    private static long knapsackBrute(int[] w, int[] v, int cap) {
        long best = 0;
        for (int mask = 0; mask < (1 << w.length); mask++) {
            long weight = 0;
            long value = 0;
            for (int i = 0; i < w.length; i++) {
                if ((mask & (1 << i)) != 0) {
                    weight += w[i];
                    value += v[i];
                }
            }
            if (weight <= cap) {
                best = Math.max(best, value);
            }
        }
        return best;
    }

    private static long valueOf(int[] items, int[] v) {
        long s = 0;
        for (int i : items) {
            s += v[i];
        }
        return s;
    }

    private static long weightOf(int[] items, int[] w) {
        long s = 0;
        for (int i : items) {
            s += w[i];
        }
        return s;
    }

    // ---------------------------------------------------------------- LCS and edit distance

    private static void strings() {
        Check.assertEquals(4, DynamicProgramming.lcsLength("ABCBDAB", "BDCABA"), "textbook LCS length");
        Check.assertEquals(4, DynamicProgramming.lcs("ABCBDAB", "BDCABA").length(), "textbook LCS string length");
        Check.assertEquals(0, DynamicProgramming.lcsLength("", "abc"), "LCS with empty string");
        Check.assertEquals("", DynamicProgramming.lcs("abc", ""), "LCS string with empty string");
        Check.assertEquals("a", DynamicProgramming.lcs("a", "a"), "LCS of one equal char");
        Check.assertEquals(3, DynamicProgramming.editDistance("kitten", "sitting"), "kitten -> sitting");
        Check.assertEquals(3, DynamicProgramming.editDistance("", "abc"), "insert everything");
        Check.assertEquals(3, DynamicProgramming.editDistance("abc", ""), "delete everything");
        Check.assertEquals(0, DynamicProgramming.editDistance("same", "same"), "identical strings");
        Check.assertEquals(1, DynamicProgramming.editDistance("a", "b"), "one substitution");

        Random rnd = new Random(3);
        for (int trial = 0; trial < 400; trial++) {
            String a = randomString(rnd, rnd.nextInt(8), 3);
            String b = randomString(rnd, rnd.nextInt(8), 3);
            int expected = lcsBrute(a, b, a.length(), b.length());
            Check.assertEquals(expected, DynamicProgramming.lcsLength(a, b), "lcsLength matches brute force");
            String s = DynamicProgramming.lcs(a, b);
            Check.assertEquals(expected, s.length(), "lcs string has the optimal length");
            Check.assertTrue(isSubsequence(s, a) && isSubsequence(s, b), "lcs string is common to both");
            int d = DynamicProgramming.editDistance(a, b);
            Check.assertEquals(editBrute(a, b, a.length(), b.length()), d, "editDistance matches brute force");
            Check.assertEquals(d, DynamicProgramming.editDistance(b, a), "edit distance is symmetric");
            Check.assertTrue(d >= Math.abs(a.length() - b.length()) && d <= Math.max(a.length(), b.length()),
                "edit distance lies between the length gap and the longer length");
        }
    }

    private static int lcsBrute(String a, String b, int i, int j) {
        if (i == 0 || j == 0) {
            return 0;
        }
        if (a.charAt(i - 1) == b.charAt(j - 1)) {
            return lcsBrute(a, b, i - 1, j - 1) + 1;
        }
        return Math.max(lcsBrute(a, b, i - 1, j), lcsBrute(a, b, i, j - 1));
    }

    private static int editBrute(String a, String b, int i, int j) {
        if (i == 0) {
            return j;
        }
        if (j == 0) {
            return i;
        }
        if (a.charAt(i - 1) == b.charAt(j - 1)) {
            return editBrute(a, b, i - 1, j - 1);
        }
        return 1 + Math.min(editBrute(a, b, i - 1, j - 1),
            Math.min(editBrute(a, b, i - 1, j), editBrute(a, b, i, j - 1)));
    }

    private static boolean isSubsequence(String s, String t) {
        int k = 0;
        for (int i = 0; i < t.length() && k < s.length(); i++) {
            if (t.charAt(i) == s.charAt(k)) {
                k++;
            }
        }
        return k == s.length();
    }

    // ---------------------------------------------------------------- LIS

    private static void lis() {
        Check.assertEquals(0, DynamicProgramming.longestIncreasingSubsequence(new int[] {}).length, "LIS of empty");
        Check.assertEquals(1, DynamicProgramming.longestIncreasingSubsequence(new int[] {5}).length, "LIS of one");
        Check.assertEquals(1, DynamicProgramming.longestIncreasingSubsequence(new int[] {4, 4, 4}).length,
            "duplicates do not extend a strictly increasing run");
        Check.assertEquals(2, DynamicProgramming.longestIncreasingSubsequence(new int[] {1, 2}).length, "LIS of two");
        Check.assertEquals(4, DynamicProgramming.longestIncreasingSubsequence(
            new int[] {10, 9, 2, 5, 3, 7, 101, 18}).length, "classic LIS example");

        Random rnd = new Random(11);
        for (int trial = 0; trial < 300; trial++) {
            int n = rnd.nextInt(13);
            int[] a = new int[n];
            for (int i = 0; i < n; i++) {
                a[i] = rnd.nextInt(10) - 5;
            }
            int[] seq = DynamicProgramming.longestIncreasingSubsequence(a);
            Check.assertEquals(lisBrute(a), seq.length, "LIS length matches brute force");
            Check.assertEquals(seq.length, DynamicProgramming.lisLengthQuadratic(a), "O(n^2) and O(n log n) agree");
            Check.assertTrue(strictlyIncreasing(seq), "LIS result is strictly increasing");
            Check.assertTrue(isSubsequence(seq, a), "LIS result is a subsequence of the input");
        }
        int[] large = new int[2_000];
        for (int i = 0; i < large.length; i++) {
            large[i] = rnd.nextInt(1_000_000);
        }
        Check.assertEquals(DynamicProgramming.lisLengthQuadratic(large),
            DynamicProgramming.longestIncreasingSubsequence(large).length, "LIS agrees on 2,000 random values");
    }

    private static int lisBrute(int[] a) {
        int best = 0;
        for (int mask = 0; mask < (1 << a.length); mask++) {
            int count = 0;
            long last = Long.MIN_VALUE;
            boolean ok = true;
            for (int i = 0; i < a.length && ok; i++) {
                if ((mask & (1 << i)) != 0) {
                    ok = a[i] > last;
                    last = a[i];
                    count++;
                }
            }
            if (ok) {
                best = Math.max(best, count);
            }
        }
        return best;
    }

    private static boolean isSubsequence(int[] s, int[] t) {
        int k = 0;
        for (int i = 0; i < t.length && k < s.length; i++) {
            if (t[i] == s[k]) {
                k++;
            }
        }
        return k == s.length;
    }

    // ---------------------------------------------------------------- Matrix chain

    private static void matrixChain() {
        Check.assertEquals(15_125L, DynamicProgramming.matrixChainCost(new int[] {30, 35, 15, 5, 10, 20, 25}),
            "six-matrix example from CLRS 14.2");
        Check.assertEquals(0L, DynamicProgramming.matrixChainCost(new int[] {10, 20}), "one matrix costs nothing");
        Check.assertEquals(6_000L, DynamicProgramming.matrixChainCost(new int[] {10, 20, 30}), "two matrices");
        // (10x100)(100x5)(5x50): ((AB)C) = 5,000 + 2,500 = 7,500; (A(BC)) = 25,000 + 50,000 = 75,000.
        Check.assertEquals(7_500L, DynamicProgramming.matrixChainCost(new int[] {10, 100, 5, 50}),
            "the split point matters by a factor of 10");

        Random rnd = new Random(5);
        for (int trial = 0; trial < 200; trial++) {
            int[] dims = new int[2 + rnd.nextInt(7)];
            for (int i = 0; i < dims.length; i++) {
                dims[i] = 1 + rnd.nextInt(30);
            }
            Check.assertEquals(chainBrute(dims, 1, dims.length - 1), DynamicProgramming.matrixChainCost(dims),
                "matrix chain matches brute force");
        }
        int m = Integer.MAX_VALUE;
        Check.assertThrows(ArithmeticException.class,
            () -> DynamicProgramming.matrixChainCost(new int[] {m, m, m, m}), "cost overflow is detected");
    }

    private static long chainBrute(int[] dims, int i, int j) {
        if (i == j) {
            return 0;
        }
        long best = Long.MAX_VALUE;
        for (int k = i; k < j; k++) {
            best = Math.min(best, chainBrute(dims, i, k) + chainBrute(dims, k + 1, j)
                + (long) dims[i - 1] * dims[k] * dims[j]);
        }
        return best;
    }

    // ---------------------------------------------------------------- Kadane

    private static void kadane() {
        Check.assertEquals(6L, DynamicProgramming.maxSubarraySum(new int[] {-2, 1, -3, 4, -1, 2, 1, -5, 4}),
            "classic max subarray");
        Check.assertEquals(-1L, DynamicProgramming.maxSubarraySum(new int[] {-3, -1, -2}), "all negative");
        Check.assertEquals(7L, DynamicProgramming.maxSubarraySum(new int[] {7}), "one element");
        Check.assertEquals(2L * Integer.MAX_VALUE,
            DynamicProgramming.maxSubarraySum(new int[] {Integer.MAX_VALUE, Integer.MAX_VALUE}), "no int overflow");
        Random rnd = new Random(9);
        for (int trial = 0; trial < 300; trial++) {
            int[] a = new int[1 + rnd.nextInt(30)];
            for (int i = 0; i < a.length; i++) {
                a[i] = rnd.nextInt(41) - 20;
            }
            long best = Long.MIN_VALUE;
            for (int i = 0; i < a.length; i++) {
                long sum = 0;
                for (int j = i; j < a.length; j++) {
                    sum += a[j];
                    best = Math.max(best, sum);
                }
            }
            Check.assertEquals(best, DynamicProgramming.maxSubarraySum(a), "Kadane matches O(n^2) brute force");
        }
    }

    // ---------------------------------------------------------------- Argument checks and size limits

    private static void validation() {
        Check.assertThrows(NullPointerException.class, () -> DynamicProgramming.minCoins(null, 3), "null coins");
        Check.assertThrows(IllegalArgumentException.class, () -> DynamicProgramming.minCoins(new int[] {1}, -1),
            "negative amount");
        Check.assertThrows(IllegalArgumentException.class, () -> DynamicProgramming.minCoins(new int[] {0, 1}, 3),
            "zero coin would loop forever in a naive version");
        Check.assertThrows(IllegalArgumentException.class,
            () -> DynamicProgramming.countCoinCombinations(new int[] {1, 1}, 3), "duplicate coins double-count");
        Check.assertThrows(IllegalArgumentException.class,
            () -> DynamicProgramming.minCoins(new int[] {1}, Integer.MAX_VALUE), "huge amount refused before allocating");
        Check.assertThrows(IllegalArgumentException.class,
            () -> DynamicProgramming.knapsack(new int[] {1}, new int[] {1, 2}, 5), "mismatched item arrays");
        Check.assertThrows(IllegalArgumentException.class,
            () -> DynamicProgramming.knapsack(new int[] {-1}, new int[] {1}, 5), "negative weight");
        Check.assertThrows(IllegalArgumentException.class,
            () -> DynamicProgramming.knapsack(new int[] {1}, new int[] {1}, -1), "negative capacity");
        Check.assertThrows(IllegalArgumentException.class,
            () -> DynamicProgramming.knapsackItems(new int[100], new int[100], 1_000_000),
            "101 x 1,000,001 table is over the limit");
        String longA = "a".repeat(10_000);
        Check.assertThrows(IllegalArgumentException.class, () -> DynamicProgramming.lcs(longA, longA),
            "full LCS table of 10,001 x 10,001 is over the limit");
        Check.assertEquals(10_000, DynamicProgramming.lcsLength(longA, longA),
            "two-row LCS handles the same input in O(n) memory");
        Check.assertThrows(NullPointerException.class, () -> DynamicProgramming.editDistance(null, "a"), "null string");
        Check.assertThrows(IllegalArgumentException.class, () -> DynamicProgramming.matrixChainCost(new int[] {5}),
            "one dimension is not a matrix");
        Check.assertThrows(IllegalArgumentException.class,
            () -> DynamicProgramming.matrixChainCost(new int[] {5, 0, 3}), "zero dimension");
        Check.assertThrows(IllegalArgumentException.class, () -> DynamicProgramming.maxSubarraySum(new int[] {}),
            "empty array has no non-empty subarray");
    }

    // ---------------------------------------------------------------- helpers

    private static int[] distinctRandom(Random rnd, int count, int min, int max) {
        int[] out = new int[count];
        int filled = 0;
        while (filled < count) {
            int c = min + rnd.nextInt(max - min + 1);
            boolean dup = false;
            for (int i = 0; i < filled; i++) {
                dup |= out[i] == c;
            }
            if (!dup) {
                out[filled++] = c;
            }
        }
        return out;
    }

    private static String randomString(Random rnd, int length, int alphabet) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append((char) ('a' + rnd.nextInt(alphabet)));
        }
        return sb.toString();
    }

    private static boolean strictlyIncreasing(int[] a) {
        for (int i = 1; i < a.length; i++) {
            if (a[i - 1] >= a[i]) {
                return false;
            }
        }
        return true;
    }
}
