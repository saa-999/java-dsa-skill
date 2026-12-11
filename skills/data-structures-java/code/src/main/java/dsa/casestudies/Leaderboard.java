package dsa.casestudies;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Random;

/**
 * Game leaderboard: set or add to a player's score, ask a player's rank, list the top k.
 *
 * <h2>Design (see references/examples/design-case-studies.md §1)</h2>
 * Dominant operations: score updates (very frequent), rank of one player (frequent), top-k (frequent, small k).
 * <table>
 *   <caption>Candidates considered</caption>
 *   <tr><th>Design</th><th>update</th><th>rank</th><th>top k</th></tr>
 *   <tr><td>HashMap, sort on every query</td><td>O(1)</td><td>O(n log n)</td><td>O(n log n)</td></tr>
 *   <tr><td>HashMap + TreeSet</td><td>O(log n)</td><td>O(n) (headSet().size() walks)</td><td>O(k + log n)</td></tr>
 *   <tr><td><b>HashMap + order-statistic tree (chosen)</b></td><td>O(log n)</td><td>O(log n)</td><td>O(k + log n)</td></tr>
 * </table>
 * The order-statistic tree is a balanced BST where each node also stores the size of its subtree (CLRS ch. 17,
 * "augmenting data structures"). Subtree sizes turn "how many entries come before x" into one root-to-leaf walk.
 * A treap keeps it balanced in expectation with very little code; the random priorities come from a seeded
 * {@link Random} so runs are reproducible.
 *
 * <p>The HashMap is still needed: the tree is ordered by (score, player), so finding a player's entry requires
 * knowing the current score first.
 *
 * <p>Representation invariant: {@code scores} and the tree hold exactly the same (player, score) pairs; the tree
 * is a BST under {@link #ORDER}, a max-heap on priority, and every node's size equals 1 + sizes of its children.
 *
 * <p>Not thread-safe.
 */
public final class Leaderboard {

    /** One ranked entry. Higher score ranks first; equal scores are ordered by player name so ranks are stable. */
    private record Entry(long score, String player) { }

    private static final Comparator<Entry> ORDER =
            Comparator.comparingLong(Entry::score).reversed().thenComparing(Entry::player);

    private static final class Node {
        final Entry entry;
        final int priority;
        int size = 1;
        Node left;
        Node right;

        Node(Entry entry, int priority) {
            this.entry = entry;
            this.priority = priority;
        }
    }

    /** Upper bound on player name length: names are user input and become map keys and tree nodes (CWE-770). */
    public static final int MAX_NAME_LENGTH = 64;

    private final Map<String, Long> scores = new HashMap<>();
    private final Random priorities;
    private Node root;

    public Leaderboard() {
        this(42L);
    }

    /** @param seed seed for treap priorities, so tree shape is reproducible in tests */
    public Leaderboard(long seed) {
        this.priorities = new Random(seed);
    }

    /** Sets a player's score, adding the player if new. O(log n) expected. */
    public void setScore(String player, long score) {
        validateName(player);
        Long old = scores.put(player, score);
        if (old != null) {
            root = delete(root, new Entry(old, player));
        }
        root = insert(root, new Node(new Entry(score, player), priorities.nextInt()));
    }

    /**
     * Adds {@code delta} to a player's score (a new player starts at 0). O(log n) expected.
     *
     * @throws ArithmeticException if the score would overflow a long
     */
    public void addScore(String player, long delta) {
        validateName(player);
        long current = scores.getOrDefault(player, 0L);
        setScore(player, Math.addExact(current, delta));
    }

    /** Removes a player. O(log n) expected. @return true if the player existed */
    public boolean remove(String player) {
        Objects.requireNonNull(player, "player");
        Long old = scores.remove(player);
        if (old == null) {
            return false;
        }
        root = delete(root, new Entry(old, player));
        return true;
    }

    public OptionalLong score(String player) {
        Long s = scores.get(player);
        return s == null ? OptionalLong.empty() : OptionalLong.of(s);
    }

    /** 1-based rank (1 = best), or empty if the player is unknown. O(log n) expected. */
    public OptionalInt rank(String player) {
        Long s = scores.get(player);
        if (s == null) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(countBefore(new Entry(s, player)) + 1);
    }

    /** The best {@code k} players, best first. O(k + log n) expected. */
    public List<String> top(int k) {
        if (k < 0) {
            throw new IllegalArgumentException("k must be non-negative: " + k);
        }
        List<String> out = new ArrayList<>(Math.min(k, scores.size()));
        // Iterative in-order walk that stops after k nodes: only the left spine plus k nodes are touched.
        Deque<Node> stack = new ArrayDeque<>();
        Node x = root;
        while (out.size() < k && (x != null || !stack.isEmpty())) {
            while (x != null) {
                stack.push(x);
                x = x.left;
            }
            x = stack.pop();
            out.add(x.entry.player());
            x = x.right;
        }
        return out;
    }

    public int size() {
        return scores.size();
    }

    // ---------------------------------------------------------------- treap internals

    private static int size(Node n) {
        return n == null ? 0 : n.size;
    }

    private static void update(Node n) {
        n.size = 1 + size(n.left) + size(n.right);
    }

    /** Number of entries strictly before {@code e} in ranking order. */
    private int countBefore(Entry e) {
        int count = 0;
        Node x = root;
        while (x != null) {
            int c = ORDER.compare(e, x.entry);
            if (c <= 0) {
                x = x.left;
            } else {
                count += size(x.left) + 1;
                x = x.right;
            }
        }
        return count;
    }

    private static Node insert(Node t, Node n) {
        if (t == null) {
            return n;
        }
        if (n.priority > t.priority) {
            // n belongs above t: split t around n's key and hang the halves under n.
            Node[] parts = split(t, n.entry);
            n.left = parts[0];
            n.right = parts[1];
            update(n);
            return n;
        }
        if (ORDER.compare(n.entry, t.entry) < 0) {
            t.left = insert(t.left, n);
        } else {
            t.right = insert(t.right, n);
        }
        update(t);
        return t;
    }

    /** Splits t into (entries before key, entries at or after key). */
    private static Node[] split(Node t, Entry key) {
        if (t == null) {
            return new Node[] {null, null};
        }
        if (ORDER.compare(t.entry, key) < 0) {
            Node[] parts = split(t.right, key);
            t.right = parts[0];
            update(t);
            return new Node[] {t, parts[1]};
        }
        Node[] parts = split(t.left, key);
        t.left = parts[1];
        update(t);
        return new Node[] {parts[0], t};
    }

    /** Joins two treaps where every key in a is before every key in b. */
    private static Node merge(Node a, Node b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        if (a.priority > b.priority) {
            a.right = merge(a.right, b);
            update(a);
            return a;
        }
        b.left = merge(a, b.left);
        update(b);
        return b;
    }

    private static Node delete(Node t, Entry key) {
        if (t == null) {
            throw new IllegalStateException("entry missing from tree: " + key); // would mean a broken invariant
        }
        int c = ORDER.compare(key, t.entry);
        if (c == 0) {
            return merge(t.left, t.right);
        }
        if (c < 0) {
            t.left = delete(t.left, key);
        } else {
            t.right = delete(t.right, key);
        }
        update(t);
        return t;
    }

    private static void validateName(String player) {
        Objects.requireNonNull(player, "player");
        if (player.isEmpty() || player.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("player name must have 1.." + MAX_NAME_LENGTH + " characters");
        }
    }

    // ---------------------------------------------------------------- invariants (for tests)

    void checkInvariants() {
        int counted = check(root, null, null);
        if (counted != scores.size()) {
            throw new IllegalStateException("tree has " + counted + " entries, map has " + scores.size());
        }
    }

    private int check(Node n, Entry lo, Entry hi) {
        if (n == null) {
            return 0;
        }
        if (lo != null && ORDER.compare(n.entry, lo) <= 0 || hi != null && ORDER.compare(n.entry, hi) >= 0) {
            throw new IllegalStateException("BST order broken at " + n.entry);
        }
        if (n.left != null && n.left.priority > n.priority || n.right != null && n.right.priority > n.priority) {
            throw new IllegalStateException("heap order broken at " + n.entry);
        }
        Long s = scores.get(n.entry.player());
        if (s == null || s != n.entry.score()) {
            throw new IllegalStateException("tree and map disagree on " + n.entry);
        }
        int total = 1 + check(n.left, lo, n.entry) + check(n.right, n.entry, hi);
        if (total != n.size) {
            throw new IllegalStateException("size field wrong at " + n.entry);
        }
        return total;
    }
}
