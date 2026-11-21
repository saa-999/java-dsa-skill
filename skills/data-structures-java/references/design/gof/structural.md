# Structural patterns (GoF ch. 4, p. 137–220)

Structural patterns compose classes and objects into larger structures while keeping them flexible.
Intents below are in this skill's own words. Code: `code/src/main/java/dsa/patterns/structural/`.

---

## Adapter (p. 139) — `AdapterQueue.java`
**Intent:** make an existing class usable through an interface it does not implement.
**Problem:** a useful class (often third-party) has the wrong method names or contracts.
**Structure:** Target (the interface clients expect) ← Adapter → Adaptee. Object adapter wraps (composition); class adapter inherits.
**Use when:** integrating legacy or library code; translating error conventions (null ↔ exception).
**Avoid when:** you control both sides — change one of them instead of adding a layer.
**Consequences:** reuse without modification; object adapters work with every subclass of the adaptee; one more indirection.
**Data-structure link:** `java.util.Deque` adapted to `dsa.adt.Queue`. JDK: `Arrays.asList`, `InputStreamReader`, `Collections.list(Enumeration)`.

## Bridge (p. 151) — `BridgePlaylist.java`
**Intent:** keep an abstraction and its implementation in separate hierarchies connected by composition, so both vary freely.
**Problem:** two independent dimensions of variation would otherwise multiply into m × n subclasses.
**Structure:** Abstraction holds an Implementor; RefinedAbstractions extend the abstraction; ConcreteImplementors implement primitives.
**Use when:** you want to choose or switch the implementation at run time; both sides will grow.
**Avoid when:** there is only one implementation — it is speculative generality.
**Consequences:** decoupling, independent extension, implementation hidden from clients; more upfront design.
**Data-structure link:** playlist behaviour (normal/shuffle) over storage (array/linked list). JDBC API vs drivers; SLF4J vs logging backends.

## Composite (p. 163) — `CompositeFileSystem.java`
**Intent:** build part–whole trees and let clients treat a single object and a group the same way.
**Problem:** recursive structures (folders, GUI containers, expressions) where clients should not care whether they hold a leaf.
**Structure:** Component interface; Leaf; Composite holding children and delegating operations to them.
**Use when:** you have a tree and uniform operations over it.
**Avoid when:** leaves and composites need very different interfaces (forcing child-management methods onto leaves is a known GoF trade-off).
**Consequences:** simple clients, easy to add component types; harder to restrict which components may be combined.
**Engineering:** return read-only child views; refuse cycles in `add` (a cycle makes every recursive walk infinite);
offer an iterative walk for untrusted depth (CWE-674); sum sizes with `Math.addExact`.
**Data-structure link:** a general tree; operations are postorder traversals. JDK: AWT/Swing `Container`, DOM `Node`.

## Decorator (p. 175) — `DecoratorSymbolTable.java`
**Intent:** add responsibilities to an object at run time by wrapping it in another object with the same interface.
**Problem:** many optional features that combine freely would create a subclass explosion.
**Structure:** Component interface; ConcreteComponent; Decorator (forwards to the wrapped component); ConcreteDecorators add behaviour.
**Use when:** features are optional, stackable and orthogonal (bounding, counting, logging, caching, synchronizing).
**Avoid when:** the order of wrapping creates subtle bugs, or identity (`==`) matters.
**Consequences:** flexible combination, single-responsibility wrappers; many small objects, harder debugging.
**Data-structure link:** `Bounded` (refuses growth beyond a limit — CWE-770 defence) and `Counting` around any symbol table.
JDK: `java.io` streams, `Collections.unmodifiable*`, `Collections.synchronized*`.
Prefer a forwarding base class to inheritance from a concrete class (Effective Java item 18).

## Facade (p. 185) — `FacadeTextIndex.java`
**Intent:** one simple interface over a subsystem made of several classes.
**Problem:** clients must otherwise learn and coordinate many classes, and become coupled to all of them.
**Structure:** Facade knows the subsystem classes and delegates; subsystem classes do not know the facade.
**Use when:** a subsystem is complex or layered; you want a single place for validation and limits.
**Avoid when:** it would grow into a "god object" — split by responsibility early.
**Consequences:** fewer dependencies for clients, subsystem free to change; advanced clients can still bypass it.
**Data-structure link:** trie (autocomplete) + hash map (frequencies) + heap (top-k) behind three methods.

## Flyweight (p. 195) — `FlyweightGlyphs.java`
**Intent:** share many fine-grained objects by separating shared (intrinsic) state from per-use (extrinsic) state.
**Problem:** millions of objects that are mostly identical exhaust memory.
**Structure:** FlyweightFactory with a pool; immutable Flyweights hold intrinsic state; clients keep extrinsic state.
**Use when:** huge numbers of objects, most state can be made extrinsic, identity does not matter.
**Avoid when:** objects are few or mostly unique — the pool only adds overhead.
**Consequences:** large memory savings; extrinsic state must be passed around; flyweights must be immutable; pool needs a bound.
**Data-structure link:** pooling with a hash map (`ConcurrentHashMap.computeIfAbsent`). JDK: `Integer.valueOf` cache −128…127,
`String.intern`, enums. The Integer cache explains why `==` on boxed values sometimes works and sometimes does not (CERT EXP03-J).

## Proxy (p. 207) — `ProxyLazyTable.java`
**Intent:** a placeholder with the same interface that controls access to the real object.
**Kinds:** virtual (lazy creation), protection (access control), remote (network stub), caching, smart reference.
**Use when:** creation is expensive, access must be checked, or the real object is elsewhere.
**Avoid when:** the indirection hides costs callers need to know (a "simple" getter that makes a network call).
**Consequences:** transparent control points; extra latency/complexity; laziness needs care under concurrency.
**Data-structure link:** a lazily loaded symbol table and a read-only view whose `keys()` returns an unmodifiable copy
(no back door). JDK: `java.lang.reflect.Proxy`, RMI stubs, JPA lazy-loaded entities.

---

## Comparing them (GoF p. 219)
Adapter, Bridge, Decorator and Proxy all wrap or delegate, but for different reasons: Adapter changes an interface after the fact;
Bridge separates two hierarchies up front; Decorator adds behaviour while keeping the interface; Proxy keeps the interface and
controls access. Composite and Decorator both rely on recursive composition — Composite to build structures, Decorator to add
responsibilities. Facade simplifies; Flyweight shares.
