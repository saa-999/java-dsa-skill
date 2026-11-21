package dsa.tree;

import dsa.adt.OrderedSymbolTable;
import dsa.tests.Check;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.TreeMap;

public final class TreeTests {

    private TreeTests() { }

    public static void run() {
        BinarySearchTree<Integer, Integer> bst = new BinarySearchTree<>();
        randomAgainstTreeMap(bst, "BST");
        bst.checkInvariants();

        AVLTree<Integer, Integer> avl = new AVLTree<>();
        randomAgainstTreeMap(avl, "AVL");
        avl.checkInvariants();

        RedBlackTree<Integer, Integer> rb = new RedBlackTree<>();
        randomAgainstTreeMap(rb, "RedBlack");
        rb.checkInvariants();

        degenerateInput();
        bTree();
        traversals();
        trie();
        segmentAndFenwick();
    }

    private static void randomAgainstTreeMap(OrderedSymbolTable<Integer, Integer> mine, String name) {
        Random rnd = new Random(6);
        TreeMap<Integer, Integer> ref = new TreeMap<>();
        for (int step = 0; step < 30_000; step++) {
            int key = rnd.nextInt(3_000);
            switch (rnd.nextInt(3)) {
                case 0 -> {
                    mine.put(key, step);
                    ref.put(key, step);
                }
                case 1 -> Check.assertEquals(ref.remove(key), mine.remove(key), name + " remove");
                default -> {
                    Check.assertEquals(ref.get(key), mine.get(key), name + " get");
                    Check.assertEquals(ref.floorKey(key), mine.floor(key), name + " floor");
                    Check.assertEquals(ref.ceilingKey(key), mine.ceiling(key), name + " ceiling");
                }
            }
        }
        Check.assertEquals(ref.size(), mine.size(), name + " size");
        Check.assertEquals(new ArrayList<>(ref.keySet()), mine.keys(), name + " keys in order");
        Check.assertEquals(ref.firstKey(), mine.min(), name + " min");
        Check.assertEquals(ref.lastKey(), mine.max(), name + " max");
    }

    /** Sorted insertion: the BST degenerates; the balanced trees stay logarithmic. */
    private static void degenerateInput() {
        int n = 20_000; // sorted inserts into a plain BST cost Θ(n²) in total, so keep n moderate
        BinarySearchTree<Integer, Integer> bst = new BinarySearchTree<>();
        AVLTree<Integer, Integer> avl = new AVLTree<>();
        RedBlackTree<Integer, Integer> rb = new RedBlackTree<>();
        for (int i = 0; i < n; i++) {
            bst.put(i, i);
            avl.put(i, i);
            rb.put(i, i);
        }
        Check.assertEquals(n - 1, bst.height(), "BST height on sorted input is n-1 (a linked list)");
        double log2 = Math.log(n) / Math.log(2);
        Check.assertTrue(avl.height() <= 1.4405 * Math.log(n + 2) / Math.log(2) - 0.3277,
                "AVL height within 1.44 log2 n (was " + avl.height() + ")");
        Check.assertTrue(rb.height() <= 2 * Math.log(n + 1) / Math.log(2),
                "Red-black height within 2 log2(n+1) (was " + rb.height() + ")");
        Check.assertTrue(avl.height() < 2 * log2, "AVL is far from degenerate");
        Check.assertEquals(n - 1, bst.max(), "iterative BST methods survive height n-1");
        avl.checkInvariants();
        rb.checkInvariants();
        bst.checkInvariants();
    }

    private static void bTree() {
        BTree<Integer, String> bt = new BTree<>(3);
        Random rnd = new Random(7);
        TreeMap<Integer, String> ref = new TreeMap<>();
        for (int i = 0; i < 20_000; i++) {
            int k = rnd.nextInt(10_000);
            bt.put(k, "v" + i);
            ref.put(k, "v" + i);
        }
        bt.checkInvariants();
        Check.assertEquals(ref.size(), bt.size(), "BTree size");
        Check.assertEquals(new ArrayList<>(ref.keySet()), bt.keys(), "BTree keys sorted");
        Check.assertEquals(ref.get(1234), bt.get(1234), "BTree get");
        Check.assertTrue(bt.height() <= Math.log((bt.size() + 1) / 2.0) / Math.log(3),
                "BTree height within log_t((n+1)/2)");
        Check.assertThrows(IllegalArgumentException.class, () -> new BTree<Integer, String>(1), "t >= 2");
    }

    private static void traversals() {
        // Tree:      4
        //          /   \
        //         2     6
        //        / \   /
        //       1   3 5
        BinaryTreeTraversals.Node<Integer> root = new BinaryTreeTraversals.Node<>(4,
                new BinaryTreeTraversals.Node<>(2, new BinaryTreeTraversals.Node<>(1), new BinaryTreeTraversals.Node<>(3)),
                new BinaryTreeTraversals.Node<>(6, new BinaryTreeTraversals.Node<>(5), null));
        Check.assertEquals(List.of(4, 2, 1, 3, 6, 5), BinaryTreeTraversals.preorderIterative(root), "preorder");
        Check.assertEquals(BinaryTreeTraversals.preorderRecursive(root),
                BinaryTreeTraversals.preorderIterative(root), "pre rec == iter");
        Check.assertEquals(List.of(1, 2, 3, 4, 5, 6), BinaryTreeTraversals.inorderIterative(root), "inorder");
        Check.assertEquals(BinaryTreeTraversals.inorderRecursive(root),
                BinaryTreeTraversals.inorderMorris(root), "Morris == recursive inorder");
        Check.assertEquals(List.of(1, 3, 2, 5, 6, 4), BinaryTreeTraversals.postorderIterative(root), "postorder");
        Check.assertEquals(BinaryTreeTraversals.postorderRecursive(root),
                BinaryTreeTraversals.postorderIterative(root), "post rec == iter");
        Check.assertEquals(List.of(List.of(4), List.of(2, 6), List.of(1, 3, 5)),
                BinaryTreeTraversals.levelOrder(root), "level order");
        Check.assertEquals(2, BinaryTreeTraversals.height(root), "height");
        Check.assertTrue(BinaryTreeTraversals.isHeightBalanced(root), "balanced");
        Check.assertEquals(List.of(1, 2, 3, 4, 5, 6), BinaryTreeTraversals.inorderIterative(root),
                "Morris left the tree unchanged");

        BinaryTreeTraversals.Node<Integer> chain = new BinaryTreeTraversals.Node<>(0);
        BinaryTreeTraversals.Node<Integer> cur = chain;
        for (int i = 1; i < 200_000; i++) {
            cur.right = new BinaryTreeTraversals.Node<>(i);
            cur = cur.right;
        }
        Check.assertEquals(200_000, BinaryTreeTraversals.inorderIterative(chain).size(),
                "iterative traversal handles a 200,000-deep chain");
        Check.assertThrows(StackOverflowError.class, () -> BinaryTreeTraversals.inorderRecursive(chain),
                "recursive traversal overflows on the same chain (CWE-674 demo)");
    }

    private static void trie() {
        Trie t = new Trie();
        for (String w : new String[] {"car", "card", "care", "cat", "dog"}) {
            t.insert(w);
        }
        Check.assertTrue(t.contains("card"), "trie contains card");
        Check.assertFalse(t.contains("ca"), "prefix is not a word");
        Check.assertTrue(t.startsWith("ca"), "startsWith ca");
        Check.assertEquals(4, t.countWithPrefix("ca"), "4 words start with ca");
        Check.assertEquals(List.of("car", "card", "care"), t.keysWithPrefix("car", 10), "autocomplete sorted");
        Check.assertTrue(t.delete("card"), "delete card");
        Check.assertFalse(t.contains("card"), "card gone");
        Check.assertTrue(t.contains("car"), "car kept");
        Check.assertEquals(4, t.size(), "trie size");
        Check.assertThrows(IllegalArgumentException.class, () -> new Trie(3).insert("abcd"), "length limit");
    }

    private static void segmentAndFenwick() {
        Random rnd = new Random(8);
        int n = 1_000;
        long[] data = new long[n];
        for (int i = 0; i < n; i++) {
            data[i] = rnd.nextInt(1_000);
        }
        SegmentTree sum = SegmentTree.forSum(data);
        SegmentTree min = SegmentTree.forMin(data);
        FenwickTree fen = new FenwickTree(data);
        for (int step = 0; step < 5_000; step++) {
            if (rnd.nextBoolean()) {
                int i = rnd.nextInt(n);
                long v = rnd.nextInt(1_000);
                fen.add(i, v - data[i]);
                data[i] = v;
                sum.set(i, v);
                min.set(i, v);
            } else {
                int l = rnd.nextInt(n);
                int r = l + rnd.nextInt(n - l);
                long s = 0;
                long m = Long.MAX_VALUE;
                for (int i = l; i <= r; i++) {
                    s += data[i];
                    m = Math.min(m, data[i]);
                }
                Check.assertEquals(s, sum.query(l, r), "segment sum");
                Check.assertEquals(m, min.query(l, r), "segment min");
                Check.assertEquals(s, fen.rangeSum(l, r), "fenwick sum");
            }
        }
        FenwickTree freq = new FenwickTree(new long[] {2, 0, 3, 1});
        Check.assertEquals(2, freq.lowerBound(3), "3rd item lives at index 2");
        // Non-commutative but associative operations: "leftmost" and "rightmost" element of the range.
        long none = Long.MIN_VALUE;
        SegmentTree leftmost = new SegmentTree(new long[] {1, 2, 3, 4, 5}, (a, b) -> a == none ? b : a, none);
        SegmentTree rightmost = new SegmentTree(new long[] {1, 2, 3, 4, 5}, (a, b) -> b == none ? a : b, none);
        Check.assertEquals(2L, leftmost.query(1, 3), "query keeps left-to-right order (leftmost)");
        Check.assertEquals(4L, rightmost.query(1, 3), "query keeps left-to-right order (rightmost)");
    }
}
