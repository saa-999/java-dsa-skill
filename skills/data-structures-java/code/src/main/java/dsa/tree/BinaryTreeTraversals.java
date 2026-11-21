package dsa.tree;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Binary tree node plus every standard traversal, written both recursively and iteratively.
 *
 * <h2>Why both versions</h2>
 * Recursive code mirrors the definition and is easiest to read. But each call uses a stack frame, so on a tree of
 * height h it needs O(h) stack — and an unbalanced tree can have h = n. With 100,000 nodes in a chain, the
 * recursive version throws {@code StackOverflowError} (CWE-674). The iterative versions use a heap-allocated
 * {@link ArrayDeque} instead, limited only by heap memory. Use recursion only when the height is bounded
 * (balanced trees: AVL, red-black, B-trees).
 *
 * <h2>The four orders (all O(n) time)</h2>
 * <pre>
 * preorder   node, left, right   — copy a tree, serialize it, print a directory listing
 * inorder    left, node, right   — a BST yields its keys sorted
 * postorder  left, right, node   — delete a tree, evaluate an expression tree, compute folder sizes
 * level      by depth, left→right — shortest path in edges, printing by levels (uses a queue)
 * </pre>
 */
public final class BinaryTreeTraversals {

    private BinaryTreeTraversals() { }

    /** Minimal mutable node, public so that examples and tests can build arbitrary shapes. */
    public static final class Node<T> {
        public T value;
        public Node<T> left;
        public Node<T> right;

        public Node(T value) { this.value = value; }

        public Node(T value, Node<T> left, Node<T> right) {
            this.value = value;
            this.left = left;
            this.right = right;
        }
    }

    // ------------------------------------------------------------------ recursive (bounded height only)

    public static <T> List<T> preorderRecursive(Node<T> root) {
        List<T> out = new ArrayList<>();
        preorder(root, out);
        return out;
    }

    private static <T> void preorder(Node<T> n, List<T> out) {
        if (n == null) {
            return;
        }
        out.add(n.value);
        preorder(n.left, out);
        preorder(n.right, out);
    }

    public static <T> List<T> inorderRecursive(Node<T> root) {
        List<T> out = new ArrayList<>();
        inorder(root, out);
        return out;
    }

    private static <T> void inorder(Node<T> n, List<T> out) {
        if (n == null) {
            return;
        }
        inorder(n.left, out);
        out.add(n.value);
        inorder(n.right, out);
    }

    public static <T> List<T> postorderRecursive(Node<T> root) {
        List<T> out = new ArrayList<>();
        postorder(root, out);
        return out;
    }

    private static <T> void postorder(Node<T> n, List<T> out) {
        if (n == null) {
            return;
        }
        postorder(n.left, out);
        postorder(n.right, out);
        out.add(n.value);
    }

    // ------------------------------------------------------------------ iterative (any height)

    /** Push right before left so that left is popped (visited) first. */
    public static <T> List<T> preorderIterative(Node<T> root) {
        List<T> out = new ArrayList<>();
        if (root == null) {
            return out;
        }
        Deque<Node<T>> stack = new ArrayDeque<>();
        stack.push(root);
        while (!stack.isEmpty()) {
            Node<T> n = stack.pop();
            out.add(n.value);
            if (n.right != null) {
                stack.push(n.right);
            }
            if (n.left != null) {
                stack.push(n.left);
            }
        }
        return out;
    }

    /**
     * Invariant: the stack holds the ancestors whose left subtree we are inside and whose value is not yet
     * emitted. Go left as far as possible, emit, then continue with the right subtree.
     */
    public static <T> List<T> inorderIterative(Node<T> root) {
        List<T> out = new ArrayList<>();
        Deque<Node<T>> stack = new ArrayDeque<>();
        Node<T> cur = root;
        while (cur != null || !stack.isEmpty()) {
            while (cur != null) {
                stack.push(cur);
                cur = cur.left;
            }
            cur = stack.pop();
            out.add(cur.value);
            cur = cur.right;
        }
        return out;
    }

    /**
     * Postorder is the reverse of a "node, right, left" preorder. Two-stack trick:
     * produce node-right-left with one stack, then reverse.
     */
    public static <T> List<T> postorderIterative(Node<T> root) {
        List<T> reversed = new ArrayList<>();
        if (root == null) {
            return reversed;
        }
        Deque<Node<T>> stack = new ArrayDeque<>();
        stack.push(root);
        while (!stack.isEmpty()) {
            Node<T> n = stack.pop();
            reversed.add(n.value);
            if (n.left != null) {
                stack.push(n.left);
            }
            if (n.right != null) {
                stack.push(n.right);
            }
        }
        java.util.Collections.reverse(reversed);
        return reversed;
    }

    /** Breadth-first: a FIFO queue processes nodes in order of depth. Returns one list per level. */
    public static <T> List<List<T>> levelOrder(Node<T> root) {
        List<List<T>> levels = new ArrayList<>();
        if (root == null) {
            return levels;
        }
        Deque<Node<T>> queue = new ArrayDeque<>();
        queue.offer(root);
        while (!queue.isEmpty()) {
            int width = queue.size(); // exactly the nodes of the current level are in the queue now
            List<T> level = new ArrayList<>(width);
            for (int i = 0; i < width; i++) {
                Node<T> n = queue.poll();
                level.add(n.value);
                if (n.left != null) {
                    queue.offer(n.left);
                }
                if (n.right != null) {
                    queue.offer(n.right);
                }
            }
            levels.add(level);
        }
        return levels;
    }

    /** Height in edges (empty tree = -1, single node = 0), computed iteratively so any shape is safe. */
    public static <T> int height(Node<T> root) {
        return levelOrder(root).size() - 1;
    }

    /**
     * Morris inorder traversal: O(n) time and O(1) extra space, no stack at all.
     * It temporarily threads each node's in-order predecessor back to the node, then removes the thread,
     * so the tree is unchanged when the method returns. Trade-off: it mutates the tree during the walk, so it is
     * unsafe if other threads read the tree concurrently.
     */
    public static <T> List<T> inorderMorris(Node<T> root) {
        List<T> out = new ArrayList<>();
        Node<T> cur = root;
        while (cur != null) {
            if (cur.left == null) {
                out.add(cur.value);
                cur = cur.right;
            } else {
                Node<T> pred = cur.left;
                while (pred.right != null && pred.right != cur) {
                    pred = pred.right;
                }
                if (pred.right == null) {
                    pred.right = cur;     // create the thread, then descend left
                    cur = cur.left;
                } else {
                    pred.right = null;    // thread found: left subtree done; remove it and visit cur
                    out.add(cur.value);
                    cur = cur.right;
                }
            }
        }
        return out;
    }

    /** Balanced here means: at every node the subtree heights differ by at most 1. Post-order, O(n). */
    public static <T> boolean isHeightBalanced(Node<T> root) {
        return checkedHeight(root) != Integer.MIN_VALUE;
    }

    /** Returns the height, or MIN_VALUE as a "not balanced" signal so the whole check is one pass. */
    private static <T> int checkedHeight(Node<T> n) {
        if (n == null) {
            return -1;
        }
        int l = checkedHeight(n.left);
        if (l == Integer.MIN_VALUE) {
            return l;
        }
        int r = checkedHeight(n.right);
        if (r == Integer.MIN_VALUE || Math.abs(l - r) > 1) {
            return Integer.MIN_VALUE;
        }
        return Math.max(l, r) + 1;
    }
}
