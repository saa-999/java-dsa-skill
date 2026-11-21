package dsa.linear;

import dsa.adt.Stack;

import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * Stack backed by a resizing array. The top of the stack is {@code items[size - 1]}.
 *
 * <p>Why the top is at the end and not at index 0: pushing at the end is O(1) amortized; pushing at index 0 would
 * shift every element, O(n).
 *
 * <p>Compared with a linked stack: same Big O, but about 4–6× less memory per element and far better cache
 * behaviour (see references/foundations/java-memory-model.md). The JDK's recommendation is the same:
 * use {@code ArrayDeque} for stacks, not the legacy synchronized {@code java.util.Stack}.
 *
 * @param <E> element type
 */
public final class ArrayStack<E> implements Stack<E> {

    private static final int MIN_CAPACITY = 8;

    private Object[] items = new Object[MIN_CAPACITY];
    private int size;
    private int modCount;

    @Override
    public void push(E item) {
        if (size == items.length) {
            resize(DynamicArray.grownCapacity(items.length, size + 1));
        }
        items[size++] = item;
        modCount++;
    }

    @Override
    public E pop() {
        if (size == 0) {
            throw new NoSuchElementException("stack underflow");
        }
        E item = itemAt(--size);
        items[size] = null; // avoid loitering: otherwise the popped object can never be garbage collected
        modCount++;
        if (items.length > MIN_CAPACITY && size <= items.length / 4) {
            resize(items.length / 2);
        }
        return item;
    }

    @Override
    public E peek() {
        if (size == 0) {
            throw new NoSuchElementException("stack is empty");
        }
        return itemAt(size - 1);
    }

    @Override
    public int size() { return size; }

    private void resize(int capacity) {
        Object[] copy = new Object[capacity];
        System.arraycopy(items, 0, copy, 0, size);
        items = copy;
    }

    @SuppressWarnings("unchecked")
    private E itemAt(int i) { return (E) items[i]; }

    /** Iterates from top to bottom; fail-fast. */
    @Override
    public Iterator<E> iterator() {
        return new Iterator<>() {
            private int i = size - 1;
            private final int expected = modCount;

            @Override
            public boolean hasNext() { return i >= 0; }

            @Override
            public E next() {
                if (modCount != expected) {
                    throw new ConcurrentModificationException();
                }
                if (i < 0) {
                    throw new NoSuchElementException();
                }
                return itemAt(i--);
            }
        };
    }

    // ------------------------------------------------------------------ classic stack problem

    /**
     * Balanced brackets check: push openers, pop on closers and verify the match. O(n) time, O(n) space.
     * Also the core of expression parsing, undo stacks, and iterative DFS.
     */
    public static boolean isBalanced(String s) {
        if (s == null) {
            throw new IllegalArgumentException("s must not be null");
        }
        ArrayStack<Character> open = new ArrayStack<>();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '(', '[', '{' -> open.push(c);
                case ')', ']', '}' -> {
                    if (open.isEmpty() || open.pop() != matching(c)) {
                        return false;
                    }
                }
                default -> { /* other characters do not affect balance */ }
            }
        }
        return open.isEmpty();
    }

    private static char matching(char closer) {
        return switch (closer) {
            case ')' -> '(';
            case ']' -> '[';
            default -> '{';
        };
    }
}
