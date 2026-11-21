package dsa.patterns.structural;

import dsa.adt.Queue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Adapter (GoF p. 139): convert the interface of an existing class into the interface clients expect.
 *
 * <p>Example: our code is written against {@link dsa.adt.Queue} ({@code enqueue/dequeue}); the JDK offers
 * {@link Deque} ({@code offerLast/pollFirst}, which return null on empty instead of throwing). This object adapter wraps
 * any {@code Deque} and translates both the method names and the error contract, so existing JDK classes can be used
 * wherever our interface is required.
 *
 * <p>JDK examples: {@code Arrays.asList} adapts an array to {@code List}; {@code InputStreamReader} adapts a byte
 * stream to a character stream.
 *
 * <p>Object adapter (composition, used here) vs class adapter (inheritance): composition can wrap any implementation
 * of the adaptee interface and does not expose the adaptee's extra methods.
 */
public final class AdapterQueue<E> implements Queue<E> {

    private final Deque<E> adaptee;

    public AdapterQueue(Deque<E> adaptee) {
        this.adaptee = Objects.requireNonNull(adaptee, "adaptee");
    }

    public static <E> AdapterQueue<E> overArrayDeque() {
        return new AdapterQueue<>(new ArrayDeque<>());
    }

    @Override
    public void enqueue(E item) {
        if (item == null) {
            throw new IllegalArgumentException("null elements are not allowed"); // same contract as our queues
        }
        adaptee.offerLast(item);
    }

    @Override
    public E dequeue() {
        E item = adaptee.pollFirst();
        if (item == null) {
            throw new NoSuchElementException("queue is empty"); // translate "null on empty" into our exception contract
        }
        return item;
    }

    @Override
    public E peek() {
        E item = adaptee.peekFirst();
        if (item == null) {
            throw new NoSuchElementException("queue is empty");
        }
        return item;
    }

    @Override
    public int size() { return adaptee.size(); }

    @Override
    public Iterator<E> iterator() {
        Iterator<E> it = adaptee.iterator();
        return new Iterator<>() { // wrap so callers cannot call remove() and bypass our contract
            @Override
            public boolean hasNext() { return it.hasNext(); }

            @Override
            public E next() { return it.next(); }
        };
    }
}
