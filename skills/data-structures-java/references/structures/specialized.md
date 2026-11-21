# Specialized structures

No dedicated code for most of these: prefer a well-tested library or the JDK class named in each row, and write your
own only for learning or when a profiler proves the need.
Sources: Bentley, "Multidimensional binary search trees", CACM 1975 (k-d trees); Manber & Myers, "Suffix arrays", SIAM J.
Computing 1993; Kärkkäinen & Sanders (2003, linear-time suffix arrays); Kasai et al. (2001, LCP array); Okasaki,
*Purely Functional Data Structures* (1998); Boehm, Atkinson & Plass, "Ropes", Software P&E 1995; JDK `BitSet`, `EnumSet`.

| Structure | Problem it solves | Key costs | JDK / where to get it |
|---|---|---|---|
| Bitset | sets of small integers, flags, sieves | 1 bit per element; set/test O(1); union/intersection O(n/64) word ops | `java.util.BitSet`; `EnumSet` is a bitset over enum constants |
| k-d tree | nearest neighbour / range search in k dimensions (points on a map) | build O(n log n); range query O(√n + k) in 2D; NN about O(log n) on random data, degrades in high dimensions | libraries (e.g. spatial indexes); databases use R-trees (PostGIS) |
| Quadtree / octree | 2D/3D spatial partitioning, collision detection, images | depth depends on data spread; bound the depth | game engines, GIS libraries |
| R-tree | indexing rectangles (maps, GIS) | B-tree-like, node = bounding box | PostGIS, SQLite R*Tree module |
| Suffix array (+ LCP) | substring search, longest repeated substring, distinct substrings | build O(n log n) (or O(n)); search O(m log n) | write it, or a library; far smaller than a suffix tree |
| Suffix tree / automaton | all substring queries in O(m) | O(n) build with Ukkonen; large memory | specialised libraries |
| Rope | very long strings with frequent inserts/deletes (text editors) | balanced tree of chunks; insert/delete/concat O(log n) | editors, some libraries; `StringBuilder` is fine for small text |
| Gap buffer | editing near a cursor | O(1) at the cursor, O(n) to move far | classic editor buffer (Emacs) |
| Persistent (immutable) structures | keep every version cheaply: undo, snapshots, concurrency without locks | path copying: update O(log n) time and space per version | `List.of`, `Map.of` are immutable but not persistent; persistent collections come from libraries (e.g. Vavr, PCollections) |
| Sparse table | O(1) range min/max on static data | O(n log n) build | write it (`range-query-trees.md`) |
| Count-min sketch | approximate frequencies in a stream with fixed memory | O(k) per update/query; overestimates only | stream-processing libraries |
| HyperLogLog | approximate count of distinct elements (≈ 1–2 % error) in kilobytes | O(1) per element | Redis `PFCOUNT`, analytics engines |
| Circular buffer | fixed-size FIFO, last-N logs, audio | O(1) | `ArrayDeque` (unbounded), `ArrayBlockingQueue` (bounded); `CircularDeque.java` |
| Monotonic queue / stack | sliding-window min/max, next greater element | O(n) total | `ArrayDeque` + the pattern (`stacks-queues-deques.md` §4) |
| Interval tree / segment tree | overlapping intervals, range queries | O(log n) | `range-query-trees.md` |

## Notes that change decisions

- **Bitsets** beat `HashSet<Integer>` by orders of magnitude for dense small ranges (memory 1 bit vs ~40 bytes per element).
  `BitSet` grows to the highest set bit — `set(2_000_000_000)` allocates about 250 MB; bound the index when it comes from input.
- **k-d trees and the curse of dimensionality:** above roughly 10–20 dimensions, nearest-neighbour search visits most of the
  tree; use approximate methods (locality-sensitive hashing, HNSW graphs in vector databases).
- **Suffix arrays** with an LCP array solve most problems people reach for suffix trees for, with 4–8 bytes per character.
  Naive construction by sorting all suffixes with `String.compareTo` is O(n² log n) in the worst case (comparisons can read
  O(n) characters each); use prefix doubling (O(n log n)) or SA-IS (O(n)).
- **Persistence by path copying:** an update copies only the nodes on the path from the root to the change; all other
  subtrees are shared between versions. Immutable data is also thread-safe by construction (no shared mutable state).
- **Probabilistic sketches** (Bloom filter, count-min, HyperLogLog) trade exactness for tiny fixed memory. State the error
  bound to the user of the result, and remember that adversarial input can push errors up unless hashes are keyed.

## Critique questions

1. Is a specialised structure justified by measured need, or would a standard collection do?
2. Is there a mature library implementation?
3. Are memory and depth bounded for input-controlled sizes (bit indexes, tree depth, sketch dimensions)?
4. For approximate structures, is the error bound documented where the result is used?
