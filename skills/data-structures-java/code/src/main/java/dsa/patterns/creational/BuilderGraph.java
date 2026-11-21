package dsa.patterns.creational;

import dsa.graph.Graph;

import java.util.ArrayList;
import java.util.List;

/**
 * Builder (GoF p. 97): separate the step-by-step construction of a complex object from its representation.
 *
 * <p>Example: building a {@link Graph} edge by edge with all validation in one place, and producing the object only
 * when it is complete. A fluent builder also documents itself at the call site:
 * <pre>
 * Graph g = BuilderGraph.vertices(4).undirected().edge(0, 1, 2.5).edge(1, 2).build();
 * </pre>
 * Benefits: no telescoping constructors, required vs optional parts are explicit, the product can be immutable,
 * and cross-field validation ("an edge refers to a vertex that exists") happens once in {@code build()}.
 *
 * <p>This is the Effective Java (item 2) flavour of the pattern. The GoF original also lets one "director" drive
 * different builders to produce different representations from the same steps.
 */
public final class BuilderGraph {

    private final int vertexCount;
    private boolean directed = true;
    private final List<double[]> edges = new ArrayList<>(); // {from, to, weight}; kept until build()
    private int maxEdges = 1_000_000;                         // guard against unbounded input (CWE-770)

    private BuilderGraph(int vertexCount) {
        if (vertexCount < 0) {
            throw new IllegalArgumentException("vertex count must be non-negative");
        }
        this.vertexCount = vertexCount;
    }

    /** Required parameter goes into the entry point. */
    public static BuilderGraph vertices(int count) {
        return new BuilderGraph(count);
    }

    public BuilderGraph undirected() {
        this.directed = false;
        return this;
    }

    public BuilderGraph maxEdges(int limit) {
        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be positive");
        }
        this.maxEdges = limit;
        return this;
    }

    public BuilderGraph edge(int from, int to, double weight) {
        if (edges.size() >= maxEdges) {
            throw new IllegalStateException("too many edges (limit " + maxEdges + ")");
        }
        edges.add(new double[] {from, to, weight});
        return this;
    }

    public BuilderGraph edge(int from, int to) {
        return edge(from, to, 1.0);
    }

    /** Validates everything, then creates the product. The builder can be discarded afterwards. */
    public Graph build() {
        Graph g = new Graph(vertexCount, directed);
        for (double[] e : edges) {
            g.addEdge((int) e[0], (int) e[1], e[2]); // Graph re-validates ranges and finiteness
        }
        return g;
    }
}
