package dsa.patterns.creational;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Prototype (GoF p. 117): create new objects by copying a configured instance instead of building them from scratch.
 *
 * <p>Example: puzzle boards (2D arrays). A registry keeps named template boards; every request returns an
 * independent <b>deep copy</b>, so a player changing their board can never change the template or another player's board.
 *
 * <p>Java notes (Effective Java item 13): avoid {@code Cloneable}/{@code clone()} — it is shallow by default, bypasses
 * constructors, and is easy to get wrong for arrays of arrays. Use a copy method or copy constructor, as here.
 * The classic bug this prevents: {@code int[][] copy = original.clone();} copies only the outer array; the rows
 * are shared.
 */
public final class PrototypeBoard {

    /** The prototype: knows how to copy itself correctly. */
    public static final class Board {
        private final int[][] cells;

        public Board(int rows, int cols) {
            if (rows <= 0 || cols <= 0 || (long) rows * cols > 10_000_000) {
                throw new IllegalArgumentException("bad board size"); // multiplication in long: no overflow (CWE-190)
            }
            cells = new int[rows][cols];
        }

        private Board(int[][] cells) {
            this.cells = cells;
        }

        public void set(int r, int c, int value) { cells[r][c] = value; }

        public int get(int r, int c) { return cells[r][c]; }

        /** Deep copy: every row is copied, not just the outer array. */
        public Board copy() {
            int[][] rows = new int[cells.length][];
            for (int r = 0; r < cells.length; r++) {
                rows[r] = cells[r].clone(); // clone() is fine for a primitive 1D array
            }
            return new Board(rows);
        }
    }

    private final Map<String, Board> templates = new HashMap<>();

    public void register(String name, Board template) {
        Objects.requireNonNull(name, "name");
        templates.put(name, Objects.requireNonNull(template, "template").copy()); // store our own copy too
    }

    /** @return a fresh copy of the named template */
    public Board create(String name) {
        Board t = templates.get(name);
        if (t == null) {
            throw new IllegalArgumentException("unknown template " + name);
        }
        return t.copy();
    }
}
