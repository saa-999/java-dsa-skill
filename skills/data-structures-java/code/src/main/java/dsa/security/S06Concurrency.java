package dsa.security;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

/**
 * S06 — Concurrency weaknesses. Explanations: references/security/06-concurrency.md.
 *
 * <p>Two separate problems: <b>atomicity</b> (a compound action is interrupted halfway) and <b>visibility</b>
 * (a thread never sees another thread's write). Synchronisation solves both; volatile solves only visibility.
 */
public final class S06Concurrency {

    private S06Concurrency() { }

    // S06-01 Race on a compound operation (CWE-362, CWE-366, CERT VNA02-J) --------------------------------------

    /** VULNERABLE: count++ is read-add-write; concurrent calls lose updates (two requests get the same ticket). */
    public static final class VulnerableCounter {
        private long count;

        public long next() { return ++count; }
    }

    /** FIXED: an atomic read-modify-write. */
    public static final class FixedCounter {
        private final AtomicLong count = new AtomicLong();

        public long next() { return count.incrementAndGet(); }
    }

    // S06-02 Visibility of a shared flag (CERT VNA00-J, CWE-567) ------------------------------------------------

    /** VULNERABLE: the worker thread may never see stop = true (the JIT can hoist the read out of the loop). */
    public static final class VulnerableWorker implements Runnable {
        private boolean stop;

        public void requestStop() { stop = true; }

        @Override
        public void run() {
            while (!stop) {
                Thread.onSpinWait();
            }
        }
    }

    /** FIXED: volatile guarantees the write becomes visible (happens-before). Or use interruption. */
    public static final class FixedWorker implements Runnable {
        private volatile boolean stop;

        public void requestStop() { stop = true; }

        @Override
        public void run() {
            while (!stop && !Thread.currentThread().isInterrupted()) {
                Thread.onSpinWait();
            }
        }
    }

    // S06-03 Check-then-act on a thread-safe map (CWE-362, CERT VNA03-J) ----------------------------------------

    /** VULNERABLE: each call is atomic, the pair is not: two threads both see "absent" and both create a session. */
    public static String vulnerableSession(ConcurrentHashMap<String, String> sessions, String user) {
        if (!sessions.containsKey(user)) {
            sessions.put(user, java.util.UUID.randomUUID().toString());
        }
        return sessions.get(user);
    }

    /** FIXED: one atomic operation. */
    public static String fixedSession(ConcurrentHashMap<String, String> sessions, String user) {
        return sessions.computeIfAbsent(user, u -> java.util.UUID.randomUUID().toString());
    }

    // S06-04 Broken double-checked locking (CWE-609, CERT LCK10-J) ----------------------------------------------

    /** VULNERABLE: without volatile, another thread can see a non-null reference to a partially constructed object. */
    public static final class VulnerableLazy {
        private static Map<String, String> config;

        public static Map<String, String> config() {
            if (config == null) {
                synchronized (VulnerableLazy.class) {
                    if (config == null) {
                        config = new HashMap<>(Map.of("mode", "safe"));
                    }
                }
            }
            return config;
        }
    }

    /** FIXED: the holder-class idiom — the JVM's class initialisation is lazy and thread-safe. */
    public static final class FixedLazy {
        private FixedLazy() { }

        private static final class Holder {
            static final Map<String, String> CONFIG = Map.of("mode", "safe");
        }

        public static Map<String, String> config() { return Holder.CONFIG; }
    }

    // S06-05 Lazy singleton without synchronisation (CWE-543) ---------------------------------------------------

    /** VULNERABLE: two threads can both see null and create two "singletons" (two caches, two id sequences). */
    public static final class VulnerableSingleton {
        private static VulnerableSingleton instance;

        private VulnerableSingleton() { }

        public static VulnerableSingleton get() {
            if (instance == null) {
                instance = new VulnerableSingleton();
            }
            return instance;
        }
    }

    /** FIXED: an enum singleton (see dsa.patterns.creational.SingletonIdGenerator). */
    public enum FixedSingleton {
        INSTANCE
    }

    // S06-06 Deadlock from inconsistent lock order (CWE-833, CERT LCK07-J) --------------------------------------

    /** An account with its own lock. */
    public static final class Account {
        final long id;
        long balance;
        final ReentrantLock lock = new ReentrantLock();

        public Account(long id, long balance) {
            this.id = id;
            this.balance = balance;
        }

        public long balance() { return balance; }
    }

    /** VULNERABLE: transfer(a, b) and transfer(b, a) at the same time each hold one lock and wait for the other. */
    public static void vulnerableTransfer(Account from, Account to, long amount) {
        from.lock.lock();
        try {
            to.lock.lock();
            try {
                from.balance -= amount;
                to.balance += amount;
            } finally {
                to.lock.unlock();
            }
        } finally {
            from.lock.unlock();
        }
    }

    /** FIXED: always lock in a global order (by id), whatever the direction of the transfer. */
    public static void fixedTransfer(Account from, Account to, long amount) {
        if (from == to || amount <= 0) {
            throw new IllegalArgumentException("invalid transfer");
        }
        Account first = from.id < to.id ? from : to;
        Account second = first == from ? to : from;
        first.lock.lock();
        try {
            second.lock.lock();
            try {
                if (from.balance < amount) {
                    throw new IllegalStateException("insufficient funds");
                }
                from.balance -= amount;
                to.balance += amount;
            } finally {
                second.lock.unlock();
            }
        } finally {
            first.lock.unlock();
        }
    }

    // S06-07 Synchronising on a shared or reusable object (CWE-412, CERT LCK00-J, LCK01-J) ---------------------

    /** VULNERABLE: string literals are interned — any other code synchronising on "lock" shares this lock. */
    public static final class VulnerableLockHolder {
        private final String lock = "lock";
        private int value;

        public void increment() {
            synchronized (lock) {
                value++;
            }
        }
    }

    /** FIXED: a private final lock object nobody else can reach. */
    public static final class FixedLockHolder {
        private final Object lock = new Object();
        private int value;

        public void increment() {
            synchronized (lock) {
                value++;
            }
        }

        public int value() {
            synchronized (lock) {
                return value;
            }
        }
    }

    // S06-08 Unsynchronised HashMap shared between threads (CWE-567, CWE-820) -----------------------------------

    /** VULNERABLE: concurrent puts can lose entries or corrupt the table during a resize. */
    public static final Map<String, Integer> VULNERABLE_SHARED = new HashMap<>();

    /** FIXED: a concurrent map, with atomic updates. */
    public static final ConcurrentHashMap<String, Integer> FIXED_SHARED = new ConcurrentHashMap<>();

    public static void fixedCount(String word) {
        FIXED_SHARED.merge(word, 1, Integer::sum);
    }

    // S06-09 Unbounded thread creation or task queue (CWE-770, CERT TPS00-J) ------------------------------------

    /** VULNERABLE: one new thread per request; a traffic burst creates thousands of threads and exhausts memory. */
    public static Thread vulnerableHandle(Runnable request) {
        Thread t = new Thread(request);
        t.start();
        return t;
    }

    /** FIXED: a bounded pool with a bounded queue and an explicit rejection policy (back-pressure). */
    public static ExecutorService fixedPool() {
        return new ThreadPoolExecutor(4, 16, 60, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(1_000),
                new ThreadPoolExecutor.CallerRunsPolicy()); // slows producers instead of growing without limit
    }

    // S06-10 Partially published object / unsafe publication (CERT TSM03-J, VNA01-J) ----------------------------

    /** VULNERABLE: non-final fields published through a non-volatile static may be seen with default values. */
    public static final class VulnerableHolder {
        public static VulnerableHolder shared;
        int port;

        public VulnerableHolder(int port) { this.port = port; }
    }

    /** FIXED: final fields are safely published once construction completes (JLS §17.5); publish via volatile. */
    public static final class FixedHolder {
        private static volatile FixedHolder shared;
        private final int port;

        public FixedHolder(int port) { this.port = port; }

        public static void publish(FixedHolder h) { shared = h; }

        public static FixedHolder current() { return shared; }

        public int port() { return port; }
    }
}
