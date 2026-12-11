package dsa.casestudies;

import java.util.HashMap;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Key-value store that keeps every version: {@code get(key, t)} returns the value written at the latest time
 * {@code <= t}. Used for configuration history, "as of" queries and snapshot reads.
 *
 * <h2>Design (see references/examples/design-case-studies.md §4)</h2>
 * Two questions: find the key (exact match: hash map, O(1)), then find the version (predecessor search: an
 * ordered structure). For the second:
 * <ul>
 *   <li>ArrayList of (time, value) + binary search: O(1) append and O(log v) read, but only if writes arrive in
 *       time order. One out-of-order write costs O(v).</li>
 *   <li><b>TreeMap (chosen)</b>: O(log v) for both, any write order, {@code floorEntry} answers the query
 *       directly. Costs more memory per version (about 40 bytes per entry vs 4-8 in an array).</li>
 * </ul>
 * If the requirements later guarantee in-order writes, switching the inner map is a private change: callers
 * see only this class (information hiding, Parnas 1972).
 *
 * @param <K> key type (needs correct equals/hashCode)
 * @param <V> value type
 */
public final class VersionedKeyValueStore<K, V> {

    private final Map<K, NavigableMap<Long, V>> history = new HashMap<>();

    /** Writes {@code value} for {@code key} at {@code time}; a second write at the same time replaces the first. */
    public void put(K key, V value, long time) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        history.computeIfAbsent(key, k -> new TreeMap<>()).put(time, value);
    }

    /** The value as of {@code time}, or empty if the key had no version yet. O(1) + O(log v). */
    public Optional<V> get(K key, long time) {
        NavigableMap<Long, V> versions = history.get(key);
        if (versions == null) {
            return Optional.empty();
        }
        Map.Entry<Long, V> e = versions.floorEntry(time);
        return e == null ? Optional.empty() : Optional.of(e.getValue());
    }

    /** The newest value, or empty. */
    public Optional<V> latest(K key) {
        NavigableMap<Long, V> versions = history.get(key);
        return versions == null ? Optional.empty() : Optional.of(versions.lastEntry().getValue());
    }

    /** Drops versions older than the one visible at {@code time}, keeping reads at or after {@code time} correct. */
    public void compactBefore(long time) {
        for (NavigableMap<Long, V> versions : history.values()) {
            Long visible = versions.floorKey(time);
            if (visible != null) {
                versions.headMap(visible, false).clear();
            }
        }
    }

    public int versionCount(K key) {
        NavigableMap<Long, V> versions = history.get(key);
        return versions == null ? 0 : versions.size();
    }
}
