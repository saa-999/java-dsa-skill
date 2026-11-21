# Search trees: BST, AVL, Red-Black, Splay, Treap

Code: `code/src/main/java/dsa/tree/BinarySearchTree.java`, `AVLTree.java`, `RedBlackTree.java`;
interface `dsa/adt/OrderedSymbolTable.java`.
Sources: CLRS ch. 12–13; Sedgewick & Wayne §3.2–3.3; Knuth TAOCP vol. 3 §6.2.2–6.2.3; Adelson-Velsky & Landis (1962);
Guibas & Sedgewick, "A dichromatic framework for balanced trees" (1978); Sedgewick, "Left-leaning Red-Black Trees" (2008);
Sleator & Tarjan, "Self-adjusting binary search trees" (1985); Seidel & Aragon, "Randomized search trees" (1996).

## 1. The BST property and why it is powerful

For every node, keys in the left subtree are smaller and keys in the right subtree are larger. Each comparison
discards a whole subtree, so the cost of search is the depth of the key. An inorder traversal yields the keys sorted.

What an ordered structure can do that a hash table cannot: min, max, floor, ceiling, rank, select, range queries and
sorted iteration — all in O(log n) (+ output size) when balanced.

## 2. Plain BST — fast on average, terrible on sorted input

| Operation | Average (random order) | Worst (sorted order) |
|---|---|---|
| get / put / remove | O(log n), ≈ 1.39 log₂ n compares | O(n) |
| min / max / floor / ceiling | O(log n) | O(n) |
| sorted iteration | O(n) | O(n) |

Inserting 1, 2, …, n builds a path of height n − 1 (`TreeTests.degenerateInput` measures exactly n − 1).
Real data is often sorted (IDs, timestamps), and attackers can send sorted keys on purpose. A plain BST is a teaching tool
and a building block, not a production map. Because its height can be n, `BinarySearchTree.java` is written iteratively.

**Deletion (Hibbard):** 0 children → remove; 1 child → splice the child up; 2 children → copy the successor (minimum of
the right subtree) into the node and delete the successor, which has no left child. Repeated Hibbard deletions slowly
unbalance a random BST (height drifts toward √n), another reason to use a balanced tree.

## 3. AVL tree — strict balance

Rule: at every node, |height(left) − height(right)| ≤ 1. Store the height in each node.
Height bound: h < 1.4405 log₂(n+2) − 0.3277, from the minimum-node recurrence N(h) = N(h−1) + N(h−2) + 1 (Fibonacci-like).

After insert or delete, walk up and fix the first node whose balance factor is ±2:

| Case | Shape | Fix |
|---|---|---|
| Left-Left | bf(node) = +2, bf(left) ≥ 0 | rotate right at node |
| Right-Right | bf(node) = −2, bf(right) ≤ 0 | rotate left at node |
| Left-Right | bf(node) = +2, bf(left) < 0 | rotate left at left child, then right at node |
| Right-Left | bf(node) = −2, bf(right) > 0 | rotate right at right child, then left at node |

A rotation changes three links, preserves the inorder sequence, and costs O(1). Insertion needs at most one (single or
double) rotation; deletion may need O(log n) rotations along the path. All operations O(log n) worst case.

## 4. Red-black tree — looser balance, cheaper updates

Classic rules (CLRS): every node red or black; root black; null leaves black; a red node has black children; every path
from a node to its null leaves has the same number of black nodes. ⇒ h ≤ 2 log₂(n+1).

**Left-leaning red-black (LLRB, implemented here)** is a 1-1 encoding of a 2-3 tree: a 3-node is two nodes joined by a red
left link. Three local fixes are applied bottom-up after each recursive insert:
1. right child red, left black → rotate left;
2. left child and left-left grandchild red → rotate right;
3. both children red → flip colors (splits a temporary 4-node and passes red up — exactly a 2-3 tree split).

Deletion works top-down: on the way down, make sure the current node is not a 2-node (`moveRedLeft`, `moveRedRight`),
so the key can be removed at the bottom without breaking black balance; `fixUp` restores the rules on the way up.
`checkInvariants` verifies order, no right-leaning reds, no two reds in a row, perfect black balance and a black root.

`java.util.TreeMap`/`TreeSet` use the classic CLRS red-black tree (more cases, at most 2 rotations per insert and 3 per
delete). Same O(log n) guarantees.

## 5. AVL vs red-black vs others

| | AVL | Red-black | Splay | Treap | Skip list |
|---|---|---|---|---|---|
| Height | ≤ 1.44 log₂ n | ≤ 2 log₂ n | unbounded (amortized O(log n)) | expected O(log n) | expected O(log n) levels |
| Guarantee | worst case | worst case | amortized | expected | expected |
| Rotations per update | insert ≤ 2, delete O(log n) | insert ≤ 2, delete ≤ 3 (CLRS) | many (on every access) | expected O(1) | none |
| Best for | read-heavy lookups | general-purpose, write-heavy (TreeMap, Linux kernel) | repeated access to the same keys (caches) | simple code, split/merge | concurrency |
| Extra per node | height (int) | color (1 bit) | none | random priority | level links |

- **Splay tree:** every access moves the key to the root by rotations ("splaying"). No balance info, amortized O(log n),
  and recently used keys are near the top. Bad for real-time systems (one access can be O(n)) and for concurrent reads
  (reads mutate the tree).
- **Treap:** BST by key + heap by a random priority. The shape equals a random BST, so height is O(log n) expected for
  every input order; split and merge are elegant (implicit treaps give O(log n) sequence operations). Priorities must be
  random and secret from attackers.
- **Order-statistic tree:** add a subtree-size field to any balanced BST to get rank and select in O(log n).

## 6. Engineering decisions in this skill's code

- Interfaces: `OrderedSymbolTable` extends `SymbolTable`; hash tables implement only the smaller one (Interface Segregation).
- Bound `K extends Comparable<? super K>` accepts keys whose `compareTo` is inherited.
- Null keys and values rejected: a null key cannot be compared; null values would make `get` ambiguous.
- Balanced trees use recursion (height ≤ ~45 for 10⁹ keys); the unbalanced BST is fully iterative.
- Invariant checks compare each node against min/max *bounds* passed down, not just its parent.
- Tests compare thousands of random operations against `java.util.TreeMap` and check height bounds on sorted input.

## 7. Traps

1. A `compareTo` inconsistent with `equals`, or not a total order (CERT MET10-J): the tree silently loses or duplicates keys.
   Comparing with subtraction (`return a - b;`) overflows for large values; use `Integer.compare`.
2. Mutating a key after insertion (CERT MET11-J).
3. Recursion on an unbalanced tree (CWE-674).
4. Forgetting to update heights/colors after a rotation, or updating the parent before the child.
5. Floating-point keys: `NaN` breaks ordering (CERT NUM07-J); `-0.0` vs `0.0` compare differently with `Double.compare`.

## 8. Critique questions

1. Is the tree balanced? If not, can the input be sorted or attacker-controlled?
2. Is `compareTo`/`Comparator` a consistent total order?
3. After each rotation, are cached fields (height, size, color) updated bottom-up?
4. Is there an invariant checker, and do tests run it after random operations?
5. Would `TreeMap` do the job? Hand-written trees need a reason.
