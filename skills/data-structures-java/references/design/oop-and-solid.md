# OOP principles, SOLID, coupling and cohesion

Sources: Gamma et al. *Design Patterns* ch. 1 (GoF); Martin, *Agile Software Development: Principles, Patterns, and Practices* (2002)
and *Clean Architecture* (2017); Liskov & Wing, "A behavioral notion of subtyping" (1994); Meyer, *Object-Oriented Software
Construction* (design by contract, open/closed); Parnas, "On the criteria to be used in decomposing systems into modules" (1972);
Bloch *Effective Java* items 15–25; Lieberherr & Holland, Law of Demeter (1989).

## 1. The four pillars, stated as engineering goals

| Pillar | Goal | In this skill's code |
|---|---|---|
| Encapsulation | hide the representation so it can change and so invariants cannot be broken from outside | every structure keeps its arrays/nodes private; `Graph.neighbors()` returns a read-only view |
| Abstraction | depend on *what* something does, not *how* | `dsa.adt.Stack`, `Queue`, `SymbolTable` interfaces |
| Inheritance | share a type (subtyping) — and, carefully, code | `OrderedSymbolTable extends SymbolTable` (type inheritance only) |
| Polymorphism | one call, many implementations chosen at run time | tests run the same random sequence against BST, AVL and red-black trees through `OrderedSymbolTable` |

Parnas (1972): decompose a system by **secrets** — each module hides a design decision likely to change (the representation
of a data structure is the classic example).

## 2. Coupling and cohesion

- **Cohesion** — how strongly the parts of one class belong together. High is good: `LRUCache` does one thing.
- **Coupling** — how much one class knows about another. Low is good: clients of `Stack` know nothing about arrays.
- Smells: a class that changes for many reasons (low cohesion); a change that ripples through many classes (high coupling);
  "util" classes that grow without limit.

## 3. SOLID

| Principle | Meaning | Example / counter-example |
|---|---|---|
| **S**ingle Responsibility | a class has one reason to change | `Graph` stores the graph; `GraphAlgorithms` runs algorithms on it. Mixing them would force every algorithm change to touch the storage class. |
| **O**pen/Closed | open for extension, closed for modification | `SegmentTree` takes the operation as a parameter (sum, min, max, gcd) instead of a `switch` that must be edited for each new operation. |
| **L**iskov Substitution | a subtype must be usable anywhere its supertype is, without surprises | `java.util.Stack extends Vector` violates the spirit: callers can `add(0, x)` and break LIFO. A `Square extends Rectangle` whose `setWidth` also changes the height breaks callers that rely on independent sides. |
| **I**nterface Segregation | clients should not depend on methods they do not use | `SymbolTable` (get/put) vs `OrderedSymbolTable` (adds floor/ceiling); hash maps implement only the first. |
| **D**ependency Inversion | high-level policy depends on abstractions; details depend on the same abstractions | a word counter depends on `SymbolTable`, and a factory or the caller picks `ChainingHashMap` or `RedBlackTree` (`dsa/patterns/creational/FactoryMethodWordCounter.java`). |

LSP precisely (Liskov & Wing): a subtype may **weaken preconditions** and **strengthen postconditions**, must **preserve
invariants**, and must not throw new kinds of exceptions the supertype's clients do not expect. `UnsupportedOperationException`
from `List.add` on an unmodifiable list is a documented, deliberate exception to this — and a common source of runtime failures.

## 4. Composition over inheritance (GoF p. 20)

Inheritance exposes the parent's internals to the subclass ("white-box reuse") and fixes the relationship at compile time.
Composition holds a reference to another object and delegates to it ("black-box reuse"), so parts can be swapped at run time.

| Prefer inheritance when | Prefer composition when |
|---|---|
| a true "is-a" relationship whose contract the subclass fully honours | you want to reuse an implementation, not a type |
| the parent class is designed and documented for extension (Effective Java item 19) | the parent is not under your control or not designed for extension |
| the hierarchy is shallow and stable | behaviour must vary at run time or combine freely (Decorator, Strategy) |

The classic failure (Effective Java item 18): a `CountingHashSet extends HashSet` that overrides `add` and `addAll` to count
insertions double-counts, because `HashSet.addAll` calls `add` internally. A wrapper (`ForwardingSet` + composition) has no
such dependency on the parent's self-use. Make classes `final` unless designed for inheritance — every class in `dsa` is
`final` or an interface for this reason.

## 5. Other principles worth naming in reviews

- **Law of Demeter** ("talk to friends, not strangers"): avoid `a.getB().getC().doIt()`; ask `a` to do it.
- **Tell, don't ask:** instead of reading an object's state and deciding for it, tell it what to do (`account.withdraw(x)`, not
  `if (account.getBalance() >= x) account.setBalance(...)` — which is also a race condition).
- **Command-query separation:** a method either changes state or returns information, not both. Exceptions are well-known
  idioms (`pop`, `Iterator.next`).
- **DRY / KISS / YAGNI:** one source of truth; simplest design that works; do not build for requirements you do not have.
  Over-applying patterns is a YAGNI violation (see `gof/gof-foundations.md` §7).
- **Principle of least astonishment:** names and behaviour match expectations (`size()` is O(1), `get` has no side effects).
- **Fail fast:** detect bad input and broken invariants at the boundary, with a clear exception, close to the cause.

## 6. Critique questions

1. Can you state each class's single responsibility in one sentence?
2. Do clients depend on interfaces or on concrete classes?
3. Would adding a new variant require editing existing code (OCP violation)?
4. Can every subclass replace its parent without surprising callers (LSP)?
5. Is inheritance used only for "is-a" with a designed-for-extension parent?
6. Are there long chains of getters (Demeter) or "ask then act" sequences on shared state?
