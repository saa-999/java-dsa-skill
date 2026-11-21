package dsa.hash;

import dsa.adt.SymbolTable;
import dsa.tests.Check;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public final class HashTests {

    private HashTests() { }

    public static void run() {
        ChainingHashMap<Integer, Integer> chaining = new ChainingHashMap<>();
        randomAgainstHashMap(chaining, "chaining");
        chaining.checkInvariants();

        LinearProbingHashMap<Integer, Integer> probing = new LinearProbingHashMap<>();
        randomAgainstHashMap(probing, "probing");
        probing.checkInvariants();

        Check.assertThrows(IllegalArgumentException.class, () -> chaining.put(null, 1), "null key rejected");
        Check.assertThrows(IllegalArgumentException.class, () -> probing.put(1, null), "null value rejected");

        collidingKeys();
        lruCache();
        bloomFilter();
    }

    private static void randomAgainstHashMap(SymbolTable<Integer, Integer> mine, String name) {
        Random rnd = new Random(5);
        Map<Integer, Integer> ref = new HashMap<>();
        for (int step = 0; step < 50_000; step++) {
            int key = rnd.nextInt(5_000) - 2_500; // include negative keys: negative hash codes
            switch (rnd.nextInt(3)) {
                case 0 -> {
                    mine.put(key, step);
                    ref.put(key, step);
                }
                case 1 -> Check.assertEquals(ref.remove(key), mine.remove(key), name + " remove");
                default -> Check.assertEquals(ref.get(key), mine.get(key), name + " get");
            }
        }
        Check.assertEquals(ref.size(), mine.size(), name + " size");
        Set<Integer> keys = new HashSet<>();
        mine.keys().forEach(keys::add);
        Check.assertEquals(ref.keySet(), keys, name + " key set");
    }

    /** Strings built from "Aa" and "BB" all share one hashCode: correctness must survive total collision. */
    private static void collidingKeys() {
        Check.assertEquals("Aa".hashCode(), "BB".hashCode(), "Aa and BB collide");
        ChainingHashMap<String, Integer> map = new ChainingHashMap<>();
        String[] parts = {"Aa", "BB"};
        int n = 0;
        for (int mask = 0; mask < 256; mask++) {
            StringBuilder sb = new StringBuilder();
            for (int bit = 0; bit < 8; bit++) {
                sb.append(parts[(mask >> bit) & 1]);
            }
            map.put(sb.toString(), n++);
        }
        Check.assertEquals(256, map.size(), "all colliding keys stored");
        Check.assertEquals(256, map.longestChain(), "all 256 keys landed in one chain (the flooding shape)");
        Check.assertEquals(0, map.get("AaAaAaAaAaAaAaAa"), "lookup still correct under collision");
        map.checkInvariants();
    }

    private static void lruCache() {
        LRUCache<String, Integer> cache = new LRUCache<>(2);
        cache.put("a", 1);
        cache.put("b", 2);
        cache.get("a");          // a becomes most recent
        cache.put("c", 3);       // evicts b
        Check.assertEquals(null, cache.get("b"), "LRU evicted b");
        Check.assertEquals(1, cache.get("a"), "a survived");
        Check.assertEquals(java.util.List.of("a", "c"), cache.keysByRecency(), "recency order");
        Check.assertEquals(2, cache.size(), "LRU size bounded");
        Check.assertThrows(IllegalArgumentException.class, () -> new LRUCache<String, String>(0), "capacity > 0");
    }

    private static void bloomFilter() {
        int n = 10_000;
        BloomFilter<Integer> bf = new BloomFilter<>(n, 0.01);
        for (int i = 0; i < n; i++) {
            bf.add(i);
        }
        boolean allFound = true;
        for (int i = 0; i < n; i++) {
            allFound &= bf.mightContain(i);
        }
        Check.assertTrue(allFound, "Bloom filter has no false negatives");
        int falsePositives = 0;
        int trials = 100_000;
        for (int i = n; i < n + trials; i++) {
            if (bf.mightContain(i)) {
                falsePositives++;
            }
        }
        double rate = (double) falsePositives / trials;
        Check.assertTrue(rate < 0.02, "Bloom false-positive rate near 1% (measured " + rate + ")");
        Check.assertEquals(7, bf.hashCount(), "k = round(m/n ln 2) = 7 for p = 1%");
        Check.assertNear(0.01, bf.expectedFalsePositiveRate(n), 0.001, "predicted rate matches the formula");
    }
}
