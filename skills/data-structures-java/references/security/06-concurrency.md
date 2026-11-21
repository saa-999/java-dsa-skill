# S06 — Concurrency (10)

Code: `code/src/main/java/dsa/security/S06Concurrency.java`. Background: `../foundations/java-memory-model.md` §6;
Goetz et al., *Java Concurrency in Practice*.
Two different failures: **atomicity** (a compound action interleaves with another thread) and **visibility** (a write is never
seen). `synchronized`/locks give both; `volatile` gives visibility only; atomics give single-variable atomic updates.

### S06-01 · Race condition on a compound operation
`CWE-362` · `CWE-366` · `CERT VNA02-J`
- **Why:** `count++`, `balance -= x`, `if (x) then y` are several steps; threads interleave between them.
- **Impact:** lost updates, duplicate ids/tickets, double spending.
- **Fix:** atomics (`AtomicLong.incrementAndGet`), locks around the whole compound action, or confinement.
- **Code:** `VulnerableCounter` → `FixedCounter`.

### S06-02 · Visibility of shared variables
`CERT VNA00-J` · `CWE-567`
- **Why:** without a happens-before edge, the JIT may cache a field in a register; a stop flag is never seen.
- **Impact:** threads that never stop, stale security decisions (revoked access still honoured).
- **Fix:** `volatile` for flags, proper synchronisation, or interruption. **Code:** `VulnerableWorker` → `FixedWorker`.

### S06-03 · Check-then-act on a thread-safe collection
`CWE-362` · `CERT VNA03-J`
- **Why:** each call is atomic; the sequence `containsKey` → `put` is not.
- **Impact:** two sessions/accounts/resources created for one user; limits exceeded.
- **Fix:** single atomic operations: `putIfAbsent`, `computeIfAbsent`, `merge`, `compute`.
- **Code:** `vulnerableSession` → `fixedSession`.

### S06-04 · Broken double-checked locking
`CWE-609` · `CERT LCK10-J`
- **Why:** without `volatile`, another thread may see the reference before the object's fields are written.
- **Impact:** use of half-constructed objects (null configuration, default-valued security settings).
- **Fix:** holder-class idiom, `volatile` field with DCL, or eager initialisation. **Code:** `VulnerableLazy` → `FixedLazy`.

### S06-05 · Lazy singleton without synchronisation
`CWE-543`
- **Why/impact:** two threads both create the "single" instance — two caches, two id generators, duplicated side effects.
- **Fix:** enum singleton (Effective Java item 3, CERT MSC07-J) or holder idiom. **Code:** `VulnerableSingleton` → `FixedSingleton`.

### S06-06 · Deadlock from inconsistent lock ordering
`CWE-833` · `CERT LCK07-J`
- **Why:** thread 1 locks A then B; thread 2 locks B then A.
- **Impact:** permanent hang of the involved threads (DoS), often under load only.
- **Fix:** global lock order (by id), `tryLock` with timeout, or a single lock / lock-free design.
- **Code:** `vulnerableTransfer` → `fixedTransfer` (test runs opposite transfers in parallel and checks money is conserved).

### S06-07 · Synchronising on shared or reusable objects
`CWE-412` · `CERT LCK00-J`, `LCK01-J`
- **Why:** interned string literals, boxed values, `Boolean.TRUE`, `getClass()`, or a publicly reachable object used as a
  lock are shared with unrelated code — which can hold it forever.
- **Fix:** `private final Object lock = new Object();`. **Code:** `VulnerableLockHolder` → `FixedLockHolder`.

### S06-08 · Unsynchronised HashMap shared between threads
`CWE-567` · `CWE-820`
- **Why/impact:** concurrent puts lose entries or corrupt the table during resize (older JDKs could even loop forever).
- **Fix:** `ConcurrentHashMap` with atomic updates (`merge`), or confinement. **Code:** `VULNERABLE_SHARED` → `FIXED_SHARED`, `fixedCount`.

### S06-09 · Unbounded thread creation or task queues
`CWE-770` · `CERT TPS00-J`
- **Why:** one thread per request, or an executor with an unbounded queue (`Executors.newFixedThreadPool` uses one).
- **Impact:** memory exhaustion or unbounded latency under traffic bursts.
- **Fix:** bounded pools + bounded queues + a rejection policy (back-pressure), timeouts. (Virtual threads, Java 21, make
  threads cheap but still need limits on the resources they use.) **Code:** `vulnerableHandle` → `fixedPool`.

### S06-10 · Unsafe publication of partially constructed objects
`CERT TSM03-J`, `VNA01-J`
- **Why/impact:** non-final fields published through a plain static field may be seen with default values by other threads.
- **Fix:** final fields (safely published after construction, JLS §17.5) and publication through `volatile`, locks, or
  thread-safe collections. **Code:** `VulnerableHolder` → `FixedHolder`.

Related CERT rules (no separate code): `THI03-J` call `wait()` inside a loop; `THI05-J` never `Thread.stop()`;
`TPS03-J` tasks in pools must not fail silently (check `Future.get` or install handlers); `LCK09-J` do not block while holding a lock.
