package dsa.linear;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * A resizable array (the idea behind {@code java.util.ArrayList}).
 *
 * <h2>Representation</h2>
 * One contiguous {@code Object[] elements}; the live elements are {@code elements[0 .. size-1]}.
 * Slots {@code size .. capacity-1} are always {@code null}.
 *
 * <h2>Invariants (checked by {@link #checkInvariants()})</h2>
 * <ol>
 *   <li>{@code 0 <= size <= elements.length}</li>
 *   <li>{@code elements[i] == null} for every {@code i >= size} — no loitering references, so the GC can reclaim
 *       removed objects (Effective Java item 7, CERT MSC04-J).</li>
 *   <li>{@code elements.length >= MIN_CAPACITY}</li>
 * </ol>
 *
 * <h2>Costs</h2>
 * <pre>
 * get / set            O(1)            direct address: base + i * slotSize
 * add (at end)         O(1) amortized  doubling: total copy work over n adds is &lt; 2n
 * add / remove at i    O(n - i)        elements after i must shift; System.arraycopy makes the constant small
 * indexOf / contains   O(n)            unsorted, so a linear scan is the only option
 * space                O(n)            at most 4n slots after shrinking rules below
 * </pre>
 *
 * <h2>Why shrink at one quarter, not one half</h2>
 * If we halved the capacity when the array became half full, a push/pop pair right at the boundary would trigger
 * a resize every time (Θ(n) per operation). Halving at one quarter leaves the array half full after the resize,
 * so at least n/4 more operations are needed before the next resize — the amortized bound survives.
 *
 * <p>Not thread-safe. Iterators are fail-fast: structural modification during iteration (other than through the
 * iterator itself) throws {@link ConcurrentModificationException} (CERT MSC06-J).
 *
 * @param <E> element type; null elements are allowed, as in {@code ArrayList}
 */
public final class DynamicArray<E> implements Iterable<E> {

    private static final int MIN_CAPACITY = 8;
    /**
     * Largest array we ask the JVM for. Some VMs reserve header words inside arrays, so requesting
     * {@code Integer.MAX_VALUE} elements can fail even with enough heap. The JDK uses the same margin.
     */
    static final int MAX_CAPACITY = Integer.MAX_VALUE - 8;

    private Object[] elements;
    private int size;
    /** Counts structural changes so iterators can detect concurrent modification. */
    private int modCount;

    public DynamicArray() {
        elements = new Object[MIN_CAPACITY];
    }

    /** @throws IllegalArgumentException if {@code initialCapacity} is negative or larger than the JVM allows */
    public DynamicArray(int initialCapacity) {
        if (initialCapacity < 0 || initialCapacity > MAX_CAPACITY) {
            throw new IllegalArgumentException("initialCapacity out of range: " + initialCapacity);
        }
        elements = new Object[Math.max(MIN_CAPACITY, initialCapacity)];
    }

    public int size() { return size; }

    public boolean isEmpty() { return size == 0; }

    /** O(1). @throws IndexOutOfBoundsException unless {@code 0 <= index < size} */
    public E get(int index) {
        Objects.checkIndex(index, size); // JDK helper: one comparison, throws a clear message, JIT-friendly
        return elementAt(index);
    }

    /** O(1). @return the previous element at {@code index} */
    public E set(int index, E element) {
        Objects.checkIndex(index, size);
        E old = elementAt(index);
        elements[index] = element;
        return old; // set is not a structural change: size does not move, so modCount stays the same
    }

    /** Appends at the end. O(1) amortized. */
    public void add(E element) {
        ensureCapacity(size + 1);
        elements[size++] = element;
        modCount++;
    }

    /** Inserts at {@code index}, shifting later elements right. O(n - index). */
    public void add(int index, E element) {
        Objects.checkIndex(index, size + 1); // index == size is a legal "append" position
        ensureCapacity(size + 1);
        // Shift [index, size) one slot to the right. arraycopy handles overlapping ranges correctly.
        System.arraycopy(elements, index, elements, index + 1, size - index);
        elements[index] = element;
        size++;
        modCount++;
    }

    /** Removes and returns the element at {@code index}. O(n - index). */
    public E remove(int index) {
        Objects.checkIndex(index, size);
        E removed = elementAt(index);
        int tail = size - index - 1;
        if (tail > 0) {
            System.arraycopy(elements, index + 1, elements, index, tail);
        }
        elements[--size] = null; // invariant 2: clear the now-unused slot so the GC can collect the object
        modCount++;
        shrinkIfSparse();
        return removed;
    }

    /** First index of {@code o} using {@code equals}, or -1. O(n). Null-safe. */
    public int indexOf(Object o) {
        for (int i = 0; i < size; i++) {
            if (Objects.equals(o, elements[i])) {
                return i;
            }
        }
        return -1;
    }

    public boolean contains(Object o) { return indexOf(o) >= 0; }

    /** Removes everything and returns to the minimum capacity. O(n) to clear references. */
    public void clear() {
        elements = new Object[MIN_CAPACITY];
        size = 0;
        modCount++;
    }

    /** Current capacity; exposed for tests and teaching only. */
    int capacity() { return elements.length; }

    // ---------------------------------------------------------------- resizing

    private void ensureCapacity(int required) {
        if (required < 0 || required > MAX_CAPACITY) {
            // required < 0 means size + 1 overflowed int: refuse instead of corrupting state (CWE-190).
            throw new OutOfMemoryError("Required array length too large: " + Integer.toUnsignedString(required));
        }
        if (required > elements.length) {
            resize(grownCapacity(elements.length, required));
        }
    }

    /**
     * Doubles, but never overflows: doubling is computed in {@code long} and clamped to {@link #MAX_CAPACITY}.
     * A naive {@code capacity * 2} becomes negative once capacity passes 2^30.
     */
    static int grownCapacity(int current, int required) {
        long doubled = (long) current * 2;
        long target = Math.max(doubled, required);
        return (int) Math.min(target, MAX_CAPACITY);
    }

    private void shrinkIfSparse() {
        if (elements.length > MIN_CAPACITY && size <= elements.length / 4) {
            resize(Math.max(MIN_CAPACITY, elements.length / 2));
        }
    }

    private void resize(int newCapacity) {
        Object[] bigger = new Object[newCapacity];
        System.arraycopy(elements, 0, bigger, 0, size);
        elements = bigger;
    }

    @SuppressWarnings("unchecked") // safe: only E values are ever stored in elements[0..size-1]
    private E elementAt(int index) {
        return (E) elements[index];
    }

    // ---------------------------------------------------------------- iteration

    @Override
    public Iterator<E> iterator() {
        return new Itr();
    }

    /** Fail-fast iterator with support for {@code remove()} (the only safe way to delete while iterating). */
    private final class Itr implements Iterator<E> {
        private int cursor;          // index of the next element to return
        private int lastReturned = -1;
        private int expectedModCount = modCount;

        @Override
        public boolean hasNext() { return cursor < size; }

        @Override
        public E next() {
            checkForComodification();
            if (cursor >= size) {
                throw new NoSuchElementException();
            }
            lastReturned = cursor;
            return elementAt(cursor++);
        }

        @Override
        public void remove() {
            if (lastReturned < 0) {
                throw new IllegalStateException("next() has not been called, or remove() was already called");
            }
            checkForComodification();
            DynamicArray.this.remove(lastReturned);
            cursor = lastReturned;   // the next element shifted into this slot
            lastReturned = -1;
            expectedModCount = modCount;
        }

        private void checkForComodification() {
            if (modCount != expectedModCount) {
                throw new ConcurrentModificationException();
            }
        }
    }

    // ---------------------------------------------------------------- verification

    /** @throws IllegalStateException if a representation invariant is broken. Used by tests. */
    void checkInvariants() {
        if (size < 0 || size > elements.length) {
            throw new IllegalStateException("size out of range");
        }
        if (elements.length < MIN_CAPACITY) {
            throw new IllegalStateException("capacity below minimum");
        }
        for (int i = size; i < elements.length; i++) {
            if (elements[i] != null) {
                throw new IllegalStateException("loitering reference at " + i);
            }
        }
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < size; i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(elements[i]);
        }
        return sb.append(']').toString();
    }
}
