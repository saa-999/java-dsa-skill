package dsa.casestudies;

import dsa.tests.Check;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Random;
import java.util.TreeMap;

/**
 * Tests for the design case studies. Each case study is compared against the simplest correct model
 * ("brute force": sort everything, scan everything) on thousands of random operations. The model is slow but
 * obviously right, which is what makes it a good oracle.
 */
public final class CaseStudyTests {

    private CaseStudyTests() { }

    public static void run() {
        leaderboard();
        slidingWindow();
        tokenBucket();
        autocomplete();
        versionedStore();
        intervalSet();
        lfuCache();
        runningMedian();
        timerQueue();
    }

    // ------------------------------------------------------------------ 1. leaderboard

    private static void leaderboard() {
        Leaderboard board = new Leaderboard(7);
        Map<String, Long> model = new HashMap<>();
        Random rnd = new Random(1);
        for (int step = 0; step < 20_000; step++) {
            String player = "p" + rnd.nextInt(300);
            switch (rnd.nextInt(5)) {
                case 0 -> {
                    long s = rnd.nextInt(50); // small range: many ties, which exercises the tie-break
                    board.setScore(player, s);
                    model.put(player, s);
                }
                case 1 -> {
                    long d = rnd.nextInt(10);
                    board.addScore(player, d);
                    model.merge(player, d, Long::sum);
                }
                case 2 -> Check.assertEquals(model.remove(player) != null, board.remove(player), "leaderboard remove");
                case 3 -> {
                    List<String> order = modelOrder(model);
                    int idx = order.indexOf(player);
                    OptionalInt expected = idx < 0 ? OptionalInt.empty() : OptionalInt.of(idx + 1);
                    Check.assertEquals(expected, board.rank(player), "leaderboard rank");
                }
                default -> {
                    int k = rnd.nextInt(12);
                    List<String> order = modelOrder(model);
                    Check.assertEquals(order.subList(0, Math.min(k, order.size())), board.top(k), "leaderboard top k");
                }
            }
            if (step % 1_000 == 0) {
                board.checkInvariants();
            }
        }
        board.checkInvariants();
        Check.assertEquals(model.size(), board.size(), "leaderboard size");
        Check.assertEquals(OptionalLong.empty(), board.score("nobody"), "unknown player has no score");

        Check.assertThrows(IllegalArgumentException.class, () -> board.setScore("", 1), "empty name rejected");
        Check.assertThrows(IllegalArgumentException.class,
                () -> board.setScore("x".repeat(Leaderboard.MAX_NAME_LENGTH + 1), 1), "long name rejected");
        Check.assertThrows(IllegalArgumentException.class, () -> board.top(-1), "negative k rejected");
        board.setScore("max", Long.MAX_VALUE);
        Check.assertThrows(ArithmeticException.class, () -> board.addScore("max", 1), "score overflow detected");
        board.checkInvariants();
    }

    private static List<String> modelOrder(Map<String, Long> model) {
        List<String> players = new ArrayList<>(model.keySet());
        players.sort(Comparator.<String>comparingLong(model::get).reversed().thenComparing(Comparator.naturalOrder()));
        return players;
    }

    // ------------------------------------------------------------------ 2. rate limiters

    private static void slidingWindow() {
        long[] now = {-1_000}; // negative start: System.nanoTime may be negative too
        int limit = 5;
        long window = 100;
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(limit, window, () -> now[0]);
        List<Long> acceptedTimes = new ArrayList<>();
        Random rnd = new Random(2);
        for (int step = 0; step < 20_000; step++) {
            now[0] += rnd.nextInt(40);
            long t = now[0];
            long inWindow = acceptedTimes.stream().filter(a -> t - a < window).count();
            boolean expected = inWindow < limit;
            Check.assertEquals(expected, limiter.tryAcquire(), "sliding window decision");
            if (expected) {
                acceptedTimes.add(t);
            }
            if (acceptedTimes.size() > 50) {
                acceptedTimes.subList(0, 25).clear(); // keep the model small; old entries are far outside the window
            }
        }
        Check.assertTrue(limiter.inWindow() <= limit, "sliding window never holds more than the limit");
        Check.assertThrows(IllegalArgumentException.class,
                () -> new SlidingWindowRateLimiter(0, 1, System::nanoTime), "limit > 0");
    }

    private static void tokenBucket() {
        long[] now = {0};
        TokenBucketRateLimiter bucket = new TokenBucketRateLimiter(3, 10, () -> now[0]);
        // Starts full: a burst of 3 passes, the 4th fails.
        Check.assertTrue(bucket.tryAcquire() && bucket.tryAcquire() && bucket.tryAcquire(), "burst up to capacity");
        Check.assertFalse(bucket.tryAcquire(), "bucket empty");
        now[0] += 9;
        Check.assertFalse(bucket.tryAcquire(), "not a whole token yet");
        now[0] += 1;
        Check.assertTrue(bucket.tryAcquire(), "one token after one period");
        now[0] += 25; // 2.5 periods: 2 tokens, half a period carried over
        Check.assertEquals(2L, bucket.availableTokens(), "two whole tokens");
        now[0] += 5;  // the carried half plus this half make the third token
        Check.assertEquals(3L, bucket.availableTokens(), "fractional progress kept");
        now[0] = Long.MAX_VALUE - 1; // huge idle period must not overflow
        Check.assertEquals(3L, bucket.availableTokens(), "capped at capacity after a long idle");
        now[0] -= 1_000; // clock goes backwards: nothing is added, nothing breaks
        Check.assertEquals(3L, bucket.availableTokens(), "backwards clock is harmless");

        // Long-run rate: over T time units at most capacity + T / period requests pass.
        long[] t = {0};
        TokenBucketRateLimiter b2 = new TokenBucketRateLimiter(5, 7, () -> t[0]);
        Random rnd = new Random(3);
        int passed = 0;
        for (int i = 0; i < 50_000; i++) {
            t[0] += rnd.nextInt(3);
            if (b2.tryAcquire()) {
                passed++;
            }
        }
        Check.assertTrue(passed <= 5 + t[0] / 7, "token bucket respects the long-run rate");
        Check.assertTrue(passed >= t[0] / 7 - 1, "token bucket does not under-admit when requests are constant");
    }

    // ------------------------------------------------------------------ 3. autocomplete

    private static void autocomplete() {
        int k = 4;
        AutocompleteIndex index = new AutocompleteIndex(k);
        Map<String, Long> model = new HashMap<>();
        Random rnd = new Random(4);
        String letters = "abc";
        for (int step = 0; step < 6_000; step++) {
            String term = randomWord(rnd, letters, 1 + rnd.nextInt(5));
            if (rnd.nextInt(3) > 0) {
                long d = 1 + rnd.nextInt(5);
                index.record(term, d);
                model.merge(term, d, Long::sum);
            } else {
                String prefix = term.substring(0, rnd.nextInt(term.length() + 1));
                List<String> expected = model.keySet().stream()
                        .filter(w -> w.startsWith(prefix))
                        .sorted(Comparator.<String>comparingLong(model::get).reversed()
                                .thenComparing(Comparator.naturalOrder()))
                        .limit(k)
                        .toList();
                Check.assertEquals(expected, index.suggest(prefix), "autocomplete suggest");
            }
        }
        index.checkInvariants();
        Check.assertEquals(List.of(), index.suggest("zzz"), "unknown prefix gives nothing");
        Check.assertThrows(IllegalArgumentException.class, () -> index.record("a", 0), "counts may only grow");
        Check.assertThrows(IllegalArgumentException.class,
                () -> index.record("a".repeat(AutocompleteIndex.MAX_TERM_LENGTH + 1), 1), "long term rejected");
    }

    private static String randomWord(Random rnd, String letters, int len) {
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(letters.charAt(rnd.nextInt(letters.length())));
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ 4. versioned store

    private static void versionedStore() {
        VersionedKeyValueStore<String, Integer> store = new VersionedKeyValueStore<>();
        Map<String, TreeMap<Long, Integer>> model = new HashMap<>();
        Random rnd = new Random(5);
        for (int step = 0; step < 20_000; step++) {
            String key = "k" + rnd.nextInt(20);
            long time = rnd.nextInt(1_000); // writes arrive out of order on purpose
            if (rnd.nextBoolean()) {
                store.put(key, step, time);
                model.computeIfAbsent(key, x -> new TreeMap<>()).put(time, step);
            } else {
                TreeMap<Long, Integer> versions = model.get(key);
                Optional<Integer> expected = Optional.empty();
                if (versions != null) {
                    // Brute force: scan every version instead of floorEntry.
                    long best = Long.MIN_VALUE;
                    for (Map.Entry<Long, Integer> e : versions.entrySet()) {
                        if (e.getKey() <= time && e.getKey() >= best) {
                            best = e.getKey();
                            expected = Optional.of(e.getValue());
                        }
                    }
                }
                Check.assertEquals(expected, store.get(key, time), "versioned get");
            }
        }
        store.put("x", 1, 10);
        store.put("x", 2, 20);
        store.put("x", 3, 30);
        store.compactBefore(25);
        Check.assertEquals(Optional.of(2), store.get("x", 25), "compaction keeps the version visible at the cut");
        Check.assertEquals(Optional.of(3), store.latest("x"), "latest");
        Check.assertEquals(2, store.versionCount("x"), "older version dropped");
    }

    // ------------------------------------------------------------------ 5. interval set

    private static void intervalSet() {
        IntervalSet set = new IntervalSet();
        boolean[] model = new boolean[200];
        Random rnd = new Random(6);
        for (int step = 0; step < 20_000; step++) {
            int a = rnd.nextInt(model.length + 1);
            int b = rnd.nextInt(model.length + 1);
            int lo = Math.min(a, b);
            int hi = Math.max(a, b);
            boolean add = rnd.nextBoolean();
            if (add) {
                set.add(lo, hi);
            } else {
                set.remove(lo, hi);
            }
            for (int i = lo; i < hi; i++) {
                model[i] = add;
            }
            int x = rnd.nextInt(model.length);
            Check.assertEquals(model[x], set.contains(x), "interval contains");
            if (step % 500 == 0) {
                set.checkInvariants();
                long count = 0;
                int runs = 0;
                for (int i = 0; i < model.length; i++) {
                    if (model[i]) {
                        count++;
                        if (i == 0 || !model[i - 1]) {
                            runs++;
                        }
                    }
                }
                Check.assertEquals(count, set.coveredLength(), "interval covered length");
                Check.assertEquals(runs, set.rangeCount(), "ranges are merged maximally");
            }
        }
        IntervalSet touching = new IntervalSet();
        touching.add(1, 3);
        touching.add(3, 5);
        Check.assertEquals(1, touching.rangeCount(), "touching ranges merge");
        touching.add(0, Long.MAX_VALUE);
        Check.assertEquals(Long.MAX_VALUE, touching.coveredLength(), "full domain fits in a long");
        Check.assertThrows(IllegalArgumentException.class, () -> touching.add(5, 4), "reversed range rejected");
        Check.assertThrows(IllegalArgumentException.class, () -> touching.add(-1, 4), "negative start rejected");
    }

    // ------------------------------------------------------------------ 6. LFU cache

    private static void lfuCache() {
        int capacity = 8;
        LFUCache<Integer, Integer> cache = new LFUCache<>(capacity);
        // Model: key -> {value, count, lastUse}; eviction picks min (count, lastUse) by a full scan.
        Map<Integer, long[]> model = new HashMap<>();
        Random rnd = new Random(7);
        long clock = 0;
        for (int step = 0; step < 30_000; step++) {
            int key = rnd.nextInt(20);
            clock++;
            if (rnd.nextBoolean()) {
                long[] e = model.get(key);
                Integer expected = e == null ? null : (int) e[0];
                if (e != null) {
                    e[1]++;
                    e[2] = clock;
                }
                Check.assertEquals(expected, cache.get(key), "lfu get");
            } else {
                long[] e = model.get(key);
                if (e != null) {
                    e[0] = step;
                    e[1]++;
                    e[2] = clock;
                } else {
                    if (model.size() == capacity) {
                        Integer victim = null;
                        for (Map.Entry<Integer, long[]> m : model.entrySet()) {
                            long[] v = m.getValue();
                            if (victim == null || v[1] < model.get(victim)[1]
                                    || v[1] == model.get(victim)[1] && v[2] < model.get(victim)[2]) {
                                victim = m.getKey();
                            }
                        }
                        model.remove(victim);
                    }
                    model.put(key, new long[] {step, 1, clock});
                }
                cache.put(key, step);
            }
            if (step % 1_000 == 0) {
                cache.checkInvariants();
            }
        }
        cache.checkInvariants();
        Check.assertEquals(model.size(), cache.size(), "lfu size");
        for (Map.Entry<Integer, long[]> m : model.entrySet()) {
            Check.assertEquals((int) m.getValue()[1], cache.useCount(m.getKey()), "lfu use count");
        }
    }

    // ------------------------------------------------------------------ 7. running median

    private static void runningMedian() {
        RunningMedian rm = new RunningMedian();
        Check.assertThrows(java.util.NoSuchElementException.class, rm::median, "median of nothing");
        List<Long> model = new ArrayList<>();
        Random rnd = new Random(8);
        for (int step = 0; step < 3_000; step++) {
            long x = rnd.nextInt(100) - 50;
            rm.add(x);
            model.add(x);
            List<Long> sorted = new ArrayList<>(model);
            sorted.sort(null);
            int n = sorted.size();
            double expected = n % 2 == 1 ? sorted.get(n / 2) : (sorted.get(n / 2 - 1) + sorted.get(n / 2)) / 2.0;
            Check.assertNear(expected, rm.median(), 1e-9, "running median");
        }
        rm.checkInvariants();
        RunningMedian big = new RunningMedian();
        big.add(Long.MAX_VALUE);
        big.add(Long.MAX_VALUE);
        Check.assertNear(Long.MAX_VALUE, big.median(), 1e3, "median of two huge values does not overflow");
    }

    // ------------------------------------------------------------------ 8. timer queue

    private static void timerQueue() {
        TimerQueue<Integer> timers = new TimerQueue<>();
        // Model: list of {due, seq, id}, scanned in full.
        List<long[]> model = new ArrayList<>();
        Map<Integer, TimerQueue.Handle<Integer>> handles = new HashMap<>();
        Random rnd = new Random(9);
        long now = 0;
        int nextId = 0;
        for (int step = 0; step < 20_000; step++) {
            int op = rnd.nextInt(10);
            if (op < 5) {
                long due = now + rnd.nextInt(100);
                int id = nextId++;
                handles.put(id, timers.schedule(due, id));
                model.add(new long[] {due, id});
            } else if (op < 9) {
                if (!handles.isEmpty()) {
                    int id = rnd.nextInt(nextId);
                    TimerQueue.Handle<Integer> h = handles.get(id);
                    if (h != null) {
                        boolean wasPending = model.removeIf(m -> m[1] == id);
                        Check.assertEquals(wasPending, timers.cancel(h), "timer cancel result");
                    }
                }
            } else {
                now += rnd.nextInt(30);
                final long t = now;
                List<long[]> due = new ArrayList<>(model.stream().filter(m -> m[0] <= t).toList());
                due.sort(Comparator.<long[]>comparingLong(m -> m[0]).thenComparingLong(m -> m[1]));
                List<Integer> expected = due.stream().map(m -> (int) m[1]).toList();
                model.removeIf(m -> m[0] <= t);
                Check.assertEquals(expected, timers.pollDue(now), "timers fire in (due, schedule) order");
            }
            Check.assertEquals(model.size(), timers.size(), "timer live count");
            // Memory bound: dead entries never exceed max(64, live) by more than one cancel's worth.
            Check.assertTrue(timers.heapSize() - timers.size() <= Math.max(65, timers.size() + 1),
                    "lazy deletion keeps dead entries bounded");
        }
        timers.checkInvariants();
        TimerQueue<String> other = new TimerQueue<>();
        TimerQueue.Handle<String> foreign = other.schedule(1, "x");
        TimerQueue<String> mine = new TimerQueue<>();
        Check.assertThrows(IllegalArgumentException.class, () -> mine.cancel(foreign), "foreign handle rejected");
    }
}
