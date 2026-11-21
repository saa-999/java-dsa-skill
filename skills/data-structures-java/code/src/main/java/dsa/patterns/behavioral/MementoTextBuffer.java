package dsa.patterns.behavioral;

import dsa.linear.ArrayStack;

import java.util.Objects;

/**
 * Memento (GoF p. 283): capture an object's internal state so it can be restored later, without exposing that state.
 *
 * <p>Roles: the <b>originator</b> ({@link TextBuffer}) creates and restores mementos; the <b>memento</b> is an opaque,
 * immutable snapshot; the <b>caretaker</b> ({@link History}) stores mementos (here on a stack) but cannot look inside.
 *
 * <p>Memento vs Command for undo: Command stores how to reverse each change (small, needs inverse operations);
 * Memento stores whole snapshots (simple, but memory grows with state size × history length — bound the history).
 *
 * <p>Java detail: the memento's state is private to this file's classes, so other code cannot read or forge it.
 */
public final class MementoTextBuffer {

    private MementoTextBuffer() { }

    /** Opaque snapshot: no public accessors. Immutable because String is immutable. */
    public static final class Memento {
        private final String content;
        private final int cursor;

        private Memento(String content, int cursor) {
            this.content = content;
            this.cursor = cursor;
        }
    }

    public static final class TextBuffer {
        private StringBuilder content = new StringBuilder();
        private int cursor;

        public void type(String s) {
            content.insert(cursor, Objects.requireNonNull(s, "s"));
            cursor += s.length();
        }

        public String content() { return content.toString(); }

        public int cursor() { return cursor; }

        public Memento save() {
            return new Memento(content.toString(), cursor); // copy: later edits must not change the snapshot
        }

        public void restore(Memento m) {
            Objects.requireNonNull(m, "memento");
            content = new StringBuilder(m.content);
            cursor = m.cursor;
        }
    }

    /** Caretaker with a bounded history: the oldest snapshots are dropped when full. */
    public static final class History {
        private final int limit;
        private ArrayStack<Memento> stack = new ArrayStack<>();

        public History(int limit) {
            if (limit <= 0) {
                throw new IllegalArgumentException("limit must be positive");
            }
            this.limit = limit;
        }

        public void push(Memento m) {
            stack.push(m);
            if (stack.size() > limit) {
                dropOldest();
            }
        }

        public Memento pop() { return stack.pop(); }

        public boolean isEmpty() { return stack.isEmpty(); }

        public int size() { return stack.size(); }

        /** O(limit); acceptable for small histories. A ring buffer would make it O(1). */
        private void dropOldest() {
            ArrayStack<Memento> reversed = new ArrayStack<>();
            while (!stack.isEmpty()) {
                reversed.push(stack.pop());
            }
            reversed.pop(); // the oldest element is now on top of the reversed stack
            ArrayStack<Memento> rebuilt = new ArrayStack<>();
            while (!reversed.isEmpty()) {
                rebuilt.push(reversed.pop());
            }
            stack = rebuilt;
        }
    }
}
