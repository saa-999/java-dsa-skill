# S03 — Attacks on data structures and algorithms (12)

Code: `code/src/main/java/dsa/security/S03DataStructureAttacks.java`.
Common thread: an attacker who controls the *shape* or *size* of input pushes an algorithm into its worst case or exhausts
memory without sending much data. Expected-case analysis is not a security guarantee (`../foundations/complexity-big-o.md` §2).

### S03-01 · Hash flooding
`CWE-407` · related `CWE-400`
- **Why:** many keys with the same hash code turn O(1) hash operations into O(n); n inserts cost Θ(n²).
  For `String`, collisions are trivial ("Aa" and "BB", and all their concatenations).
- **Impact:** one request can occupy a CPU for seconds (Crosby & Wallach 2003; the 2011 "hashDoS" advisories hit Java, PHP,
  Python, Ruby and ASP.NET web stacks).
- **Fix:** cap parameter/key counts and sizes; rely on `HashMap` tree bins (Java 8+) for `Comparable` keys; keyed hashing
  (SipHash) for string-keyed tables you write yourself.
- **Code:** `vulnerableParseParams` → `fixedParseParams`; demonstration in `HashTests.collidingKeys`; theory in `../structures/hash-tables.md` §5.

### S03-02 · Unbounded growth of caches, queues and maps
`CWE-770` · `CERT MSC05-J` · CWE Top 25 #25
- **Why:** one entry per distinct input value (URL, user agent, id) with no eviction.
- **Impact:** `OutOfMemoryError` — the JVM, not just the request, goes down.
- **Fix:** bounds plus eviction (LRU via `LinkedHashMap.removeEldestEntry`, size/time-based caches), bounded queues.
- **Code:** `VulnerableCache` → `FixedCache`; `dsa/hash/LRUCache.java`.

### S03-03 · Uncontrolled recursion
`CWE-674`
- **Why:** recursion depth follows input shape; a chain-shaped tree, deep JSON/XML nesting, or a long linked graph path
  exceeds the thread stack.
- **Impact:** `StackOverflowError` (DoS); in some code paths, inconsistent state.
- **Fix:** iteration with an explicit stack; balanced structures; depth limits in parsers.
- **Code:** `vulnerableCount` → `fixedCount`; all traversals in `dsa` are iterative where height is unbounded.

### S03-04 · Worst-case algorithm triggered by crafted input
`CWE-407`
- **Why:** deterministic choices (first/last element as quick-sort pivot, unbalanced BST insertion) are easy to defeat with
  sorted or specially ordered input.
- **Impact:** O(n²) time and O(n) recursion depth.
- **Fix:** library sorts; randomised pivots + 3-way partitioning + smaller-side recursion (`dsa.algo.Sorts.quickSort`); balanced trees.
- **Code:** `vulnerableQuickSort` → `fixedSort`.

### S03-05 · Mutable keys in hash- or tree-based collections
`CERT MET11-J`
- **Why:** a key's `hashCode`/`compareTo` changes after insertion; the entry stays in the old bucket/position.
- **Impact:** entries can no longer be found or removed (logic bypass, leaks).
- **Fix:** immutable keys (records of immutable fields, `String`, boxed primitives).
- **Code:** `vulnerableLookupAfterMutation` → `ImmutableKey`.

### S03-06 · Inconsistent comparators
`CWE-697` · `CERT MET10-J`
- **Why:** subtraction-based comparison overflows; comparators that ignore a distinguishing field make distinct items "equal".
- **Impact:** `TreeMap`/`TreeSet` silently drop entries; TimSort throws "Comparison method violates its general contract".
- **Fix:** `Integer.compare`, `Comparator.comparing(...).thenComparing(...)` with a unique tie-breaker.
- **Code:** `VULNERABLE_COMPARATOR` → `FIXED_COMPARATOR`; `vulnerableLeaderboardSize` → `fixedLeaderboardSize`.

### S03-07 · Modifying a collection while iterating
`CERT MSC06-J`, `DCL02-J`
- **Why:** structural changes invalidate the iterator's assumptions.
- **Impact:** `ConcurrentModificationException`, or skipped elements (e.g. a removal pass that misses entries).
- **Fix:** `removeIf`, `Iterator.remove`, or collect then modify; concurrent collections for multi-threaded cases.
- **Code:** `vulnerableRemoveBlanks` → `fixedRemoveBlanks`.

### S03-08 · Loitering references (memory leak)
`CWE-401` · `CERT MSC04-J`
- **Why:** array-based structures keep references in slots that are logically empty.
- **Impact:** memory grows with history, not with live data; eventually OOM.
- **Fix:** null out vacated slots (every array-backed class in `dsa` does).
- **Code:** `VulnerableStack` → `FixedStack`.

### S03-09 · Allocation sized by untrusted input
`CWE-789`
- **Why:** a length prefix, count or "page size" from the client goes straight into `new byte[n]`/`new ArrayList<>(n)`.
- **Impact:** gigabyte allocations from a few bytes of input.
- **Fix:** maximums before allocation; incremental reading; streaming.
- **Code:** `vulnerableReadFrame` → `fixedReadFrame`; also `Sorts.countingSort(maxRange)`, `Trie(maxWordLength)`.

### S03-10 · Infinite loop on cyclic or malformed structures
`CWE-835`
- **Why:** code assumes lists/graphs from parsing or deserialization are acyclic.
- **Impact:** a thread spins forever (DoS).
- **Fix:** cycle detection (visited set, Floyd), walk limits, validating structure at the boundary.
- **Code:** `vulnerableLength` → `fixedLength`; `SinglyLinkedList.hasCycle`; `CompositeFileSystem.Folder.add` refuses cycles.

### S03-11 · Wrong argument type in collection methods
`CERT EXP04-J`
- **Why:** `contains`, `remove`, `get` take `Object`; a `Long` never equals an `Integer`, so the call silently returns false/null.
- **Impact:** allow-list checks that never match (or deny-lists that never block).
- **Fix:** convert explicitly with range checks; enable IDE/static-analysis warnings ("suspicious collection call").
- **Code:** `vulnerableIsAllowed` → `fixedIsAllowed`.

### S03-12 · Off-by-one in bounds
`CWE-193`
- **Why:** `<=` instead of `<`, inclusive/exclusive mix-ups, `length` vs `length - 1`.
- **Impact:** exceptions (DoS) in Java; buffer over-reads/writes in native code (CWE-125/787, CWE Top 25 #8/#5).
- **Fix:** half-open ranges `[lo, hi)` everywhere, enhanced for loops, `Objects.checkIndex`, loop invariants written down.
- **Code:** `vulnerableSum` → `fixedSum`.
