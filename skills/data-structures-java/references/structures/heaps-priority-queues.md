# Heaps and priority queues

Code: `code/src/main/java/dsa/heap/BinaryHeap.java`; heap sort in `dsa/algo/Sorts.java`.
Sources: CLRS ch. 6 (and 3rd ed. ch. 19 for Fibonacci heaps); Sedgewick & Wayne §2.4; Williams, "Heapsort" (1964); Floyd, "Treesort 3" (1964);
Fredman & Tarjan, "Fibonacci heaps" (1987); JDK `PriorityQueue`.

## 1. Idea

A priority queue always gives you the smallest (or largest) element next. A binary heap implements it with two rules:
1. **Shape:** complete binary tree → stored in an array with no gaps (0-based: parent ⌊(i−1)/2⌋, children 2i+1, 2i+2).
2. **Order:** every parent ≤ its children (min-heap). The minimum is at index 0.

It is only partially ordered — siblings are unordered — which is exactly what makes it cheaper than a sorted structure.

## 2. Operations

| Operation | Binary heap | Sorted array | Unsorted array | Balanced BST |
|---|---|---|---|---|
| peek min | O(1) | O(1) | O(n) | O(log n) |
| insert | O(log n) | O(n) | O(1) | O(log n) |
| remove min | O(log n) | O(1) (from the end if reversed) | O(n) | O(log n) |
| build from n items | **O(n)** | O(n log n) | O(1) | O(n log n) |
| decrease-key | O(log n) with an index map | — | — | O(log n) |
| search arbitrary item | O(n) | O(log n) | O(n) | O(log n) |

**Why heapify is O(n):** sift down every parent from the last one back to the root. Most nodes are near the bottom and
move only a little: Σ (n/2^(k+1))·k = O(n) because Σ k/2^k = 2 (`../foundations/math-toolkit.md` §2; checked in
`MathFormulaTests`).

## 3. The two core moves

- **Sift up** (after `offer` appends at the end): while smaller than the parent, move up.
- **Sift down** (after `poll` moves the last item to the root): while larger than the smaller child, move down.
`BinaryHeap` uses the "hole" technique: carry the item and shift others into the hole, one write per level instead of a
three-write swap.

## 4. Variants

| Variant | Gain | Notes |
|---|---|---|
| Max-heap | largest first | same code with `Comparator.reverseOrder()` (Strategy) |
| d-ary heap | shallower (log_d n), cheaper sift-up; sift-down compares d children | d = 4 is often faster in practice; good for Dijkstra with many decrease-keys |
| Indexed priority queue | decrease-key / delete-by-key in O(log n) | keep a map from item to array position, update on every move |
| Binomial / pairing heap | O(1) or O(log n) merge (meld) | pairing heaps are simple and fast in practice |
| Fibonacci heap | O(1) amortized insert and decrease-key, O(log n) delete-min | theoretical Dijkstra O(E + V log V); large constants, rarely faster in practice |
| Two heaps | running median | max-heap for the lower half, min-heap for the upper half, keep sizes within 1 |

## 5. Uses

- Dijkstra and Prim (`../structures/graphs.md`), A* search.
- Event-driven simulation, schedulers, timers (`ScheduledThreadPoolExecutor` uses a heap).
- Top-k: keep a min-heap of size k while scanning n items → O(n log k), memory O(k).
- Merge k sorted lists: heap of the k current heads → O(N log k).
- Heap sort: O(n log n) worst case, O(1) extra space, not stable, weaker cache behaviour than quick sort.

## 6. Java notes

- `java.util.PriorityQueue` is a binary min-heap; `remove(Object)` and `contains` are O(n); iteration order is NOT sorted
  (a classic misunderstanding — poll repeatedly to get sorted order).
- Not thread-safe; use `PriorityBlockingQueue` for producer/consumer.
- Changing a field that the comparator reads while the element is inside the heap corrupts it. Remove, change, re-insert
  (or use an indexed heap).

## 7. Traps

1. Comparator by subtraction (`a.priority - b.priority`) overflows for large or negative values — use `Integer.compare`.
2. Inconsistent comparator (not transitive) → heap order silently broken (CERT MET10-J).
3. Off-by-one in index formulas when mixing 0-based and 1-based conventions.
4. Forgetting to null the vacated slot after `poll` (loitering).
5. Unbounded priority queues fed by untrusted producers (CWE-770).

## 8. Critique questions

1. Is a heap the right tool, or does the code also need search by key (then use a tree or an indexed heap)?
2. Is the initial build O(n) heapify rather than n inserts?
3. Is the comparator overflow-safe and consistent?
4. Does any code iterate the heap expecting sorted order?
