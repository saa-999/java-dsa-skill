package dsa.adt;

/**
 * A symbol table whose keys have a total order, which unlocks order-based queries.
 *
 * <p>Why a separate interface instead of adding these methods to {@link SymbolTable}?
 * Interface Segregation (the "I" in SOLID): a hash table cannot answer {@code floor} efficiently,
 * so it should not be forced to implement it. Search trees implement this richer interface;
 * hash tables implement only {@link SymbolTable}.
 *
 * <p>The bound {@code K extends Comparable<? super K>} accepts types whose {@code compareTo} is declared
 * in a superclass (for example {@code java.sql.Timestamp} via {@code java.util.Date}). Writing
 * {@code Comparable<K>} would wrongly reject them.
 *
 * @param <K> key type with a natural order consistent with equals
 * @param <V> value type
 */
public interface OrderedSymbolTable<K extends Comparable<? super K>, V> extends SymbolTable<K, V> {

    /** Smallest key. @throws java.util.NoSuchElementException if empty */
    K min();

    /** Largest key. @throws java.util.NoSuchElementException if empty */
    K max();

    /** Largest key less than or equal to {@code key}, or {@code null} if none. */
    K floor(K key);

    /** Smallest key greater than or equal to {@code key}, or {@code null} if none. */
    K ceiling(K key);

    /** Keys in ascending order. */
    @Override
    Iterable<K> keys();
}
