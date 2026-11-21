package dsa.adt;

/**
 * Stack abstract data type: last in, first out (LIFO).
 *
 * <p>Design note: this is an interface, not a class. Client code declares variables of type
 * {@code Stack<E>} and never of type {@code ArrayStack<E>}. That is the GoF principle
 * "program to an interface, not an implementation" (GoF p. 18): the client can switch between an
 * array-backed and a node-backed stack without changing a line.
 *
 * <p>Contract for every implementation:
 * <ul>
 *   <li>{@code push}, {@code pop}, {@code peek}, {@code size}, {@code isEmpty} run in O(1)
 *       (amortized O(1) for array-backed stacks because of resizing).</li>
 *   <li>{@code pop} and {@code peek} on an empty stack throw {@link java.util.NoSuchElementException}.
 *       We fail fast instead of returning {@code null}, because {@code null} would be ambiguous when
 *       the stack is allowed to hold null elements, and silent nulls move the failure far from its cause.</li>
 *   <li>Iteration order is from top (most recent) to bottom.</li>
 * </ul>
 *
 * @param <E> element type
 */
public interface Stack<E> extends Iterable<E> {

    /** Adds {@code item} on top. */
    void push(E item);

    /** Removes and returns the top item. @throws java.util.NoSuchElementException if empty */
    E pop();

    /** Returns the top item without removing it. @throws java.util.NoSuchElementException if empty */
    E peek();

    int size();

    default boolean isEmpty() {
        return size() == 0;
    }
}
