# Creational patterns (GoF ch. 3, p. 81–136)

Creational patterns hide how objects are created, so a system depends on interfaces rather than concrete classes
(GoF p. 18). Intents below are in this skill's own words. Code: `code/src/main/java/dsa/patterns/creational/`.

---

## Abstract Factory (p. 87) — `AbstractFactoryCollections.java`
**Intent:** one interface that creates a whole family of related objects, so the family can be swapped as a unit.
**Problem:** clients need several objects that must match (widgets of one look-and-feel; a map and a queue with the same
performance profile) and must not mix families.
**Structure:** AbstractFactory (one create method per product) → ConcreteFactory per family → AbstractProduct interfaces → concrete products.
**Use when:** several products vary together; you want to enforce consistency; you configure the family once.
**Avoid when:** there is only one family, or products vary independently (then use separate factory methods).
**Consequences:** isolates concrete classes, makes exchanging families easy, enforces consistency — but adding a new *kind*
of product changes every factory.
**Java notes:** a family can be a record of `Supplier`s; DI containers play this role in large applications.
**Data-structure link:** "fast" family (hash table + ring buffer) vs "predictable" family (red-black tree + linked queue).

## Builder (p. 97) — `BuilderGraph.java`
**Intent:** construct a complex object step by step, separately from its final representation.
**Problem:** many optional parts, validation that spans several parts, or the wish for an immutable result.
**Structure (GoF):** Director drives a Builder interface; ConcreteBuilders produce different products from the same steps.
**Structure (Effective Java item 2):** a fluent builder with required parameters in the entry point and `build()` validating everything.
**Use when:** more than ~4 constructor parameters, many optional; cross-field validation; immutable products.
**Avoid when:** two or three required fields — a constructor or static factory is clearer.
**Consequences:** readable call sites, products created only when valid; one more class per product.
**Data-structure link:** building a graph edge by edge with an edge limit (bounded input) and validation in `build()`.
JDK: `StringBuilder`, `HttpRequest.newBuilder()`, `Stream.builder()`.

## Factory Method (p. 107) — `FactoryMethodWordCounter.java`
**Intent:** let subclasses decide which class to instantiate; the base class codes against the product interface.
**Problem:** a reusable algorithm needs an object whose concrete type should vary.
**Structure:** Creator declares the factory method (and uses it); ConcreteCreators override it to return ConcreteProducts.
**Use when:** a class cannot anticipate the objects it must create; subclasses specialise creation.
**Avoid when:** the only variation is the created object — pass a `Supplier` instead (composition beats inheritance).
**Consequences:** connects parallel hierarchies; requires subclassing just to change creation.
**Java notes:** never call the factory method from the constructor (CERT MET05-J, "this-escape"); the example calls it lazily.
JDK: `Iterable.iterator()`, `Collection.stream()`, `List.of`/`EnumSet.of` (static factories, a related idiom).
**Data-structure link:** the same word-counting algorithm over a hash table (unordered) or a red-black tree (sorted output).

## Prototype (p. 117) — `PrototypeBoard.java`
**Intent:** create new objects by copying a configured example object.
**Problem:** objects are expensive to set up, or the set of kinds is configured at run time.
**Structure:** Prototype declares a copy operation; a registry hands out copies of registered prototypes.
**Use when:** many similar objects differ only slightly from templates; classes to instantiate are known only at run time.
**Avoid when:** objects are cheap to build or have complex reference graphs (cycles) that make copying error-prone.
**Consequences:** fewer subclasses, run-time configuration; every prototype must implement a *correct deep copy*.
**Java notes:** avoid `Cloneable`/`clone()` (Effective Java item 13, CERT MET06-J); use copy constructors/methods.
`int[][].clone()` copies only the outer array — rows stay shared; copy each row.
**Data-structure link:** deep-copying 2D arrays (game boards) from a registry.

## Singleton (p. 127) — `SingletonIdGenerator.java`
**Intent:** guarantee one instance and give global access to it.
**Problem:** exactly one coordinator is required (a registry, an id generator).
**Use when:** one instance is a real requirement *and* passing the instance around is impractical.
**Avoid when:** you just want convenient global access — that is global mutable state: hidden dependencies, test interference,
concurrency hazards.
**Consequences:** controlled access and lazy creation; tight coupling to a concrete class, hard to mock.
**Java notes:** use a single-element `enum` (Effective Java item 3): thread-safe, serialization- and reflection-proof (CERT MSC07-J).
Lazy alternative: the holder-class idiom. Never write unsynchronized lazy initialisation (CWE-543) or broken
double-checked locking without `volatile` (CERT LCK10-J, CWE-609). State inside must be thread-safe (`AtomicLong`).
Prefer dependency injection.

---

## Comparing them (GoF p. 135)
Abstract Factory and Factory Method both delegate creation — the first through an object (composition), the second through a
subclass (inheritance). Prototype avoids a parallel hierarchy of creators. Builder focuses on *how* a complex object is assembled.
Singleton controls *how many*. Several often combine: an Abstract Factory is often a Singleton, and is often implemented with
Factory Methods or Prototypes.
