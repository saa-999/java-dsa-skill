# Design case studies: from requirements to tested code

Eight complete examples of the process in `../design/design-before-code.md`. Each one shows the requirements, the
candidates with their costs, the decision, the invariants, the traps found during design, and where the working,
tested code is. Read the case study first, then the code: the code comments refer back here.

All code is in `code/src/main/java/dsa/casestudies/`; tests are in `code/src/test/java/dsa/casestudies/CaseStudyTests.java`.
Every test compares the class with a brute-force model on thousands of random operations.

| § | Case study | Key design idea | Code |
|---|---|---|---|
| 1 | Game leaderboard | compose + augment (order-statistic treap) | `Leaderboard.java` |
| 2 | API rate limiter | two algorithms behind one interface; inject the clock | `RateLimiter.java`, `SlidingWindowRateLimiter.java`, `TokenBucketRateLimiter.java` |
| 3 | Autocomplete | move work from query to update; cache top k in a trie | `AutocompleteIndex.java` |
| 4 | Versioned key-value store | hash for the key, ordered map for the version | `VersionedKeyValueStore.java` |
| 5 | Interval set (bookings) | TreeMap of disjoint ranges; amortized merging | `IntervalSet.java` |
| 6 | LFU cache | frequency buckets for O(1) | `LFUCache.java` |
| 7 | Running median | two heaps | `RunningMedian.java` |
| 8 | Timer queue with cancel | lazy deletion with compaction | `TimerQueue.java` |

---

## 1. Game leaderboard

**Requirements.** Up to 10⁶ players. Operations: set or add to a score (thousands per second), the rank of a player
(on every profile view), the top 10 (every few seconds). Ties ordered by name so ranks are stable.

**Candidates.**

| Design | update | rank | top k | memory |
|---|---|---|---|---|
| A. HashMap, sort on every query | O(1) | O(n log n) | O(n log n) | O(n) |
| B. HashMap + TreeSet of (score, name) | O(log n) | O(n): `headSet(e).size()` walks the view | O(k + log n) | O(n) |
| C. HashMap + order-statistic tree | O(log n) | **O(log n)** | O(k + log n) | O(n), +1 int per node |
| D. Scores bounded (0..S): Fenwick tree over scores | O(log S) | O(log S) | needs a per-score name set | O(S + n) |

**Decision.** C. Rank is a frequent query, and B's O(n) rank is 10⁶ steps per profile view. D would be simpler if
scores were small bounded integers; they are not (they are `long`). Revisit if scores become bounded.

**Why a HashMap as well?** The tree is ordered by (score, name). To find a player's node you must know the current
score, and only the map knows it.

**Balancing choice.** A treap (random priorities, expected O(log n) height) needs about 60 lines for
insert/delete/split/merge. A red-black tree with size fields would also work (`dsa/tree/RedBlackTree.java` shows the
balancing) but every rotation must also fix the size field. The priorities come from a seeded `Random`, so tests are
reproducible.

**Invariants.** Map and tree hold the same (player, score) pairs; the tree is a BST under (score desc, name asc), a max
heap on priority, and `node.size = 1 + size(left) + size(right)`.

**Rank in O(log n).** Walk from the root toward the player's entry. Each time the walk goes right, everything in the
left subtree and the node itself rank higher, so add `size(left) + 1`.

**Traps found in design.** Score overflow on `addScore` (`Math.addExact`); unbounded name length (memory, CWE-770);
ties without a tie-break (two players would share a node position and the TreeSet would drop one).

---

## 2. API rate limiter

**Requirements.** Allow at most N requests per time window per client. Must be fast (it runs on every request), safe
under concurrent calls, and testable without sleeping.

**Candidates.**

| Design | time | memory per client | accuracy |
|---|---|---|---|
| A. Fixed window counter (count per calendar second) | O(1) | O(1) | allows 2N at a window edge (N at 0.99 s, N at 1.01 s) |
| B. Sliding window log (queue of accept times) | O(1) amortized | O(N) | exact |
| C. Sliding window counter (two fixed windows, weighted) | O(1) | O(1) | approximate |
| D. Token bucket (tokens refill at a fixed rate) | O(1) | O(1) | allows controlled bursts up to the capacity |

**Decision.** Two implementations behind one interface, because the right one depends on the requirement:
B (`SlidingWindowRateLimiter`) when N is small and exactness matters; D (`TokenBucketRateLimiter`) for high limits and
when bursts are acceptable. The interface has one method, `tryAcquire()`, so callers never depend on the choice
(Strategy pattern, dependency inversion).

**Design for testing.** Both take the clock as a `LongSupplier`. Tests pass a lambda over a `long[]` and move time by
hand; no `Thread.sleep`, no flaky tests. This is "functional core, imperative shell" (`../design/design-approaches.md` §17).

**Invariants.** B: the queue holds increasing times, all inside the window, at most N of them. D: `0 ≤ tokens ≤ capacity`.

**Traps found in design.**
- `System.nanoTime()` can be negative and can wrap: compare differences (`now - t >= window`), never absolute values.
- Token bucket after a long idle: `elapsed / period` can be huge; add `min(earned, capacity - tokens)` so the sum
  cannot overflow.
- Fractional refill: advance `lastRefill` by exactly `earned * period`, not to `now`, or partial progress is lost and
  the long-run rate drifts down. When the bucket fills up, set it to `now` (idle time cannot be banked).
- A clock that goes backwards must add nothing rather than add a negative amount.
- Thread safety: one lock per limiter (`synchronized`) is enough; the critical section is a few instructions.

---

## 3. Autocomplete

**Requirements.** Record each searched term; on every keystroke return the k most searched terms that start with the
typed prefix. Queries are about 10× more frequent than records and must be fast whatever the prefix ("a" matches
millions of terms).

**Candidates** (p = prefix length, m = matching terms, L = term length):

| Design | record | suggest | memory |
|---|---|---|---|
| A. Sorted array, binary search the prefix range, select top k | O(n) insert | O(log n + m log k) | O(n) |
| B. Trie, DFS the prefix subtree at query time | O(L) | O(p + m log k) | O(chars) |
| C. Trie with a cached top-k list in every node | O(L · k) | **O(p + k)** | O(nodes · k) |

**Decision.** C. The query is the hot path, and only C makes it independent of m. The price is memory and a slower
update, both acceptable for k = 5 or 10.

**The key correctness argument.** Counts only grow. If one term's count increases, the true top k of any subtree is the
top k of (old cached list ∪ {that term}), because no other count changed. So an update only needs to re-insert the term
into the lists on its path. If counts could decrease, a term outside the cache might now deserve a slot, and the cache
would need rebuilding from the children. That is why the contract rejects `delta ≤ 0`: a design assumption written
into the API.

**Invariants.** Every node's list is exactly the top k of its subtree under (count desc, term asc).
`checkInvariants()` recomputes every list from scratch and compares.

**Traps found in design.** Unbounded term length (each character is a trie node: memory attack); ties (alphabetical
tie-break makes results deterministic and testable); a node's list containing the term twice after an update (remove
before re-insert).

---

## 4. Versioned key-value store

**Requirements.** `put(key, value, time)` and `get(key, time)` = the value written at the latest time ≤ `time`.
Writes may arrive out of time order (replication, retries).

**Decomposition.** Two separate questions: find the key (exact match → hash map) and find the version (predecessor
search → ordered structure). Designing them separately gives a clear table:

| Version structure | put | get | write order |
|---|---|---|---|
| ArrayList + binary search | O(1) append | O(log v) | must be increasing; otherwise O(v) insert |
| TreeMap | O(log v) | O(log v) via `floorEntry` | any |

**Decision.** `HashMap<K, TreeMap<Long, V>>`. Out-of-order writes are allowed, so the array option is wrong for this
requirement. The inner choice is private, so if writes become strictly ordered later it can change without touching
callers (information hiding).

**Extra:** `compactBefore(t)` deletes versions that no read at or after `t` can see, keeping the one visible at `t`.
Without it memory grows forever (a design question from the review gate: "does memory stay bounded?").

---

## 5. Interval set (bookings, free blocks, IP ranges)

**Requirements.** Add and remove ranges of integers, test membership, report total covered length. Ranges arrive in
any order and overlap.

**Candidates.**

| Design | add range | contains | memory |
|---|---|---|---|
| A. Bitset over the domain | O(length) | O(1) | O(domain): impossible for 64-bit values |
| B. Sorted ArrayList of disjoint ranges | O(log n) find + O(n) shift | O(log n) | O(n) |
| C. TreeMap start → end of disjoint ranges | O((m + 1) log n), m = ranges absorbed | O(log n) | O(n) |

**Decision.** C. The m absorbed ranges are deleted, and each range is created once and deleted at most once, so over
any sequence the cost is O(log n) amortized per created range (aggregate method, `../foundations/complexity-big-o.md`).

**Representation decisions.**
- **Half-open ranges** `[start, end)`: length is `end - start`, adjacency is `a.end == b.start`, empty is `start == end`.
  Closed ranges need +1 and −1 everywhere and overflow at `Long.MAX_VALUE`.
- **Merge touching ranges** (`[1,3)` + `[3,5)` → `[1,5)`): the representation is then unique, which makes equality and
  testing simple.
- **Domain `[0, Long.MAX_VALUE]`**: found in the design review. With negative values, merging `[MIN, -1)` and
  `[-1, MAX)` gives a length that does not fit in a `long`. Restricting the domain makes every length and every sum
  fit.
- **Cached total length**, updated in the two private helpers that add and remove map entries, so no public method can
  forget it.

**Invariant.** Consecutive ranges a, b: `a.start < a.end < b.start`; cached length = sum of lengths.

---

## 6. LFU cache

**Requirements.** Fixed capacity; on overflow evict the least frequently used key, and among equal counts the least
recently used. O(1) per operation.

**Candidates.**

| Design | get / put | eviction |
|---|---|---|
| A. HashMap + scan for the minimum on eviction | O(1) | O(n) |
| B. HashMap + PriorityQueue keyed by (count, last use) | O(log n), but changing a key's priority is O(n) in `java.util.PriorityQueue` | O(log n) |
| C. HashMap + buckets count → LinkedHashSet of keys + minCount | **O(1)** | **O(1)** |

**Decision.** C (the scheme of Shah, Mitra & Matani, 2010). An access moves a key from bucket c to c + 1. The minimum
count can only (a) become c + 1 when bucket c = min empties on an access, or (b) reset to 1 on an insert, so it never
needs a search. `LinkedHashSet` keeps insertion order, so its first element is the least recently used key of that count.

**Traps found in design.** Keeping empty buckets (memory grows with the highest count ever seen); forgetting that
`put` on an existing key is an access; evicting before checking whether the key is already present (would evict
needlessly when replacing).

**When not to use it.** LFU keeps old favourites forever; real caches mix recency and frequency
(Caffeine's W-TinyLFU, Einziger, Friedman & Manes 2017).

---

## 7. Running median

**Requirements.** Numbers arrive one by one; after each, report the median. Used for latency dashboards.

| Design | add | median |
|---|---|---|
| A. Sorted ArrayList with binary-search insert | O(n) (shifting) | O(1) |
| B. Unsorted list + quickselect per query | O(1) | O(n) expected |
| C. Max-heap of the lower half + min-heap of the upper half | O(log n) | O(1) |
| D. Values in a small range R: counts in a Fenwick tree | O(log R) | O(log R) |

**Decision.** C for general `long` values; D when values are bounded (for example latencies in whole milliseconds up to
10 000), because it also gives fixed memory and any percentile, not just the median.

**Invariant.** max(lower) ≤ min(upper), and `|lower| - |upper|` is 0 or 1. After an insert at most one element moves
between heaps.

**Trap found in design.** `(a + b) / 2` overflows for large values; compute `a / 2.0 + b / 2.0`.

---

## 8. Timer queue with cancellation

**Requirements.** Schedule timers (timeouts, retries), cancel them, and fire all due timers. Most timers are cancelled
before they fire (the request succeeded), so cancel is the dominant operation.

| Design | schedule | cancel | fire | risk |
|---|---|---|---|---|
| A. `PriorityQueue.remove(Object)` | O(log n) | O(n) | O(log n) each | slow cancel |
| B. Indexed heap (entries know their array position) | O(log n) | O(log n) | O(log n) | more code |
| C. Lazy deletion: mark cancelled, skip when popped | O(log n) | O(1) | O(log n) amortized | dead entries pile up |
| D. Hashed timing wheel (Varghese & Lauck, 1987) | O(1) | O(1) | O(1) per tick | needs a bounded timeout range and a tick size |

**Decision.** C, with a fix for its risk: when dead entries outnumber live ones (and there are more than 64), rebuild
the heap from live entries in O(n). Each rebuild follows at least n/2 cancels, so its cost spreads to O(1) per cancel
(amortized, potential method). D is what Netty and Kafka use for millions of timeouts; it is the next step if C becomes
a bottleneck.

**Determinism.** Timers due at the same time fire in schedule order: a sequence number breaks ties in the comparator.

**Traps found in design.** Memory leak from lazy deletion (the compaction rule); cancelling a handle from another queue
(rejected, it would corrupt the live count); cancelling twice or after firing (returns false, idempotent).

---

## Exercises (design first, then code)

For each one, write the design document from `../design/design-before-code.md` §2 before any code.

1. **Snake game board**: move, grow, detect self-collision in O(1) per move. (Hint: deque of cells + hash set.)
2. **Browser history** with back, forward and visit. Compare two stacks with one array and a cursor.
3. **Hit counter**: hits in the last 300 seconds, with 10⁷ hits per second. Compare a queue of timestamps with a
   ring buffer of 300 per-second counters.
4. **Stock price tracker**: updates can correct old timestamps; query current, max and min price. (Hint: map + two heaps
   with lazy deletion, or map + TreeMap of price counts.)
5. **Meeting room booking**: can a meeting [s, e) be booked? (Hint: `IntervalSet` or a TreeMap floor/ceiling check.)
6. **Spreadsheet cells with formulas**: detect cycles on update. (Hint: graph + DFS cycle check, topological order
   for recomputation.)
7. **File system paths** with `mkdir -p`, `ls`, `addContent`. Compare a trie of path parts with a flat map of full paths.
8. **Undo/redo for a text editor** with 10⁶ operations. Compare command objects (`dsa/patterns/behavioral/CommandUndoEditor.java`)
   with a persistent rope.
