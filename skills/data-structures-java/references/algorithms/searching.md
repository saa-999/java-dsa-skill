# Searching: linear, binary and its variants

Code: `code/src/main/java/dsa/algo/Searching.java`.
Sources: Knuth TAOCP vol. 3 §6.2.1; Bentley, *Programming Pearls* ch. 4 (correctness of binary search); Bloch, "Extra, Extra —
Read All About It: Nearly All Binary Searches and Mergesorts are Broken", Google Research Blog, 2006; CLRS §2.3 exercises.

## 1. Linear vs binary

| | Linear search | Binary search |
|---|---|---|
| Requires | nothing | sorted data, or a monotone condition |
| Time | O(n) | O(log n) — 1,000,000 elements → at most 20 probes |
| When better | tiny arrays, unsorted data searched once, linked lists | repeated searches on sorted data |

Sorting just to search once costs O(n log n) — more than one linear scan.

## 2. One template for every variant

Work on the half-open range [lo, hi) and keep this invariant:
- every index < lo is known to be "too small" (fails the condition),
- every index ≥ hi is known to be "big enough" (passes the condition).

Each step tests mid and moves lo or hi; when lo == hi the boundary is found. Termination: the range strictly shrinks.

```java
int lo = 0, hi = a.length;          // answer is in [lo, hi]
while (lo < hi) {
    int mid = (lo + hi) >>> 1;      // overflow-safe
    if (a[mid] < key) lo = mid + 1; // mid is too small
    else hi = mid;                  // mid may be the answer
}
return lo;                          // first index with a[i] >= key
```

| Variant | Condition tested | Method |
|---|---|---|
| exact match | lowerBound, then check equality | `binarySearch` |
| first ≥ key (lower bound) | `a[mid] < key` | `lowerBound` |
| first > key (upper bound) | `a[mid] <= key` | `upperBound` |
| count of key | upperBound − lowerBound | `count` |
| last ≤ key (floor) | upperBound − 1 | — |
| rotated sorted array | which half is sorted, is the key inside it | `searchRotated` |
| smallest x with ok(x) true | `ok(mid)` on a monotone predicate | `firstTrue` |
| integer square root | first x with x > n / x, minus 1 | `integerSqrt` |
| unknown or huge length | double the bound, then binary search | `exponentialSearch` |

**Binary search on the answer** is one of the most useful ideas in algorithm design: if "can it be done with capacity x?"
is monotone in x, binary search over x (minimum ship capacity, maximum minimum distance, smallest time to finish jobs).
Total cost = log(range) × cost of one check.

## 3. The overflow bug

`int mid = (lo + hi) / 2;` overflows when lo + hi > 2³¹ − 1 (possible once arrays exceed 2³⁰ elements), giving a negative
index. It lived for about two decades in textbook code and in `java.util.Arrays.binarySearch` until reported in 2006.
Fixes: `lo + (hi - lo) / 2` or `(lo + hi) >>> 1` (the unsigned shift treats the overflowed sum as unsigned, which is
exactly right). `AlgoTests.searching` demonstrates both the bug and the fix.

## 4. Other traps

1. Infinite loop: `lo = mid` with a closed range [lo, hi] and `mid = (lo + hi) / 2` never progresses when hi = lo + 1.
   The half-open template above cannot loop.
2. Unsorted input: binary search silently returns garbage. Document the precondition and sort or assert in tests.
3. Duplicates: plain binary search returns *some* matching index, not the first; use lowerBound.
4. `Arrays.binarySearch` returns `-(insertionPoint) - 1` when the key is absent — test `< 0`, not `== -1`.
5. Floating-point keys: equality is fragile; search for a tolerance window, and remember NaN breaks ordering.
6. Searching with a comparator different from the one used to sort.

## 5. Beyond arrays

- Balanced BSTs and skip lists give O(log n) search plus inserts (`../structures/search-trees.md`).
- Hash tables give O(1) expected exact-match search but no ordering (`../structures/hash-tables.md`).
- Interpolation search: O(log log n) on uniformly distributed keys, O(n) worst case.
- Ternary search: maximum of a unimodal function; for integer domains, binary search on the slope is simpler.

## 6. Critique questions

1. Is the data guaranteed sorted by the same order the search uses?
2. Is the midpoint computed without overflow?
3. Is the loop invariant written down, and does every branch shrink the range?
4. With duplicates, is the right boundary (first/last) returned?
5. For "binary search on the answer": is the predicate really monotone, and are the bounds correct?
