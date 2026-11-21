# The Java Collections Framework: which class, what is inside, what it costs

Sources: Java SE API documentation (`java.util`, `java.util.concurrent`); OpenJDK source; Bloch *Effective Java* items 54–58, 64;
Naftalin & Wadler, *Java Generics and Collections*.

## 1. Interfaces first

`Collection` → `List` (ordered, indexed), `Set` (no duplicates), `Queue`/`Deque` (ends), and separately `Map` (key → value),
with `SortedMap`/`NavigableMap` and `SortedSet`/`NavigableSet` for ordered variants. Java 21 added `SequencedCollection`,
`SequencedSet`, `SequencedMap` (`getFirst`, `getLast`, `reversed()`).
Declare variables and parameters with the interface (`List<String> names = new ArrayList<>();`) — GoF "program to an
interface" and Effective Java item 64.

## 2. Implementations

| Class | Structure inside | get / contains | add | remove | Order | Nulls | Thread-safe |
|---|---|---|---|---|---|---|---|
| `ArrayList` | dynamic array, grows 1.5× | O(1) by index; O(n) contains | O(1) amortized at end | O(n) | insertion | yes | no |
| `LinkedList` | doubly linked list | O(n) | O(1) at ends | O(1) at ends / via iterator | insertion | yes | no |
| `ArrayDeque` | ring buffer, power-of-two capacity | O(1) at ends | O(1) amortized | O(1) at ends | insertion | **no** | no |
| `PriorityQueue` | binary heap in an array | O(1) peek; O(n) contains | O(log n) | O(log n) poll; O(n) remove(o) | heap order (iteration NOT sorted) | no | no |
| `HashMap` / `HashSet` | array of buckets; chains become red-black trees at 8 entries (table ≥ 64) | O(1) expected | O(1) expected | O(1) expected | none (unspecified) | one null key | no |
| `LinkedHashMap` / `LinkedHashSet` | hash table + doubly linked list through entries | O(1) expected | O(1) | O(1) | insertion, or access order (LRU) | yes | no |
| `TreeMap` / `TreeSet` | red-black tree (CLRS) | O(log n) | O(log n) | O(log n) | sorted by comparator | no null keys with natural order | no |
| `EnumMap` / `EnumSet` | array / bit vector indexed by ordinal | O(1) | O(1) | O(1) | enum declaration order | no null keys | no |
| `IdentityHashMap` | linear-probing table using `==` | O(1) expected | O(1) | O(1) | none | yes | no |
| `WeakHashMap` | hash table with weakly referenced keys | O(1) expected | O(1) | O(1) | none | yes | no |
| `BitSet` | `long[]` words | O(1) | O(1) | O(1) | by index | — | no |
| `ConcurrentHashMap` | bucket array, CAS + per-bin locking, tree bins | O(1) expected | O(1) | O(1) | none | **no** | yes |
| `ConcurrentSkipListMap` / `Set` | lock-free skip list | O(log n) expected | O(log n) | O(log n) | sorted | no | yes |
| `CopyOnWriteArrayList` | array copied on every write | O(1) read | **O(n)** | O(n) | insertion | yes | yes (read-mostly lists, listener lists) |
| `ArrayBlockingQueue` | bounded ring buffer + one lock | — | O(1), blocks when full | O(1), blocks when empty | FIFO | no | yes |
| `LinkedBlockingQueue` | linked nodes, two locks | — | O(1) | O(1) | FIFO | no | yes (set a capacity!) |
| `PriorityBlockingQueue` | heap + lock | — | O(log n) | O(log n) | heap | no | yes (unbounded) |
| `List.of`, `Set.of`, `Map.of` | compact immutable classes | O(1) / O(1) expected | throws | throws | `List.of`: given; `Set/Map.of`: unspecified, randomized per JVM run | **no** | yes (immutable) |

Legacy classes to avoid in new code: `Vector`, `Hashtable`, `Stack` (synchronized on every call, awkward APIs),
`Enumeration`.

## 3. Things inside the JDK worth knowing

- `HashMap.hash(key)` = `h ^ (h >>> 16)`, so high bits influence the bucket index when the table is small.
- `HashMap` resizes by doubling; each bucket splits into "stays at i" and "moves to i + oldCapacity" with one bit test.
- `ArrayList` grows by `old + (old >> 1)`; `ArraysSupport.newLength` clamps near `Integer.MAX_VALUE − 8`.
- `Arrays.sort(int[])`: dual-pivot quick sort (Yaroslavskiy); `Arrays.sort(Object[])` and `List.sort`: TimSort (stable).
  `Collections.sort` delegates to `List.sort`.
- `Collections.unmodifiableList(list)` is a *view*: changes to `list` show through. `List.copyOf(list)` is a real copy.
- `Arrays.asList(array)` is a fixed-size view backed by the array: `add` throws `UnsupportedOperationException`, and
  writes go into the original array (Adapter pattern, GoF p. 139).
- `subList`, `keySet()`, `values()`, `entrySet()` are views too; structurally modifying the backing collection invalidates them.
- Fail-fast iterators throw `ConcurrentModificationException` on a best-effort basis — not a concurrency guarantee.

## 4. Choosing quickly

| You need | Use |
|---|---|
| A list | `ArrayList` |
| Stack or queue (single thread) | `ArrayDeque` |
| Lookup by key | `HashMap` (`HashSet` for membership) |
| Lookup + predictable iteration order | `LinkedHashMap` |
| Sorted keys, floor/ceiling, ranges | `TreeMap` / `TreeSet` |
| LRU cache | `LinkedHashMap(cap, 0.75f, true)` + `removeEldestEntry` |
| Priority order | `PriorityQueue` |
| Keys are enum constants | `EnumMap` / `EnumSet` |
| Shared map between threads | `ConcurrentHashMap` (compound actions via `compute`, `merge`, `putIfAbsent`) |
| Producer/consumer | `ArrayBlockingQueue` (bounded) |
| Constant data | `List.of`, `Map.of`, `Set.of` |

## 5. Traps (each also appears in `../security/`)

1. Modifying a collection while iterating with for-each → `ConcurrentModificationException` (CERT MSC06-J, DCL02-J).
   Use `iterator.remove()` or `removeIf`.
2. `list.remove(int)` vs `list.remove(Object)` with `List<Integer>`.
3. `Set.of(a, a)` and `Map.of(k, v1, k, v2)` throw `IllegalArgumentException` on duplicates; `List.of(null)` throws NPE.
4. `contains` with the wrong type compiles (`Object` parameter) and silently returns false (CERT EXP04-J).
5. Mutable keys in hash- or tree-based maps (CERT MET11-J).
6. `ConcurrentHashMap` check-then-act (`if (!map.containsKey(k)) map.put(k, v)`) is a race; use `putIfAbsent`/`computeIfAbsent`
   (CERT VNA03-J).
7. `Collections.synchronizedList` still needs manual locking while iterating.
8. Returning an internal collection from a getter exposes your representation (CWE-495, CERT OBJ05-J); return a copy or an
   unmodifiable view.
