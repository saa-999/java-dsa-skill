package dsa.tests;

import java.util.Random;

/**
 * Numerical checks of the formulas in references/foundations/math-toolkit.md, so the reference stays correct.
 */
public final class MathFormulaTests {

    private MathFormulaTests() { }

    public static void run() {
        sums();
        treeFormulas();
        hashingFormulas();
        bloomFormulas();
        amortizedDoubling();
    }

    private static void sums() {
        int n = 1_000;
        long s1 = 0;
        long s2 = 0;
        double h = 0;
        for (int i = 1; i <= n; i++) {
            s1 += i;
            s2 += (long) i * i;
            h += 1.0 / i;
        }
        Check.assertEquals((long) n * (n + 1) / 2, s1, "sum of i");
        Check.assertEquals((long) n * (n + 1) * (2L * n + 1) / 6, s2, "sum of i^2");
        Check.assertNear(Math.log(n) + 0.5772156649, h, 1e-3, "harmonic number ~ ln n + gamma");
        double s = 0;
        for (int i = 0; i < 60; i++) {
            s += i / Math.pow(2, i);
        }
        Check.assertNear(2.0, s, 1e-9, "sum i/2^i = 2 (heap build is linear)");
        long geometric = 0;
        for (int i = 0; i <= 20; i++) {
            geometric += 1L << i;
        }
        Check.assertEquals((1L << 21) - 1, geometric, "sum of 2^i = 2^(k+1) - 1");
    }

    private static void treeFormulas() {
        long[] catalan = {1, 1, 2, 5, 14, 42, 132};
        for (int n = 0; n < catalan.length; n++) {
            Check.assertEquals(catalan[n], binomial(2 * n, n) / (n + 1), "Catalan C_" + n);
        }
        // AVL minimum node counts: N(h) = N(h-1) + N(h-2) + 1 satisfies the height bound.
        long a = 1;
        long b = 2; // N(0), N(1)
        for (int height = 2; height < 40; height++) {
            long c = a + b + 1;
            a = b;
            b = c;
            double bound = 1.4405 * Math.log(c + 2) / Math.log(2) - 0.3277;
            Check.assertTrue(height < bound, "AVL bound holds at h=" + height);
        }
        for (int i = 1; i < 100; i++) {
            Check.assertEquals(i, ((2 * i + 1) - 1) / 2, "heap parent of left child (0-based)");
            Check.assertEquals(i, ((2 * i + 2) - 1) / 2, "heap parent of right child (0-based)");
        }
    }

    private static void hashingFormulas() {
        // Linear probing miss cost at alpha = 0.5 and 0.9 (Knuth).
        Check.assertNear(2.5, 0.5 * (1 + 1 / Math.pow(1 - 0.5, 2)), 1e-9, "linear probing miss at 0.5");
        Check.assertNear(50.5, 0.5 * (1 + 1 / Math.pow(1 - 0.9, 2)), 1e-9, "linear probing miss at 0.9");
        // Birthday bound: 23 people, 365 days -> about 50%.
        double approx = 1 - Math.exp(-23.0 * 23 / (2 * 365));
        Check.assertNear(0.5, approx, 0.04, "birthday approximation");
        Random rnd = new Random(11);
        int trials = 20_000;
        int hits = 0;
        for (int t = 0; t < trials; t++) {
            boolean[] seen = new boolean[365];
            for (int p = 0; p < 23; p++) {
                int d = rnd.nextInt(365);
                if (seen[d]) {
                    hits++;
                    break;
                }
                seen[d] = true;
            }
        }
        Check.assertNear(0.507, (double) hits / trials, 0.02, "birthday simulation");
    }

    private static void bloomFormulas() {
        long m = dsa.hash.BloomFilter.optimalBits(1_000_000, 0.01);
        Check.assertNear(9.585, m / 1_000_000.0, 0.01, "about 9.6 bits per element for 1%");
        Check.assertEquals(7, dsa.hash.BloomFilter.optimalHashes(1_000_000, m), "k = 7 for 1%");
    }

    private static void amortizedDoubling() {
        long copies = 0;
        int capacity = 1;
        int n = 1 << 20;
        for (int size = 0; size < n; size++) {
            if (size == capacity) {
                copies += size;
                capacity *= 2;
            }
        }
        Check.assertTrue(copies < 2L * n, "doubling copies fewer than 2n elements in total");
    }

    private static long binomial(int n, int k) {
        long r = 1;
        for (int i = 1; i <= k; i++) {
            r = r * (n - k + i) / i; // exact at every step: r is a binomial coefficient after each division
        }
        return r;
    }
}
