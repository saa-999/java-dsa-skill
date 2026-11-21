package dsa.linear;

import dsa.adt.Queue;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Double-ended queue on a ring buffer (the design of {@code java.util.ArrayDeque}).
 *
 * <h2>Representation</h2>
 * Array {@code buf} whose length is always a power of two. {@code head} is the index of the first element;
 * the elements are {@code buf[head], buf[(head+1) & mask], ..., buf[(head+size-1) & mask]}.
 * The indices wrap around the end of the array, so neither end ever needs shifting.
 *
 * <h2>Why a power-of-two capacity</h2>
 * Wrapping becomes {@code i & (capacity - 1)} instead of {@code i % capacity}: a single AND, and it is never
 * negative, so {@code (head - 1) & mask} correctly wraps from 0 to capacity-1. With {@code %}, {@code -1 % n}
 * is {@code -1} in Java — a negative index and a crash (CWE-129).
 *
 * <h2>Costs</h2>
 * All end operations O(1) amortized; space O(n). Random access {@code get(i)} is O(1) too.
 *
 * @param <E> element type; nulls are rejected so that a null slot always means "empty"
 */
public final class CircularDeque<E> implements Queue<E> {

    private static final int MIN_CAPACITY = 8;                // must be a power of two
    private static final int MAX_CAPACITY = 1 << 30;          // largest power of two that is a valid int

    private Object[] buf = new Object[MIN_CAPACITY];
    private int head;
    private int size;
    private int modCount;

    private int mask() { return buf.length - 1; }

    public void addFirst(E item) {
        requireNonNull(item);
        growIfFull();
        head = (head - 1) & mask();
        buf[head] = item;
        size++;
        modCount++;
    }

    public void addLast(E item) {
        requireNonNull(item);
        growIfFull();
        buf[(head + size) & mask()] = item;
        size++;
        modCount++;
    }

    public E removeFirst() {
        if (size == 0) {
            throw new NoSuchElementException("deque is empty");
        }
        E item = at(head);
        buf[head] = null;
        head = (head + 1) & mask();
        size--;
        modCount++;
        return item;
    }

    public E removeLast() {
        if (size == 0) {
            throw new NoSuchElementException("deque is empty");
        }
        int tailIndex = (head + size - 1) & mask();
        E item = at(tailIndex);
        buf[tailIndex] = null;
        size--;
        modCount++;
        return item;
    }

    public E peekFirst() {
        if (size == 0) {
            throw new NoSuchElementException("deque is empty");
        }
        return at(head);
    }

    public E peekLast() {
        if (size == 0) {
            throw new NoSuchElementException("deque is empty");
        }
        return at((head + size - 1) & mask());
    }

    /** O(1) random access: index 0 is the first element. */
    public E get(int index) {
        java.util.Objects.checkIndex(index, size);
        return at((head + index) & mask());
    }

    // Queue view: enqueue at the back, dequeue at the front.
    @Override
    public void enqueue(E item) { addLast(item); }

    @Override
    public E dequeue() { return removeFirst(); }

    @Override
    public E peek() { return peekFirst(); }

    @Override
    public int size() { return size; }

    private void growIfFull() {
        if (size < buf.length) {
            return;
        }
        if (buf.length == MAX_CAPACITY) {
            throw new IllegalStateException("deque full");
        }
        Object[] bigger = new Object[buf.length << 1];
        // Unwrap: copy [head, end) then [0, head) so the new array starts at index 0.
        int firstPart = buf.length - head;
        System.arraycopy(buf, head, bigger, 0, firstPart);
        System.arraycopy(buf, 0, bigger, firstPart, head);
        buf = bigger;
        head = 0;
    }

    @SuppressWarnings("unchecked")
    private E at(int i) { return (E) buf[i]; }

    private static void requireNonNull(Object item) {
        if (item == null) {
            throw new IllegalArgumentException("null elements are not allowed");
        }
    }

    @Override
    public Iterator<E> iterator() {
        return new Iterator<>() {
            private int offset;
            private final int expected = modCount;

            @Override
            public boolean hasNext() { return offset < size; }

            @Override
            public E next() {
                if (modCount != expected) {
                    throw new ConcurrentModificationException();
                }
                if (offset >= size) {
                    throw new NoSuchElementException();
                }
                return at((head + offset++) & mask());
            }
        };
    }

    void checkInvariants() {
        if (Integer.bitCount(buf.length) != 1) {
            throw new IllegalStateException("capacity not a power of two");
        }
        for (int i = 0; i < buf.length; i++) {
            int offset = (i - head) & mask();
            boolean live = offset < size;
            if (live != (buf[i] != null)) {
                throw new IllegalStateException("slot " + i + " live=" + live + " but value=" + buf[i]);
            }
        }
    }
}
