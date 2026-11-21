package dsa.patterns.creational;

import dsa.adt.Queue;
import dsa.adt.SymbolTable;
import dsa.hash.ChainingHashMap;
import dsa.linear.CircularDeque;
import dsa.linear.LinkedQueue;
import dsa.tree.RedBlackTree;

/**
 * Abstract Factory (GoF p. 87): an interface for creating <b>families</b> of related objects without naming their
 * concrete classes.
 *
 * <p>Example: a component needs a map and a work queue that should "match" — either a fast unordered family
 * (hash map + ring buffer) or a predictable ordered family (red-black tree + linked queue with O(1) worst case).
 * The client receives one factory and can never mix a map from one family with a queue from the other.
 *
 * <p>When it is overkill: if there is only one family, or products do not need to match, a plain constructor or a
 * single factory method is enough. In modern Java a family is often just a record of {@code Supplier}s.
 */
public final class AbstractFactoryCollections {

    private AbstractFactoryCollections() { }

    /** The abstract factory: one creation method per product in the family. */
    public interface CollectionFamily {
        <K extends Comparable<? super K>, V> SymbolTable<K, V> newTable();

        <E> Queue<E> newQueue();

        String describe();
    }

    /** Concrete factory 1: expected O(1) operations, no ordering. */
    public static final class FastFamily implements CollectionFamily {
        @Override
        public <K extends Comparable<? super K>, V> SymbolTable<K, V> newTable() { return new ChainingHashMap<>(); }

        @Override
        public <E> Queue<E> newQueue() { return new CircularDeque<>(); }

        @Override
        public String describe() { return "fast: hash table + ring buffer"; }
    }

    /** Concrete factory 2: O(log n) worst-case ordered map, O(1) worst-case queue (no resize spikes). */
    public static final class PredictableFamily implements CollectionFamily {
        @Override
        public <K extends Comparable<? super K>, V> SymbolTable<K, V> newTable() { return new RedBlackTree<>(); }

        @Override
        public <E> Queue<E> newQueue() { return new LinkedQueue<>(); }

        @Override
        public String describe() { return "predictable: red-black tree + linked queue"; }
    }

    /** A client written only against the abstract types. */
    public static int processJobs(CollectionFamily family, String... jobs) {
        Queue<String> pending = family.newQueue();
        SymbolTable<String, Integer> seen = family.newTable();
        for (String job : jobs) {
            if (!seen.containsKey(job)) {
                seen.put(job, 1);
                pending.enqueue(job);
            }
        }
        int processed = 0;
        while (!pending.isEmpty()) {
            pending.dequeue();
            processed++;
        }
        return processed; // number of distinct jobs
    }
}
