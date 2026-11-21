# Sorting

Code: `code/src/main/java/dsa/algo/Sorts.java` (8 algorithms), `SortBenchmark.java` (measuring them).
Sources: CLRS ch. 2, 6, 7, 8; Sedgewick & Wayne ch. 2; Knuth TAOCP vol. 3 ch. 5; Hoare, "Quicksort" (1962);
Bentley & McIlroy, "Engineering a sort function" (1993); Peters, TimSort notes (2002); Yaroslavskiy, dual-pivot quicksort (2009);
Musser, "Introspective sorting and selection algorithms" (1997).

## 1. Summary table

| Algorithm | Best | Average | Worst | Extra space | Stable | In place | Adaptive (faster on nearly sorted) |
|---|---|---|---|---|---|---|---|
| Bubble (early exit) | n | n² | n² | 1 | yes | yes | yes |
| Selection | n² | n² | n² | 1 | no | yes | no |
| Insertion | n | n² | n² | 1 | yes | yes | yes — cost = n + inversions |
| Merge | n log n | n log n | n log n | n | yes | no | with the "already ordered" check |
| Quick (random pivot, 3-way) | n log n | n log n (≈ 1.39 n log₂ n compares) | n² (probability negligible) | log n stack | no | yes | no |
| Heap | n log n | n log n | n log n | 1 | no | yes | no |
| Counting | n + k | n + k | n + k | n + k | yes | no | — |
| Radix (LSD, base 256) | d(n + b) | d(n + b) | d(n + b) | n + b | yes | no | — |
| TimSort (JDK objects) | n | n log n | n log n | n | yes | no | yes — finds natural runs |

**Stable** = equal keys keep their original relative order. It matters when sorting records by several keys in turn
(sort by name, then stably by grade → grouped by grade, alphabetical inside). `AlgoTests.mergeSortIsStable` shows it.

## 2. Lower bound and how to beat it

Any comparison sort needs Ω(n log n) comparisons in the worst case: a decision tree with n! leaves has height
≥ log₂ n! ≈ n log₂ n − 1.44 n. Counting and radix sort are not comparison sorts — they index by the key's value or digits —
so they run in linear time when the key range (counting) or key width (radix) is bounded.

## 3. How each algorithm works and why it costs what it costs

- **Bubble:** repeatedly swap adjacent out-of-order pairs. After pass i the i largest are in place. Only for teaching.
- **Selection:** find the minimum of the unsorted part and swap it to the front. Always n²/2 compares, but only n − 1 swaps
  — useful when writes are very expensive. Not stable: the long swap jumps over equal keys.
- **Insertion:** grow a sorted prefix; shift larger elements right and drop the new one in. Each shift removes exactly one
  inversion, so the cost is n + (number of inversions): linear on nearly sorted data. Fastest for n < ~16, which is why
  merge and quick sort switch to it for small subarrays (`INSERTION_CUTOFF`).
- **Merge:** split in half, sort each half, merge. T(n) = 2T(n/2) + n = Θ(n log n) always. Allocate the auxiliary array
  once, not in every call. Skip the merge when `a[mid] <= a[mid+1]`. Stable if ties are taken from the left half.
  Natural fit for linked lists (no extra array) and external sorting (data on disk, merge sorted runs).
- **Quick:** partition around a pivot, recurse on both sides. Worst case n² happens when partitions are always lopsided —
  for a first/last-element pivot, that is sorted or reversed input. Defenses used in `Sorts.quickSort`:
  random pivot (no input is bad on purpose); 3-way partition (many duplicates become linear); recurse on the smaller side
  and loop on the larger (stack depth O(log n) guaranteed). Introsort (used by C++ `std::sort`) also switches to heap sort
  when recursion depth exceeds 2 log₂ n, guaranteeing O(n log n).
- **Heap:** build a max-heap in O(n), then repeatedly swap the max to the end and sift down. O(n log n) worst case with O(1)
  extra space, but jumping between i and 2i+1 is cache-unfriendly, so it is slower than quick sort in practice.
- **Counting:** count occurrences of each value, prefix-sum the counts into positions, place elements (stable).
  Check the range first: values {0, 2·10⁹} would allocate an 8 GB count array (CWE-789); `countingSort` takes a `maxRange`.
- **Radix (LSD):** stable counting sort on each digit from least to most significant. For 32-bit ints, 4 passes of base 256.
  Negative numbers: flip the sign bit (`v ^ Integer.MIN_VALUE`) so signed order becomes unsigned order.

## 4. What Java does

| Call | Algorithm | Stable | Why |
|---|---|---|---|
| `Arrays.sort(int[])` (and other primitives) | dual-pivot quick sort | no | primitives have no identity; fastest in practice |
| `Arrays.sort(Object[])`, `List.sort`, `Collections.sort` | TimSort | yes | stability is part of the contract for objects |
| `Arrays.parallelSort` | parallel merge sort over the fork/join pool | yes for objects | large arrays on multi-core machines |

TimSort throws `IllegalArgumentException: Comparison method violates its general contract!` when a comparator is not
transitive or not consistent — a sign of a buggy comparator (CERT MET10-J). Common causes: subtraction-based comparison that
overflows (`a - b`), comparing doubles with `<` while NaN is present, comparators that depend on mutable state.

## 5. Choosing

| Situation | Choice |
|---|---|
| General purpose | the JDK sort |
| Small arrays (< ~16) or nearly sorted data | insertion sort |
| Need stability for objects | merge sort / TimSort |
| Guaranteed O(n log n) and O(1) extra memory | heap sort |
| Integers in a small range | counting sort |
| Fixed-width integer or string keys, very large n | radix sort |
| Data larger than memory | external merge sort |
| Only the k smallest | heap of size k (O(n log k)) or quickselect (O(n) average) — do not sort everything |

## 6. Measuring (for comparing two sorting algorithms in a report)

Run `java -cp out dsa.algo.SortBenchmark`. It warms up the JIT, sorts a fresh copy each run, reports the median of 7 runs,
checks the output is sorted, and covers four input shapes (random, sorted, reversed, few unique values) at three sizes.
When writing up results:
1. State the machine, JDK version, sizes and number of runs.
2. Plot time against n on log-log axes: slopes near 1 mean linear, near 2 mean quadratic.
3. Explain each anomaly with the theory above (insertion sort is fast on sorted input; quick sort with a bad pivot strategy
   would explode on sorted input; radix sort is flat across shapes).
4. Compare with the operation counts (compares, swaps) as well as time — counts are machine-independent.

## 7. Critique questions

1. Is a custom sort needed at all?
2. Is the comparator overflow-safe, transitive, and consistent with equals?
3. Is stability required and provided?
4. Can input make quick sort quadratic or its recursion deep?
5. For counting/radix sort: is the key range bounded and validated?
