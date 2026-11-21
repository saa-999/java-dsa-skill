package dsa.patterns.structural;

import dsa.adt.SymbolTable;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Proxy (GoF p. 207): a stand-in object that controls access to another object with the same interface.
 *
 * <p>Two common kinds shown here:
 * <ul>
 *   <li><b>Virtual proxy</b> ({@link Lazy}): delay an expensive creation (loading a large index from disk) until the
 *       first real use; callers never know.</li>
 *   <li><b>Protection proxy</b> ({@link ReadOnly}): hand untrusted code a view that can read but not modify.</li>
 * </ul>
 * Others: remote proxy (RMI stubs, HTTP clients), caching proxy, smart reference (reference counting).
 *
 * <p>Proxy vs Decorator: both wrap an object with the same interface. A decorator <i>adds</i> behaviour and is usually
 * composed by the client; a proxy <i>controls access</i> and often creates or owns the real subject itself.
 */
public final class ProxyLazyTable {

    private ProxyLazyTable() { }

    /** Virtual proxy. Not thread-safe; wrap creation in synchronization or a holder idiom if shared. */
    public static final class Lazy<K, V> implements SymbolTable<K, V> {
        private final Supplier<? extends SymbolTable<K, V>> loader;
        private SymbolTable<K, V> real;
        private int loads;

        public Lazy(Supplier<? extends SymbolTable<K, V>> loader) {
            this.loader = Objects.requireNonNull(loader, "loader");
        }

        private SymbolTable<K, V> real() {
            if (real == null) {
                real = Objects.requireNonNull(loader.get(), "loader returned null");
                loads++;
            }
            return real;
        }

        public boolean isLoaded() { return real != null; }

        int loads() { return loads; }

        @Override
        public void put(K key, V value) { real().put(key, value); }

        @Override
        public V get(K key) { return real().get(key); }

        @Override
        public V remove(K key) { return real().remove(key); }

        @Override
        public int size() { return real().size(); }

        @Override
        public Iterable<K> keys() { return real().keys(); }
    }

    /** Protection proxy: all writes are refused. */
    public static final class ReadOnly<K, V> implements SymbolTable<K, V> {
        private final SymbolTable<K, V> real;

        public ReadOnly(SymbolTable<K, V> real) {
            this.real = Objects.requireNonNull(real, "real");
        }

        @Override
        public void put(K key, V value) { throw new UnsupportedOperationException("read-only view"); }

        @Override
        public V remove(K key) { throw new UnsupportedOperationException("read-only view"); }

        @Override
        public V get(K key) { return real.get(key); }

        @Override
        public int size() { return real.size(); }

        @Override
        public Iterable<K> keys() {
            java.util.List<K> copy = new java.util.ArrayList<>();
            real.keys().forEach(copy::add);
            return java.util.Collections.unmodifiableList(copy); // keys() must not open a back door either
        }
    }
}
