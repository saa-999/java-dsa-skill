package dsa.tree;

import dsa.adt.OrderedSymbolTable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Unbalanced binary search tree.
 *
 * <h2>BST property</h2>
 * For every node x: all keys in x.left are smaller than x.key, all keys in x.right are larger.
 * So a search can discard one whole subtree at every step.
 *
 * <h2>Costs — the whole problem in one table</h2>
 * <pre>
 *                     average (random insertion order)    worst (sorted insertion order)
 * get / put / remove  O(log n)  (≈ 1.39 log₂ n compares)   O(n)  — the tree is a linked list
 * min / max / floor   O(log n)                             O(n)
 * keys in order       O(n)                                 O(n)
 * </pre>
 * Inserting 1, 2, 3, ..., n produces a path of height n − 1. Sorted input is common in real data (timestamps,
 * IDs), and an attacker can send it on purpose. That is why production code uses balanced trees
 * ({@link AVLTree}, {@link RedBlackTree}, {@code java.util.TreeMap}).
 *
 * <h2>Engineering choice: everything is iterative</h2>
 * Because the height can be n, recursive methods could overflow the call stack. Every method here loops instead.
 *
 * <h2>Deletion (Hibbard, 1962)</h2>
 * A node with two children is replaced by its successor (the minimum of its right subtree), which has no left
 * child and is therefore easy to unlink.
 *
 * @param <K> key type
 * @param <V> value type
 */
public final class BinarySearchTree<K extends Comparable<? super K>, V> implements OrderedSymbolTable<K, V> {

    private static final class Node<K, V> {
        K key;
        V value;
        Node<K, V> left;
        Node<K, V> right;

        Node(K key, V value) {
            this.key = key;
            this.value = value;
        }
    }

    private Node<K, V> root;
    private int size;

    @Override
    public int size() { return size; }

    @Override
    public V get(K key) {
        requireKey(key);
        Node<K, V> x = root;
        while (x != null) {
            int cmp = key.compareTo(x.key);
            if (cmp == 0) {
                return x.value;
            }
            x = (cmp < 0) ? x.left : x.right;
        }
        return null;
    }

    @Override
    public void put(K key, V value) {
        requireKey(key);
        if (value == null) {
            throw new IllegalArgumentException("value must not be null");
        }
        if (root == null) {
            root = new Node<>(key, value);
            size++;
            return;
        }
        Node<K, V> x = root;
        while (true) {
            int cmp = key.compareTo(x.key);
            if (cmp == 0) {
                x.value = value;
                return;
            }
            Node<K, V> child = (cmp < 0) ? x.left : x.right;
            if (child == null) {
                Node<K, V> node = new Node<>(key, value);
                if (cmp < 0) {
                    x.left = node;
                } else {
                    x.right = node;
                }
                size++;
                return;
            }
            x = child;
        }
    }

    @Override
    public V remove(K key) {
        requireKey(key);
        Node<K, V> parent = null;
        Node<K, V> x = root;
        while (x != null) {
            int cmp = key.compareTo(x.key);
            if (cmp == 0) {
                break;
            }
            parent = x;
            x = (cmp < 0) ? x.left : x.right;
        }
        if (x == null) {
            return null;
        }
        V removed = x.value;
        if (x.left != null && x.right != null) {
            // Two children: copy the successor's entry into x, then delete the successor instead.
            Node<K, V> succParent = x;
            Node<K, V> succ = x.right;
            while (succ.left != null) {
                succParent = succ;
                succ = succ.left;
            }
            x.key = succ.key;
            x.value = succ.value;
            parent = succParent;
            x = succ; // now x has at most one child (no left child)
        }
        Node<K, V> child = (x.left != null) ? x.left : x.right;
        if (parent == null) {
            root = child;
        } else if (parent.left == x) {
            parent.left = child;
        } else {
            parent.right = child;
        }
        size--;
        return removed;
    }

    @Override
    public K min() {
        if (root == null) {
            throw new NoSuchElementException("empty tree");
        }
        Node<K, V> x = root;
        while (x.left != null) {
            x = x.left;
        }
        return x.key;
    }

    @Override
    public K max() {
        if (root == null) {
            throw new NoSuchElementException("empty tree");
        }
        Node<K, V> x = root;
        while (x.right != null) {
            x = x.right;
        }
        return x.key;
    }

    /** Remember the last node where we went right: it is the best candidate ≤ key seen so far. */
    @Override
    public K floor(K key) {
        requireKey(key);
        K best = null;
        Node<K, V> x = root;
        while (x != null) {
            int cmp = key.compareTo(x.key);
            if (cmp == 0) {
                return x.key;
            }
            if (cmp < 0) {
                x = x.left;
            } else {
                best = x.key;
                x = x.right;
            }
        }
        return best;
    }

    @Override
    public K ceiling(K key) {
        requireKey(key);
        K best = null;
        Node<K, V> x = root;
        while (x != null) {
            int cmp = key.compareTo(x.key);
            if (cmp == 0) {
                return x.key;
            }
            if (cmp > 0) {
                x = x.right;
            } else {
                best = x.key;
                x = x.left;
            }
        }
        return best;
    }

    /** In-order walk with an explicit stack: ascending keys, safe for any height. */
    @Override
    public Iterable<K> keys() {
        List<K> out = new ArrayList<>(size);
        Deque<Node<K, V>> stack = new ArrayDeque<>();
        Node<K, V> x = root;
        while (x != null || !stack.isEmpty()) {
            while (x != null) {
                stack.push(x);
                x = x.left;
            }
            x = stack.pop();
            out.add(x.key);
            x = x.right;
        }
        return out;
    }

    /** Height in edges, iterative (level by level). */
    public int height() {
        if (root == null) {
            return -1;
        }
        int h = -1;
        Deque<Node<K, V>> q = new ArrayDeque<>();
        q.offer(root);
        while (!q.isEmpty()) {
            h++;
            for (int i = q.size(); i > 0; i--) {
                Node<K, V> n = q.poll();
                if (n.left != null) {
                    q.offer(n.left);
                }
                if (n.right != null) {
                    q.offer(n.right);
                }
            }
        }
        return h;
    }

    private static void requireKey(Object key) {
        if (key == null) {
            throw new IllegalArgumentException("key must not be null");
        }
    }

    /** Checks the BST property with min/max bounds — checking only parent/child pairs is a classic wrong test. */
    void checkInvariants() {
        record Frame<K, V>(Node<K, V> node, K lo, K hi) { }
        Deque<Frame<K, V>> stack = new ArrayDeque<>();
        if (root != null) {
            stack.push(new Frame<>(root, null, null));
        }
        int count = 0;
        while (!stack.isEmpty()) {
            Frame<K, V> f = stack.pop();
            Node<K, V> n = f.node();
            if ((f.lo() != null && n.key.compareTo(f.lo()) <= 0) || (f.hi() != null && n.key.compareTo(f.hi()) >= 0)) {
                throw new IllegalStateException("BST order violated at " + n.key);
            }
            count++;
            if (n.left != null) {
                stack.push(new Frame<>(n.left, f.lo(), n.key));
            }
            if (n.right != null) {
                stack.push(new Frame<>(n.right, n.key, f.hi()));
            }
        }
        if (count != size) {
            throw new IllegalStateException("size mismatch");
        }
    }
}
