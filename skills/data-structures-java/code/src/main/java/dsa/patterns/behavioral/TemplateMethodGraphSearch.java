package dsa.patterns.behavioral;

import dsa.graph.Graph;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Template Method (GoF p. 325): define the skeleton of an algorithm in a base class and let subclasses fill in steps.
 *
 * <p>Example: generic graph search. The skeleton — take a vertex from the frontier, skip it if seen, visit it,
 * add its neighbours — is identical for BFS and DFS. Only the frontier's discipline differs:
 * FIFO gives breadth-first order, LIFO gives depth-first order. The template method {@link #search} is {@code final}
 * so subclasses cannot break the skeleton; they implement the "primitive operations" {@link #add} and {@link #take}.
 *
 * <p>JDK example: {@code java.util.AbstractList} implements most of {@code List} in terms of {@code get} and
 * {@code size}, which subclasses provide.
 *
 * <p>Template Method (inheritance, fixed at compile time) vs Strategy (composition, swappable at run time): when the
 * varying part is a single step, passing a strategy object is often simpler. Here, passing a Deque would also work.
 */
public abstract class TemplateMethodGraphSearch {

    /** The template method. */
    public final List<Integer> search(Graph g, int source) {
        boolean[] seen = new boolean[g.vertexCount()];
        List<Integer> order = new ArrayList<>();
        add(source);
        while (!isEmpty()) {
            int v = take();
            if (seen[v]) {
                continue;
            }
            seen[v] = true;
            order.add(v);
            for (Graph.Edge e : g.neighbors(v)) {
                if (!seen[e.to()]) {
                    add(e.to());
                }
            }
        }
        return order;
    }

    protected abstract void add(int v);

    protected abstract int take();

    protected abstract boolean isEmpty();

    public static final class BreadthFirst extends TemplateMethodGraphSearch {
        private final Deque<Integer> queue = new ArrayDeque<>();

        @Override
        protected void add(int v) { queue.offerLast(v); }

        @Override
        protected int take() { return queue.pollFirst(); }

        @Override
        protected boolean isEmpty() { return queue.isEmpty(); }
    }

    public static final class DepthFirst extends TemplateMethodGraphSearch {
        private final Deque<Integer> stack = new ArrayDeque<>();

        @Override
        protected void add(int v) { stack.push(v); }

        @Override
        protected int take() { return stack.pop(); }

        @Override
        protected boolean isEmpty() { return stack.isEmpty(); }
    }
}
