# S02 — Numeric weaknesses (12)

Code: `code/src/main/java/dsa/security/S02Numeric.java`.
Java integers wrap silently: `Integer.MAX_VALUE + 1 == Integer.MIN_VALUE`. Java prevents the memory corruption that overflow
causes in C (array accesses are bounds-checked), but wrong sizes, prices, quotas and indexes are still security bugs.

### S02-01 · Integer overflow in arithmetic
`CWE-190` · `CERT NUM00-J`
- **Why:** `price * quantity` exceeds 2³¹−1 and wraps to a negative or small number.
- **Impact:** negative totals (refunds instead of charges), bypassed limits.
- **Fix:** `Math.addExact/multiplyExact/subtractExact/toIntExact`, wider types (`long`, `BigInteger`), business range checks.
- **Code:** `vulnerableTotal` → `fixedTotal`.
- **Spot it:** arithmetic on values from input, especially multiplication.

### S02-02 · Overflow in a size or allocation computation
`CWE-190` → `CWE-789`
- **Why:** `rows * cols`, `capacity * 2`, `size + 1` wrap; the allocation is too small or negative.
- **Impact:** crashes, wrong buffer sizes, out-of-memory DoS.
- **Fix:** compute in `long`, compare against an explicit maximum before allocating (see `DynamicArray.grownCapacity`).
- **Code:** `vulnerableGrid` → `fixedGrid`.

### S02-03 · Midpoint overflow
`CWE-190`
- **Why:** `(lo + hi) / 2` overflows for large indexes — the bug that sat in `Arrays.binarySearch` until 2006.
- **Fix:** `(lo + hi) >>> 1` or `lo + (hi - lo) / 2`.
- **Code:** `vulnerableMid` → `fixedMid`. Background: `../algorithms/searching.md` §3.

### S02-04 · Negative values and wrap-around in limit checks
`CWE-191` · `CWE-190`
- **Why:** `used + requested <= limit` passes when the sum wraps negative, and a negative `requested` "adds" quota.
- **Impact:** quota, balance, stock or rate-limit bypass.
- **Fix:** reject negative inputs explicitly; compute in a wider type; express checks so they cannot overflow.
- **Code:** `vulnerableWithinQuota` → `fixedWithinQuota`.

### S02-05 · Division by zero
`CWE-369` · `CERT NUM02-J`
- **Why:** a divisor derived from input or from an empty collection is zero; integer division throws `ArithmeticException`
  (floating-point gives Infinity/NaN silently).
- **Impact:** request crashes (DoS), NaN poisoning later calculations.
- **Fix:** handle zero explicitly with a defined result or a domain error.
- **Code:** `vulnerableAverage` → `fixedAverage`.

### S02-06 · Negative index from hashing or remainder
`CWE-129`
- **Why:** `hashCode()` may be negative; `%` keeps the sign; `Math.abs(Integer.MIN_VALUE)` is negative.
- **Impact:** `ArrayIndexOutOfBoundsException` on attacker-chosen keys (DoS), wrong bucket logic.
- **Fix:** `Math.floorMod(h, n)`, or `h & (n - 1)` with power-of-two n.
- **Code:** `vulnerableBucket` → `fixedBucket`.

### S02-07 · Narrowing conversion
`CWE-197` · `CWE-681` · `CERT NUM12-J`
- **Why:** `(int) longValue` keeps the low 32 bits; a 3 GB length becomes negative and passes `<= max`.
- **Impact:** size-limit bypass, truncated ids that collide.
- **Fix:** compare in the wide type, or `Math.toIntExact` (throws when the value does not fit).
- **Code:** `vulnerableSizeOk` → `fixedSizeOk`.

### S02-08 · Floating-point equality
`CWE-1077`
- **Why:** binary floating point cannot represent most decimals; `0.1 + 0.2 != 0.3`.
- **Impact:** checks that never (or always) pass, unstable sorting/grouping.
- **Fix:** tolerance comparison relative to magnitude; integers or `BigDecimal` when exactness matters.
- **Code:** `vulnerableEquals` → `fixedEquals`.

### S02-09 · Money in floating point
`CERT NUM04-J` · `CWE-1339`
- **Why:** sums of `double` amounts drift; rounding errors accumulate in ledgers.
- **Fix:** `BigDecimal` constructed from strings with explicit `RoundingMode`, or `long` minor units (cents/halalas).
- **Code:** `vulnerableSum` → `fixedSum`.

### S02-10 · NaN bypasses range checks
`CWE-20` · `CERT NUM07-J`, `NUM08-J`
- **Why:** every comparison with NaN is false, so `!(x < 0 || x > 100)` accepts NaN; NaN also breaks sorting and trees.
- **Fix:** `Double.isFinite(x)` first, then positive range conditions (`x >= 0 && x <= 100`).
- **Code:** `vulnerablePercentOk` → `fixedPercentOk`. Also enforced in `Graph.Edge`, `BloomFilter`, `ObserverPriceTicker`.

### S02-11 · Shift distance out of range
`CWE-1335` · `CERT NUM14-J`
- **Why:** `int` shifts use only the low 5 bits of the distance (`long`: 6), so `1 << 32 == 1`.
- **Fix:** validate shift distances; special-case full width; use `1L <<` for 64-bit masks.
- **Code:** `vulnerableMask` → `fixedMask`.

### S02-12 · BigDecimal from a double
`CERT NUM10-J`
- **Why:** `new BigDecimal(0.1)` captures the binary approximation exactly: 0.1000000000000000055511151231257827…
- **Fix:** `new BigDecimal("0.10")` or `BigDecimal.valueOf(double)`.
- **Code:** `vulnerableTenCents` → `fixedTenCents`.
