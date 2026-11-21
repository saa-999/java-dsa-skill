package dsa.patterns.behavioral;

import dsa.linear.ArrayStack;

import java.util.Objects;

/**
 * Command (GoF p. 233): turn a request into an object, so it can be stored, queued, logged and undone.
 *
 * <p>Example: a text editor with unlimited undo/redo built on two stacks.
 * <ul>
 *   <li>Executing a command pushes it on the undo stack and clears the redo stack (a new action invalidates the
 *       "future" you had undone).</li>
 *   <li>Undo pops from undo, calls {@code undo()}, pushes on redo. Redo does the reverse.</li>
 * </ul>
 * Each command stores exactly what it needs to reverse itself (the deleted text, the position).
 *
 * <p>Also: task queues and thread pools (a {@code Runnable} is a command), macro recording, transactional logs.
 * In Java, a command without undo is often just a lambda.
 *
 * <p>Bound the history in real applications: an unbounded undo stack is a slow memory leak.
 */
public final class CommandUndoEditor {

    /** Command interface. */
    public interface Command {
        void execute();

        void undo();
    }

    private final StringBuilder text = new StringBuilder();
    private final ArrayStack<Command> undoStack = new ArrayStack<>();
    private ArrayStack<Command> redoStack = new ArrayStack<>();

    public String text() { return text.toString(); }

    public void run(Command c) {
        Objects.requireNonNull(c, "command");
        c.execute();
        undoStack.push(c);
        redoStack = new ArrayStack<>(); // branching history: the redo path no longer exists
    }

    public boolean undo() {
        if (undoStack.isEmpty()) {
            return false;
        }
        Command c = undoStack.pop();
        c.undo();
        redoStack.push(c);
        return true;
    }

    public boolean redo() {
        if (redoStack.isEmpty()) {
            return false;
        }
        Command c = redoStack.pop();
        c.execute();
        undoStack.push(c);
        return true;
    }

    /** Concrete command: insert text at a position. */
    public Command insert(int position, String s) {
        Objects.requireNonNull(s, "s");
        return new Command() {
            @Override
            public void execute() {
                if (position < 0 || position > text.length()) {
                    throw new IndexOutOfBoundsException("position " + position);
                }
                text.insert(position, s);
            }

            @Override
            public void undo() {
                text.delete(position, position + s.length());
            }
        };
    }

    /** Concrete command: delete a range; remembers the removed text so it can restore it. */
    public Command delete(int from, int to) {
        return new Command() {
            private String removed;

            @Override
            public void execute() {
                if (from < 0 || to > text.length() || from > to) {
                    throw new IndexOutOfBoundsException("range [" + from + ", " + to + ")");
                }
                removed = text.substring(from, to);
                text.delete(from, to);
            }

            @Override
            public void undo() {
                text.insert(from, removed);
            }
        };
    }
}
