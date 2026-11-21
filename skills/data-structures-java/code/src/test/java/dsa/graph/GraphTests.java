package dsa.graph;

import dsa.tests.Check;

import java.util.List;

/** Graph and Union-Find tests. */
public final class GraphTests {

    private GraphTests() { }

    public static void run() {
        bfsAndDfs();
        topological();
        dijkstra();
        mst();
        unionFind();
    }

    private static void bfsAndDfs() {
        Graph g = new Graph(6, false);
        g.addEdge(0, 1);
        g.addEdge(0, 2);
        g.addEdge(1, 3);
        g.addEdge(2, 3);
        g.addEdge(3, 4);
        int[] dist = GraphAlgorithms.bfsDistances(g, 0);
        Check.assertEquals(3, dist[4], "BFS distance 0->4");
        Check.assertEquals(-1, dist[5], "vertex 5 unreachable");
        Check.assertEquals(List.of(0, 1, 3, 2, 4), GraphAlgorithms.dfsOrder(g, 0), "DFS preorder");
        Check.assertEquals(2, GraphAlgorithms.countComponents(g), "two components");
        Check.assertThrows(IndexOutOfBoundsException.class, () -> g.addEdge(0, 6), "vertex range checked");
        Check.assertThrows(UnsupportedOperationException.class,
                () -> g.neighbors(0).clear(), "neighbors view is read-only");

        Graph path = new Graph(300_000, true);
        for (int v = 0; v + 1 < path.vertexCount(); v++) {
            path.addEdge(v, v + 1);
        }
        Check.assertEquals(300_000, GraphAlgorithms.dfsOrder(path, 0).size(), "iterative DFS on a 300k path");
    }

    private static void topological() {
        Graph dag = new Graph(4, true);
        dag.addEdge(0, 1);
        dag.addEdge(0, 2);
        dag.addEdge(1, 3);
        dag.addEdge(2, 3);
        List<Integer> order = GraphAlgorithms.topologicalOrder(dag);
        Check.assertTrue(order.indexOf(0) < order.indexOf(3) && order.indexOf(1) < order.indexOf(3),
                "edges point forward in topological order");
        Check.assertFalse(GraphAlgorithms.hasDirectedCycle(dag), "DAG has no cycle");
        dag.addEdge(3, 0);
        Check.assertTrue(GraphAlgorithms.hasDirectedCycle(dag), "cycle detected");
        Check.assertThrows(IllegalArgumentException.class, () -> GraphAlgorithms.topologicalOrder(dag),
                "topological sort refuses cyclic graphs");
    }

    private static void dijkstra() {
        Graph g = new Graph(5, true);
        g.addEdge(0, 1, 4);
        g.addEdge(0, 2, 1);
        g.addEdge(2, 1, 2);
        g.addEdge(1, 3, 1);
        g.addEdge(2, 3, 5);
        GraphAlgorithms.ShortestPaths sp = GraphAlgorithms.dijkstra(g, 0);
        Check.assertNear(4.0, sp.dist()[3], 1e-9, "shortest 0->3 is 0-2-1-3 = 4");
        Check.assertEquals(List.of(0, 2, 1, 3), sp.pathTo(3), "path reconstruction");
        Check.assertTrue(sp.pathTo(4).isEmpty(), "unreachable vertex has no path");
        Graph neg = new Graph(2, true);
        neg.addEdge(0, 1, -1);
        Check.assertThrows(IllegalArgumentException.class, () -> GraphAlgorithms.dijkstra(neg, 0),
                "negative weights rejected");
        Check.assertThrows(IllegalArgumentException.class, () -> neg.addEdge(0, 1, Double.NaN), "NaN weight rejected");
    }

    private static void mst() {
        Graph g = new Graph(4, false);
        g.addEdge(0, 1, 1);
        g.addEdge(1, 2, 2);
        g.addEdge(2, 3, 1);
        g.addEdge(0, 3, 3);
        g.addEdge(0, 2, 4);
        double k = GraphAlgorithms.kruskalMST(g).stream().mapToDouble(Graph.Edge::weight).sum();
        double p = GraphAlgorithms.primMST(g).stream().mapToDouble(Graph.Edge::weight).sum();
        Check.assertNear(4.0, k, 1e-9, "Kruskal MST weight");
        Check.assertNear(k, p, 1e-9, "Prim and Kruskal agree");
        Check.assertEquals(3, GraphAlgorithms.kruskalMST(g).size(), "MST has V-1 edges");
    }

    private static void unionFind() {
        DisjointSet uf = new DisjointSet(10);
        Check.assertTrue(uf.union(1, 2), "union 1-2");
        Check.assertTrue(uf.union(2, 3), "union 2-3");
        Check.assertFalse(uf.union(1, 3), "1 and 3 already connected");
        Check.assertTrue(uf.connected(1, 3), "connected");
        Check.assertEquals(8, uf.count(), "8 sets left");
        Check.assertThrows(IndexOutOfBoundsException.class, () -> uf.find(10), "range checked");
    }
}
