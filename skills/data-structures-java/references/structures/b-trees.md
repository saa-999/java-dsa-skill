# B-trees and B+ trees

Code: `code/src/main/java/dsa/tree/BTree.java` (search + insert; deletion described below).
Sources: CLRS ch. 18; Bayer & McCreight, "Organization and maintenance of large ordered indexes", Acta Informatica 1972;
Comer, "The Ubiquitous B-Tree", ACM Computing Surveys 1979; PostgreSQL and SQLite documentation on B-tree indexes.

## 1. Why they exist

On disk or SSD, the cost that matters is the number of **blocks** read, not comparisons. A binary tree with 10⁹ keys
has height ≈ 30: thirty random block reads per lookup. A B-tree packs hundreds of keys into one node sized to a block,
so the same 10⁹ keys fit in height 3–4. The idea also pays off in RAM because one node is one contiguous array
(few cache misses), which is why some in-memory ordered maps use B-tree layouts too.

## 2. Rules (minimum degree t ≥ 2)

1. Every node except the root has between t − 1 and 2t − 1 keys; the root has 1 to 2t − 1 (or 0 if the tree is empty).
2. Keys inside a node are sorted. An internal node with k keys has k + 1 children; child i holds keys between key[i−1] and key[i].
3. All leaves are at the same depth.

Height bound: h ≤ log_t((n+1)/2). With t = 2 the tree is a 2-3-4 tree (the structure red-black trees encode).

## 3. Operations

| Operation | Node reads (disk) | CPU |
|---|---|---|
| search | O(log_t n) | O(t log_t n) linear scan per node, or O(log n) with binary search inside nodes |
| insert | O(log_t n) | O(t log_t n) |
| delete | O(log_t n) | O(t log_t n) |
| range scan of k keys | O(log_t n + k/t) | — |

## 4. Insertion — split on the way down

A full node (2t − 1 keys) is split into two nodes of t − 1 keys and its middle key moves up into the parent.
Splitting *proactively* — every full child is split before the search descends into it — guarantees the parent always
has room, so a single top-down pass suffices (`BTree.insertNonFull`, `splitChild`). The tree grows only when the root
itself is full: a new root is created above it. That is why all leaves stay at the same depth.

## 5. Deletion — merge or borrow on the way down (CLRS §18.3)

Before descending into a child that has only t − 1 keys, make it have t:
- **Borrow** (rotate) a key through the parent from a sibling with ≥ t keys, or
- **Merge** the child with a sibling and pull the separating key down from the parent.
If the key is in an internal node, replace it with its predecessor or successor from a child that has ≥ t keys, or merge.
If the root ends up with no keys, its only child becomes the new root (the tree shrinks from the top).
Not implemented in `BTree.java` to keep the file focused; the description above is the algorithm to implement.

## 6. B+ tree — what databases actually use

| | B-tree | B+ tree |
|---|---|---|
| Where values live | in every node | only in leaves; internal nodes hold separator keys only |
| Fan-out | lower (values take space) | higher, so shallower |
| Range scans | in-order traversal across levels | leaves are linked in a list: find the start, then read sideways |
| Duplicated keys | no | separators repeat leaf keys |

Relational database indexes (PostgreSQL, MySQL InnoDB, SQLite) and many file systems (NTFS, Btrfs, ext4 directory
indexes via HTree, a related structure) use B+ trees or close variants. An index on a column is a B+ tree from column
value to row location; this is why `WHERE price BETWEEN 10 AND 20` is fast with an index and why an index on a
low-cardinality column helps little.

## 7. Strengths and weaknesses

Strengths: minimal I/O, shallow height, excellent range scans (B+), predictable worst case, cache friendly.
Weaknesses: complex code (splits, merges, borrowing); wasted space in half-empty nodes (nodes are 50–100 % full);
write amplification on disk (a small change rewrites a whole page). Write-heavy workloads often use LSM trees instead
(log-structured merge trees, with Bloom filters to skip files — see `hash-tables.md` §7).

## 8. Critique questions

1. Does every split leave both halves with exactly t − 1 keys and move the middle key up?
2. Are child pointers shifted together with keys?
3. Are moved-out slots cleared (no stale references in fixed-size node arrays)?
4. Do tests check equal leaf depth, per-node key counts and ordering across child boundaries?
5. For on-disk use: is a node exactly one page, and are pages written atomically (or through a write-ahead log)?
