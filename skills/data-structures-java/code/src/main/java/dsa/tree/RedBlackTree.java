package dsa.tree;

import dsa.adt.OrderedSymbolTable;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Left-leaning red-black tree (Sedgewick, 2008), a red-black tree that is a direct encoding of a 2-3 tree.
 *
 * <h2>The 2-3 tree picture</h2>
 * A 2-3 tree has nodes with one key (2-node) or two keys (3-node), and all leaves at the same depth — so it is
 * perfectly balanced. Encode a 3-node as two binary nodes joined by a <b>red</b> link that leans left.
 * Black links are ordinary links. Then:
 * <ol>
 *   <li>Red links lean left.</li>
 *   <li>No node has two red links touching it (that would be a 4-node).</li>
 *   <li>Perfect black balance: every path from the root to a null link has the same number of black links.</li>
 * </ol>
 * Rule 3 is the 2-3 tree's perfect balance; rule 2 means red links at most double a path. So the height is at most
 * 2·log₂(n+1) and get/put/remove are O(log n) worst case.
 *
 * <h2>Three local operations keep the rules</h2>
 * <pre>
 * rotateLeft   a right-leaning red link → make it lean left
 * rotateRight  two left reds in a row    → temporary 4-node balanced in the middle
 * flipColors   both children red          → split the 4-node, pass the red link up (like a 2-3 split)
 * </pre>
 *
 * <h2>Relation to java.util.TreeMap</h2>
 * {@code TreeMap} uses the classic (CLRS) red-black tree, which allows right-leaning reds and has more cases but
 * fewer rotations. The guarantees are the same. LLRB is used here because the code is much shorter.
 *
 * @param <K> key type
 * @param <V> value type
 */
public final class RedBlackTree<K extends Comparable<? super K>, V> implements OrderedSymbolTable<K, V> {

    private static final boolean RED = true;
    private static final boolean BLACK = false;

    private static final class Node<K, V> {
        K key;
        V value;
        Node<K, V> left;
        Node<K, V> right;
        boolean color; // color of the link from the parent to this node

        Node(K key, V value, boolean color) {
            this.key = key;
            this.value = value;
            this.color = color;
        }
    }

    private Node<K, V> root;
    private int size;

    @Override
    public int size() { return size; }

    private static boolean isRed(Node<?, ?> n) { return n != null && n.color == RED; }

    // ------------------------------------------------------------------ get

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

    // ------------------------------------------------------------------ put

    @Override
    public void put(K key, V value) {
        requireKey(key);
        if (value == null) {
            throw new IllegalArgumentException("value must not be null");
        }
        root = put(root, key, value);
        root.color = BLACK; // the root has no parent link; a red root would only waste a level
    }

    private Node<K, V> put(Node<K, V> h, K key, V value) {
        if (h == null) {
            size++;
            return new Node<>(key, value, RED); // new keys join an existing node: like inserting into a 2-3 node
        }
        int cmp = key.compareTo(h.key);
        if (cmp < 0) {
            h.left = put(h.left, key, value);
        } else if (cmp > 0) {
            h.right = put(h.right, key, value);
        } else {
            h.value = value;
        }
        return fixUp(h);
    }

    /** Restores the LLRB rules on the way up. The order of the three checks matters. */
    private Node<K, V> fixUp(Node<K, V> h) {
        if (isRed(h.right) && !isRed(h.left)) {
            h = rotateLeft(h);
        }
        if (isRed(h.left) && isRed(h.left.left)) {
            h = rotateRight(h);
        }
        if (isRed(h.left) && isRed(h.right)) {
            flipColors(h);
        }
        return h;
    }

    // ------------------------------------------------------------------ remove

    @Override
    public V remove(K key) {
        requireKey(key);
        V old = get(key);
        if (old == null) {
            return null;
        }
        // If both children of the root are black, make the root red so moveRedLeft/Right have a red to borrow.
        if (!isRed(root.left) && !isRed(root.right)) {
            root.color = RED;
        }
        root = remove(root, key);
        if (root != null) {
            root.color = BLACK;
        }
        size--;
        return old;
    }

    /**
     * Top-down deletion: on the way down, make sure the current node is not a 2-node (borrow or merge), so that
     * the key, when found at the bottom, can be removed without breaking black balance. Fix up on the way back.
     */
    private Node<K, V> remove(Node<K, V> h, K key) {
        if (key.compareTo(h.key) < 0) {
            if (!isRed(h.left) && !isRed(h.left.left)) {
                h = moveRedLeft(h);
            }
            h.left = remove(h.left, key);
        } else {
            if (isRed(h.left)) {
                h = rotateRight(h);
            }
            if (key.compareTo(h.key) == 0 && h.right == null) {
                return null;
            }
            if (!isRed(h.right) && !isRed(h.right.left)) {
                h = moveRedRight(h);
            }
            if (key.compareTo(h.key) == 0) {
                Node<K, V> succ = h.right;
                while (succ.left != null) {
                    succ = succ.left;
                }
                h.key = succ.key;
                h.value = succ.value;
                h.right = removeMin(h.right);
            } else {
                h.right = remove(h.right, key);
            }
        }
        return fixUp(h);
    }

    private Node<K, V> removeMin(Node<K, V> h) {
        if (h.left == null) {
            return null;
        }
        if (!isRed(h.left) && !isRed(h.left.left)) {
            h = moveRedLeft(h);
        }
        h.left = removeMin(h.left);
        return fixUp(h);
    }

    /** Make h.left or one of its children red, borrowing from the right sibling if possible. */
    private Node<K, V> moveRedLeft(Node<K, V> h) {
        flipColors(h);
        if (isRed(h.right.left)) {
            h.right = rotateRight(h.right);
            h = rotateLeft(h);
            flipColors(h);
        }
        return h;
    }

    private Node<K, V> moveRedRight(Node<K, V> h) {
        flipColors(h);
        if (isRed(h.left.left)) {
            h = rotateRight(h);
            flipColors(h);
        }
        return h;
    }

    // ------------------------------------------------------------------ the three primitives

    private Node<K, V> rotateLeft(Node<K, V> h) {
        Node<K, V> x = h.right;
        h.right = x.left;
        x.left = h;
        x.color = h.color;
        h.color = RED;
        return x;
    }

    private Node<K, V> rotateRight(Node<K, V> h) {
        Node<K, V> x = h.left;
        h.left = x.right;
        x.right = h;
        x.color = h.color;
        h.color = RED;
        return x;
    }

    /** Toggling (not just setting) lets the same method split a 4-node on insert and merge on delete. */
    private void flipColors(Node<K, V> h) {
        h.color = !h.color;
        h.left.color = !h.left.color;
        h.right.color = !h.right.color;
    }

    // ------------------------------------------------------------------ ordered queries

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

    private int height(Node<K, V> n) {
        return n == null ? -1 : 1 + Math.max(height(n.left), height(n.right));
    }

    private static void requireKey(Object key) {
        if (key == null) {
            throw new IllegalArgumentException("key must not be null");
        }
    }

    // ------------------------------------------------------------------ verification

    void checkInvariants() {
        if (isRed(root)) {
            throw new IllegalStateException("red root");
        }
        int[] count = new int[1];
        blackHeight(root, null, null, count);
        if (count[0] != size) {
            throw new IllegalStateException("size mismatch");
        }
    }

    /** Returns the black height, checking order, left-leaning and no-double-red rules along the way. */
    private int blackHeight(Node<K, V> n, K lo, K hi, int[] count) {
        if (n == null) {
            return 0;
        }
        if ((lo != null && n.key.compareTo(lo) <= 0) || (hi != null && n.key.compareTo(hi) >= 0)) {
            throw new IllegalStateException("order violated");
        }
        if (isRed(n.right)) {
            throw new IllegalStateException("right-leaning red link at " + n.key);
        }
        if (isRed(n) && isRed(n.left)) {
            throw new IllegalStateException("two reds in a row at " + n.key);
        }
        count[0]++;
        int l = blackHeight(n.left, lo, n.key, count);
        int r = blackHeight(n.right, n.key, hi, count);
        if (l != r) {
            throw new IllegalStateException("black balance broken at " + n.key);
        }
        return l + (isRed(n) ? 0 : 1);
    }
}
