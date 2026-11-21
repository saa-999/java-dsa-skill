package dsa.patterns.creational;

import dsa.adt.SymbolTable;
import dsa.hash.ChainingHashMap;
import dsa.tree.RedBlackTree;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Factory Method (GoF p. 107): a class defers to subclasses the choice of which object to create.
 *
 * <p>Example: the word-counting algorithm is the same for every counter; only the table it counts into differs.
 * {@link #createTable()} is the factory method. The unordered counter uses a hash table (fast); the sorted counter uses
 * a red-black tree, so its {@link #words()} come out alphabetically at no extra cost.
 *
 * <p>Familiar instances in the JDK: {@code Iterable.iterator()} (each collection creates its own iterator type),
 * {@code Collection.stream()}.
 *
 * <p>Modern alternative: pass a {@code Supplier<SymbolTable<String, Integer>>} to a final class instead of
 * subclassing. Prefer that when the only variation is the created object (composition over inheritance).
 */
public abstract class FactoryMethodWordCounter {

    private SymbolTable<String, Integer> counts;

    /**
     * The factory method. It is called lazily, on first use, and never from the constructor: calling an overridable
     * method during construction would run subclass code before the subclass is initialised (CERT MET05-J;
     * javac -Xlint reports it as "this-escape").
     */
    protected abstract SymbolTable<String, Integer> createTable();

    private SymbolTable<String, Integer> table() {
        if (counts == null) {
            counts = createTable();
        }
        return counts;
    }

    public final void addText(String text) {
        if (text == null) {
            throw new IllegalArgumentException("text must not be null");
        }
        for (String raw : text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) {
            if (raw.isEmpty()) {
                continue;
            }
            Integer c = table().get(raw);
            table().put(raw, c == null ? 1 : c + 1);
        }
    }

    public final int count(String word) {
        if (word == null) {
            throw new IllegalArgumentException("word must not be null");
        }
        Integer c = table().get(word.toLowerCase(Locale.ROOT));
        return c == null ? 0 : c;
    }

    /** Words in the table's natural iteration order. */
    public final List<String> words() {
        List<String> out = new ArrayList<>();
        table().keys().forEach(out::add);
        return out;
    }

    public static final class Unordered extends FactoryMethodWordCounter {
        @Override
        protected SymbolTable<String, Integer> createTable() { return new ChainingHashMap<>(); }
    }

    public static final class Sorted extends FactoryMethodWordCounter {
        @Override
        protected SymbolTable<String, Integer> createTable() { return new RedBlackTree<>(); }
    }
}
