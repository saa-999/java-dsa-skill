# Linked lists (singly, doubly, circular) and skip lists

Code: `code/src/main/java/dsa/linear/SinglyLinkedList.java`, `DoublyLinkedList.java`, `SkipList.java`.
Sources: CLRS ch. 10; Sedgewick & Wayne §1.3; Goodrich et al. ch. 3, 7; Pugh, "Skip Lists: A Probabilistic Alternative to
Balanced Trees", CACM 1990; Floyd's cycle-finding (Knuth TAOCP vol. 2 §3.1 ex. 6).

## 1. Idea

Each element lives in its own node object that points to the next (and, in a doubly linked list, the previous) node.
Nodes can be anywhere in memory, so the list can grow one node at a time and be spliced by changing a few pointers.

## 2. Operations

| Operation | Singly (head + tail) | Doubly (sentinels) | Dynamic array, for comparison |
|---|---|---|---|
| add / remove first | O(1) | O(1) | O(n) |
| add last | O(1) with tail pointer | O(1) | O(1) amortized |
| remove last | **O(n)** (no back pointer) | O(1) | O(1) |
| get(i) | O(i) | O(min(i, n−i)) | O(1) |
| insert/remove at a node you hold | O(1) after the node; before it needs the predecessor | O(1) | O(n) |
| search | O(n) | O(n) | O(n), much faster constant |
| extra space per element | 1 reference + object header | 2 references + header | none |

## 3. Strengths

- O(1) insertion and deletion at a position you already hold (via an iterator or a stored node reference).
- No resizing, so every operation has a predictable worst case.
- Splicing and concatenation in O(1) (move whole chains).
- Nodes never move, so references to them stay valid — useful for LRU caches (`../structures/hash-tables.md` §6).

## 4. Weaknesses

- No random access: `get(i)` walks.
- Poor cache locality and high memory use: each element is a separate object
  (`LinkedList<Integer>` ≈ 40 bytes per element vs 4 for `int[]`).
- More code paths, more pointer bugs (lost nodes, cycles, dangling tail).
- In Java, `LinkedList` is rarely the best choice; the JDK docs recommend `ArrayDeque` for stacks and queues.

## 5. Design details that prevent bugs

- **Tail pointer** in the singly list: makes `addLast` O(1). Every removal must keep it correct; the most common bug is
  leaving `tail` pointing at a removed node when the list becomes empty (`removeFirst` in `SinglyLinkedList`).
- **Sentinels** (dummy header/trailer) in the doubly list: every real node always has neighbours, so insert and unlink
  are the same four pointer writes everywhere (`linkAfter`, `unlink`). No special cases for empty/first/last.
- **Clear removed nodes** (`item = null`, links = null): helps the GC and makes accidental use of a stale node fail fast.
- **Fail-fast iterators** with a `modCount` (CERT MSC06-J): structural changes outside the iterator throw
  `ConcurrentModificationException` instead of silently skipping or repeating elements.
- **Walk from the nearer end** in the doubly list (`node(int)`): halves the cost of indexed access.

## 6. Classic linked-list techniques (in `SinglyLinkedList.java`)

| Problem | Technique | Method | Cost |
|---|---|---|---|
| Reverse in place | three pointers prev / cur / next | `reverse` | O(n), O(1) space |
| Middle element | slow and fast pointers | `middle` | one pass |
| k-th from end | two pointers k apart | `kthFromEnd` | one pass |
| Detect a cycle | Floyd's tortoise and hare | `hasCycle` | O(n), O(1) space |
| Find where the cycle starts | restart one pointer from head after meeting | `cycleStart` | O(n) |

Why Floyd works: once both pointers are inside the cycle, the fast one gains exactly one node per step, so the gap
shrinks to zero within one lap. For the start: if μ is the length before the cycle and λ the cycle length, the
meeting point is μ (mod λ) steps before the cycle start, so walking μ steps from both the head and the meeting point
lands both pointers on the start.

## 7. Circular lists

The last node points back to the first. One pointer (to the tail) gives O(1) access to both ends (`tail.next` is the head).
Used for round-robin scheduling and the Josephus problem. Every loop needs an explicit stop condition
(stop when you return to the start), or it never ends (CWE-835).

## 8. Skip lists — a linked list with express lanes

Level 0 is a sorted linked list of all keys; each node is promoted to the next level with probability ½.
Search: start at the top level, go right while the next key is smaller, drop down. Expected ≈ 2 steps per level and
≈ log₂ n levels ⇒ **O(log n) expected** for search, insert, delete, plus ordered queries (floor, ceiling) for free.

| | Skip list | Balanced BST (AVL / red-black) |
|---|---|---|
| Guarantee | expected O(log n) | worst-case O(log n) |
| Code size | small, no rotations | larger |
| Concurrency | natural lock-free designs (`ConcurrentSkipListMap`) | hard |
| Memory | ≈ 2n pointers expected | 2n pointers + balance info |

Implementation notes (`SkipList.java`): a head sentinel with `MAX_LEVEL` = 32 links; `findPredecessors` records the last
node before the key on each level — exactly the nodes whose links change; empty top levels are dropped after removal;
the random source is injectable for reproducible tests and must never be derivable from key values (an attacker who
controls levels controls the shape).

## 9. When to use / not use

Use a linked structure when you need O(1) splicing at positions you already hold, stable node identity, or predictable
per-operation cost; or as a building block inside another structure (hash chains, LRU lists, adjacency lists).
Do not use `LinkedList` as a general-purpose list or as a queue in Java: `ArrayList` and `ArrayDeque` are faster and smaller.

## 10. Critique questions

1. Does every removal keep head, tail and size consistent in all cases (first, last, only element)?
2. Are pointer writes ordered so no node is lost (save `next` before overwriting)?
3. Can any loop run forever on a malformed or cyclic chain?
4. Is `get(i)` used inside a loop (O(n²))? Use an iterator instead.
5. Are removed nodes cleared, and do iterators fail fast?
