# Disjoint sets (Union-Find)

Code: `code/src/main/java/dsa/graph/DisjointSet.java`; used by `GraphAlgorithms.kruskalMST` and `countComponents`.
Sources: CLRS ch. 19 (4th ed.; ch. 21 in 3rd ed.); Tarjan, "Efficiency of a good but not linear set union algorithm", JACM 1975;
Tarjan & van Leeuwen, "Worst-case analysis of set union algorithms", JACM 1984; Sedgewick & Wayne §1.5.

## 1. Problem

Maintain a partition of n elements into disjoint sets under two operations:
`union(a, b)` — merge the sets of a and b; `find(x)` — return a representative of x's set (so `connected(a, b)` is
`find(a) == find(b)`).

## 2. Representation

A forest in an `int[] parent`: each set is a tree, its root is the representative, roots point to themselves.

## 3. From slow to almost constant

| Version | find | union | Why |
|---|---|---|---|
| Quick-find (array of set ids) | O(1) | O(n) | relabel a whole set on union |
| Quick-union (forest, no heuristics) | O(n) | O(n) | trees can become paths |
| Union by rank (or size) | O(log n) | O(log n) | attach the shorter tree under the taller; height ≤ log₂ n |
| + path compression / halving | O(α(n)) amortized | O(α(n)) amortized | finds flatten the trees |

α(n) is the inverse Ackermann function: α(n) ≤ 4 for every n below a number with more digits than atoms in the universe.
**Rank** is an upper bound on height (exact without compression). `DisjointSet` stores ranks as bytes because a rank
never exceeds log₂ n < 32.

**Path halving** (used here): on the way up, point each visited node at its grandparent: `parent[x] = parent[parent[x]]`.
It is iterative (no recursion depth problem) and achieves the same bound as full path compression.

## 4. Uses

Kruskal's MST (an edge is skipped exactly when `union` returns false — it would close a cycle); connected components
under edge insertions; cycle detection in undirected graphs; image segmentation and percolation; merging accounts that
share an identifier; equivalence of variables in type inference (unification); offline LCA (Tarjan).

## 5. Limitations

No efficient split or delete (use link-cut trees or rebuild). Elements must be mapped to 0..n−1; for arbitrary objects,
keep a `HashMap<T, Integer>` at the boundary. Not thread-safe as written.

## 6. Critique questions

1. Are both heuristics present (union by rank/size AND compression)? Either alone leaves O(log n) or worse.
2. Is `find` iterative?
3. Are element indices validated?
4. Is the number of components tracked (decrement only when a union actually merges)?
