# Range-query structures: prefix sums, Fenwick tree, segment tree, sparse table, interval tree

Code: `code/src/main/java/dsa/tree/SegmentTree.java`, `FenwickTree.java`; prefix sums in `dsa/linear/ArrayPatterns.java`.
Sources: Fenwick, "A new data structure for cumulative frequency tables", Software P&E 1994; CLRS §17.3 (interval trees);
Bentley (1977) on segment trees; Bender & Farach-Colton, "The LCA problem revisited" (2000) for sparse tables.

## 1. The problem

Given an array, answer many queries of the form "combine a[l..r]" (sum, min, max, gcd …), possibly interleaved with
updates. A naive loop is O(n) per query. These structures make queries logarithmic or constant.

## 2. Choosing

| Need | Structure | Build | Query | Update | Space |
|---|---|---|---|---|---|
| Sums, no updates | prefix sums | O(n) | O(1) | O(n) rebuild | n+1 |
| Sums with point updates | Fenwick tree | O(n) | O(log n) | O(log n) | n+1 |
| Any associative op with point updates | segment tree (iterative) | O(n) | O(log n) | O(log n) | 2n |
| Range updates + range queries | segment tree with lazy propagation | O(n) | O(log n) | O(log n) | 4n |
| Idempotent op (min, max, gcd), no updates | sparse table | O(n log n) | **O(1)** | rebuild | n log n |
| Overlapping intervals: "which intervals contain x / overlap [a,b]?" | interval tree | O(n log n) | O(log n + k) | O(log n) | n |

"Idempotent" means op(x, x) = x, so the two overlapping power-of-two blocks covering [l, r] can be combined without
double counting — that is why sparse tables do min/max in O(1) but not sums.

## 3. Fenwick tree in one paragraph

1-based array where cell i stores the sum of the `i & -i` elements ending at i (`i & -i` isolates the lowest set bit).
Prefix sum: add cells while stripping the lowest bit (`i -= i & -i`). Update: add to cells while adding the lowest bit
(`i += i & -i`). Both touch at most ⌊log₂ n⌋ + 1 cells. Range sum = prefix(r) − prefix(l−1), so the operation must be
invertible: Fenwick works for sums and XOR, not for min/max. `lowerBound` finds the smallest index with a given prefix
sum in O(log n) by binary lifting — "find the k-th element" in a frequency table.

## 4. Segment tree in one paragraph

A binary tree where each node stores op over a segment; the root covers everything, leaves are single elements.
The iterative layout used here stores leaves at `t[n..2n−1]` and node i at `op(t[2i], t[2i+1])`. A query climbs from
both ends, taking a node whenever it is a right child (left side) or left child (right side), so O(log n) nodes cover any
range. The operation and its identity are injected (Strategy pattern): sum/0, min/+∞, max/−∞. The query keeps left and right
partial results separate, so non-commutative associative operations also work (`TreeTests` checks "leftmost element").

**Lazy propagation** (range updates): each node keeps a pending update that it applies to itself and pushes to its
children only when a later operation descends there. This is usually written recursively over a 4n array; the
recursion depth is O(log n), so it is safe.

## 5. Interval tree

A balanced BST keyed by interval start, where each node also stores the maximum end point in its subtree (augmented BST,
CLRS §17.3). To find an interval overlapping [a, b]: if the left subtree's max end ≥ a, go left, else go right.
Uses: calendar conflicts, genome ranges, collision detection, "which rules apply to this IP range?".

## 6. Traps

1. Sums overflow `int`: store `long` (all code here does).
2. Wrong identity element (0 for min, for example) silently corrupts answers.
3. Mixing 0-based API and 1-based internals in Fenwick trees — keep the conversion in one place (`index + 1`).
4. Segment tree arrays sized 2n for the iterative form but 4n for the recursive form; using 2n with recursive code overflows.
5. Using a sparse table for sums (not idempotent) double-counts.

## 7. Critique questions

1. Are updates needed? If not, prefix sums or a sparse table are simpler and faster.
2. Is the operation associative, and is the identity correct?
3. Are range bounds validated, inclusive/exclusive conventions documented?
4. Is the accumulator type wide enough?
