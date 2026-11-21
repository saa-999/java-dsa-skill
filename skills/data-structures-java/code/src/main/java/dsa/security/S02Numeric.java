package dsa.security;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * S02 — Numeric weaknesses. Explanations: references/security/02-numeric.md.
 *
 * <p>Java integers wrap silently on overflow (two's complement): {@code Integer.MAX_VALUE + 1 == Integer.MIN_VALUE}.
 * There is no exception unless you ask for one with {@code Math.*Exact}.
 */
public final class S02Numeric {

    private S02Numeric() { }

    // S02-01 Integer overflow in arithmetic (CWE-190, CERT NUM00-J) --------------------------------------------

    /** VULNERABLE: price 1,000,000 × quantity 3,000 wraps to a negative total; the customer gets paid. */
    public static int vulnerableTotal(int unitPrice, int quantity) {
        return unitPrice * quantity;
    }

    /** FIXED: exact arithmetic throws on overflow; also validate business ranges. */
    public static long fixedTotal(int unitPrice, int quantity) {
        if (unitPrice < 0 || quantity <= 0) {
            throw new IllegalArgumentException("invalid price or quantity");
        }
        return Math.multiplyExact((long) unitPrice, quantity);
    }

    // S02-02 Overflow in a size/allocation computation (CWE-190 → CWE-789) --------------------------------------

    /** VULNERABLE: rows = cols = 70,000 → rows*cols wraps to a small positive number; later writes go out of bounds. */
    public static int[] vulnerableGrid(int rows, int cols) {
        return new int[rows * cols];
    }

    /** FIXED: compute in long, check against a business limit before allocating. */
    public static int[] fixedGrid(int rows, int cols) {
        if (rows <= 0 || cols <= 0) {
            throw new IllegalArgumentException("dimensions must be positive");
        }
        long cells = (long) rows * cols;
        if (cells > 50_000_000L) {
            throw new IllegalArgumentException("grid too large: " + cells);
        }
        return new int[(int) cells];
    }

    // S02-03 Midpoint overflow (CWE-190) ------------------------------------------------------------------------

    /** VULNERABLE: lo + hi > Integer.MAX_VALUE gives a negative index (the 2006 JDK binary search bug). */
    public static int vulnerableMid(int lo, int hi) {
        return (lo + hi) / 2;
    }

    /** FIXED. */
    public static int fixedMid(int lo, int hi) {
        return (lo + hi) >>> 1;
    }

    // S02-04 Negative values and wrap-around in a limit check (CWE-191, CWE-190) --------------------------------

    /**
     * VULNERABLE: requested = Integer.MAX_VALUE makes used + requested wrap to a negative number, so the check passes;
     * a negative request (-500) also passes and would <i>increase</i> the remaining quota.
     */
    public static boolean vulnerableWithinQuota(int used, int requested, int limit) {
        return used + requested <= limit;
    }

    /** FIXED: reject negative inputs and use exact arithmetic in a wider type. */
    public static boolean fixedWithinQuota(int used, int requested, int limit) {
        if (used < 0 || requested < 0 || limit < 0) {
            throw new IllegalArgumentException("negative quota values");
        }
        return (long) used + requested <= limit;
    }

    // S02-05 Division by zero (CWE-369, CERT NUM02-J) -----------------------------------------------------------

    /** VULNERABLE: an empty list crashes the request (ArithmeticException) — a cheap denial of service. */
    public static int vulnerableAverage(int sum, int count) {
        return sum / count;
    }

    /** FIXED: handle the zero case explicitly. */
    public static double fixedAverage(long sum, int count) {
        if (count == 0) {
            return 0.0; // or throw a domain exception — but decide, do not crash by accident
        }
        return (double) sum / count;
    }

    // S02-06 Negative index from hashing / remainder (CWE-129) --------------------------------------------------

    /** VULNERABLE: hashCode() can be negative; % keeps the sign; Math.abs(Integer.MIN_VALUE) is still negative. */
    public static int vulnerableBucket(Object key, int buckets) {
        return Math.abs(key.hashCode()) % buckets;
    }

    /** FIXED: floorMod is always in [0, buckets). (With a power-of-two size, h &amp; (size-1) also works.) */
    public static int fixedBucket(Object key, int buckets) {
        return Math.floorMod(key.hashCode(), buckets);
    }

    // S02-07 Narrowing conversion (CWE-197, CWE-681, CERT NUM12-J) ----------------------------------------------

    /** VULNERABLE: a 3 GB file length (long) cast to int becomes negative; the size check passes. */
    public static boolean vulnerableSizeOk(long fileLength, int maxBytes) {
        return (int) fileLength <= maxBytes;
    }

    /** FIXED: compare in the wider type, or use Math.toIntExact which throws when the value does not fit. */
    public static boolean fixedSizeOk(long fileLength, int maxBytes) {
        return fileLength >= 0 && fileLength <= maxBytes;
    }

    // S02-08 Floating-point equality (CWE-1077) -----------------------------------------------------------------

    /** VULNERABLE: 0.1 + 0.2 == 0.3 is false in binary floating point. */
    public static boolean vulnerableEquals(double a, double b) {
        return a == b;
    }

    /** FIXED: compare with a tolerance suited to the magnitudes involved. */
    public static boolean fixedEquals(double a, double b, double epsilon) {
        return Math.abs(a - b) <= epsilon * Math.max(1.0, Math.max(Math.abs(a), Math.abs(b)));
    }

    // S02-09 Money in floating point (CERT NUM04-J, CWE-1339) ---------------------------------------------------

    /** VULNERABLE: 10 payments of 0.10 do not sum to exactly 1.00; rounding errors accumulate in ledgers. */
    public static double vulnerableSum(double[] amounts) {
        double s = 0;
        for (double a : amounts) {
            s += a;
        }
        return s;
    }

    /** FIXED: BigDecimal from strings (or long minor units such as cents), with explicit rounding. */
    public static BigDecimal fixedSum(String[] amounts) {
        BigDecimal s = BigDecimal.ZERO;
        for (String a : amounts) {
            s = s.add(new BigDecimal(a));
        }
        return s.setScale(2, RoundingMode.HALF_EVEN);
    }

    // S02-10 NaN bypasses range checks (CWE-20, CERT NUM07-J, NUM08-J) ------------------------------------------

    /** VULNERABLE: every comparison with NaN is false, so NaN passes "not below 0 and not above 100". */
    public static boolean vulnerablePercentOk(double p) {
        return !(p < 0 || p > 100);
    }

    /** FIXED: check finiteness first, then the positive range condition. */
    public static boolean fixedPercentOk(double p) {
        return Double.isFinite(p) && p >= 0 && p <= 100;
    }

    // S02-11 Shift distance (CWE-1335, CERT NUM14-J) ------------------------------------------------------------

    /** VULNERABLE: int shifts use only the low 5 bits of the distance: 1 << 32 == 1, not 0. */
    public static int vulnerableMask(int bits) {
        return (1 << bits) - 1;
    }

    /** FIXED: validate the range and handle the full-width case. */
    public static int fixedMask(int bits) {
        if (bits < 0 || bits > 32) {
            throw new IllegalArgumentException("bits must be in [0, 32]");
        }
        return bits == 32 ? -1 : (1 << bits) - 1;
    }

    // S02-12 BigDecimal from a double (CERT NUM10-J) ------------------------------------------------------------

    /** VULNERABLE: new BigDecimal(0.1) is 0.1000000000000000055511151231257827… */
    public static BigDecimal vulnerableTenCents() {
        return new BigDecimal(0.1);
    }

    /** FIXED: construct from a String or with BigDecimal.valueOf (which uses the double's shortest decimal form). */
    public static BigDecimal fixedTenCents() {
        return new BigDecimal("0.10");
    }
}
