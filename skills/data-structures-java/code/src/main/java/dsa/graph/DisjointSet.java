package dsa.graph;

/**
 * Disjoint-set union (Union-Find) over the elements 0..n-1.
 *
 * <h2>Representation</h2>
 * A forest stored in {@code parent[]}: each set is a tree, and the root is the set's representative.
 * {@code find(x)} walks to the root; {@code union(a, b)} hangs one root under the other.
 *
 * <h2>Two heuristics, both needed</h2>
 * <ul>
 *   <li><b>Union by rank:</b> attach the shorter tree under the taller one, so heights stay O(log n).</li>
 *   <li><b>Path compression</b> (here: path halving, the iterative variant): while walking up, point nodes at their
 *       grandparent, flattening the tree for future finds.</li>
 * </ul>
 * Together: m operations cost O(m · α(n)), where α is the inverse Ackermann function — at most 4 for any
 * realistic n (Tarjan, 1975). In practice, constant time.
 *
 * <h2>Uses</h2>
 * Kruskal's minimum spanning tree, connected components when edges only get added, cycle detection in undirected
 * graphs, grouping equivalent items (e.g. accounts sharing an email), percolation.
 * Limitation: no efficient "split" or "delete".
 */
public final class DisjointSet {

    private final int[] parent;
    private final byte[] rank; // rank ≤ log₂ n < 32, so a byte is enough and saves memory
    private int count;

    public DisjointSet(int n) {
        if (n < 0) {
            throw new IllegalArgumentException("n must be non-negative");
        }
        parent = new int[n];
        rank = new byte[n];
        for (int i = 0; i < n; i++) {
            parent[i] = i; // every element starts as its own set
        }
        count = n;
    }

    /** Representative of x's set, with path halving. Iterative: no recursion depth risk. */
    public int find(int x) {
        validate(x);
        while (parent[x] != x) {
            parent[x] = parent[parent[x]];
            x = parent[x];
        }
        return x;
    }

    /** Merges the sets containing a and b. @return false if they were already in the same set */
    public boolean union(int a, int b) {
        int ra = find(a);
        int rb = find(b);
        if (ra == rb) {
            return false; // in Kruskal this is exactly "adding this edge would create a cycle"
        }
        if (rank[ra] < rank[rb]) {
            parent[ra] = rb;
        } else if (rank[ra] > rank[rb]) {
            parent[rb] = ra;
        } else {
            parent[rb] = ra;
            rank[ra]++;
        }
        count--;
        return true;
    }

    public boolean connected(int a, int b) { return find(a) == find(b); }

    /** Number of disjoint sets. */
    public int count() { return count; }

    private void validate(int x) {
        if (x < 0 || x >= parent.length) {
            throw new IndexOutOfBoundsException("element " + x + " not in [0, " + parent.length + ")");
        }
    }
}
