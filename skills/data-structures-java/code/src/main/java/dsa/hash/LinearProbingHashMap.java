package dsa.hash;

import dsa.adt.SymbolTable;

import java.util.ArrayList;
import java.util.List;

/**
 * Open-addressing hash map with linear probing: all entries live in the array itself. On a collision, try the next
 * slot, then the next, wrapping around, until an empty slot is found.
 *
 * <h2>Why choose it</h2>
 * No node objects: two parallel arrays, so far less memory and excellent cache behaviour (probing touches
 * neighbouring slots, often in the same cache line). It is the fastest simple hash table in practice when the
 * load factor is kept low.
 *
 * <h2>The cost of clustering</h2>
 * Occupied slots form runs ("clusters"); a key hashing anywhere into a run must walk to its end, which makes the
 * run longer. Knuth's analysis: expected probes ≈ ½(1 + 1/(1-α)²) for a miss and ½(1 + 1/(1-α)) for a hit.
 * At α = 1/2 a miss costs 2.5 probes; at α = 0.9 it costs 50.5. So this table keeps α between 1/8 and 1/2.
 *
 * <h2>Deletion without tombstones</h2>
 * Simply emptying a slot would break searches for keys that probed past it. Instead (Sedgewick &amp; Wayne §3.4)
 * we empty the slot and re-insert every key in the rest of its cluster. Cost is proportional to the cluster
 * length, O(1) expected at α ≤ 1/2. The alternative, tombstone markers, keeps deletes cheap but lets dead slots
 * accumulate until a rebuild.
 *
 * <h2>Invariant</h2>
 * For every stored key k at slot j, every slot from {@code home(k)} to j (cyclically) is occupied.
 * Otherwise a search for k would stop early at an empty slot and wrongly report "absent".
 *
 * @param <K> key type
 * @param <V> value type
 */
public final class LinearProbingHashMap<K, V> implements SymbolTable<K, V> {

    private static final int MIN_CAPACITY = 16;

    private K[] keys;
    private V[] vals;
    private int size;

    public LinearProbingHashMap() {
        allocate(MIN_CAPACITY);
    }

    @SuppressWarnings("unchecked")
    private void allocate(int capacity) {
        keys = (K[]) new Object[capacity];
        vals = (V[]) new Object[capacity];
    }

    private int home(Object key) {
        int h = key.hashCode();
        h ^= h >>> 16;          // same spreading idea as java.util.HashMap.hash()
        h *= 0x9E3779B9;        // Fibonacci hashing multiplier: scatters consecutive integers
        return (h ^ (h >>> 16)) & (keys.length - 1);
    }

    private int nextSlot(int i) {
        return (i + 1) & (keys.length - 1);
    }

    @Override
    public V get(K key) {
        requireKey(key);
        for (int i = home(key); keys[i] != null; i = nextSlot(i)) {
            if (keys[i].equals(key)) {
                return vals[i];
            }
        }
        return null; // reached an empty slot: by the invariant, the key cannot be further along
    }

    @Override
    public void put(K key, V value) {
        requireKey(key);
        if (value == null) {
            throw new IllegalArgumentException("value must not be null");
        }
        if (size + 1 > keys.length / 2) {
            resize(keys.length * 2); // keep α ≤ 1/2 so that an empty slot always exists and probes stay short
        }
        int i = home(key);
        for (; keys[i] != null; i = nextSlot(i)) {
            if (keys[i].equals(key)) {
                vals[i] = value;
                return;
            }
        }
        keys[i] = key;
        vals[i] = value;
        size++;
    }

    @Override
    public V remove(K key) {
        requireKey(key);
        int i = home(key);
        while (keys[i] != null && !keys[i].equals(key)) {
            i = nextSlot(i);
        }
        if (keys[i] == null) {
            return null;
        }
        V removed = vals[i];
        keys[i] = null;
        vals[i] = null;
        size--;
        // Re-insert the rest of the cluster so no key is cut off from its home slot.
        i = nextSlot(i);
        while (keys[i] != null) {
            K k = keys[i];
            V v = vals[i];
            keys[i] = null;
            vals[i] = null;
            size--;
            reinsert(k, v);
            i = nextSlot(i);
        }
        if (keys.length > MIN_CAPACITY && size <= keys.length / 8) {
            resize(keys.length / 2);
        }
        return removed;
    }

    private void reinsert(K key, V value) {
        int i = home(key);
        while (keys[i] != null) {
            i = nextSlot(i);
        }
        keys[i] = key;
        vals[i] = value;
        size++;
    }

    private void resize(int capacity) {
        K[] oldKeys = keys;
        V[] oldVals = vals;
        allocate(capacity);
        size = 0;
        for (int i = 0; i < oldKeys.length; i++) {
            if (oldKeys[i] != null) {
                reinsert(oldKeys[i], oldVals[i]);
            }
        }
    }

    @Override
    public int size() { return size; }

    @Override
    public Iterable<K> keys() {
        List<K> out = new ArrayList<>(size);
        for (K k : keys) {
            if (k != null) {
                out.add(k);
            }
        }
        return out;
    }

    private static void requireKey(Object key) {
        if (key == null) {
            throw new IllegalArgumentException("key must not be null");
        }
    }

    void checkInvariants() {
        int count = 0;
        for (int j = 0; j < keys.length; j++) {
            if (keys[j] == null) {
                continue;
            }
            count++;
            for (int i = home(keys[j]); i != j; i = nextSlot(i)) {
                if (keys[i] == null) {
                    throw new IllegalStateException("key at " + j + " unreachable from its home slot");
                }
            }
        }
        if (count != size || size > keys.length / 2) {
            throw new IllegalStateException("size or load factor invariant broken");
        }
    }
}
