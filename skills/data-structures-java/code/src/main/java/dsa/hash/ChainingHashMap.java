package dsa.hash;

import dsa.adt.SymbolTable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Hash map with separate chaining: each bucket holds a singly linked list of the entries that hash to it.
 *
 * <h2>How a key finds its bucket</h2>
 * <ol>
 *   <li>{@code key.hashCode()} — supplied by the key's class (must agree with {@code equals}).</li>
 *   <li>{@link #spread(int)} mixes the bits so that keys differing only in high bits do not all collide.
 *       This matters because step 3 keeps only the low bits.</li>
 *   <li>{@code index = h & (capacity - 1)} — capacity is a power of two, so this equals {@code h mod capacity}
 *       but is never negative. ({@code Math.abs(h) % m} is a known bug: {@code Math.abs(Integer.MIN_VALUE)} is
 *       negative.)</li>
 * </ol>
 *
 * <h2>Costs</h2>
 * With load factor α = n/m kept ≤ 0.75, expected chain length is O(1 + α) = O(1), so get/put/remove are
 * O(1) expected. Worst case (all keys in one bucket) is O(n). Resizing doubles m and rehashes every entry,
 * O(n) for that call but O(1) amortized per insertion (same argument as the dynamic array).
 *
 * <h2>Security: hash flooding (CWE-407)</h2>
 * If an attacker can choose keys (form field names, JSON keys), they can send many keys with the same
 * {@code hashCode()} — for strings this is easy, e.g. "Aa" and "BB" collide, and so do all 2^k concatenations
 * of them. Every insert then walks one long chain: n inserts cost Θ(n²) and one request can burn seconds of CPU
 * (Crosby &amp; Wallach, 2003). Mixing with a per-instance random seed (done below) defeats attacks that rely on
 * a known bucket layout, but <b>not</b> keys with identical hashCode values. Real defenses:
 * {@code java.util.HashMap} turns long chains into red-black trees when keys are Comparable (O(log n) worst case),
 * and servers cap the number of parameters per request. See references/security/03-data-structure-attacks.md.
 *
 * @param <K> key type with consistent {@code equals} and {@code hashCode}
 * @param <V> value type
 */
public final class ChainingHashMap<K, V> implements SymbolTable<K, V> {

    private static final int MIN_CAPACITY = 16;
    private static final int MAX_CAPACITY = 1 << 30;
    private static final double MAX_LOAD = 0.75;

    private static final class Node<K, V> {
        final K key;
        final int hash;   // cached: avoids recomputing hashCode during resize and speeds up mismatch checks
        V value;
        Node<K, V> next;

        Node(K key, int hash, V value, Node<K, V> next) {
            this.key = key;
            this.hash = hash;
            this.value = value;
            this.next = next;
        }
    }

    private Node<K, V>[] table;
    private int size;
    private final int seed = ThreadLocalRandom.current().nextInt();

    public ChainingHashMap() {
        table = newTable(MIN_CAPACITY);
    }

    @SuppressWarnings("unchecked")
    private static <K, V> Node<K, V>[] newTable(int capacity) {
        return (Node<K, V>[]) new Node<?, ?>[capacity];
    }

    /** Mixes all 32 bits into the low bits (finalizer step of MurmurHash3), plus a per-instance seed. */
    private int spread(int h) {
        h ^= seed;
        h ^= h >>> 16;
        h *= 0x85ebca6b;
        h ^= h >>> 13;
        h *= 0xc2b2ae35;
        h ^= h >>> 16;
        return h;
    }

    private int indexFor(int hash, int capacity) {
        return hash & (capacity - 1);
    }

    @Override
    public V get(K key) {
        requireKey(key);
        int h = spread(key.hashCode());
        for (Node<K, V> x = table[indexFor(h, table.length)]; x != null; x = x.next) {
            // Compare the cached hash first: an int comparison rejects most mismatches before calling equals.
            if (x.hash == h && x.key.equals(key)) {
                return x.value;
            }
        }
        return null;
    }

    @Override
    public void put(K key, V value) {
        requireKey(key);
        if (value == null) {
            throw new IllegalArgumentException("value must not be null");
        }
        int h = spread(key.hashCode());
        int i = indexFor(h, table.length);
        for (Node<K, V> x = table[i]; x != null; x = x.next) {
            if (x.hash == h && x.key.equals(key)) {
                x.value = value;
                return;
            }
        }
        table[i] = new Node<>(key, h, value, table[i]); // insert at chain head: O(1)
        size++;
        if (size > MAX_LOAD * table.length && table.length < MAX_CAPACITY) {
            resize(table.length * 2);
        }
    }

    @Override
    public V remove(K key) {
        requireKey(key);
        int h = spread(key.hashCode());
        int i = indexFor(h, table.length);
        Node<K, V> prev = null;
        for (Node<K, V> x = table[i]; x != null; prev = x, x = x.next) {
            if (x.hash == h && x.key.equals(key)) {
                if (prev == null) {
                    table[i] = x.next;
                } else {
                    prev.next = x.next;
                }
                size--;
                return x.value;
            }
        }
        return null;
    }

    /** Rehash: every entry moves to {@code hash & (newCapacity - 1)}. Cached hashes make this cheap. */
    private void resize(int newCapacity) {
        Node<K, V>[] old = table;
        Node<K, V>[] fresh = newTable(newCapacity);
        for (Node<K, V> head : old) {
            Node<K, V> x = head;
            while (x != null) {
                Node<K, V> next = x.next;
                int j = indexFor(x.hash, newCapacity);
                x.next = fresh[j];
                fresh[j] = x;
                x = next;
            }
        }
        table = fresh;
    }

    @Override
    public int size() { return size; }

    @Override
    public Iterable<K> keys() {
        List<K> out = new ArrayList<>(size);
        for (Node<K, V> head : table) {
            for (Node<K, V> x = head; x != null; x = x.next) {
                out.add(x.key);
            }
        }
        return out;
    }

    /** Length of the longest chain; useful to observe clustering in tests and experiments. */
    int longestChain() {
        int best = 0;
        for (Node<K, V> head : table) {
            int len = 0;
            for (Node<K, V> x = head; x != null; x = x.next) {
                len++;
            }
            best = Math.max(best, len);
        }
        return best;
    }

    private static void requireKey(Object key) {
        if (key == null) {
            throw new IllegalArgumentException("key must not be null");
        }
    }

    void checkInvariants() {
        int count = 0;
        for (int i = 0; i < table.length; i++) {
            for (Node<K, V> x = table[i]; x != null; x = x.next) {
                if (indexFor(x.hash, table.length) != i || x.hash != spread(x.key.hashCode())) {
                    throw new IllegalStateException("entry in wrong bucket");
                }
                count++;
            }
        }
        if (count != size) {
            throw new IllegalStateException("size mismatch");
        }
        if (Integer.bitCount(table.length) != 1) {
            throw new IllegalStateException("capacity not a power of two");
        }
    }
}
