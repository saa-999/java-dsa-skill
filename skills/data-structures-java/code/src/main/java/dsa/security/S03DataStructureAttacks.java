package dsa.security;

import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * S03 — Weaknesses that live in data structures and algorithms. Explanations: references/security/03-data-structure-attacks.md.
 *
 * <p>Common thread: an attacker who controls the <i>shape</i> or <i>size</i> of the input can push an algorithm into its
 * worst case or exhaust memory, without sending much data.
 */
public final class S03DataStructureAttacks {

    private S03DataStructureAttacks() { }

    // S03-01 Hash flooding (CWE-407) ----------------------------------------------------------------------------

    /** VULNERABLE: copies every request parameter into a map; 100k keys with one hashCode make this quadratic. */
    public static Map<String, String> vulnerableParseParams(List<String[]> pairs) {
        Map<String, String> m = new HashMap<>();
        for (String[] p : pairs) {
            m.put(p[0], p[1]);
        }
        return m;
    }

    /** FIXED: cap the number and size of keys (as servers do), and rely on HashMap's tree bins for String keys. */
    public static Map<String, String> fixedParseParams(List<String[]> pairs) {
        final int maxParams = 1_000;
        final int maxKeyLength = 256;
        if (pairs.size() > maxParams) {
            throw new IllegalArgumentException("too many parameters");
        }
        Map<String, String> m = new HashMap<>(Math.max(16, (int) (pairs.size() / 0.75f) + 1));
        for (String[] p : pairs) {
            if (p[0].length() > maxKeyLength) {
                throw new IllegalArgumentException("parameter name too long");
            }
            m.put(p[0], p[1]);
        }
        return m;
    }

    // S03-02 Unbounded growth: caches, queues, maps keyed by input (CWE-770, CERT MSC05-J) ----------------------

    /** VULNERABLE: one entry per distinct user agent / URL / id ever seen — grows until OutOfMemoryError. */
    public static final class VulnerableCache {
        private final Map<String, String> cache = new HashMap<>();

        public String get(String key) {
            return cache.computeIfAbsent(key, k -> "computed:" + k);
        }

        public int size() { return cache.size(); }
    }

    /** FIXED: bounded LRU via LinkedHashMap's access order and eviction hook. */
    public static final class FixedCache {
        private final Map<String, String> cache;

        public FixedCache(int capacity) {
            this.cache = new java.util.LinkedHashMap<>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                    return size() > capacity;
                }
            };
        }

        public String get(String key) {
            return cache.computeIfAbsent(key, k -> "computed:" + k);
        }

        public int size() { return cache.size(); }
    }

    // S03-03 Uncontrolled recursion (CWE-674) -------------------------------------------------------------------

    /** Minimal tree node for the demonstrations. */
    public static final class TreeNode {
        public TreeNode left;
        public TreeNode right;
    }

    /** VULNERABLE: a degenerate (chain-shaped) tree from crafted input overflows the call stack. */
    public static int vulnerableCount(TreeNode n) {
        return n == null ? 0 : 1 + vulnerableCount(n.left) + vulnerableCount(n.right);
    }

    /** FIXED: explicit stack on the heap; depth is limited only by memory. (Or keep trees balanced.) */
    public static int fixedCount(TreeNode root) {
        int count = 0;
        java.util.ArrayDeque<TreeNode> stack = new java.util.ArrayDeque<>();
        if (root != null) {
            stack.push(root);
        }
        while (!stack.isEmpty()) {
            TreeNode n = stack.pop();
            count++;
            if (n.left != null) {
                stack.push(n.left);
            }
            if (n.right != null) {
                stack.push(n.right);
            }
        }
        return count;
    }

    // S03-04 Algorithmic worst case on adversarial input: fixed-pivot quick sort (CWE-407) ----------------------

    /** VULNERABLE: last element as pivot; sorted input (easy to send) makes it O(n²) time and O(n) stack depth. */
    public static void vulnerableQuickSort(int[] a, int lo, int hi) {
        if (lo >= hi) {
            return;
        }
        int p = a[hi];
        int i = lo;
        for (int j = lo; j < hi; j++) {
            if (a[j] < p) {
                int t = a[i];
                a[i++] = a[j];
                a[j] = t;
            }
        }
        int t = a[i];
        a[i] = a[hi];
        a[hi] = t;
        vulnerableQuickSort(a, lo, i - 1);
        vulnerableQuickSort(a, i + 1, hi);
    }

    /** FIXED: use the library sort (dual-pivot quick sort with safeguards) or randomized 3-way quick sort (dsa.algo.Sorts). */
    public static void fixedSort(int[] a) {
        Arrays.sort(a);
    }

    // S03-05 Mutable keys in hash/tree maps (CERT MET11-J) ------------------------------------------------------

    /** A key whose hash depends on mutable state. */
    public static final class MutableKey {
        public int id;

        public MutableKey(int id) { this.id = id; }

        @Override
        public boolean equals(Object o) { return o instanceof MutableKey k && k.id == id; }

        @Override
        public int hashCode() { return Integer.hashCode(id); }
    }

    /** VULNERABLE: after mutation the entry sits in the bucket of the old hash and can no longer be found or removed. */
    public static boolean vulnerableLookupAfterMutation() {
        Map<MutableKey, String> m = new HashMap<>();
        MutableKey k = new MutableKey(1);
        m.put(k, "value");
        k.id = 2;
        return m.containsKey(k); // false: the entry is lost (and leaks)
    }

    /** FIXED: keys are immutable (records with immutable components, String, Integer). */
    public record ImmutableKey(int id) { }

    // S03-06 Inconsistent comparator (CWE-697, CERT MET10-J) -----------------------------------------------------

    /** VULNERABLE: subtraction overflows for large/negative values, so the order is not transitive. */
    public static final Comparator<Integer> VULNERABLE_COMPARATOR = (a, b) -> a - b;

    /** FIXED. */
    public static final Comparator<Integer> FIXED_COMPARATOR = Integer::compare;

    /** VULNERABLE in trees: comparing only by score treats different players with equal scores as the same key. */
    public static int vulnerableLeaderboardSize() {
        TreeMap<int[], String> board = new TreeMap<>(Comparator.comparingInt(p -> p[0]));
        board.put(new int[] {100, 1}, "ali");
        board.put(new int[] {100, 2}, "sara"); // overwrites ali
        return board.size();
    }

    /** FIXED: break ties with a unique field so the comparator is consistent with identity. */
    public static int fixedLeaderboardSize() {
        TreeMap<int[], String> board = new TreeMap<>(
                Comparator.<int[]>comparingInt(p -> p[0]).thenComparingInt(p -> p[1]));
        board.put(new int[] {100, 1}, "ali");
        board.put(new int[] {100, 2}, "sara");
        return board.size();
    }

    // S03-07 Modifying a collection while iterating (CERT MSC06-J, DCL02-J) -------------------------------------

    /** VULNERABLE: throws ConcurrentModificationException — or silently skips elements in some cases. */
    public static List<String> vulnerableRemoveBlanks(List<String> items) {
        for (String s : items) {
            if (s.isBlank()) {
                items.remove(s);
            }
        }
        return items;
    }

    /** FIXED: removeIf (or Iterator.remove) is the supported way to remove during traversal. */
    public static List<String> fixedRemoveBlanks(List<String> items) {
        items.removeIf(String::isBlank);
        return items;
    }

    // S03-08 Loitering references / memory leak (CWE-401, CERT MSC04-J) ----------------------------------------

    /** VULNERABLE: pop() leaves the reference in the array, so popped objects are never garbage collected. */
    public static final class VulnerableStack {
        private Object[] items = new Object[16];
        private int size;

        public void push(Object o) {
            if (size == items.length) {
                items = Arrays.copyOf(items, size * 2);
            }
            items[size++] = o;
        }

        public Object pop() { return items[--size]; }

        Object slot(int i) { return items[i]; }
    }

    /** FIXED: clear the slot (see dsa.linear.ArrayStack.pop). */
    public static final class FixedStack {
        private Object[] items = new Object[16];
        private int size;

        public void push(Object o) {
            if (size == items.length) {
                items = Arrays.copyOf(items, size * 2);
            }
            items[size++] = o;
        }

        public Object pop() {
            if (size == 0) {
                throw new java.util.NoSuchElementException();
            }
            Object o = items[--size];
            items[size] = null;
            return o;
        }

        Object slot(int i) { return items[i]; }
    }

    // S03-09 Allocation sized by untrusted input (CWE-789) ------------------------------------------------------

    /** VULNERABLE: a length prefix of 2,000,000,000 from the network allocates gigabytes before any data arrives. */
    public static byte[] vulnerableReadFrame(int declaredLength) {
        return new byte[declaredLength];
    }

    /** FIXED: enforce a maximum frame size before allocating; read incrementally for large payloads. */
    public static byte[] fixedReadFrame(int declaredLength) {
        final int maxFrame = 1 << 20; // 1 MiB
        if (declaredLength < 0 || declaredLength > maxFrame) {
            throw new IllegalArgumentException("frame length out of range: " + declaredLength);
        }
        return new byte[declaredLength];
    }

    // S03-10 Infinite loop on cyclic or malformed structure (CWE-835) -------------------------------------------

    /** Linked node used by the demo. */
    public static final class Link {
        public Link next;
    }

    /** VULNERABLE: a crafted cycle (e.g. in a deserialized or parsed list) never terminates. */
    public static int vulnerableLength(Link head) {
        int n = 0;
        for (Link x = head; x != null; x = x.next) {
            n++;
        }
        return n;
    }

    /** FIXED: bound the walk (or detect cycles with Floyd / a visited set). */
    public static int fixedLength(Link head, int maxNodes) {
        int n = 0;
        Set<Link> seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (Link x = head; x != null; x = x.next) {
            if (!seen.add(x)) {
                throw new IllegalArgumentException("cycle detected");
            }
            if (++n > maxNodes) {
                throw new IllegalArgumentException("list too long");
            }
        }
        return n;
    }

    // S03-11 Wrong argument type in collection methods (CERT EXP04-J) -------------------------------------------

    /** VULNERABLE: contains(Object) compiles with a Long, but a List<Integer> never contains a Long: always false. */
    public static boolean vulnerableIsAllowed(List<Integer> allowedIds, long requestedId) {
        return allowedIds.contains(requestedId);
    }

    /** FIXED: convert with an overflow check so the types match. */
    public static boolean fixedIsAllowed(List<Integer> allowedIds, long requestedId) {
        if (requestedId < Integer.MIN_VALUE || requestedId > Integer.MAX_VALUE) {
            return false;
        }
        return allowedIds.contains((int) requestedId);
    }

    // S03-12 Off-by-one in bounds (CWE-193) ---------------------------------------------------------------------

    /** VULNERABLE: "<=" reads one element past the end (ArrayIndexOutOfBoundsException; in C, a buffer over-read). */
    public static int vulnerableSum(int[] a) {
        int s = 0;
        for (int i = 0; i <= a.length; i++) {
            s += a[i];
        }
        return s;
    }

    /** FIXED: half-open ranges [0, n) everywhere, or the enhanced for loop. */
    public static long fixedSum(int[] a) {
        long s = 0;
        for (int v : a) {
            s += v;
        }
        return s;
    }
}
