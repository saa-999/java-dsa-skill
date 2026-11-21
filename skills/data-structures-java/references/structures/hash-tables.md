# Hash tables, LRU caches, Bloom filters

Code: `code/src/main/java/dsa/hash/ChainingHashMap.java`, `LinearProbingHashMap.java`, `LRUCache.java`, `BloomFilter.java`.
Sources: CLRS ch. 11; Knuth TAOCP vol. 3 §6.4; Sedgewick & Wayne §3.4; JDK `HashMap` source (treeification, `hash()`);
Bloch *Effective Java* items 10–11; Crosby & Wallach, "Denial of Service via Algorithmic Complexity Attacks", USENIX Security 2003;
Bloom, CACM 1970; Kirsch & Mitzenmacher, "Less Hashing, Same Performance", 2006.

## 1. Idea

Turn a key into an array index with a hash function, then go straight to that slot. When different keys land on the
same slot (a collision), resolve it by chaining or by probing.

Three steps in Java: `key.hashCode()` → mix the bits (`spread`) → `index = h & (capacity − 1)` (capacity a power of two).
Never `Math.abs(h) % m`: `Math.abs(Integer.MIN_VALUE)` is still negative.

## 2. Operations

| Operation | Expected | Worst | Condition |
|---|---|---|---|
| get / put / remove | O(1) | O(n) | load factor bounded, decent hash, no adversary |
| resize (rehash all) | O(n) for that call | — | O(1) amortized per insert |
| iterate all | O(n + m) | — | m = number of slots |
| min / max / floor / sorted order | O(n) | — | hash tables have no order; use a tree |

The math (load factor α = n/m): chaining Θ(1 + α); linear probing ≈ ½(1 + 1/(1−α)²) probes per miss.
At α = ½ that is 2.5 probes; at α = 0.9, 50.5. Full table in `../foundations/math-toolkit.md` §6.

## 3. Collision strategies

| Strategy | How | Strengths | Weaknesses |
|---|---|---|---|
| Separate chaining (`ChainingHashMap`, `java.util.HashMap`) | each slot holds a list | simple deletes, degrades gently, α can exceed 1 | node per entry, pointer chasing |
| Linear probing (`LinearProbingHashMap`) | try i, i+1, i+2 … | fastest in practice, compact, cache friendly | primary clustering; keep α ≤ ½; deletes need care |
| Quadratic probing | try i + 1², i + 2² … | less clustering | may fail to find a free slot unless m and α are chosen carefully |
| Double hashing | step size from a second hash | near-uniform probing | two hash computations, worse locality |
| Robin Hood hashing | on insert, steal the slot from a key that is closer to home | low variance of probe lengths | more complex |
| Cuckoo hashing | two tables, two hashes; kick the occupant to its other slot | O(1) worst-case lookup | inserts may cycle and need a rehash; α < ½ per table |

**Deletion with linear probing:** emptying a slot cuts off keys that probed past it. Either re-insert the rest of the
cluster (`LinearProbingHashMap.remove`) or leave a tombstone marker (cheap deletes, periodic rebuild).

## 4. The equals/hashCode contract (Bloch items 10–11, CERT MET08-J, MET09-J)

1. If `a.equals(b)` then `a.hashCode() == b.hashCode()`. Break it and `get` misses keys that are present.
2. `equals` must be reflexive, symmetric, transitive, consistent, and false for null.
3. A key's fields used by `equals/hashCode` must not change while the key is in a map (CERT MET11-J). Otherwise the key
   sits in the bucket of its old hash and becomes unreachable. Prefer immutable keys (`String`, records with immutable fields).
4. Records generate a correct pair automatically; for classes use `Objects.hash(...)` or the IDE generator.

## 5. Security: hash flooding (CWE-407, CWE-400)

When attackers choose the keys (HTTP parameters, JSON object keys, headers), they can send thousands of keys with the
same hash. Every insert then walks one chain: n inserts cost Θ(n²) — a single request can occupy a CPU for seconds.
For `String` this is easy: "Aa" and "BB" share a hashCode, so all 2ᵏ concatenations of them do too
(demonstrated in `HashTests.collidingKeys`).

Defenses, strongest first:
1. **Bounded worst case:** Java 8+ `HashMap` converts a bucket with ≥ 8 entries into a red-black tree once the table has
   ≥ 64 slots. For keys that implement `Comparable` (such as `String`) the tree can order colliding keys, which bounds
   each operation at O(log n) even under attack.
2. **Limit input size:** cap parameters per request, JSON keys per object, header count.
3. **Keyed hash functions** (SipHash with a secret per-process key) for string keys — what Python, Rust and Ruby use.
   A random seed mixed into a fixed `hashCode()` (as in `ChainingHashMap.spread`) hides bucket positions but cannot
   separate keys whose `hashCode()` values are identical.

Full entry: `../security/03-data-structure-attacks.md`.

## 6. LRU cache — combining two structures

Requirement: O(1) get and put with eviction of the least recently used entry.
Neither a hash map (no order) nor a linked list (no fast lookup) can do it alone. Together: the map stores
key → list node; the doubly linked list keeps recency order. Every access moves the node to the front; eviction removes
the node at the back. All operations O(1). (`LRUCache.java`; in production: `LinkedHashMap` with `accessOrder = true` and
`removeEldestEntry`.) An unbounded cache is a memory leak and a DoS lever (CERT MSC05-J, CWE-770); the bound is the point.

## 7. Bloom filter — set membership in a few bits per element

m bits, k hash functions. Add: set k bits. Query: all k bits set ⇒ "probably present"; any bit clear ⇒ "definitely absent".
- False-positive rate p ≈ (1 − e^(−kn/m))^k, best k = (m/n) ln 2, bits m = −n ln p / (ln 2)² ≈ 9.6 bits/element for p = 1 %.
- No false negatives, no deletion (counting Bloom filters allow it), no listing of elements.
- Uses: skip a disk lookup for keys that surely do not exist (LSM-tree databases such as Cassandra and RocksDB),
  "have I seen this URL?" in crawlers, weak-password lists.
- k hashes cheaply: g_i(x) = h₁(x) + i·h₂(x) mod m (Kirsch–Mitzenmacher), implemented in `BloomFilter.bitIndex`.
- If attackers choose the elements, use a keyed hash, or they can pollute the filter to raise false positives.

## 8. Strengths / weaknesses / when to use

Use a hash table for exact-match lookup, counting, deduplication, grouping, caching, and "have I seen it?" questions.
Do not use it when you need ordering or range queries (use a balanced tree or skip list), when keys are mutable,
or when worst-case latency must be guaranteed under adversarial input without the defenses above.

## 9. Java notes

- `HashMap` default capacity 16, load factor 0.75, doubles; `hash()` XORs the high 16 bits into the low 16.
- Pre-size when you know n: `new HashMap<>((int) (n / 0.75f) + 1)` or `HashMap.newHashMap(n)` (Java 19+).
- `HashMap` allows one null key and null values; `get` returning null is ambiguous — use `containsKey` or `getOrDefault`.
  This project's maps reject nulls to remove that ambiguity.
- `HashMap` is not thread-safe; concurrent writes can lose entries. Use `ConcurrentHashMap` (no null keys or values).
- Iteration order of `HashMap` is unspecified and can change between runs or JDK versions; use `LinkedHashMap` for
  insertion order and `TreeMap` for sorted order.

## 10. Critique questions

1. Do the key's `equals` and `hashCode` agree, and are key fields immutable?
2. Is the index computed so it can never be negative?
3. Is the load factor bounded, and is resizing amortized?
4. Can an attacker choose the keys? If yes, which defense from §5 applies?
5. Is a cache bounded?
6. Does the code rely on `HashMap` iteration order?
