package dsa.linear;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Singly linked list with head and tail pointers.
 *
 * <h2>Representation</h2>
 * Nodes {@code head -> ... -> tail -> null}. Keeping {@code tail} makes {@code addLast} O(1);
 * without it, appending needs a full walk. {@code removeLast} is still O(n): we cannot step backwards to find
 * the new tail. That asymmetry is the main reason to choose a doubly linked list instead.
 *
 * <h2>Invariants</h2>
 * <ol>
 *   <li>{@code size == 0} ⇔ {@code head == null} ⇔ {@code tail == null}</li>
 *   <li>{@code tail.next == null}, and walking from head reaches tail after exactly {@code size - 1} steps</li>
 * </ol>
 *
 * <h2>Costs</h2>
 * <pre>
 * addFirst / addLast / removeFirst   O(1)
 * removeLast / get(i) / remove(o)    O(n)
 * reverse / middle / kthFromEnd      O(n) time, O(1) extra space
 * </pre>
 *
 * @param <E> element type (nulls allowed)
 */
public final class SinglyLinkedList<E> implements Iterable<E> {

    private static final class Node<E> {
        E item;
        Node<E> next;

        Node(E item, Node<E> next) {
            this.item = item;
            this.next = next;
        }
    }

    private Node<E> head;
    private Node<E> tail;
    private int size;

    public int size() { return size; }

    public boolean isEmpty() { return size == 0; }

    public void addFirst(E item) {
        head = new Node<>(item, head);
        if (tail == null) {
            tail = head; // list was empty: the new node is both ends
        }
        size++;
    }

    public void addLast(E item) {
        Node<E> node = new Node<>(item, null);
        if (tail == null) {
            head = node;
        } else {
            tail.next = node;
        }
        tail = node;
        size++;
    }

    public E removeFirst() {
        if (head == null) {
            throw new NoSuchElementException("list is empty");
        }
        E item = head.item;
        Node<E> oldHead = head;
        head = head.next;
        oldHead.next = null; // help the GC and prevent accidental traversal through a detached node
        if (head == null) {
            tail = null;      // keep invariant 1
        }
        size--;
        return item;
    }

    /** O(n): must find the node before the tail. */
    public E removeLast() {
        if (head == null) {
            throw new NoSuchElementException("list is empty");
        }
        if (head == tail) {
            return removeFirst();
        }
        Node<E> prev = head;
        while (prev.next != tail) {
            prev = prev.next;
        }
        E item = tail.item;
        prev.next = null;
        tail = prev;
        size--;
        return item;
    }

    public E get(int index) {
        Objects.checkIndex(index, size);
        Node<E> cur = head;
        for (int i = 0; i < index; i++) {
            cur = cur.next;
        }
        return cur.item;
    }

    /** Removes the first occurrence of {@code o}. O(n). */
    public boolean remove(Object o) {
        Node<E> prev = null;
        for (Node<E> cur = head; cur != null; prev = cur, cur = cur.next) {
            if (Objects.equals(o, cur.item)) {
                if (prev == null) {
                    head = cur.next;
                } else {
                    prev.next = cur.next;
                }
                if (cur == tail) {
                    tail = prev;
                }
                cur.next = null;
                size--;
                return true;
            }
        }
        return false;
    }

    /**
     * Reverses the list in place, O(n) time, O(1) space.
     * Invariant: {@code prev} heads the already-reversed part; {@code cur} heads the part still to reverse.
     * Each step moves one node from the second part to the front of the first.
     */
    public void reverse() {
        Node<E> prev = null;
        Node<E> cur = head;
        tail = head;
        while (cur != null) {
            Node<E> next = cur.next; // save before overwriting, or the rest of the list is lost
            cur.next = prev;
            prev = cur;
            cur = next;
        }
        head = prev;
    }

    /**
     * Middle element using slow/fast pointers (fast moves two steps per slow step), one pass, O(1) space.
     * For even sizes returns the second of the two middle elements.
     */
    public E middle() {
        if (head == null) {
            throw new NoSuchElementException("list is empty");
        }
        Node<E> slow = head;
        Node<E> fast = head;
        while (fast != null && fast.next != null) {
            slow = slow.next;
            fast = fast.next.next;
        }
        return slow.item;
    }

    /** k-th element from the end (k = 1 is the last). Two pointers k apart, one pass. */
    public E kthFromEnd(int k) {
        if (k < 1 || k > size) {
            throw new IllegalArgumentException("k must be in [1, " + size + "]");
        }
        Node<E> lead = head;
        for (int i = 0; i < k; i++) {
            lead = lead.next;
        }
        Node<E> trail = head;
        while (lead != null) {
            lead = lead.next;
            trail = trail.next;
        }
        return trail.item;
    }

    @Override
    public Iterator<E> iterator() {
        return new Iterator<>() {
            private Node<E> cur = head;

            @Override
            public boolean hasNext() { return cur != null; }

            @Override
            public E next() {
                if (cur == null) {
                    throw new NoSuchElementException();
                }
                E item = cur.item;
                cur = cur.next;
                return item;
            }
        };
    }

    void checkInvariants() {
        if ((size == 0) != (head == null) || (head == null) != (tail == null)) {
            throw new IllegalStateException("empty-state invariant broken");
        }
        int count = 0;
        Node<E> last = null;
        for (Node<E> cur = head; cur != null; cur = cur.next) {
            if (++count > size) {
                throw new IllegalStateException("cycle or size too small");
            }
            last = cur;
        }
        if (count != size || last != tail) {
            throw new IllegalStateException("size or tail mismatch");
        }
    }

    // ------------------------------------------------------------------ cycle detection on raw nodes

    /**
     * A bare public node type, used only to demonstrate algorithms on node chains that may be malformed
     * (cycles cannot occur inside this class because nodes never escape it).
     */
    public static final class Cell<T> {
        public T value;
        public Cell<T> next;

        public Cell(T value) { this.value = value; }
    }

    /**
     * Floyd's tortoise and hare: true if following {@code next} from {@code head} loops forever.
     * If there is a cycle, the fast pointer enters it and gains one step per iteration on the slow one,
     * so they meet within one lap. O(n) time, O(1) space — no visited set needed.
     */
    public static <T> boolean hasCycle(Cell<T> head) {
        Cell<T> slow = head;
        Cell<T> fast = head;
        while (fast != null && fast.next != null) {
            slow = slow.next;
            fast = fast.next.next;
            if (slow == fast) {
                return true;
            }
        }
        return false;
    }

    /**
     * First node of the cycle, or null. After the meeting point, a pointer from the head and a pointer from the
     * meeting point, both moving one step, meet at the cycle start. Proof: if the tail before the cycle has
     * length μ and the cycle length λ, the meeting point is μ steps (mod λ) short of the start.
     */
    public static <T> Cell<T> cycleStart(Cell<T> head) {
        Cell<T> slow = head;
        Cell<T> fast = head;
        while (fast != null && fast.next != null) {
            slow = slow.next;
            fast = fast.next.next;
            if (slow == fast) {
                Cell<T> a = head;
                while (a != slow) {
                    a = a.next;
                    slow = slow.next;
                }
                return a;
            }
        }
        return null;
    }
}
