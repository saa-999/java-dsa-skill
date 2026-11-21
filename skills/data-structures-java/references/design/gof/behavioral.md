# Behavioral patterns (GoF ch. 5, p. 221–350)

Behavioral patterns are about algorithms and the assignment of responsibilities between objects.
Intents below are in this skill's own words. Code: `code/src/main/java/dsa/patterns/behavioral/`.

---

## Chain of Responsibility (p. 223) — `ChainOfResponsibilityValidation.java`
**Intent:** pass a request along a chain of handlers until one deals with it, so the sender does not pick the receiver.
**Use when:** several objects may handle a request and the set or order should be configurable (filters, middleware, validation).
**Avoid when:** exactly one handler always applies — call it directly.
**Consequences:** loose coupling and easy reordering; a request may go unhandled; longer chains are harder to debug.
**Security engineering in the example:** cheap length check first; normalise (NFKC) *before* validating (CERT IDS01-J, IDS11-J);
allow-list regex without nested quantifiers (no ReDoS, CWE-1333); a second length check after normalisation because
normalisation can expand strings.

## Command (p. 233) — `CommandUndoEditor.java`
**Intent:** wrap a request in an object so it can be queued, logged, undone or redone.
**Structure:** Command (execute/undo) · ConcreteCommand holding its receiver and the data needed to reverse itself · Invoker · Receiver.
**Use when:** undo/redo, task queues, macros, transactions, audit logs.
**Consequences:** decouples invoker from receiver, commands compose into macros; one class per action unless lambdas suffice.
**Data-structure link:** undo and redo **stacks**; executing a new command clears the redo stack (branching history). Bound the history.

## Interpreter (p. 243) — `InterpreterExpression.java`
**Intent:** model a small language's grammar as classes and evaluate sentences by walking the resulting tree.
**Use when:** the grammar is small and stable; efficiency is not critical.
**Avoid when:** the grammar is large (use a parser generator) or untrusted input could reach powerful operations (CWE-94).
**Consequences:** easy to extend the grammar with new classes; many classes for large grammars.
**Data-structure link:** an abstract syntax tree (Composite) evaluated in postorder; parsing postfix with a **stack**.
Overflow is turned into an exception with `Math.*Exact` (CWE-190); input length and token formats are bounded.

## Iterator (p. 257) — `IteratorInorder.java`
**Intent:** visit an aggregate's elements in sequence without exposing how it is stored.
**Use when:** clients need traversal but must not depend on representation; several traversals at once; uniform for-each.
**Consequences:** representation hidden, multiple simultaneous traversals; must define behaviour under concurrent modification
(fail-fast, `ConcurrentModificationException`, CERT MSC06-J).
**Data-structure link:** a lazy in-order tree iterator with a stack of pending ancestors — O(h) memory, O(1) amortized per step.
Every collection in `dsa` is `Iterable`.

## Mediator (p. 273) — `MediatorChatRoom.java`
**Intent:** centralise how a group of objects interact so they no longer reference each other directly.
**Use when:** many-to-many interactions are tangled; behaviour spread across colleagues should be customised in one place.
**Avoid when:** the mediator would absorb all logic and become a god object.
**Consequences:** n links instead of up to n(n−1)/2; the mediator itself can grow complex.
**Data-structure link:** a map of participants and per-participant inboxes; insertion-ordered (`LinkedHashMap`) for predictable delivery.

## Memento (p. 283) — `MementoTextBuffer.java`
**Intent:** capture and restore an object's state without breaking its encapsulation.
**Roles:** Originator (creates/restores), Memento (opaque snapshot), Caretaker (stores, cannot inspect).
**Use when:** checkpoints, undo with full snapshots, transactions that may roll back.
**Consequences:** encapsulation preserved; memory cost = state size × number of snapshots — bound the history.
**Data-structure link:** a bounded stack of immutable snapshots.

## Observer (p. 293) — `ObserverPriceTicker.java`
**Intent:** when one object changes, notify all dependents automatically, without the subject knowing their classes.
**Use when:** one-to-many updates (UI models, event systems, publish/subscribe).
**Consequences:** loose coupling, broadcast; unexpected update cascades; ordering is not guaranteed; **listener leaks**.
**Engineering in the example:** `subscribe` returns an `AutoCloseable` to unsubscribe (CERT MSC04-J memory leaks);
`CopyOnWriteArrayList` allows unsubscribing during notification and concurrent use; one failing listener is isolated and
counted (not silently swallowed); shared state is `volatile`/atomic (CERT VNA00-J, VNA02-J); invalid values (NaN) rejected.

## State (p. 305) — `StateOrderWorkflow.java`
**Intent:** let an object change its behaviour when its internal state changes, as if it changed class.
**Use when:** behaviour depends on state and conditionals on that state are spread over many methods.
**Consequences:** state-specific behaviour localised, transitions explicit; more classes (or enum constants).
**Java notes:** an `enum` with constant-specific methods is a compact state machine; default methods throw on illegal transitions.
**Security link:** explicit server-side state machines block business-logic abuse (paying twice, shipping unpaid orders) —
OWASP A06:2025 Insecure Design.

## Strategy (p. 315) — `StrategySorting.java`
**Intent:** encapsulate interchangeable algorithms behind one interface so the algorithm can be chosen independently of its user.
**Use when:** several variants of an algorithm; avoiding conditionals that select behaviour; testing with fakes.
**Consequences:** alternatives to subclassing, no conditionals; clients (or the context) must know which strategy fits.
**Java notes:** a functional interface — strategies are method references (`Sorts::mergeSort`) or lambdas. `Comparator` is the
most used strategy in Java; `SegmentTree` takes its operation as a strategy.
**Data-structure link:** choosing insertion/counting/quick sort by array size and value range.

## Template Method (p. 325) — `TemplateMethodGraphSearch.java`
**Intent:** fix an algorithm's skeleton in a base class and let subclasses supply particular steps.
**Use when:** several algorithms share structure and differ in a few steps; frameworks with hooks.
**Consequences:** code reuse, inverted control ("don't call us, we'll call you"); inheritance-based, fixed at compile time;
make the template method `final`.
**Data-structure link:** one graph-search skeleton; FIFO frontier → BFS, LIFO frontier → DFS. JDK: `AbstractList`, `AbstractMap`.

## Visitor (p. 331) — `VisitorExpression.java`
**Intent:** define new operations over a stable set of element classes without changing those classes.
**Mechanism:** double dispatch — `element.accept(visitor)` calls `visitor.visitX(this)`.
**Use when:** node types are stable but operations keep growing (compilers, exporters, analysers).
**Avoid when:** node types change often — each new type changes every visitor.
**Consequences:** related operations grouped in one class, state accumulates in the visitor; breaks encapsulation somewhat
(visitors need access to node data).
**Java notes:** sealed interfaces + `switch` pattern matching (Java 21) give exhaustiveness checking with less code.
**Data-structure link:** printing, constant folding and counting over the Interpreter's expression tree.

---

## Comparing them (GoF p. 345)
Encapsulating variation: Strategy (an algorithm), State (state-dependent behaviour), Mediator (interaction), Iterator
(traversal). Objects as arguments: Visitor, Command, Memento. Communication: Observer distributes it (one-to-many), Mediator
centralises it, Chain of Responsibility passes it along. Command and Memento often team up for undo; Iterator and Visitor
together separate traversal from operation (the editor's spell checker in GoF ch. 2.8).
