package dsa.patterns.behavioral;

import dsa.tree.BinaryTreeTraversals.Node;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Iterator (GoF p. 257): access the elements of an aggregate one by one without exposing its representation.
 *
 * <p>Example: a <b>lazy</b> in-order iterator over a binary tree. Instead of building a full list (O(n) memory up front),
 * it keeps only the path of pending ancestors on a stack: O(h) memory, and each {@code next()} is O(1) amortized —
 * every node is pushed and popped exactly once over the whole iteration. The caller can stop early and pay only for
 * what it used (e.g. "first 10 keys").
 *
 * <p>External iterator (caller pulls with {@code next()}, used here) vs internal iterator (the collection pushes
 * elements to a callback, e.g. {@code forEach(lambda)}). External iterators allow early exit and walking two
 * collections in step (merging).
 *
 * <p>Java's {@code Iterable} makes any class usable in a for-each loop. All collections in {@code dsa} implement it.
 */
public final class IteratorInorder<T> implements Iterable<T> {

    private final Node<T> root;

    public IteratorInorder(Node<T> root) {
        this.root = root;
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<>() {
            private final Deque<Node<T>> stack = new ArrayDeque<>();

            {
                pushLeftSpine(root); // instance initializer: prepare the first element
            }

            private void pushLeftSpine(Node<T> n) {
                for (Node<T> x = n; x != null; x = x.left) {
                    stack.push(x);
                }
            }

            @Override
            public boolean hasNext() { return !stack.isEmpty(); }

            @Override
            public T next() {
                if (stack.isEmpty()) {
                    throw new NoSuchElementException();
                }
                Node<T> n = stack.pop();
                pushLeftSpine(n.right); // the in-order successor is the leftmost node of the right subtree
                return n.value;
            }
        };
    }
}
