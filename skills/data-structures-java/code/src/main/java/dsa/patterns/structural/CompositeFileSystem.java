package dsa.patterns.structural;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * Composite (GoF p. 163): compose objects into tree structures and let clients treat single objects and groups the same way.
 *
 * <p>Example: a file system. A {@link File} (leaf) and a {@link Folder} (composite) share the {@link Node} interface,
 * so {@code size()} works on either; a folder's size is the sum of its children's sizes. This is a general tree,
 * and {@code size()} is a postorder computation.
 *
 * <p>Engineering notes:
 * <ul>
 *   <li>{@link Folder#children()} returns an unmodifiable view: callers cannot bypass {@code add()}'s validation.</li>
 *   <li>{@code add()} refuses cycles (a folder inside itself): a cycle would make every recursive walk loop forever.</li>
 *   <li>{@link #totalSizeIterative(Node)} walks with an explicit stack, safe for arbitrarily deep trees.</li>
 * </ul>
 * The same idea is used by GUI toolkits (a panel contains components and is a component), XML/DOM trees, and the
 * expression trees in {@code dsa.patterns.behavioral}.
 */
public final class CompositeFileSystem {

    private CompositeFileSystem() { }

    /** Component: the common interface. */
    public interface Node {
        String name();

        long size();
    }

    /** Leaf. */
    public record File(String name, long size) implements Node {
        public File {
            Objects.requireNonNull(name, "name");
            if (size < 0) {
                throw new IllegalArgumentException("size must be non-negative");
            }
        }
    }

    /** Composite: holds children and implements operations by delegating to them. */
    public static final class Folder implements Node {
        private final String name;
        private final List<Node> children = new ArrayList<>();

        public Folder(String name) {
            this.name = Objects.requireNonNull(name, "name");
        }

        public Folder add(Node child) {
            Objects.requireNonNull(child, "child");
            if (child == this || (child instanceof Folder f && f.contains(this))) {
                throw new IllegalArgumentException("adding " + child.name() + " would create a cycle");
            }
            children.add(child);
            return this;
        }

        public List<Node> children() { return Collections.unmodifiableList(children); }

        @Override
        public String name() { return name; }

        /** Recursive postorder sum; fine for realistic folder depths. Use totalSizeIterative for untrusted depth. */
        @Override
        public long size() {
            long total = 0;
            for (Node child : children) {
                total = Math.addExact(total, child.size()); // overflow would silently produce a wrong total
            }
            return total;
        }

        private boolean contains(Node target) {
            Deque<Node> stack = new ArrayDeque<>(children);
            while (!stack.isEmpty()) {
                Node n = stack.pop();
                if (n == target) {
                    return true;
                }
                if (n instanceof Folder f) {
                    stack.addAll(f.children);
                }
            }
            return false;
        }
    }

    /** Same result as {@code node.size()}, using an explicit stack instead of recursion. */
    public static long totalSizeIterative(Node root) {
        long total = 0;
        Deque<Node> stack = new ArrayDeque<>();
        stack.push(root);
        while (!stack.isEmpty()) {
            Node n = stack.pop();
            if (n instanceof Folder f) {
                f.children.forEach(stack::push);
            } else {
                total = Math.addExact(total, n.size());
            }
        }
        return total;
    }
}
