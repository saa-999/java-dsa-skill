package dsa.heap;

import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Binary min-heap used as a priority queue (the design of {@code java.util.PriorityQueue}).
 *
 * <h2>Two properties</h2>
 * <ol>
 *   <li><b>Shape:</b> a complete binary tree — every level full except the last, which fills left to right.
 *       So it fits in an array with no gaps: parent(i) = (i−1)/2, children 2i+1 and 2i+2 (0-based).</li>
 *   <li><b>Heap order:</b> every parent ≤ its children. The minimum is always at index 0.</li>
 * </ol>
 * The heap is only <i>partially</i> ordered: siblings are in no particular order. That is why it is cheaper to
 * maintain than a sorted array or a search tree.
 *
 * <h2>Costs</h2>
 * <pre>
 * peek                O(1)
 * offer               O(log n) — append, then sift up (height is ⌊log₂ n⌋)
 * poll                O(log n) — move last to root, then sift down
 * build from n items  O(n)     — sift down from the last parent backwards; Σ k/2^k = 2 (see math-toolkit.md §2)
 * contains / remove(x) O(n)    — no order to search by; use an indexed heap if you need decrease-key
 * </pre>
 *
 * <h2>Comparator is a Strategy</h2>
 * Pass {@code Comparator.reverseOrder()} for a max-heap. The comparator must be a consistent total order
 * (CERT MET10-J); an inconsistent one silently corrupts the heap order.
 *
 * @param <E> element type
 */
public final class BinaryHeap<E> {

    private static final int MIN_CAPACITY = 8;

    private Object[] heap;
    private int size;
    private final Comparator<? super E> cmp;

    /** Min-heap by natural order. Elements must implement Comparable. */
    @SuppressWarnings("unchecked")
    public BinaryHeap() {
        this((Comparator<? super E>) Comparator.naturalOrder());
    }

    public BinaryHeap(Comparator<? super E> comparator) {
        this.cmp = Objects.requireNonNull(comparator, "comparator");
        this.heap = new Object[MIN_CAPACITY];
    }

    /** Heapify in O(n) (Floyd, 1964). */
    public BinaryHeap(Collection<? extends E> items, Comparator<? super E> comparator) {
        this.cmp = Objects.requireNonNull(comparator, "comparator");
        Objects.requireNonNull(items, "items");
        this.heap = Arrays.copyOf(items.toArray(), Math.max(MIN_CAPACITY, items.size()));
        this.size = items.size();
        for (int i = 0; i < size; i++) {
            if (heap[i] == null) {
                throw new IllegalArgumentException("null elements are not allowed");
            }
        }
        // Leaves (indices ≥ size/2) are already heaps of one element; fix every parent, bottom-up.
        for (int i = size / 2 - 1; i >= 0; i--) {
            siftDown(i);
        }
    }

    public int size() { return size; }

    public boolean isEmpty() { return size == 0; }

    public void offer(E item) {
        if (item == null) {
            throw new IllegalArgumentException("null elements are not allowed");
        }
        if (size == heap.length) {
            if (heap.length > Integer.MAX_VALUE / 2) {
                throw new IllegalStateException("heap too large");
            }
            heap = Arrays.copyOf(heap, heap.length * 2);
        }
        heap[size] = item;
        siftUp(size++);
    }

    public E peek() {
        if (size == 0) {
            throw new NoSuchElementException("heap is empty");
        }
        return at(0);
    }

    public E poll() {
        if (size == 0) {
            throw new NoSuchElementException("heap is empty");
        }
        E min = at(0);
        heap[0] = heap[--size];
        heap[size] = null; // no loitering reference
        if (size > 0) {
            siftDown(0);
        }
        return min;
    }

    /** Move the item at i up while it is smaller than its parent. Uses a "hole" to avoid repeated swaps. */
    private void siftUp(int i) {
        E item = at(i);
        while (i > 0) {
            int parent = (i - 1) >>> 1;
            E p = at(parent);
            if (cmp.compare(item, p) >= 0) {
                break;
            }
            heap[i] = p; // move parent down into the hole
            i = parent;
        }
        heap[i] = item;
    }

    /** Move the item at i down, swapping with the smaller child, until both children are ≥ it. */
    private void siftDown(int i) {
        E item = at(i);
        int half = size >>> 1; // nodes at index ≥ half are leaves
        while (i < half) {
            int child = 2 * i + 1;
            int right = child + 1;
            if (right < size && cmp.compare(at(right), at(child)) < 0) {
                child = right;
            }
            if (cmp.compare(item, at(child)) <= 0) {
                break;
            }
            heap[i] = heap[child];
            i = child;
        }
        heap[i] = item;
    }

    @SuppressWarnings("unchecked")
    private E at(int i) { return (E) heap[i]; }

    /** Every parent ≤ its children. */
    boolean isHeap() {
        for (int i = 1; i < size; i++) {
            if (cmp.compare(at((i - 1) / 2), at(i)) > 0) {
                return false;
            }
        }
        return true;
    }
}
