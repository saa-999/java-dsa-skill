# Design approaches: many ways to reach a design

Use this file in Step 3 of `design-before-code.md` to generate candidate designs, and when the user asks "how else
could this be designed?". Each approach has: the idea, when it fits, a Java example, and its traps. They are not
rivals; a good design usually combines three or four.

Main sources: Wirth (1971); Parnas (1972); Dijkstra, *A Discipline of Programming* (1976); Gries, *The Science of
Programming* (1981); Meyer, *Object-Oriented Software Construction* (2nd ed., 1997); Liskov & Guttag (2000);
Beck, *Test-Driven Development: By Example* (2002); Claessen & Hughes, "QuickCheck" (ICFP 2000); Okasaki, *Purely
Functional Data Structures* (1998); Goetz et al., *Java Concurrency in Practice* (2006); Stepanov & McJones, *Elements
of Programming* (2009); Ousterhout, *A Philosophy of Software Design* (2nd ed., 2021); Wirfs-Brock & McKean, *Object
Design* (2003); Evans, *Domain-Driven Design* (2003); Cockburn, "Hexagonal Architecture" (2005); Acton, "Data-Oriented
Design and C++" (CppCon 2014); Minsky, "Effective ML" (2011, "make illegal states unrepresentable").
Full list: `../sources.md`.

| # | Approach | Best for |
|---|---|---|
| 1 | Brute force first, then optimize | any algorithm; gives the test oracle |
| 2 | Algorithm design paradigms | choosing the algorithmic idea |
| 3 | Stepwise refinement (top-down) | long methods, complex algorithms |
| 4 | Specification first (ADT) | any new data structure |
| 5 | Design by contract | public APIs, libraries |
| 6 | Invariant-first design | loops, balanced trees, heaps, anything with tricky indexes |
| 7 | Compose structures | multi-operation requirements (LRU, leaderboard) |
| 8 | Augment a structure | rank, range sums, order statistics |
| 9 | Information hiding and deep modules | anything that may change later |
| 10 | Test-driven design | behaviour you can state as examples |
| 11 | Property-based and differential testing as design | structures with a simple reference model |
| 12 | Immutable and persistent design | sharing, concurrency, undo, snapshots |
| 13 | Make illegal states unrepresentable | domain values, state machines, results |
| 14 | Explicit state machines | workflows, parsers, protocol handlers |
| 15 | Generic programming | reusable algorithms and containers |
| 16 | Data-oriented design | large numeric data, hot loops |
| 17 | Functional core, imperative shell | anything with I/O, time, randomness |
| 18 | Concurrency by design | shared structures |
| 19 | Responsibility-driven design (CRC) | multi-class programs |
| 20 | Layered and hexagonal architecture | applications around the structures |
| 21 | Patterns as vocabulary | recurring design problems (`gof/`) |

---

## 1. Brute force first, then optimize

**Idea.** Write the simplest correct solution, measure its cost, find the bottleneck operation, and replace only that.
The brute-force version stays in the tests as the oracle.

**Fits** every algorithmic problem. Kleinberg & Tardos open with it: brute force defines the search space; a good
algorithm is a way to avoid exploring all of it.

```java
// Brute force: count pairs with a[i] + a[j] == target. O(n²) time. Keep it: it is the oracle.
static long countPairsBrute(int[] a, int target) {
    long count = 0;
    for (int i = 0; i < a.length; i++)
        for (int j = i + 1; j < a.length; j++)
            if ((long) a[i] + a[j] == target) count++;
    return count;
}

// Bottleneck: the inner loop searches for (target - a[j]). A hash map answers that in O(1). O(n) expected.
static long countPairs(int[] a, int target) {
    Map<Long, Integer> seen = new HashMap<>();
    long count = 0;
    for (int x : a) {
        count += seen.getOrDefault((long) target - x, 0);
        seen.merge((long) x, 1, Integer::sum);
    }
    return count;
}
```
**Traps.** Optimizing before measuring; deleting the brute force instead of keeping it as a test oracle.

---

## 2. Algorithm design paradigms

Choose the idea before the code. Signals that suggest each paradigm:

| Paradigm | Signal in the problem | Example in this skill |
|---|---|---|
| Divide and conquer | the problem splits into independent halves; combine is cheap | merge sort, quicksort (`dsa/algo/Sorts.java`) |
| Greedy | a local best choice never needs undoing (prove it with an exchange argument) | Kruskal, Prim, Dijkstra (`dsa/graph/GraphAlgorithms.java`) |
| Dynamic programming | overlapping subproblems + optimal substructure | knapsack, LCS, edit distance (`dsa/algo/DynamicProgramming.java`) |
| Backtracking / branch and bound | search over choices; prune bad partial solutions | N-queens, subset sum on small n |
| Two pointers / sliding window | sorted input, or a contiguous window with a monotone property | `dsa/linear/ArrayPatterns.java` |
| Binary search on the answer | "minimum x such that feasible(x)" with feasible monotone | `dsa/algo/Searching.java` |
| Randomization | adversarial input or simpler expected-case code | treaps (`dsa/casestudies/Leaderboard.java`), quicksort pivots, skip lists |
| Amortization | occasional expensive steps paid for by many cheap ones | dynamic array growth, lazy deletion (`TimerQueue`) |
| Reduction | the problem is a known problem in disguise | scheduling with prerequisites → topological sort |
| Precomputation | many queries over static data | prefix sums, sparse table, Fenwick tree |

```java
// Binary search on the answer: smallest capacity that ships all packages within `days` days.
// feasible(c) is monotone: if capacity c works, every c' > c works too.
static int shipWithinDays(int[] weights, int days) {
    int lo = Arrays.stream(weights).max().orElse(0);
    int hi = Arrays.stream(weights).sum();
    while (lo < hi) {                     // invariant: answer is in [lo, hi]
        int mid = lo + (hi - lo) / 2;     // no overflow, unlike (lo + hi) / 2
        if (feasible(weights, days, mid)) hi = mid; else lo = mid + 1;
    }
    return lo;
}
```
**Traps.** Greedy without a proof (it is often wrong); DP without first writing the recurrence.

---

## 3. Stepwise refinement (top-down design)

**Idea (Wirth 1971).** Write the solution at the highest level as calls to methods that do not exist yet, then refine
each call one level at a time. Each level should read like the explanation you would give a person.

```java
// Level 1: the whole algorithm in four lines.
public List<List<String>> groupAnagrams(List<String> words) {
    Map<String, List<String>> groups = new LinkedHashMap<>();
    for (String w : words) groups.computeIfAbsent(signature(w), k -> new ArrayList<>()).add(w);
    return new ArrayList<>(groups.values());
}

// Level 2: refine signature(). First version: sort the characters, O(L log L).
private static String signature(String w) {
    char[] c = w.toCharArray();
    Arrays.sort(c);
    return new String(c);
}
// Possible level-2 alternative: a 26-count array encoded as a string, O(L), only for lowercase ASCII.
```
**Fits** long algorithms and any method you cannot see whole. **Traps.** Refining with no idea of the final cost; a
high-level design can hide an O(n²) step at a low level, so re-check the complexity after each refinement.

---

## 4. Specification first (the ADT approach)

**Idea (Liskov & Guttag).** Design the abstract type (operations, their meaning, their cost) before any field exists.
Then choose a representation that satisfies it, and write the abstraction function and rep invariant.

```java
/** A bag of integers: duplicates allowed, no order. */
public interface IntBag {
    void add(int x);            // post: count(x) grows by 1. O(1) expected.
    boolean removeOne(int x);   // post: count(x) shrinks by 1 if it was > 0. O(1) expected.
    int count(int x);           // O(1) expected.
    int size();                 // total elements, duplicates included. O(1).
}
// Representation A: HashMap<Integer, Integer> counts + int size.
//   AF: the bag where x occurs counts.get(x) times.  RI: all counts >= 1; size == sum of counts.
// Representation B (keys known in [0, R)): int[] counts.  Faster, no boxing, O(R) memory.
```
**Fits** every new data structure. This skill's `dsa/adt/` package is built this way. **Traps.** An interface that
leaks the representation (`getInternalArray()`); a spec without costs.

---

## 5. Design by contract

**Idea (Meyer).** Each method is a contract: the caller guarantees the precondition, the method guarantees the
postcondition, and the class invariant holds before and after every public call. Java has no built-in contracts, so
check preconditions explicitly at public boundaries and check postconditions and invariants in tests.

```java
/**
 * Removes and returns the minimum.
 * pre:  !isEmpty()
 * post: size() == old size() - 1; result <= every remaining element
 * O(log n)
 * @throws NoSuchElementException if empty
 */
public E removeMin() {
    if (isEmpty()) throw new NoSuchElementException("heap is empty"); // precondition, checked
    E min = heap[0];
    // ... sift down ...
    assert checkInvariants();   // runs only with java -ea; the tests call checkInvariants() directly
    return min;
}
```
**Traps.** Using `assert` for argument validation of public methods (asserts can be disabled; CERT MET01-J);
contracts so weak they promise nothing.

---

## 6. Invariant-first design

**Idea (Dijkstra, Gries).** Write the loop invariant first, then derive the loop from it: initialization makes it true,
the body keeps it true while making progress, and on exit the invariant plus the exit condition give the result.

```java
// Dutch national flag (Dijkstra): partition into < pivot | == pivot | > pivot in one pass.
// Invariant:  a[0..lt) < p,  a[lt..i) == p,  a[i..gt] unknown,  a(gt..n) > p
static void threeWayPartition(int[] a, int p) {
    int lt = 0, i = 0, gt = a.length - 1;      // all unknown: the invariant holds trivially
    while (i <= gt) {                          // unknown region not empty
        if (a[i] < p)      swap(a, lt++, i++);
        else if (a[i] > p) swap(a, i, gt--);   // do not advance i: the swapped-in element is unknown
        else               i++;
    }                                          // unknown region empty: invariant = fully partitioned
}
```
**Fits** any loop with index juggling, balanced trees (the red-black rules are invariants), heaps. **Traps.** Writing
the loop first and the invariant after; it then describes the code instead of guiding it.

---

## 7. Compose structures

**Idea.** When no single structure makes every operation fast, combine two that cover each other's weaknesses, and
make "they agree" part of the rep invariant.

| Requirement | Composition | Code |
|---|---|---|
| O(1) lookup + recency order | HashMap + doubly linked list | `dsa/hash/LRUCache.java` |
| O(1) lookup + frequency order | HashMap + buckets of LinkedHashSet | `dsa/casestudies/LFUCache.java` |
| lookup by name + rank by score | HashMap + order-statistic tree | `dsa/casestudies/Leaderboard.java` |
| O(1) insert, delete and random element | ArrayList + HashMap value → index (swap with last on delete) | below |
| median of a stream | max-heap + min-heap | `dsa/casestudies/RunningMedian.java` |
| min of a stack | stack of (value, min so far) | `../structures/stacks-queues-deques.md` |

```java
// Insert, delete, getRandom all O(1) expected.
final class RandomizedSet<E> {
    private final List<E> items = new ArrayList<>();
    private final Map<E, Integer> indexOf = new HashMap<>();   // RI: items.get(indexOf.get(e)) == e
    private final Random rnd;
    RandomizedSet(Random rnd) { this.rnd = rnd; }

    boolean add(E e) {
        if (indexOf.containsKey(e)) return false;
        indexOf.put(e, items.size());
        items.add(e);
        return true;
    }
    boolean remove(E e) {
        Integer i = indexOf.remove(e);
        if (i == null) return false;
        E last = items.remove(items.size() - 1);   // O(1): remove from the end only
        if (i < items.size()) { items.set(i, last); indexOf.put(last, i); }  // fill the hole
        return true;
    }
    E random() { return items.get(rnd.nextInt(items.size())); }
}
```
**Traps.** Forgetting to update one of the structures on some path; always write `checkInvariants()` that compares them.

---

## 8. Augment a structure

**Idea (CLRS ch. 17).** Add a field to each node that can be recomputed from the node and its children in O(1). Then
every rotation or update keeps it correct at no asymptotic cost, and new queries become O(log n).

| Extra field | New query |
|---|---|
| subtree size | rank, select k-th (order statistics) — `Leaderboard` |
| subtree sum / min / max | range aggregate — segment tree (`dsa/tree/SegmentTree.java`) |
| max endpoint in subtree | interval overlap search (interval tree) |
| count of words passing through (trie) | number of words with a prefix |

```java
// In any BST node class: maintain size on the way back up from every insert, delete or rotation.
private void update(Node n) { n.size = 1 + size(n.left) + size(n.right); }

// k-th smallest (0-based), O(height):
E select(int k) {
    Node x = root;
    while (x != null) {
        int leftSize = size(x.left);
        if (k < leftSize) x = x.left;
        else if (k == leftSize) return x.key;
        else { k -= leftSize + 1; x = x.right; }
    }
    throw new IndexOutOfBoundsException();
}
```
**Traps.** A field that needs more than the children to recompute (then updates are no longer O(1)); forgetting the
update after a rotation.

---

## 9. Information hiding and deep modules

**Idea (Parnas 1972; Ousterhout 2021).** Split a system by the decisions that are likely to change, and hide each
decision inside one module. A *deep* module has a small interface and a lot of hidden work; a *shallow* one has an
interface almost as complex as its implementation.

```java
// Deep: callers say what they want; the decision "TreeMap vs sorted ArrayList" stays private.
public final class VersionedKeyValueStore<K, V> {
    public void put(K key, V value, long time) { ... }
    public Optional<V> get(K key, long time) { ... }
}
// Shallow (avoid): exposes the representation, so the choice can never change.
public final class VersionedStore<K, V> {
    public Map<K, TreeMap<Long, V>> getHistory() { ... }
}
```
**Fits** everything. **Traps.** "Classitis": many tiny classes that each hide nothing; getters that return internal
collections (CWE-495).

---

## 10. Test-driven design

**Idea (Beck 2002).** Red, green, refactor: write one failing test that states one behaviour, write the least code that
passes it, then clean up. The tests become an executable specification and push the design toward small, decoupled
units (code that is hard to test is usually badly coupled).

```java
// Red: the first test pins the contract of an empty structure.
Check.assertThrows(NoSuchElementException.class, () -> new MinStack().min(), "min of empty");
// Green: the least code to pass. Then the next test: push 3, push 1, min == 1, pop, min == 3.
// The second test forces the real design decision: a second stack of minimums.
```
**Traps.** Tests only for the happy path; tests that copy the implementation's logic (they then share its bugs).
TDD does not choose the algorithm for you; combine it with approaches 1 and 2.

---

## 11. Property-based and differential testing as design

**Idea (Claessen & Hughes 2000).** Instead of example inputs, state properties that must hold for all inputs and check
them on thousands of random cases. The strongest property is "behaves like the simple model". Designing the model and
the properties before the code clarifies what the structure must do.

```java
// Properties of a sort: output is ordered, and is a permutation of the input.
Random rnd = new Random(1);
for (int trial = 0; trial < 10_000; trial++) {
    int[] a = rnd.ints(rnd.nextInt(50), -5, 5).toArray();   // small range: many duplicates
    int[] mine = a.clone(); Sorts.mergeSort(mine);
    int[] ref = a.clone();  Arrays.sort(ref);
    Check.assertTrue(Arrays.equals(ref, mine), "agrees with the JDK on " + Arrays.toString(a));
}
```
This skill's tests use this approach throughout (`CaseStudyTests` compares every case study with a brute-force model).
**Traps.** Random inputs from too large a range (no duplicates, no collisions, so the interesting paths never run);
unseeded randomness (failures you cannot reproduce).

---

## 12. Immutable and persistent design

**Idea (Bloch item 17; Okasaki 1998; Driscoll, Sarnak, Sleator & Tarjan 1989).** An immutable object never changes after
construction. A persistent structure returns a new version on update and shares most of its nodes with the old one,
so old versions stay valid. Gives free thread safety, safe sharing, snapshots and undo.

```java
// Persistent stack: push is O(1) and both versions remain usable.
public final class PStack<E> {
    private record Node<E>(E head, Node<E> tail) { }
    private static final PStack<?> EMPTY = new PStack<>(null, 0);
    private final Node<E> top; private final int size;
    private PStack(Node<E> top, int size) { this.top = top; this.size = size; }
    @SuppressWarnings("unchecked") public static <E> PStack<E> empty() { return (PStack<E>) EMPTY; }
    public PStack<E> push(E e) { return new PStack<>(new Node<>(e, top), size + 1); }
    public PStack<E> pop() {
        if (top == null) throw new NoSuchElementException();
        return new PStack<>(top.tail(), size - 1);
    }
    public E peek() { if (top == null) throw new NoSuchElementException(); return top.head(); }
}
// s1 = empty().push(1).push(2);  s2 = s1.push(3);  s1 still has 2 elements: the nodes are shared.
```
**Fits** undo, version history, concurrent readers, functional pipelines. **Traps.** Records that hold mutable lists
are not immutable; path copying in a balanced tree costs O(log n) new nodes per update (allocation pressure).

---

## 13. Make illegal states unrepresentable

**Idea (Minsky 2011; Wlaschin, *Domain Modeling Made Functional*, 2018).** Use the type system so that wrong
combinations cannot be built: records with validated compact constructors, enums instead of int codes, sealed
interfaces for "one of these cases".

```java
// Instead of: double amount; String currency; boolean failed; String error;  (16 combinations, most invalid)
public sealed interface Result<T> permits Result.Ok, Result.Err {
    record Ok<T>(T value) implements Result<T> { }
    record Err<T>(String message) implements Result<T> { }
}

public record Range(long start, long end) {
    public Range {                       // compact constructor: every Range that exists is valid
        if (start > end) throw new IllegalArgumentException("start > end");
    }
    public long length() { return end - start; }
}
// Java 21: switch (result) { case Result.Ok<T> ok -> ...; case Result.Err<T> err -> ...; }  is checked for completeness.
```
**Traps.** Overdoing it with wrapper types for every int; forgetting that validation in the constructor runs only if
every path goes through it (deserialization does not; `../security/07-serialization.md`).

---

## 14. Explicit state machines

**Idea.** When behaviour depends on a mode, list the states and the allowed transitions in a table, then implement the
table, not a forest of booleans. The State pattern (`gof/behavioral.md`) is the object-oriented form; an enum with a
transition map is the compact form.

```java
enum OrderState {
    NEW, PAID, SHIPPED, DELIVERED, CANCELLED;
    private static final Map<OrderState, Set<OrderState>> NEXT = Map.of(
            NEW, EnumSet.of(PAID, CANCELLED),
            PAID, EnumSet.of(SHIPPED, CANCELLED),
            SHIPPED, EnumSet.of(DELIVERED),
            DELIVERED, EnumSet.noneOf(OrderState.class),
            CANCELLED, EnumSet.noneOf(OrderState.class));
    OrderState moveTo(OrderState target) {
        if (!NEXT.get(this).contains(target))
            throw new IllegalStateException(this + " -> " + target + " is not allowed");
        return target;
    }
}
```
Code: `dsa/patterns/behavioral/StateOrderWorkflow.java`. **Traps.** States encoded in several booleans
(`isPaid && !isShipped`) that can contradict each other.

---

## 15. Generic programming

**Idea (Stepanov & McJones 2009; Bloch items 26–33).** Write an algorithm once against the weakest requirements it
needs (an ordering, an iterator), so it works for every type that satisfies them.

```java
// Needs only a total order on T, supplied by the caller. Works for any type, any ordering.
static <T> int lowerBound(List<? extends T> sorted, T key, Comparator<? super T> cmp) {
    int lo = 0, hi = sorted.size();            // invariant: answer in [lo, hi]
    while (lo < hi) {
        int mid = (lo + hi) >>> 1;
        if (cmp.compare(sorted.get(mid), key) < 0) lo = mid + 1; else hi = mid;
    }
    return lo;
}
```
PECS (`? extends` for producers, `? super` for consumers) makes the signature accept the most callers.
**Traps.** `get(mid)` on a `LinkedList` is O(n) (check `RandomAccess`); comparators that are not total orders.

---

## 16. Data-oriented design

**Idea (Acton 2014; Drepper, "What Every Programmer Should Know About Memory", 2007).** Design around how data moves
through the cache. Prefer arrays of primitives to graphs of objects when the data is large and the loops are hot;
group fields by how they are accessed together.

```java
// Object-oriented layout: 10⁶ Particle objects, each ~32-40 bytes with header, scattered in the heap.
record Particle(double x, double y, double vx, double vy) { }

// Data-oriented layout ("structure of arrays"): 4 dense arrays, sequential access, no headers, no pointers.
final class Particles {
    final double[] x, y, vx, vy;
    Particles(int n) { x = new double[n]; y = new double[n]; vx = new double[n]; vy = new double[n]; }
    void step(double dt) {
        for (int i = 0; i < x.length; i++) { x[i] += vx[i] * dt; y[i] += vy[i] * dt; }  // streams through memory
    }
}
```
Same idea inside this skill: a binary heap in an array instead of linked nodes; `CircularDeque` instead of a linked
deque; `int[] parent` in union-find. See `../foundations/java-memory-model.md`. **Traps.** Applying it to small or
cold data, where it only makes the code harder to read; measure first (JMH, `../algorithms/sorting.md`).

---

## 17. Functional core, imperative shell

**Idea (Bernhardt, "Boundaries", 2012).** Keep decisions in pure functions (same input, same output, no side effects)
and push I/O, clocks, randomness and mutation to a thin outer layer. Pure code is trivial to test and to reason about.

```java
// Core: pure. Decides what to do from values only.
static boolean shouldEvict(long lastAccessNanos, long nowNanos, long ttlNanos) {
    return nowNanos - lastAccessNanos >= ttlNanos;
}
// Shell: reads the clock, calls the core, performs the mutation.
void sweep() {
    long now = clock.getAsLong();                         // injected LongSupplier, not System.nanoTime()
    entries.values().removeIf(e -> shouldEvict(e.lastAccess, now, ttl));
}
```
The rate limiters in `dsa/casestudies/` take the clock as a `LongSupplier` for this reason. **Traps.** Hidden inputs
(static mutable state, `new Random()` without a seed, `LocalDate.now()`) inside "pure" code.

---

## 18. Concurrency by design

**Idea (Goetz et al. 2006; Herlihy & Shavit 2012).** Decide the thread-safety policy at design time, from cheapest to
most complex:

1. **Confinement:** only one thread ever touches the object. Document "not thread-safe" (most classes here).
2. **Immutability:** nothing to protect (approach 12).
3. **Use a concurrent library structure:** `ConcurrentHashMap`, `ConcurrentLinkedQueue`, `ArrayBlockingQueue`,
   `ConcurrentSkipListMap`.
4. **One lock guards all state** (`synchronized` methods): simple and correct; the rate limiters here do this.
5. **Copy-on-write:** readers see a snapshot, writers copy (`CopyOnWriteArrayList`): many reads, rare writes.
6. **Lock striping / finer locks:** higher throughput, more chances for deadlock.
7. **Lock-free (CAS):** `AtomicReference`, Treiber stack, Michael–Scott queue. Hard; only with a proven design.

```java
// Treiber stack (1986): lock-free push and pop with compare-and-set.
final class LockFreeStack<E> {
    private record Node<E>(E item, Node<E> next) { }
    private final AtomicReference<Node<E>> top = new AtomicReference<>();
    void push(E e) {
        Node<E> old;
        do { old = top.get(); } while (!top.compareAndSet(old, new Node<>(e, old)));
    }
    E pop() {
        Node<E> old;
        do { old = top.get(); if (old == null) return null; } while (!top.compareAndSet(old, old.next()));
        return old.item();
    }
}
```
**Traps.** Check-then-act on a concurrent map (`if (!m.containsKey(k)) m.put(k, v)` is a race; use `putIfAbsent` or
`computeIfAbsent`); iterating a synchronized wrapper without holding its lock. More in `../security/06-concurrency.md`.

---

## 19. Responsibility-driven design (CRC cards)

**Idea (Beck & Cunningham 1989; Wirfs-Brock & McKean 2003).** For each candidate class write a card: its **C**lass name,
its **R**esponsibilities (what it knows and does), and its **C**ollaborators. Walk through scenarios by moving cards;
a card with too many responsibilities splits, a card with none disappears.

```
Class: Library                       | Collaborators
  knows the catalogue                | Catalogue
  lends and returns books            | Loan, Member
  -------------------------------------------------
Class: Catalogue                     |
  finds books by title prefix (trie) | Book
  finds books by ISBN (hash map)     |
  -------------------------------------------------
Class: Loan                          |
  knows member, book, due date       | Clock
  computes the fine                  |
```
**Fits** course projects with several classes (library, bank, hospital queue). **Traps.** Anemic classes that only hold
data while one "manager" class does everything (feature envy, `oop-and-solid.md`).

---

## 20. Layered and hexagonal architecture

**Idea (Evans 2003; Cockburn 2005; Martin, *Clean Architecture*, 2017).** Around the data structures, keep the domain
logic independent of the user interface, files and databases. Hexagonal ("ports and adapters"): the core defines
interfaces (ports); adapters implement them for a console, a file or a test.

```java
// Port, owned by the core:
public interface BookRepository { Optional<Book> byIsbn(String isbn); void save(Book b); }
// Adapters, outside the core:
final class InMemoryBookRepository implements BookRepository { private final Map<String, Book> byIsbn = new HashMap<>(); ... }
final class CsvBookRepository implements BookRepository { ... }
// The core service depends only on the port; tests use the in-memory adapter.
public final class LendingService {
    private final BookRepository books;
    public LendingService(BookRepository books) { this.books = Objects.requireNonNull(books); }
}
```
Package layout for this: `../design/project-structure.md`. **Traps.** Layers that only forward calls (shallow modules);
architecture bigger than the program.

---

## 21. Patterns as vocabulary

The 23 GoF patterns name recurring solutions; use them to describe a design quickly, not as a checklist to apply.
Map from problem to pattern: `gof/gof-foundations.md`; patterns already inside data structures and the JDK:
`gof/patterns-in-data-structures.md`. A pattern is justified only by the change it makes easy; if nothing varies,
the pattern is speculative generality.

---

## Choosing among approaches: a quick guide

| Situation | Start with | Then add |
|---|---|---|
| "Write a data structure X" | 4 (spec) | 6 (invariants), 11 (differential tests), 5 (contracts) |
| "Solve this algorithm problem" | 1 (brute force) | 2 (paradigms), 6 (invariants) |
| "Support operations A, B, C fast" | 7 (compose) | 8 (augment), then the comparison table in `design-before-code.md` |
| "Build a small app / course project" | 19 (CRC) | 20 (layers), 9 (hiding), 14 (states) |
| "Make it thread-safe" | 18 (policy ladder) | 12 (immutability) |
| "It is slow on big data" | measure, then 16 (data-oriented) | 2 (better algorithm) beats any constant factor |
| "Hard to test" | 17 (functional core) | 10 (TDD) |
