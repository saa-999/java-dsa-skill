package dsa.patterns.structural;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Flyweight (GoF p. 195): share fine-grained objects to support huge numbers of them efficiently.
 *
 * <p>Split state in two:
 * <ul>
 *   <li><b>Intrinsic</b> (shared, immutable): the glyph's character, font and size — stored once in a {@link Glyph}.</li>
 *   <li><b>Extrinsic</b> (per use): the position in the document — kept by the caller, here as an index in a list.</li>
 * </ul>
 * A document of one million characters in one font needs only about a hundred {@code Glyph} objects instead of a
 * million. This is the GoF book's own document-editor motivation.
 *
 * <p>JDK examples: {@code Integer.valueOf} caches −128..127 (which is also why {@code ==} on boxed Integers "works" for
 * small values and fails for large ones — CERT EXP03-J); {@code String.intern()}; enum constants.
 *
 * <p>Requirements: flyweights must be immutable (they are shared) and the factory must be thread-safe if shared
 * between threads ({@code ConcurrentHashMap.computeIfAbsent} is atomic). Bound the cache when keys come from input.
 */
public final class FlyweightGlyphs {

    /** Intrinsic state only; immutable, so sharing is safe. */
    public record Glyph(char symbol, String font, int size) {
        public Glyph {
            Objects.requireNonNull(font, "font");
        }
    }

    private static final int MAX_CACHED = 100_000;

    private final Map<Glyph, Glyph> pool = new ConcurrentHashMap<>();
    private final List<Glyph> document = new ArrayList<>(); // extrinsic state: position = list index

    /** Factory: returns the shared instance for these intrinsic values. */
    public Glyph glyph(char symbol, String font, int size) {
        Glyph key = new Glyph(symbol, font, size);
        if (pool.size() >= MAX_CACHED && !pool.containsKey(key)) {
            return key; // cache full: still correct, just not shared (avoids unbounded growth)
        }
        return pool.computeIfAbsent(key, k -> k);
    }

    public void type(String text, String font, int size) {
        for (int i = 0; i < text.length(); i++) {
            document.add(glyph(text.charAt(i), font, size));
        }
    }

    public int documentLength() { return document.size(); }

    public int distinctGlyphObjects() { return pool.size(); }

    public Glyph at(int position) { return document.get(position); }
}
