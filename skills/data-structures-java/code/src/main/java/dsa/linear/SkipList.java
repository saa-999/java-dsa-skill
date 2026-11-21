package dsa.linear;

import dsa.adt.OrderedSymbolTable;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.SplittableRandom;

/**
 * Skip list (Pugh, 1990): a sorted linked list with extra "express lanes".
 *
 * <h2>Idea</h2>
 * Level 0 is an ordinary sorted linked list of all keys. Each node is promoted to the next level with probability
 * 1/2, so level 1 has about n/2 nodes, level 2 about n/4, and so on. A search starts on the top level, moves right
 * while the next key is smaller, then drops down. Expected work per level is about 2 steps and there are about
 * log₂ n levels, so search, insert and delete are O(log n) <b>expected</b>.
 *
 * <h2>Why choose it over a balanced tree</h2>
 * Much simpler code (no rotations), and it is easy to make concurrent: Java's
 * {@code ConcurrentSkipListMap} is a lock-free skip list. The price is randomness: the bound is expected, not
 * worst-case, and extra pointers cost memory (2n expected).
 *
 * <h2>Security note</h2>
 * The coin flips must not be predictable or controllable by an attacker, or they could force a degenerate shape.
 * Here the generator is internal and seeded per instance; never derive levels from key values.
 *
 * @param <K> key type
 * @param <V> value type
 */
public final class SkipList<K extends Comparable<? super K>, V> implements OrderedSymbolTable<K, V> {

    private static final int MAX_LEVEL = 32; // enough for 2^32 keys at p = 1/2

    private static final class Node<K, V> {
        final K key;
        V value;
        final Node<K, V>[] next;

        @SuppressWarnings("unchecked") // generic array creation; the array never escapes this class
        Node(K key, V value, int levels) {
            this.key = key;
            this.value = value;
            this.next = (Node<K, V>[]) new Node<?, ?>[levels];
        }
    }

    private final Node<K, V> head = new Node<>(null, null, MAX_LEVEL); // sentinel with no key
    private final SplittableRandom random;
    private int levels = 1; // number of levels currently in use
    private int size;

    public SkipList() {
        this(new SplittableRandom());
    }

    /** Injecting the random source makes tests reproducible (and is a small Strategy pattern). */
    public SkipList(SplittableRandom random) {
        this.random = random;
    }

    @Override
    public int size() { return size; }

    /** Number of levels: geometric distribution, max of n coin-flip runs, expected ≈ log₂ n. */
    private int randomLevel() {
        int level = 1;
        while (level < MAX_LEVEL && random.nextBoolean()) {
            level++;
        }
        return level;
    }

    /**
     * Fills {@code update[i]} with the last node on level i whose key is &lt; {@code key}.
     * Those are exactly the nodes whose pointers change on insert or delete.
     */
    private Node<K, V> findPredecessors(K key, Node<K, V>[] update) {
        Node<K, V> x = head;
        for (int i = levels - 1; i >= 0; i--) {
            while (x.next[i] != null && x.next[i].key.compareTo(key) < 0) {
                x = x.next[i];
            }
            if (update != null) {
                update[i] = x;
            }
        }
        return x.next[0]; // first node with key >= key, or null
    }

    @Override
    public V get(K key) {
        requireKey(key);
        Node<K, V> x = findPredecessors(key, null);
        return (x != null && x.key.compareTo(key) == 0) ? x.value : null;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void put(K key, V value) {
        requireKey(key);
        if (value == null) {
            throw new IllegalArgumentException("value must not be null");
        }
        Node<K, V>[] update = (Node<K, V>[]) new Node<?, ?>[MAX_LEVEL];
        Node<K, V> x = findPredecessors(key, update);
        if (x != null && x.key.compareTo(key) == 0) {
            x.value = value; // replace: keys are unique
            return;
        }
        int lvl = randomLevel();
        if (lvl > levels) {
            for (int i = levels; i < lvl; i++) {
                update[i] = head; // new levels start from the head sentinel
            }
            levels = lvl;
        }
        Node<K, V> node = new Node<>(key, value, lvl);
        for (int i = 0; i < lvl; i++) {
            node.next[i] = update[i].next[i];
            update[i].next[i] = node;
        }
        size++;
    }

    @Override
    @SuppressWarnings("unchecked")
    public V remove(K key) {
        requireKey(key);
        Node<K, V>[] update = (Node<K, V>[]) new Node<?, ?>[MAX_LEVEL];
        Node<K, V> x = findPredecessors(key, update);
        if (x == null || x.key.compareTo(key) != 0) {
            return null;
        }
        for (int i = 0; i < x.next.length; i++) {
            update[i].next[i] = x.next[i];
        }
        while (levels > 1 && head.next[levels - 1] == null) {
            levels--; // drop empty top levels so searches do not waste steps
        }
        size--;
        return x.value;
    }

    @Override
    public K min() {
        if (size == 0) {
            throw new NoSuchElementException("empty");
        }
        return head.next[0].key;
    }

    @Override
    public K max() {
        if (size == 0) {
            throw new NoSuchElementException("empty");
        }
        Node<K, V> x = head;
        for (int i = levels - 1; i >= 0; i--) {
            while (x.next[i] != null) {
                x = x.next[i];
            }
        }
        return x.key;
    }

    @Override
    public K floor(K key) {
        requireKey(key);
        Node<K, V> x = head;
        for (int i = levels - 1; i >= 0; i--) {
            while (x.next[i] != null && x.next[i].key.compareTo(key) <= 0) {
                x = x.next[i];
            }
        }
        return x == head ? null : x.key;
    }

    @Override
    public K ceiling(K key) {
        requireKey(key);
        Node<K, V> x = findPredecessors(key, null);
        return x == null ? null : x.key;
    }

    @Override
    public Iterable<K> keys() {
        List<K> out = new ArrayList<>(size);
        for (Node<K, V> x = head.next[0]; x != null; x = x.next[0]) {
            out.add(x.key);
        }
        return out;
    }

    private static void requireKey(Object key) {
        if (key == null) {
            throw new IllegalArgumentException("key must not be null");
        }
    }

    /** Every level must be sorted and be a subsequence of the level below. */
    void checkInvariants() {
        for (int i = 0; i < levels; i++) {
            K prev = null;
            for (Node<K, V> x = head.next[i]; x != null; x = x.next[i]) {
                if (prev != null && prev.compareTo(x.key) >= 0) {
                    throw new IllegalStateException("level " + i + " not strictly increasing");
                }
                prev = x.key;
            }
        }
        int count = 0;
        for (Node<K, V> x = head.next[0]; x != null; x = x.next[0]) {
            count++;
        }
        if (count != size) {
            throw new IllegalStateException("size mismatch");
        }
    }
}
