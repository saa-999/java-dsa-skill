package dsa.patterns.structural;

import dsa.adt.SymbolTable;

import java.util.Objects;

/**
 * Decorator (GoF p. 175): attach responsibilities to an object dynamically by wrapping it in an object with the same interface.
 *
 * <p>Example: two decorators for any {@link SymbolTable}:
 * <ul>
 *   <li>{@link Bounded} — refuses new keys beyond a limit: protects a map filled from untrusted input from growing
 *       without bound (CWE-770).</li>
 *   <li>{@link Counting} — counts lookups and hits, for measuring a cache.</li>
 * </ul>
 * They stack in any order: {@code new Counting<>(new Bounded<>(new ChainingHashMap<>(), 1000))}.
 * Subclassing each map for each feature would need a class per combination.
 *
 * <p>JDK examples: {@code BufferedInputStream} around any {@code InputStream}; {@code Collections.unmodifiableMap} and
 * {@code Collections.synchronizedMap} around any {@code Map}.
 *
 * <p>Cost: many small objects and an identity problem — a decorated object is not {@code ==} to the original.
 */
public final class DecoratorSymbolTable {

    private DecoratorSymbolTable() { }

    /** Base decorator: forwards everything. Concrete decorators override only what they change. */
    public abstract static class Forwarding<K, V> implements SymbolTable<K, V> {
        protected final SymbolTable<K, V> inner;

        protected Forwarding(SymbolTable<K, V> inner) {
            this.inner = Objects.requireNonNull(inner, "inner");
        }

        @Override
        public void put(K key, V value) { inner.put(key, value); }

        @Override
        public V get(K key) { return inner.get(key); }

        @Override
        public V remove(K key) { return inner.remove(key); }

        @Override
        public int size() { return inner.size(); }

        @Override
        public Iterable<K> keys() { return inner.keys(); }
    }

    public static final class Bounded<K, V> extends Forwarding<K, V> {
        private final int maxSize;

        public Bounded(SymbolTable<K, V> inner, int maxSize) {
            super(inner);
            if (maxSize <= 0) {
                throw new IllegalArgumentException("maxSize must be positive");
            }
            this.maxSize = maxSize;
        }

        @Override
        public void put(K key, V value) {
            if (inner.size() >= maxSize && !inner.containsKey(key)) {
                throw new IllegalStateException("table is full (" + maxSize + " keys)");
            }
            inner.put(key, value); // replacing an existing key is always allowed
        }
    }

    public static final class Counting<K, V> extends Forwarding<K, V> {
        private long lookups;
        private long hits;

        public Counting(SymbolTable<K, V> inner) {
            super(inner);
        }

        @Override
        public V get(K key) {
            lookups++;
            V v = inner.get(key);
            if (v != null) {
                hits++;
            }
            return v;
        }

        public long lookups() { return lookups; }

        public long hits() { return hits; }
    }
}
