package dsa.tree;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Trie (prefix tree) over strings.
 *
 * <h2>Idea</h2>
 * Each edge is labelled with one character; a word is a path from the root. Words that share a prefix share the
 * path for that prefix. A node marks whether a word ends there.
 *
 * <h2>Costs (L = length of the word, σ = alphabet size)</h2>
 * <pre>
 * insert / contains / startsWith  O(L · c), where c is the cost of one child lookup
 * keysWithPrefix                  O(L + size of the output subtree)
 * </pre>
 * Independent of how many words are stored — unlike a balanced BST of strings (O(L · log n)).
 *
 * <h2>Child storage — the main design choice</h2>
 * <ul>
 *   <li>Array of size σ (e.g. 26): O(1) lookup, but 26 references per node, mostly null — wasteful for sparse data.</li>
 *   <li>HashMap: O(1) expected, compact for sparse nodes, no order.</li>
 *   <li>TreeMap (used here): O(log σ) lookup, but children come out sorted, so prefix listing is alphabetical
 *       for free — exactly what autocomplete needs.</li>
 * </ul>
 * A radix (compressed) trie merges chains of single-child nodes into one edge labelled with a string,
 * cutting the node count from O(total characters) to O(number of words).
 *
 * <h2>Safety</h2>
 * Long attacker-supplied strings create long paths; recursive algorithms would overflow the stack. All methods
 * here are iterative, and {@code maxWordLength} bounds memory per insert (CWE-770).
 */
public final class Trie {

    private static final class Node {
        final Map<Character, Node> children = new TreeMap<>();
        boolean isWord;
        int wordsBelow; // words in this subtree, enables O(L) countWithPrefix
    }

    private final Node root = new Node();
    private final int maxWordLength;
    private int size;

    public Trie() {
        this(1_000);
    }

    public Trie(int maxWordLength) {
        if (maxWordLength <= 0) {
            throw new IllegalArgumentException("maxWordLength must be positive");
        }
        this.maxWordLength = maxWordLength;
    }

    public int size() { return size; }

    /** @return true if the word was new */
    public boolean insert(String word) {
        validate(word);
        if (contains(word)) {
            return false;
        }
        Node x = root;
        x.wordsBelow++;
        for (int i = 0; i < word.length(); i++) {
            x = x.children.computeIfAbsent(word.charAt(i), c -> new Node());
            x.wordsBelow++;
        }
        x.isWord = true;
        size++;
        return true;
    }

    public boolean contains(String word) {
        validate(word);
        Node x = find(word);
        return x != null && x.isWord;
    }

    public boolean startsWith(String prefix) {
        validate(prefix);
        return find(prefix) != null;
    }

    public int countWithPrefix(String prefix) {
        validate(prefix);
        Node x = find(prefix);
        return x == null ? 0 : x.wordsBelow;
    }

    /** Removes a word and prunes nodes that no longer lead to any word. */
    public boolean delete(String word) {
        validate(word);
        if (!contains(word)) {
            return false;
        }
        Node x = root;
        x.wordsBelow--;
        for (int i = 0; i < word.length(); i++) {
            Node child = x.children.get(word.charAt(i));
            child.wordsBelow--;
            if (child.wordsBelow == 0) {
                x.children.remove(word.charAt(i)); // the whole remaining path served only this word
                size--;
                return true;
            }
            x = child;
        }
        x.isWord = false;
        size--;
        return true;
    }

    /** All words with the prefix, in alphabetical order (TreeMap children + DFS in order). */
    public List<String> keysWithPrefix(String prefix, int limit) {
        validate(prefix);
        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be positive");
        }
        List<String> out = new ArrayList<>();
        Node start = find(prefix);
        if (start == null) {
            return out;
        }
        record Item(Node node, String text) { }
        Deque<Item> stack = new ArrayDeque<>();
        stack.push(new Item(start, prefix));
        while (!stack.isEmpty() && out.size() < limit) {
            Item it = stack.pop();
            if (it.node().isWord) {
                out.add(it.text());
            }
            // Push children in reverse so the smallest character is popped first: alphabetical output.
            List<Map.Entry<Character, Node>> kids = new ArrayList<>(it.node().children.entrySet());
            for (int i = kids.size() - 1; i >= 0; i--) {
                stack.push(new Item(kids.get(i).getValue(), it.text() + kids.get(i).getKey()));
            }
        }
        return out;
    }

    private Node find(String s) {
        Node x = root;
        for (int i = 0; i < s.length() && x != null; i++) {
            x = x.children.get(s.charAt(i));
        }
        return x;
    }

    private void validate(String s) {
        if (s == null) {
            throw new IllegalArgumentException("string must not be null");
        }
        if (s.length() > maxWordLength) {
            throw new IllegalArgumentException("string longer than " + maxWordLength);
        }
    }
}
