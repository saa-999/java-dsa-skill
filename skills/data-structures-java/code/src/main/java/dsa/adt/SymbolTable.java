package dsa.adt;

/**
 * Symbol table (map / dictionary) abstract data type: associates a value with each key.
 *
 * <p>Design decisions shared by every implementation in this project:
 * <ul>
 *   <li><b>Null keys are rejected</b> with {@link IllegalArgumentException}. A null key cannot be hashed or
 *       compared safely, and allowing it forces special cases into every method.</li>
 *   <li><b>Null values are rejected too.</b> Then {@code get(key) == null} has exactly one meaning:
 *       "the key is absent". {@code java.util.HashMap} allows null values and therefore needs a separate
 *       {@code containsKey} call to tell "absent" from "present with null" — a classic source of bugs.</li>
 *   <li>{@code put} on an existing key replaces the value (no duplicates).</li>
 *   <li>Keys must not be mutated while stored. A key whose {@code hashCode} or {@code compareTo} result
 *       changes after insertion becomes unreachable (CERT MET11-J).</li>
 * </ul>
 *
 * @param <K> key type
 * @param <V> value type
 */
public interface SymbolTable<K, V> {

    /** Inserts or replaces. @throws IllegalArgumentException if key or value is null */
    void put(K key, V value);

    /** @return the value for {@code key}, or {@code null} if absent. @throws IllegalArgumentException if key is null */
    V get(K key);

    /** Removes the key if present. @return the removed value or {@code null}. */
    V remove(K key);

    default boolean containsKey(K key) {
        return get(key) != null;
    }

    int size();

    default boolean isEmpty() {
        return size() == 0;
    }

    /** All keys. Order is implementation defined unless the table is ordered. */
    Iterable<K> keys();
}
