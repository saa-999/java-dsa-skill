package dsa.tree;

import dsa.adt.OrderedSymbolTable;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * AVL tree (Adelson-Velsky &amp; Landis, 1962): a BST that stays balanced.
 *
 * <h2>Balance rule</h2>
 * At every node, the heights of the two subtrees differ by at most 1 (balance factor ∈ {-1, 0, +1}).
 * The fewest nodes an AVL tree of height h can have satisfies N(h) = N(h-1) + N(h-2) + 1 — a Fibonacci-like
 * recurrence — so N(h) grows like φ^h and the height is at most about 1.44·log₂(n+2). Every operation is
 * therefore O(log n) <b>worst case</b>.
 *
 * <h2>Restoring balance: four cases, two rotations</h2>
 * After an insert or delete, walk back up; at the first node whose balance factor becomes ±2:
 * <pre>
 * Left-Left   (bf = +2, left child bf ≥ 0)  → rotate right
 * Right-Right (bf = -2, right child bf ≤ 0) → rotate left
 * Left-Right  (bf = +2, left child bf &lt; 0)  → rotate left at the child, then right at the node
 * Right-Left  (bf = -2, right child bf &gt; 0) → rotate right at the child, then left at the node
 * </pre>
 * A rotation is O(1): three pointer changes and two height updates; it keeps the in-order sequence unchanged.
 *
 * <h2>AVL vs red-black</h2>
 * AVL is more strictly balanced (≈1.44 log n vs ≤2 log n), so lookups are slightly faster; red-black trees do fewer
 * rotations on updates. Read-heavy: AVL. Write-heavy: red-black ({@code java.util.TreeMap} uses red-black).
 *
 * <p>Recursion is safe here because the height is bounded by ~1.44 log₂ n (about 45 for a billion keys).
 *
 * @param <K> key type
 * @param <V> value type
 */
public final class AVLTree<K extends Comparable<? super K>, V> implements OrderedSymbolTable<K, V> {

    private static final class Node<K, V> {
        K key;
        V value;
        int height; // height in edges of the subtree rooted here; a leaf has height 0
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

    private static int height(Node<?, ?> n) { return n == null ? -1 : n.height; }

    private static void update(Node<?, ?> n) { n.height = 1 + Math.max(height(n.left), height(n.right)); }

    private static int balanceFactor(Node<?, ?> n) { return height(n.left) - height(n.right); }

    /*
     *        y                x
     *       / \              / \
     *      x   C    ==>     A   y
     *     / \                  / \
     *    A   B                B   C
     * Order A < x < B < y < C is preserved.
     */
    private Node<K, V> rotateRight(Node<K, V> y) {
        Node<K, V> x = y.left;
        y.left = x.right;
        x.right = y;
        update(y); // y is now below x, so update it first
        update(x);
        return x;
    }

    private Node<K, V> rotateLeft(Node<K, V> x) {
        Node<K, V> y = x.right;
        x.right = y.left;
        y.left = x;
        update(x);
        update(y);
        return y;
    }

    private Node<K, V> rebalance(Node<K, V> n) {
        update(n);
        int bf = balanceFactor(n);
        if (bf > 1) {
            if (balanceFactor(n.left) < 0) {
                n.left = rotateLeft(n.left);   // Left-Right: turn it into Left-Left first
            }
            return rotateRight(n);
        }
        if (bf < -1) {
            if (balanceFactor(n.right) > 0) {
                n.right = rotateRight(n.right); // Right-Left: turn it into Right-Right first
            }
            return rotateLeft(n);
        }
        return n;
    }

    @Override
    public V get(K key) {
        requireKey(key);
        Node<K, V> x = root;
        while (x != null) {
            int cmp = key.compareTo(x.key);
            if (cmp == 0) {
                return x.value;
            }
            x = cmp < 0 ? x.left : x.right;
        }
        return null;
    }

    @Override
    public void put(K key, V value) {
        requireKey(key);
        if (value == null) {
            throw new IllegalArgumentException("value must not be null");
        }
        root = put(root, key, value);
    }

    private Node<K, V> put(Node<K, V> n, K key, V value) {
        if (n == null) {
            size++;
            return new Node<>(key, value);
        }
        int cmp = key.compareTo(n.key);
        if (cmp < 0) {
            n.left = put(n.left, key, value);
        } else if (cmp > 0) {
            n.right = put(n.right, key, value);
        } else {
            n.value = value;
            return n; // shape unchanged, no rebalancing needed
        }
        return rebalance(n);
    }

    @Override
    public V remove(K key) {
        requireKey(key);
        V old = get(key);
        if (old != null) {
            root = remove(root, key);
            size--;
        }
        return old;
    }

    private Node<K, V> remove(Node<K, V> n, K key) {
        int cmp = key.compareTo(n.key);
        if (cmp < 0) {
            n.left = remove(n.left, key);
        } else if (cmp > 0) {
            n.right = remove(n.right, key);
        } else {
            if (n.left == null) {
                return n.right;
            }
            if (n.right == null) {
                return n.left;
            }
            Node<K, V> succ = n.right;
            while (succ.left != null) {
                succ = succ.left;
            }
            n.key = succ.key;
            n.value = succ.value;
            n.right = remove(n.right, succ.key);
        }
        return rebalance(n); // unlike insertion, deletion may need rotations at several ancestors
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

    @Override
    public K floor(K key) {
        requireKey(key);
        K best = null;
        for (Node<K, V> x = root; x != null; ) {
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
        for (Node<K, V> x = root; x != null; ) {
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

    @Override
    public Iterable<K> keys() {
        List<K> out = new ArrayList<>(size);
        collect(root, out);
        return out;
    }

    private void collect(Node<K, V> n, List<K> out) {
        if (n == null) {
            return;
        }
        collect(n.left, out);
        out.add(n.key);
        collect(n.right, out);
    }

    public int height() { return height(root); }

    private static void requireKey(Object key) {
        if (key == null) {
            throw new IllegalArgumentException("key must not be null");
        }
    }

    /** Verifies order, stored heights, balance factors and size. */
    void checkInvariants() {
        int[] count = new int[1];
        verify(root, null, null, count);
        if (count[0] != size) {
            throw new IllegalStateException("size mismatch");
        }
    }

    private int verify(Node<K, V> n, K lo, K hi, int[] count) {
        if (n == null) {
            return -1;
        }
        if ((lo != null && n.key.compareTo(lo) <= 0) || (hi != null && n.key.compareTo(hi) >= 0)) {
            throw new IllegalStateException("order violated at " + n.key);
        }
        count[0]++;
        int hl = verify(n.left, lo, n.key, count);
        int hr = verify(n.right, n.key, hi, count);
        if (Math.abs(hl - hr) > 1) {
            throw new IllegalStateException("unbalanced at " + n.key);
        }
        int h = 1 + Math.max(hl, hr);
        if (h != n.height) {
            throw new IllegalStateException("stale height at " + n.key);
        }
        return h;
    }
}
