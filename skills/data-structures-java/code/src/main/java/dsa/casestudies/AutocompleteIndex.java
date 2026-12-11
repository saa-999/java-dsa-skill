package dsa.casestudies;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Search-box autocomplete: record how often each term is used, then return the k most used terms with a prefix.
 *
 * <h2>Design (see references/examples/design-case-studies.md §3)</h2>
 * Queries happen on every keystroke, so query time must not depend on how many terms share the prefix.
 * <table>
 *   <caption>Candidates considered (p = prefix length, m = matching terms, L = term length)</caption>
 *   <tr><th>Design</th><th>record</th><th>query</th><th>memory</th></tr>
 *   <tr><td>Sorted array + binary search for the prefix range, then select top k</td><td>O(n) insert</td><td>O(log n + m log k)</td><td>O(n)</td></tr>
 *   <tr><td>Trie, DFS the whole subtree on query</td><td>O(L)</td><td>O(p + m log k)</td><td>O(total chars)</td></tr>
 *   <tr><td><b>Trie with a cached top-k list in every node (chosen)</b></td><td>O(L·k)</td><td>O(p + k)</td><td>O(nodes·k)</td></tr>
 * </table>
 * The chosen design moves work from the query (hot path) to the update (cooler path) and pays in memory.
 *
 * <p>Why the cache stays exact: counts only grow. When one term's count rises, the true top k of a subtree is
 * the top k of (old cached top k plus that term), because no other term changed. If counts could fall, a term
 * outside the cache might deserve a slot, and the cache would need a rebuild from the children. That is why the
 * contract allows only positive increments.
 *
 * <p>Not thread-safe.
 */
public final class AutocompleteIndex {

    /** Upper bound on term length: terms are user input and each character costs a trie node (CWE-770). */
    public static final int MAX_TERM_LENGTH = 100;

    private static final class Node {
        final Map<Character, Node> children = new HashMap<>();
        final List<String> top = new ArrayList<>(); // best first, at most k
    }

    private final int k;
    private final Node root = new Node();
    private final Map<String, Long> counts = new HashMap<>();
    /** Higher count first; ties broken alphabetically so results are deterministic. */
    private final Comparator<String> byPopularity;

    public AutocompleteIndex(int k) {
        if (k <= 0) {
            throw new IllegalArgumentException("k must be positive");
        }
        this.k = k;
        this.byPopularity = Comparator.<String>comparingLong(counts::get).reversed()
                .thenComparing(Comparator.naturalOrder());
    }

    /** Records {@code delta} more uses of {@code term}. O(L·k). */
    public void record(String term, long delta) {
        Objects.requireNonNull(term, "term");
        if (term.isEmpty() || term.length() > MAX_TERM_LENGTH) {
            throw new IllegalArgumentException("term must have 1.." + MAX_TERM_LENGTH + " characters");
        }
        if (delta <= 0) {
            throw new IllegalArgumentException("delta must be positive (counts may only grow; see class comment)");
        }
        counts.merge(term, delta, Math::addExact);
        Node x = root;
        offer(x, term);
        for (int i = 0; i < term.length(); i++) {
            x = x.children.computeIfAbsent(term.charAt(i), c -> new Node());
            offer(x, term);
        }
    }

    /** Up to k terms starting with {@code prefix}, most used first. O(p + k). */
    public List<String> suggest(String prefix) {
        Objects.requireNonNull(prefix, "prefix");
        Node x = root;
        for (int i = 0; i < prefix.length() && x != null; i++) {
            x = x.children.get(prefix.charAt(i));
        }
        return x == null ? List.of() : List.copyOf(x.top);
    }

    public long count(String term) {
        return counts.getOrDefault(term, 0L);
    }

    /** Puts term into the node's top list (it may already be there with an older count), keeping order and size. */
    private void offer(Node node, String term) {
        List<String> top = node.top;
        top.remove(term); // O(k); its position may change because its count grew
        int i = 0;
        while (i < top.size() && byPopularity.compare(top.get(i), term) < 0) {
            i++;
        }
        if (i < k) {
            top.add(i, term);
            if (top.size() > k) {
                top.remove(top.size() - 1);
            }
        }
    }

    /** Checks every cached list against a full scan of its subtree. O(total size); tests only. */
    void checkInvariants() {
        checkNode(root, "");
    }

    private List<String> checkNode(Node node, String prefix) {
        List<String> all = new ArrayList<>();
        if (counts.containsKey(prefix)) {
            all.add(prefix);
        }
        for (Map.Entry<Character, Node> e : node.children.entrySet()) {
            all.addAll(checkNode(e.getValue(), prefix + e.getKey()));
        }
        List<String> expected = new ArrayList<>(all);
        expected.sort(byPopularity);
        if (expected.size() > k) {
            expected = expected.subList(0, k);
        }
        if (!expected.equals(node.top)) {
            throw new IllegalStateException("top-k cache wrong at prefix '" + prefix + "': " + node.top
                    + " expected " + expected);
        }
        return all;
    }
}
