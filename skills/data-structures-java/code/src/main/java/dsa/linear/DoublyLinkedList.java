package dsa.linear;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Doubly linked list with two sentinel (dummy) nodes.
 *
 * <h2>Why sentinels</h2>
 * {@code header} sits before the first real node and {@code trailer} after the last. Every real node therefore
 * always has a non-null {@code prev} and {@code next}, so insert and unlink are the same four pointer writes
 * everywhere — no special cases for "first", "last" or "empty". Fewer branches, fewer bugs.
 *
 * <h2>Invariants</h2>
 * <ol>
 *   <li>{@code header.prev == null}, {@code trailer.next == null}</li>
 *   <li>for every node x between them: {@code x.next.prev == x} and {@code x.prev.next == x}</li>
 *   <li>exactly {@code size} nodes between the sentinels</li>
 * </ol>
 *
 * <h2>Costs</h2>
 * <pre>
 * add/remove at either end            O(1)
 * get(i) / add(i) / remove(i)         O(min(i, n - i)) — walks from the nearer end
 * iterator.remove()                    O(1) — the reason linked lists exist: O(1) deletion at a known position
 * </pre>
 *
 * @param <E> element type (nulls allowed)
 */
public final class DoublyLinkedList<E> implements Iterable<E> {

    private static final class Node<E> {
        E item;
        Node<E> prev;
        Node<E> next;

        Node(E item) { this.item = item; }
    }

    private final Node<E> header = new Node<>(null);
    private final Node<E> trailer = new Node<>(null);
    private int size;
    private int modCount;

    public DoublyLinkedList() {
        header.next = trailer;
        trailer.prev = header;
    }

    public int size() { return size; }

    public boolean isEmpty() { return size == 0; }

    public void addFirst(E item) { linkAfter(header, item); }

    public void addLast(E item) { linkAfter(trailer.prev, item); }

    public E removeFirst() {
        if (size == 0) {
            throw new NoSuchElementException("list is empty");
        }
        return unlink(header.next);
    }

    public E removeLast() {
        if (size == 0) {
            throw new NoSuchElementException("list is empty");
        }
        return unlink(trailer.prev);
    }

    public E peekFirst() {
        if (size == 0) {
            throw new NoSuchElementException("list is empty");
        }
        return header.next.item;
    }

    public E peekLast() {
        if (size == 0) {
            throw new NoSuchElementException("list is empty");
        }
        return trailer.prev.item;
    }

    public E get(int index) {
        Objects.checkIndex(index, size);
        return node(index).item;
    }

    /** Inserts so the new element ends up at {@code index}. */
    public void add(int index, E item) {
        Objects.checkIndex(index, size + 1);
        Node<E> successor = (index == size) ? trailer : node(index);
        linkAfter(successor.prev, item);
    }

    public E remove(int index) {
        Objects.checkIndex(index, size);
        return unlink(node(index));
    }

    /** Walks from whichever end is closer: at most n/2 steps. */
    private Node<E> node(int index) {
        if (index < size / 2) {
            Node<E> x = header.next;
            for (int i = 0; i < index; i++) {
                x = x.next;
            }
            return x;
        }
        Node<E> x = trailer.prev;
        for (int i = size - 1; i > index; i--) {
            x = x.prev;
        }
        return x;
    }

    /** The four pointer writes that every insertion is made of. Order matters: read before you overwrite. */
    private void linkAfter(Node<E> pred, E item) {
        Node<E> succ = pred.next;
        Node<E> node = new Node<>(item);
        node.prev = pred;
        node.next = succ;
        pred.next = node;
        succ.prev = node;
        size++;
        modCount++;
    }

    private E unlink(Node<E> x) {
        x.prev.next = x.next;
        x.next.prev = x.prev;
        E item = x.item;
        // Clear the removed node completely: no stale links for the GC to follow and no way to reach the list
        // through a node someone kept a reference to.
        x.item = null;
        x.prev = null;
        x.next = null;
        size--;
        modCount++;
        return item;
    }

    @Override
    public Iterator<E> iterator() {
        return new Iterator<>() {
            private Node<E> next = header.next;
            private Node<E> lastReturned;
            private int expectedModCount = modCount;

            @Override
            public boolean hasNext() { return next != trailer; }

            @Override
            public E next() {
                if (modCount != expectedModCount) {
                    throw new ConcurrentModificationException();
                }
                if (next == trailer) {
                    throw new NoSuchElementException();
                }
                lastReturned = next;
                next = next.next;
                return lastReturned.item;
            }

            @Override
            public void remove() {
                if (lastReturned == null) {
                    throw new IllegalStateException();
                }
                if (modCount != expectedModCount) {
                    throw new ConcurrentModificationException();
                }
                unlink(lastReturned);   // O(1): we already hold the node
                lastReturned = null;
                expectedModCount = modCount;
            }
        };
    }

    void checkInvariants() {
        if (header.prev != null || trailer.next != null) {
            throw new IllegalStateException("sentinel invariant broken");
        }
        int count = 0;
        for (Node<E> x = header; x != trailer; x = x.next) {
            if (x.next == null || x.next.prev != x) {
                throw new IllegalStateException("prev/next mismatch");
            }
            if (x != header) {
                count++;
            }
            if (count > size) {
                throw new IllegalStateException("too many nodes");
            }
        }
        if (count != size) {
            throw new IllegalStateException("size mismatch");
        }
    }
}
