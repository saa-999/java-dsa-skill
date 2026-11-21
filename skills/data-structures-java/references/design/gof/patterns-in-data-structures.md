# Patterns that live inside data structures and the JDK

Recognising these makes the JDK easier to read and gives you vocabulary for reviews.

| Pattern (GoF page) | Where it appears in data structures | In this skill's code |
|---|---|---|
| Iterator (257) | every `Iterable`; fail-fast iterators; `Spliterator` for parallel streams | all collections; `IteratorInorder` (lazy tree walk) |
| Composite (163) | trees: nodes and leaves through one type; DOM, file systems, expression trees | `CompositeFileSystem`, `InterpreterExpression` AST |
| Visitor (331) | operations over tree nodes (compilers, `FileVisitor` in `java.nio.file.Files.walkFileTree`) | `VisitorExpression` |
| Strategy (315) | `Comparator` for trees, heaps and sorts; hash functions; the operation of a segment tree | `BinaryHeap(Comparator)`, `SegmentTree(op, identity)`, `StrategySorting` |
| Template Method (325) | `AbstractList`, `AbstractMap`, `AbstractQueue` implement most methods from a few primitives | `TemplateMethodGraphSearch` |
| Factory Method (107) | `iterator()`, `stream()`, `spliterator()` — each collection creates its own kind | `FactoryMethodWordCounter` |
| Adapter (139) | `Arrays.asList`, `Collections.list`, `Collections.newSetFromMap` | `AdapterQueue` |
| Decorator (175) | `Collections.unmodifiableX`, `synchronizedX`, `checkedX` wrappers | `DecoratorSymbolTable` |
| Proxy (207) | views: `subList`, `keySet`, `headMap`, `List.reversed()` (Java 21) — objects that stand in for part of another | `ProxyLazyTable.ReadOnly` |
| Flyweight (195) | `Integer`/`Long`/`Character` caches, `Boolean.TRUE/FALSE`, enum constants, interned strings | `FlyweightGlyphs` |
| Memento (283) | snapshots for undo; persistent (path-copying) structures keep every version | `MementoTextBuffer` |
| Command (233) | `Runnable`/`Callable` in executor queues; undo stacks | `CommandUndoEditor` |
| Observer (293) | change listeners on observable collections (JavaFX `ObservableList`), `PropertyChangeSupport` | `ObserverPriceTicker` |
| Singleton (127) | `Collections.emptyList()`, `Comparator.naturalOrder()` return shared instances | `SingletonIdGenerator` |
| Builder (97) | `StringBuilder` (a builder for strings), `Stream.builder()` | `BuilderGraph` |
| Bridge (151) | collection interfaces vs implementations (a `List` can be array- or node-based); JDBC | `BridgePlaylist` |
| Facade (185) | `Collections` and `Arrays` utility classes over many algorithms | `FacadeTextIndex` |
| Abstract Factory (87) | families such as `java.util.concurrent` executors via `Executors` factory methods | `AbstractFactoryCollections` |
| Chain of Responsibility (223) | servlet filter chains, logging handler hierarchies | `ChainOfResponsibilityValidation` |
| State (305) | iterator states, parsers, connection lifecycles | `StateOrderWorkflow` |
| Mediator (273) | `ExecutorService` coordinating producers and workers | `MediatorChatRoom` |
| Interpreter (243) | `java.util.regex.Pattern` compiles and interprets a regex language | `InterpreterExpression` |
| Prototype (117) | copy constructors (`new ArrayList<>(other)`), `clone()` on arrays | `PrototypeBoard` |

## Three combinations worth knowing

1. **Composite + Iterator + Visitor** — a tree (Composite), walked by an iterator, with operations as visitors.
   This is how compilers and document processors are built (GoF ch. 2.8).
2. **Command + stack (+ Memento)** — undo/redo: commands on a stack, or snapshots on a stack.
3. **Strategy + Template Method** — a fixed skeleton with pluggable steps; in Java the steps are usually lambdas.

## Using patterns in reviews

When code has a recognisable pattern, name it in a comment (`// Strategy: comparison policy injected by the caller`).
When reviewing, check the pattern's known risks: Observer → leaks and re-entrancy; Singleton → hidden global state and races;
Decorator → order and identity issues; Composite → cycles and recursion depth; Flyweight → mutability and unbounded pools;
Proxy → hidden latency; Facade/Mediator → god objects.
