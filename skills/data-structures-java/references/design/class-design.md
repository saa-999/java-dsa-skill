# Designing one class: contracts, invariants, logic

Sources: Meyer, *Object-Oriented Software Construction* (design by contract); Bloch *Effective Java* items 1–2, 10–14, 17–19, 49–50;
Liskov & Guttag, *Program Development in Java* (abstraction functions and representation invariants); Martin, *Clean Code* ch. 3, 7, 10;
Fowler, *Refactoring* (2nd ed.) catalogue of smells; McCabe, "A Complexity Measure" (1976).

## 1. Start from the contract, not the fields

For each public method write, before coding:
- **Precondition:** what must be true when it is called (`index` in range, structure not empty). Check it; throw on violation.
- **Postcondition:** what is true when it returns (`size` grew by one, the minimum is at index 0).
- **Complexity:** time and space.
For the class write:
- **Representation invariant (rep invariant):** facts about the fields that hold between public calls.
  Example (`DynamicArray`): `0 ≤ size ≤ elements.length` and every slot ≥ size is null.
- **Abstraction function:** how the fields represent the abstract value. Example (`CircularDeque`): the sequence
  `buf[head], buf[(head+1) & mask], …` of length `size`.

Every public method may assume the invariant on entry and must restore it on exit. Private helpers may break it temporarily.
Write a `checkInvariants()` that verifies the rep invariant and call it from tests after random operation sequences —
it finds bugs that example-based tests miss (all structures in `code/` have one).

## 2. Construction

- Validate every constructor argument; an object that exists must be valid (fail in the constructor, not later).
- Static factory methods (`SegmentTree.forSum(data)`) can have names, cache instances, and return subtypes (Effective Java item 1).
- Builders for many optional parameters (`dsa/patterns/creational/BuilderGraph.java`, Effective Java item 2).
- Never call overridable methods from a constructor (CERT MET05-J) and never let `this` escape during construction
  (registering a listener, starting a thread) (CERT TSM01-J). A subclass method could run on a half-built object.
- Throwing from a constructor of a non-final class can leave a partially initialised object reachable through a finalizer;
  make security-sensitive classes final (CERT OBJ11-J).

## 3. Immutability (Effective Java item 17)

Immutable objects are simpler, thread-safe without locks, safe as map keys, and freely shareable.
Recipe: no setters; all fields `private final`; class `final` (or private constructor + factories); deep-copy mutable inputs
in the constructor; never return internal mutable objects (return copies or unmodifiable views); derive "modifications" by
returning new instances. Java `record`s give the first steps for free (`Graph.Edge`), but a record holding a `List` or array is
still mutable through it — copy in the compact constructor (`List.copyOf`, `array.clone()`).

## 4. Defensive copying and representation exposure (CERT OBJ05-J, OBJ06-J; CWE-374, CWE-375, CWE-495, CWE-496)

- Copy mutable inputs *before* validating them (otherwise another thread can change them after the check — a TOCTOU race).
- Return copies or unmodifiable views of internal collections and arrays.
- Do not use `clone()` on objects of untrusted subclasses to make the copy (a malicious subclass can override it); use a
  copy constructor or factory.
- `Collections.unmodifiableList` is a view; if the class keeps modifying the underlying list, callers see changes. Decide
  whether "read-only view" or "snapshot" is the contract.

## 5. The object contracts

| Method | Contract | Traps |
|---|---|---|
| `equals` | reflexive, symmetric, transitive, consistent, `x.equals(null) == false` (CERT MET08-J) | `instanceof` with subclasses breaks symmetry; comparing floats with `==`; forgetting `hashCode` |
| `hashCode` | equal objects ⇒ equal hash codes (CERT MET09-J) | using mutable fields; returning a constant (legal but turns hash maps into lists) |
| `compareTo` / `Comparator` | total order: antisymmetric, transitive, consistent sign; ideally consistent with equals (CERT MET10-J) | `return a - b` overflows; comparing doubles without `Double.compare`; ties not broken (tree maps drop "duplicates") |
| `toString` | readable, includes key state | leaking secrets (passwords, tokens) into logs (CWE-532) |
| `clone` | avoid; prefer copy constructors (Effective Java item 13) | shallow copies of mutable fields; CERT MET06-J |

Records generate correct `equals`, `hashCode` and `toString`. Prefer `Comparator.comparing(...).thenComparing(...)` chains to
hand-written comparison logic.

## 6. Writing the logic

- **Small methods, one level of abstraction each.** A method that needs a comment to separate its sections wants to be split.
- **Guard clauses first** (validate, handle empty/trivial cases, return early), then the main path without nesting.
- **Loop invariants as comments** above every non-trivial loop (see `../foundations/math-toolkit.md` §4).
- **No boolean flag parameters** that switch behaviour (`sort(a, true)`); make two methods or pass a strategy.
- **Keep cyclomatic complexity low** (McCabe): many branches in one method means many paths to test. A table, polymorphism,
  or a strategy map often replaces long `if/else` chains.
- **Use the type system:** enums instead of int constants, records for value types, sealed interfaces for closed hierarchies.
- **Avoid primitive obsession:** a `VertexId` or `Money` type prevents mixing up arguments of the same primitive type.
- **Make illegal states unrepresentable:** if two fields must change together, put them in one object.
- **Arithmetic on sizes and indexes:** use `long` or `Math.addExact`/`multiplyExact` when values can approach `Integer.MAX_VALUE`.

## 7. Code smells to fix (Fowler)

Long method, large class, long parameter list, duplicated code, feature envy (a method uses another class's data more than its
own), data clumps (the same three parameters everywhere → a class), shotgun surgery (one change touches many classes),
divergent change (one class changes for many reasons), primitive obsession, switch statements on type codes, speculative
generality (abstractions nobody needs), dead code, comments that apologise for unclear code.

## 8. Tests that prove the design

1. Contract tests: every documented exception is actually thrown (`assertThrows`).
2. Edge cases: empty, one element, two elements, full, duplicates, extremes (`Integer.MIN_VALUE`/`MAX_VALUE`), very large n.
3. Differential tests: thousands of random operations compared with a trusted implementation.
4. Invariant checks after every batch.
5. Performance sanity tests for the claimed complexity (height of a balanced tree on sorted input, `TreeTests.degenerateInput`).

## 9. Critique questions

1. Is the rep invariant written down and checked?
2. Can a caller break the invariant through a returned reference, a passed-in mutable object, or a subclass?
3. Do `equals`/`hashCode`/`compareTo` honour their contracts?
4. Is each method small, guarded, and free of flag parameters?
5. Would the class be simpler as immutable?
