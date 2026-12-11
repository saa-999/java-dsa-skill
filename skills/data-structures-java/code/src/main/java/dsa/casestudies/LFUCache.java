package dsa.casestudies;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;

/**
 * Least-frequently-used cache with O(1) get and put. Among keys with the same use count, the least recently
 * used is evicted first.
 *
 * <h2>Design (see references/examples/design-case-studies.md §6)</h2>
 * <ul>
 *   <li>Priority queue keyed by (count, last use): O(log n) per access, and changing a key's priority needs
 *       remove-and-reinsert, O(n) with {@code java.util.PriorityQueue}.</li>
 *   <li><b>Buckets by count (chosen, after Shah, Mitra and Matani, 2010)</b>: a map count → keys in recency
 *       order, plus the smallest non-empty count. An access moves a key from bucket c to bucket c + 1, which is
 *       O(1). The minimum only changes by +1 on access (when bucket min empties) or resets to 1 on insert, so
 *       it never needs a search.</li>
 * </ul>
 * {@link LinkedHashSet} gives each bucket O(1) add, remove and "oldest element", which is exactly the queue
 * with arbitrary removal that the design needs.
 *
 * <p>Compare {@link dsa.hash.LRUCache}: LRU forgets a key that was popular an hour ago after one scan; LFU keeps
 * it but can hold stale favourites forever. Real caches mix both (for example W-TinyLFU in Caffeine).
 *
 * <p>Not thread-safe.
 */
public final class LFUCache<K, V> {

    private final int capacity;
    private final Map<K, V> values = new HashMap<>();
    private final Map<K, Integer> counts = new HashMap<>();
    private final Map<Integer, LinkedHashSet<K>> buckets = new HashMap<>();
    private int minCount;

    public LFUCache(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        this.capacity = capacity;
    }

    /** The value, or null; counts as one use. O(1) average. */
    public V get(K key) {
        V v = values.get(key);
        if (v != null) {
            touch(key);
        }
        return v;
    }

    /** Inserts or replaces; a replace counts as one use. O(1) average. */
    public void put(K key, V value) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        if (values.containsKey(key)) {
            values.put(key, value);
            touch(key);
            return;
        }
        if (values.size() == capacity) {
            evict();
        }
        values.put(key, value);
        counts.put(key, 1);
        buckets.computeIfAbsent(1, c -> new LinkedHashSet<>()).add(key);
        minCount = 1;
    }

    public int size() {
        return values.size();
    }

    /** Use count of a cached key, or 0. */
    public int useCount(K key) {
        return counts.getOrDefault(key, 0);
    }

    private void touch(K key) {
        int c = counts.get(key);
        LinkedHashSet<K> bucket = buckets.get(c);
        bucket.remove(key);
        if (bucket.isEmpty()) {
            buckets.remove(c); // do not keep empty buckets: memory would grow with the highest count ever seen
            if (minCount == c) {
                minCount = c + 1;
            }
        }
        counts.put(key, c + 1);
        buckets.computeIfAbsent(c + 1, x -> new LinkedHashSet<>()).add(key);
    }

    private void evict() {
        LinkedHashSet<K> bucket = buckets.get(minCount);
        Iterator<K> it = bucket.iterator();
        K victim = it.next(); // insertion order: the least recently used key with the lowest count
        it.remove();
        if (bucket.isEmpty()) {
            buckets.remove(minCount);
        }
        values.remove(victim);
        counts.remove(victim);
    }

    void checkInvariants() {
        int inBuckets = 0;
        int lowest = Integer.MAX_VALUE;
        for (Map.Entry<Integer, LinkedHashSet<K>> e : buckets.entrySet()) {
            if (e.getValue().isEmpty()) {
                throw new IllegalStateException("empty bucket kept for count " + e.getKey());
            }
            for (K key : e.getValue()) {
                if (!Objects.equals(counts.get(key), e.getKey())) {
                    throw new IllegalStateException("key " + key + " is in the wrong bucket");
                }
            }
            inBuckets += e.getValue().size();
            lowest = Math.min(lowest, e.getKey());
        }
        if (inBuckets != values.size() || counts.size() != values.size()) {
            throw new IllegalStateException("maps and buckets disagree on size");
        }
        if (!values.isEmpty() && lowest != minCount) {
            throw new IllegalStateException("minCount is " + minCount + ", real minimum " + lowest);
        }
        if (values.size() > capacity) {
            throw new IllegalStateException("over capacity");
        }
    }
}
