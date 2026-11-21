package dsa.graph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Weighted graph on vertices 0..V-1, stored as adjacency lists. Directed or undirected, fixed at construction.
 *
 * <h2>Why adjacency lists</h2>
 * <pre>
 *                      adjacency list     adjacency matrix    edge list
 * space                O(V + E)           O(V²)               O(E)
 * neighbours of v      O(deg v)           O(V)                O(E)
 * is (u, v) an edge?   O(deg u)           O(1)                O(E)
 * add edge             O(1)               O(1)                O(1)
 * </pre>
 * Most real graphs are sparse (E ≪ V²: road maps, social graphs, dependency graphs), and almost every algorithm
 * iterates over neighbours, so lists win. Use a matrix for dense graphs or when O(1) edge tests dominate
 * (Floyd–Warshall). Use an edge list when you mainly sort edges (Kruskal).
 *
 * <h2>Undirected edges</h2>
 * Stored twice (u→v and v→u) so neighbour iteration is uniform; {@link #edgeCount()} still reports each once.
 */
public final class Graph {

    /** Immutable edge. A record gives equals/hashCode/toString for free and cannot be changed after creation. */
    public record Edge(int from, int to, double weight) {
        public Edge {
            if (Double.isNaN(weight) || Double.isInfinite(weight)) {
                throw new IllegalArgumentException("weight must be finite"); // NaN breaks every comparison
            }
        }

        public int other(int v) {
            if (v == from) {
                return to;
            }
            if (v == to) {
                return from;
            }
            throw new IllegalArgumentException("vertex " + v + " is not on this edge");
        }
    }

    private final int vertexCount;
    private final boolean directed;
    private final List<List<Edge>> adj;
    private final List<Edge> edges = new ArrayList<>();

    public Graph(int vertexCount, boolean directed) {
        if (vertexCount < 0) {
            throw new IllegalArgumentException("vertex count must be non-negative");
        }
        this.vertexCount = vertexCount;
        this.directed = directed;
        this.adj = new ArrayList<>(vertexCount);
        for (int v = 0; v < vertexCount; v++) {
            adj.add(new ArrayList<>());
        }
    }

    public void addEdge(int from, int to, double weight) {
        validate(from);
        validate(to);
        Edge e = new Edge(from, to, weight);
        adj.get(from).add(e);
        if (!directed && from != to) {
            adj.get(to).add(new Edge(to, from, weight));
        }
        edges.add(e);
    }

    public void addEdge(int from, int to) { addEdge(from, to, 1.0); }

    /** Read-only view: callers cannot corrupt the graph through it (no representation exposure, CWE-495). */
    public List<Edge> neighbors(int v) {
        validate(v);
        return Collections.unmodifiableList(adj.get(v));
    }

    public List<Edge> edges() { return Collections.unmodifiableList(edges); }

    public int vertexCount() { return vertexCount; }

    public int edgeCount() { return edges.size(); }

    public boolean isDirected() { return directed; }

    void validate(int v) {
        if (v < 0 || v >= vertexCount) {
            throw new IndexOutOfBoundsException("vertex " + v + " not in [0, " + vertexCount + ")");
        }
    }
}
