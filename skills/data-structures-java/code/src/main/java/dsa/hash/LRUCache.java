package dsa.hash;

import java.util.HashMap;
import java.util.Map;

/**
 * Least-recently-used cache with a fixed capacity: O(1) get and put.
 *
 * <h2>Why two structures</h2>
 * <ul>
 *   <li>A hash map answers "where is key k?" in O(1) — but has no notion of order.</li>
 *   <li>A doubly linked list keeps recency order and can move or remove a known node in O(1) — but cannot find
 *       a node by key quickly.</li>
 * </ul>
 * Together: the map points to list nodes. On every access, unlink the node and put it at the front. When full,
 * evict the node at the back. Combining structures so each covers the other's weakness is a core design skill.
 *
 * <p>In production Java you can get the same behaviour from
 * {@code new LinkedHashMap<>(16, 0.75f, true)} plus an override of {@code removeEldestEntry}.
 *
 * <p>Security relevance: an unbounded cache is a memory leak and a denial-of-service lever (CWE-770, CERT
 * MSC05-J). A bound plus an eviction policy is the fix.
 *
 * <p>Not thread-safe; wrap it with a lock or use a concurrent cache library when shared.
 *
 * @param <K> key type
 * @param <V> value type
 */
public final class LRUCache<K, V> {

    private static final class Node<K, V> {
        K key;
        V value;
        Node<K, V> prev;
        Node<K, V> next;

        Node(K key, V value) {
            this.key = key;
            this.value = value;
        }
    }

    private final int capacity;
    private final Map<K, Node<K, V>> index;
    private final Node<K, V> head = new Node<>(null, null); // most recent side (sentinel)
    private final Node<K, V> tail = new Node<>(null, null); // least recent side (sentinel)

    public LRUCache(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        this.capacity = capacity;
        // Pre-size so the map never rehashes: expected entries / load factor, rounded up.
        this.index = new HashMap<>((int) Math.ceil(capacity / 0.75) + 1);
        head.next = tail;
        tail.prev = head;
    }

    /** @return the cached value, or null; marks the key as most recently used. */
    public V get(K key) {
        Node<K, V> node = index.get(key);
        if (node == null) {
            return null;
        }
        moveToFront(node);
        return node.value;
    }

    public void put(K key, V value) {
        if (key == null || value == null) {
            throw new IllegalArgumentException("null keys and values are not allowed");
        }
        Node<K, V> node = index.get(key);
        if (node != null) {
            node.value = value;
            moveToFront(node);
            return;
        }
        if (index.size() == capacity) {
            Node<K, V> lru = tail.prev;
            unlink(lru);
            index.remove(lru.key);
        }
        node = new Node<>(key, value);
        linkFront(node);
        index.put(key, node);
    }

    public int size() { return index.size(); }

    private void moveToFront(Node<K, V> node) {
        unlink(node);
        linkFront(node);
    }

    private void linkFront(Node<K, V> node) {
        node.prev = head;
        node.next = head.next;
        head.next.prev = node;
        head.next = node;
    }

    private void unlink(Node<K, V> node) {
        node.prev.next = node.next;
        node.next.prev = node.prev;
        node.prev = null;
        node.next = null;
    }

    /** Keys from most to least recently used — for tests. */
    java.util.List<K> keysByRecency() {
        java.util.List<K> out = new java.util.ArrayList<>();
        for (Node<K, V> x = head.next; x != tail; x = x.next) {
            out.add(x.key);
        }
        return out;
    }
}
