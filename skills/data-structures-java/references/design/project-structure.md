# Structuring a Java data-structures project

This is how `code/` is organised and the rules any new code written with this skill should follow.
Sources: Bloch *Effective Java* (3rd ed.) items 1–4, 15–17, 26–33, 47, 49, 54–55, 64, 69–77; Oracle Java tutorials (generics,
collections); Maven Standard Directory Layout; Martin, *Clean Architecture* ch. 13–14 (package principles).

## 1. Directory and package layout

```
code/
  pom.xml                     plain Maven layout: IDEs open it directly
  src/main/java/dsa/
    adt/                      interfaces only: Stack, Queue, SymbolTable, OrderedSymbolTable
    linear/  hash/  tree/  heap/  graph/   implementations, grouped by family
    algo/                     algorithms that operate on plain arrays
    patterns/{creational,structural,behavioral}/
    security/                 vulnerable/fixed pairs
  src/test/java/dsa/<same packages>/   tests sit in the same package as the code they test
  src/test/java/dsa/tests/    test runner and the assertion helper
```

Rules:
1. **Interfaces in their own package** (`adt`); implementations depend on them, never the reverse (dependency inversion).
2. **Package by feature or family**, not by technical layer, for a library like this. In an application, package by feature
   (`order`, `payment`) rather than by layer (`controllers`, `services`) so related code changes together.
3. **No cycles between packages.** `graph` may use `heap`; `heap` must not use `graph`.
4. **Package-private by default.** Only the API is `public`. `checkInvariants()` methods are package-private so tests in the
   same package can call them without widening the public API.
5. **One top-level public class per file**, named like the file.

## 2. Separate the ADT from its implementations

```java
public interface Queue<E> extends Iterable<E> {   // the contract: operations, costs, exceptions, iteration order
    void enqueue(E item);
    E dequeue();                                    // @throws NoSuchElementException if empty
    ...
}
public final class LinkedQueue<E> implements Queue<E> { ... }   // one representation
public final class CircularDeque<E> implements Queue<E> { ... } // another
```

Document in the interface: complexity of each operation, behaviour on empty/full, null policy, iteration order, thread safety.
Clients write `Queue<Job> q = new CircularDeque<>();` and can swap the implementation later.

## 3. Generics rules

| Rule | Why |
|---|---|
| Never use raw types (`List` instead of `List<String>`) | you lose compile-time type checks; heap pollution (CERT OBJ03-J) |
| Bounded types: `K extends Comparable<? super K>` | accepts keys whose `compareTo` is inherited from a supertype |
| PECS: producer `extends`, consumer `super` | `addAll(Collection<? extends E>)`, `sort(Comparator<? super T>)` maximise flexibility |
| No generic arrays (`new E[n]` is illegal) | store `Object[]` privately and cast on read with `@SuppressWarnings("unchecked")` on the smallest scope, with a comment proving safety |
| Prefer `List<E>` to `E[]` in APIs | arrays are covariant and reified; generics are invariant and erased; mixing them causes `ArrayStoreException` or unchecked warnings |
| Compile with `-Xlint:all` and keep it at zero warnings | every warning is a possible `ClassCastException` |

## 4. Iterators

- Implement `Iterable<E>` so for-each works. Return a fresh iterator each time.
- **Fail-fast:** keep a `modCount` that every structural change increments; the iterator records it and throws
  `ConcurrentModificationException` if it changes (CERT MSC06-J). See `DynamicArray.Itr`.
- Support `remove()` only if you can do it correctly; otherwise the default throws `UnsupportedOperationException`.
- `next()` past the end throws `NoSuchElementException`, never returns null.
- Never hand out internal node objects through an iterator.
- Lazy iterators over trees keep an explicit stack: O(h) memory, O(1) amortized per `next()`
  (`dsa/patterns/behavioral/IteratorInorder.java`).

## 5. Exceptions and null policy

| Situation | Exception |
|---|---|
| Bad argument value (negative capacity, null key) | `IllegalArgumentException` (or `NullPointerException` via `Objects.requireNonNull` — pick one style per project and document it) |
| Index out of range | `IndexOutOfBoundsException` via `Objects.checkIndex` |
| Operation on empty structure (`pop`, `peek`, `min`) | `NoSuchElementException` |
| Object in the wrong state (`next()` not called before `remove()`) | `IllegalStateException` |
| Unsupported optional operation | `UnsupportedOperationException` |
| Concurrent modification detected | `ConcurrentModificationException` |

Rules: validate at public boundaries (CERT MET00-J) and never with `assert` (asserts are disabled by default, CERT MET01-J);
include the bad value in the message unless it is sensitive (CERT ERR01-J); never swallow exceptions (CERT ERR00-J);
never catch `NullPointerException` to detect null (CERT ERR08-J); never `return` from `finally` (CERT ERR04-J); do not throw
`RuntimeException`/`Exception` itself (CERT ERR07-J). Checked exceptions are for recoverable conditions outside the program's
control (I/O); data-structure misuse is a programming error → unchecked.

Null policy in this project: structures reject null keys and values, so `get` returning null means "absent", unambiguously.
For return values that may be absent in new APIs, `Optional<T>` is clearer (never for fields or parameters, Effective Java item 55).

## 6. Documentation

Javadoc on every public type and method stating: what it does, parameters, return, exceptions, **time and space complexity**,
thread-safety, and null behaviour. Class-level Javadoc for a data structure states its representation, invariants and cost table
(every class in `dsa` follows this). Comments explain *why* (a decision, a trade-off, a proof sketch, a security reason);
the code itself should say *what*.

## 7. Naming and style

- Classes are nouns (`BinaryHeap`), methods are verbs (`offer`, `siftDown`), booleans read as questions (`isEmpty`, `hasCycle`).
- Use the domain's standard names: `push/pop/peek`, `enqueue/dequeue`, `get/put`, `floor/ceiling` — reviewers know them.
- Constants `UPPER_SNAKE_CASE`, everything else `camelCase`; no Hungarian prefixes; avoid abbreviations except universal ones (`i`, `n`, `lo/hi`, `cmp`).
- Small methods with one level of abstraction; guard clauses instead of deep nesting.
- `final` fields wherever possible; classes `final` unless designed for extension.
- Static utility classes get a private constructor.

## 8. Testing layout (see also `class-design.md` §8)

- Same package as the class under test (access to package-private invariant checks).
- One test class per family; one method per behaviour; names state the behaviour (`fail-fast iterator`, `cycle detected`).
- Every structure is tested with: empty, one, two, duplicates, boundaries, invalid input (exceptions), and a long random
  sequence compared against a JDK reference (`ArrayList`, `ArrayDeque`, `HashMap`, `TreeMap`, `PriorityQueue`), followed by
  `checkInvariants()`.
- Seed every random generator so failures reproduce.
- Run all tests with one command (`java -cp out dsa.tests.AllTests`); exit status 1 on failure for scripts/CI.
- In a real project use JUnit 5 (`@Test`, `assertEquals`, `assertThrows`) and property-based testing (jqwik); the helper
  `Check` mirrors JUnit names so migration is mechanical.

## 9. Critique questions

1. Do implementations depend on interfaces, with no package cycles?
2. Is the public API minimal, and is everything else package-private or private?
3. Zero compiler warnings with `-Xlint:all`?
4. Does every public method document complexity and exceptions?
5. Are tests in the same package, seeded, compared against a reference, and invariant-checked?
