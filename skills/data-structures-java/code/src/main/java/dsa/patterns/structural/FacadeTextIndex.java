package dsa.patterns.structural;

import dsa.hash.ChainingHashMap;
import dsa.heap.BinaryHeap;
import dsa.tree.Trie;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Facade (GoF p. 185): one simple interface in front of a subsystem of several classes.
 *
 * <p>Example: a tiny search feature built from three data structures —
 * a {@link Trie} for autocomplete, a {@link ChainingHashMap} for word frequencies, and a {@link BinaryHeap} for top-k.
 * Callers see three methods ({@link #addDocument}, {@link #autocomplete}, {@link #topWords}) and none of the parts.
 *
 * <p>Benefits: fewer dependencies for clients, one place for validation and limits, subsystem can change freely.
 * The facade does not forbid direct use of the subsystem when advanced callers need it.
 * Risk: a facade that keeps growing becomes a "god object" — split it by responsibility before that happens.
 */
public final class FacadeTextIndex {

    private static final int MAX_DOCUMENT_LENGTH = 1_000_000; // bound work per call (CWE-400)

    private final Trie prefixes = new Trie(100);
    private final ChainingHashMap<String, Integer> frequency = new ChainingHashMap<>();

    public void addDocument(String text) {
        if (text == null || text.length() > MAX_DOCUMENT_LENGTH) {
            throw new IllegalArgumentException("text missing or too long");
        }
        for (String w : text.toLowerCase(Locale.ROOT).split("[^\\p{L}]+")) {
            if (w.isEmpty() || w.length() > 100) {
                continue; // skip noise and absurdly long tokens
            }
            prefixes.insert(w);
            Integer c = frequency.get(w);
            frequency.put(w, c == null ? 1 : c + 1);
        }
    }

    public List<String> autocomplete(String prefix, int limit) {
        if (prefix == null) {
            throw new IllegalArgumentException("prefix must not be null");
        }
        return prefixes.keysWithPrefix(prefix.toLowerCase(Locale.ROOT), limit);
    }

    /**
     * The k most frequent words, most frequent first. A min-heap of size k keeps the best k seen so far:
     * O(n log k) time and O(k) memory instead of sorting all n words.
     */
    public List<String> topWords(int k) {
        if (k <= 0) {
            throw new IllegalArgumentException("k must be positive");
        }
        Comparator<String> byCountThenWord = Comparator.<String>comparingInt(frequency::get)
                .thenComparing(Comparator.reverseOrder()); // ties: alphabetical first among equals in the final list
        BinaryHeap<String> heap = new BinaryHeap<>(byCountThenWord);
        for (String w : frequency.keys()) {
            heap.offer(w);
            if (heap.size() > k) {
                heap.poll(); // drop the smallest: it cannot be in the top k
            }
        }
        List<String> out = new ArrayList<>(heap.size());
        while (!heap.isEmpty()) {
            out.add(heap.poll());
        }
        Collections.reverse(out);
        return out;
    }
}
