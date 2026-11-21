package dsa.tree;

import java.util.ArrayList;
import java.util.List;

/**
 * B-tree of minimum degree t (CLRS ch. 18): search and insertion.
 *
 * <h2>Shape rules</h2>
 * <ol>
 *   <li>Every node except the root holds between t−1 and 2t−1 keys, sorted; the root holds 1 to 2t−1.</li>
 *   <li>An internal node with k keys has k+1 children; child i holds the keys between key[i-1] and key[i].</li>
 *   <li>All leaves are at the same depth (the tree grows at the root, never at the leaves).</li>
 * </ol>
 * Height h ≤ log_t((n+1)/2). With t = 500, a billion keys fit in height 3 — four node reads per lookup.
 *
 * <h2>Why B-trees exist</h2>
 * On disk (or SSD) the cost is the number of blocks read, not the number of comparisons. A node sized to one
 * block (for example 4–16 KB) packs hundreds of keys, so the tree is very shallow. Databases (B+ tree variant)
 * and file systems use them for exactly this reason. In RAM the same idea gives good cache behaviour.
 *
 * <h2>Insertion with proactive splitting (single pass, top-down)</h2>
 * While descending, split any full child <i>before</i> entering it. Then the leaf we reach always has room,
 * and a split never has to propagate back up. Splitting a full node moves its middle key up to the parent and
 * divides the rest into two nodes of t−1 keys each.
 *
 * <h2>Deletion</h2>
 * Not implemented here to keep the file focused. CLRS §18.3 gives the top-down algorithm: before descending into a
 * child with only t−1 keys, borrow a key from a sibling (rotation) or merge with a sibling.
 *
 * <p>Within a node we scan keys linearly; for large t, a binary search inside the node is better.
 *
 * @param <K> key type
 * @param <V> value type
 */
public final class BTree<K extends Comparable<? super K>, V> {

    private final int t;
    private Node root;
    private int size;

    private final class Node {
        int n;                  // number of keys in use
        final Object[] keys;    // keys[0..n-1]
        final Object[] vals;
        final Object[] children; // children[0..n] when not a leaf
        boolean leaf;

        Node(boolean leaf) {
            this.leaf = leaf;
            this.keys = new Object[2 * t - 1];
            this.vals = new Object[2 * t - 1];
            this.children = new Object[2 * t];
        }

        @SuppressWarnings("unchecked")
        K key(int i) { return (K) keys[i]; }

        @SuppressWarnings("unchecked")
        V val(int i) { return (V) vals[i]; }

        @SuppressWarnings("unchecked")
        Node child(int i) { return (Node) children[i]; }
    }

    /** @param minDegree t ≥ 2 (t = 2 gives a 2-3-4 tree) */
    public BTree(int minDegree) {
        if (minDegree < 2) {
            throw new IllegalArgumentException("minimum degree must be at least 2");
        }
        this.t = minDegree;
        this.root = new Node(true);
    }

    public int size() { return size; }

    public V get(K key) {
        requireKey(key);
        Node x = root;
        while (true) {
            int i = 0;
            while (i < x.n && key.compareTo(x.key(i)) > 0) {
                i++;
            }
            if (i < x.n && key.compareTo(x.key(i)) == 0) {
                return x.val(i);
            }
            if (x.leaf) {
                return null;
            }
            x = x.child(i); // one node read per level
        }
    }

    public void put(K key, V value) {
        requireKey(key);
        if (value == null) {
            throw new IllegalArgumentException("value must not be null");
        }
        if (replaceIfPresent(key, value)) {
            return;
        }
        Node r = root;
        if (r.n == 2 * t - 1) {
            Node s = new Node(false); // the only way the tree gets taller: a new root above a split
            s.children[0] = r;
            root = s;
            splitChild(s, 0);
            insertNonFull(s, key, value);
        } else {
            insertNonFull(r, key, value);
        }
        size++;
    }

    private boolean replaceIfPresent(K key, V value) {
        Node x = root;
        while (true) {
            int i = 0;
            while (i < x.n && key.compareTo(x.key(i)) > 0) {
                i++;
            }
            if (i < x.n && key.compareTo(x.key(i)) == 0) {
                x.vals[i] = value;
                return true;
            }
            if (x.leaf) {
                return false;
            }
            x = x.child(i);
        }
    }

    /** Splits the full child x.children[i] around its middle key, which moves up into x. Requires x not full. */
    private void splitChild(Node x, int i) {
        Node y = x.child(i);
        Node z = new Node(y.leaf);
        z.n = t - 1;
        // Upper t-1 keys of y go to z.
        for (int j = 0; j < t - 1; j++) {
            z.keys[j] = y.keys[j + t];
            z.vals[j] = y.vals[j + t];
            y.keys[j + t] = null;
            y.vals[j + t] = null;
        }
        if (!y.leaf) {
            for (int j = 0; j < t; j++) {
                z.children[j] = y.children[j + t];
                y.children[j + t] = null;
            }
        }
        // Make room in x for the new child and the promoted key.
        for (int j = x.n; j >= i + 1; j--) {
            x.children[j + 1] = x.children[j];
        }
        x.children[i + 1] = z;
        for (int j = x.n - 1; j >= i; j--) {
            x.keys[j + 1] = x.keys[j];
            x.vals[j + 1] = x.vals[j];
        }
        x.keys[i] = y.keys[t - 1];
        x.vals[i] = y.vals[t - 1];
        y.keys[t - 1] = null;
        y.vals[t - 1] = null;
        y.n = t - 1;
        x.n++;
    }

    private void insertNonFull(Node x, K key, V value) {
        while (true) {
            int i = x.n - 1;
            if (x.leaf) {
                while (i >= 0 && key.compareTo(x.key(i)) < 0) {
                    x.keys[i + 1] = x.keys[i];
                    x.vals[i + 1] = x.vals[i];
                    i--;
                }
                x.keys[i + 1] = key;
                x.vals[i + 1] = value;
                x.n++;
                return;
            }
            while (i >= 0 && key.compareTo(x.key(i)) < 0) {
                i--;
            }
            i++;
            if (x.child(i).n == 2 * t - 1) {
                splitChild(x, i);
                if (key.compareTo(x.key(i)) > 0) {
                    i++; // the promoted middle key decides which half we descend into
                }
            }
            x = x.child(i);
        }
    }

    /** Keys in ascending order (in-order walk across multi-key nodes). */
    public List<K> keys() {
        List<K> out = new ArrayList<>(size);
        collect(root, out);
        return out;
    }

    private void collect(Node x, List<K> out) {
        for (int i = 0; i < x.n; i++) {
            if (!x.leaf) {
                collect(x.child(i), out);
            }
            out.add(x.key(i));
        }
        if (!x.leaf) {
            collect(x.child(x.n), out);
        }
    }

    public int height() {
        int h = 0;
        for (Node x = root; !x.leaf; x = x.child(0)) {
            h++;
        }
        return h;
    }

    private static void requireKey(Object key) {
        if (key == null) {
            throw new IllegalArgumentException("key must not be null");
        }
    }

    /** Checks key counts, ordering, child ranges and equal leaf depth. */
    void checkInvariants() {
        int[] leafDepth = {-1};
        int[] count = {0};
        verify(root, null, null, 0, leafDepth, count);
        if (count[0] != size) {
            throw new IllegalStateException("size mismatch");
        }
    }

    private void verify(Node x, K lo, K hi, int depth, int[] leafDepth, int[] count) {
        if (x != root && (x.n < t - 1 || x.n > 2 * t - 1)) {
            throw new IllegalStateException("node key count out of range: " + x.n);
        }
        for (int i = 0; i < x.n; i++) {
            K k = x.key(i);
            if ((lo != null && k.compareTo(lo) <= 0) || (hi != null && k.compareTo(hi) >= 0)
                    || (i > 0 && x.key(i - 1).compareTo(k) >= 0)) {
                throw new IllegalStateException("order violated");
            }
        }
        count[0] += x.n;
        if (x.leaf) {
            if (leafDepth[0] == -1) {
                leafDepth[0] = depth;
            } else if (leafDepth[0] != depth) {
                throw new IllegalStateException("leaves at different depths");
            }
            return;
        }
        for (int i = 0; i <= x.n; i++) {
            K childLo = (i == 0) ? lo : x.key(i - 1);
            K childHi = (i == x.n) ? hi : x.key(i);
            verify(x.child(i), childLo, childHi, depth + 1, leafDepth, count);
        }
    }
}
