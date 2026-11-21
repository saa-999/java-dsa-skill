package dsa.adt;

/**
 * Queue abstract data type: first in, first out (FIFO).
 *
 * <p>Contract for every implementation:
 * <ul>
 *   <li>{@code enqueue}, {@code dequeue}, {@code peek}, {@code size} run in O(1)
 *       (amortized for array-backed queues).</li>
 *   <li>{@code dequeue} and {@code peek} on an empty queue throw
 *       {@link java.util.NoSuchElementException}.</li>
 *   <li>Iteration order is from front (oldest) to back (newest).</li>
 * </ul>
 *
 * @param <E> element type
 */
public interface Queue<E> extends Iterable<E> {

    /** Adds {@code item} at the back. */
    void enqueue(E item);

    /** Removes and returns the front item. @throws java.util.NoSuchElementException if empty */
    E dequeue();

    /** Returns the front item without removing it. @throws java.util.NoSuchElementException if empty */
    E peek();

    int size();

    default boolean isEmpty() {
        return size() == 0;
    }
}
