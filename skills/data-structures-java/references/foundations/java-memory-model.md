# How Java stores data — and why it changes which structure wins

Sources: JVM Specification §2; Java Language Specification ch. 17 (memory model); OpenJDK JOL (Java Object Layout)
samples; Bloch, *Effective Java* items 6, 7, 61; Goetz et al., *Java Concurrency in Practice* ch. 3, 16.
Byte counts below are typical for 64-bit HotSpot with compressed references (heaps under ~32 GB). They vary by JVM
and flags — measure with JOL (`org.openjdk.jol`) before relying on exact numbers.

## 1. Primitives, references, objects

- A local `int` lives in the method's stack frame (or a register). A local `Integer` is a 4-byte *reference*
  in the frame pointing to a 16-byte object on the heap.
- Every object has a header: about 12 bytes (mark word 8 + compressed class pointer 4), and its total size is rounded
  up to a multiple of 8.
- An array has a 16-byte header (the extra 4 bytes hold the length), then its elements back to back.

| Thing | Approx. bytes |
|---|---|
| `int` / `float` | 4 |
| `long` / `double` | 8 |
| reference (compressed) | 4 |
| `Integer` object | 16 |
| `int[1_000_000]` | ≈ 4 MB |
| `ArrayList<Integer>` with 1,000,000 elements | ≈ 4 MB of references + ≈ 16 MB of `Integer` objects ≈ 20 MB |
| `LinkedList<Integer>` with 1,000,000 elements | ≈ 24 MB of nodes + 16 MB of `Integer`s ≈ 40 MB |

So a `LinkedList<Integer>` uses about 10× the memory of an `int[]` holding the same numbers.

## 2. The cache is why arrays win

The CPU reads memory in cache lines (usually 64 bytes). Reading `a[i]` loads `a[i..i+15]` (for ints) at the same
time, and the hardware prefetcher sees the pattern and loads the next lines early. This is *spatial locality*.

A linked list or a tree is *pointer chasing*: each node can be anywhere on the heap, so each step may miss the cache
(a miss costs on the order of 100 cycles versus about 1 for a hit). This is why:

- Iterating an `ArrayList` is several times faster than iterating a `LinkedList`, even though both are Θ(n).
- Inserting in the middle of an `ArrayList` (Θ(n) shift done with a fast `System.arraycopy`) often beats a
  `LinkedList` insertion (Θ(1) after a Θ(n) walk to the position).
- B-trees beat binary trees in memory too, not only on disk: one node holds many keys in one contiguous block.
- `java.util.ArrayDeque` is preferred over `LinkedList` for stacks and queues (its own Javadoc says so).

Rule: when Big O is equal, prefer the contiguous structure. Choose node-based structures for what arrays cannot do
cheaply (stable references to elements, O(1) splice, persistent sharing).

## 3. Boxing

Generics in Java work only with objects, so `List<Integer>` stores boxed `Integer`s.
Costs: extra memory (above), an allocation for most values, an indirection on each read, and GC pressure.

Traps:
- `Integer.valueOf` caches −128…127 (a Flyweight, GoF p. 195). So `Integer a = 127, b = 127; a == b` is `true`,
  but with 128 it is `false`. Always compare boxed values with `equals` (CERT EXP03-J).
- Unboxing `null` throws `NullPointerException`: `int x = map.get(missingKey);`.
- `list.remove(1)` on a `List<Integer>` removes *index* 1, not the value 1. Use `list.remove(Integer.valueOf(1))`.

When performance matters, use primitive arrays (`int[]`), or primitive-specialized collections from a library.

## 4. Garbage collection and "memory leaks" in Java

The GC frees objects that are unreachable. A Java leak is an object that is still *reachable* but no longer *needed*:

- **Loitering references in array-based structures.** After `pop()` returns `elements[--size]`, the slot still points
  to the object. Always write `elements[size] = null;` (Bloch item 7). Every array-backed class in `code/` does this.
- **Unbounded caches and listeners.** A `static Map` used as a cache, or observers that are registered and never
  removed, grow forever. Bound them (see `LRUCache.java`) or use weak references deliberately.
- **Long-lived collections of short-lived keys** — consider `WeakHashMap` only when you understand its semantics
  (CERT EXP07-J warns about losing data through weak references).

## 5. Limits you must design for

- **Maximum array length** is a little under `Integer.MAX_VALUE`. The JDK grows arrays up to
  `Integer.MAX_VALUE - 8` (the "soft max" in `jdk.internal.util.ArraysSupport`), because some JVMs reserve header words.
  Capacity arithmetic like `capacity * 2` overflows to a negative number past 2³⁰ — always grow with overflow checks
  (see `DynamicArray.grownCapacity`).
- **Stack depth.** Each recursive call uses a frame. A recursive traversal of a 100,000-node degenerate tree throws
  `StackOverflowError`. Use iteration with an explicit stack, or guarantee balance.
- **`String` is immutable.** `s += x` in a loop copies the whole string each time: Θ(n²) total. Use `StringBuilder`.
  Since Java 9 strings store Latin-1 text in one byte per character ("compact strings").
- **`char` is not a character.** It is a UTF-16 code unit; emoji and many scripts use two (`s.codePoints()`).

## 6. Memory model basics for concurrent structures

Without synchronization, one thread may never see another thread's writes, or may see them in a different order.
The Java Memory Model defines *happens-before* edges that guarantee visibility:

- Unlocking a monitor happens-before every later lock of the same monitor (`synchronized`).
- A write to a `volatile` field happens-before every later read of that field.
- `Thread.start()` happens-before anything in the started thread; everything in a thread happens-before `join()` returns.
- `final` fields correctly constructed (no `this` escape) are visible to all threads without synchronization.

Consequences for data structures: an unsynchronized `HashMap` shared between threads can lose entries or, in old
JDKs, loop forever during a concurrent resize. Use `ConcurrentHashMap`, or confine the structure to one thread.
Details and examples: `../security/06-concurrency.md`.

## 7. Measuring instead of guessing

- **Object sizes:** JOL (`GraphLayout.parseInstance(obj).totalSize()`).
- **Speed:** JMH. Naive `System.nanoTime()` loops are misleading: the JIT warms up, removes dead code, and
  inlines. `dsa.algo.SortBenchmark` warms up and keeps results alive, but is only a teaching tool; use JMH for real claims.
