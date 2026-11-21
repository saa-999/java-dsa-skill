# GoF foundations: what the book teaches before the catalogue

Source: Gamma, Helm, Johnson & Vlissides, *Design Patterns: Elements of Reusable Object-Oriented Software* (Addison-Wesley, 1994),
"the GoF book". Page numbers below refer to the printed book. Everything here is a summary in this skill's own words —
read the book for the full text and the original C++/Smalltalk examples.

## 1. What a design pattern is (ch. 1.1, p. 2–3)

A pattern names a recurring design problem and a proven, general arrangement of classes and objects that solves it,
together with the trade-offs of applying it. The book gives every pattern four essential parts:
**name** (shared vocabulary), **problem** (when to apply it), **solution** (participants and how they collaborate — a
template, not finished code), and **consequences** (costs and benefits). The consequences are the part most people skip
and the part that decides whether a pattern belongs in your code.

## 2. How each pattern is described (ch. 1.3, p. 6)

Intent · Also Known As · Motivation · Applicability · Structure · Participants · Collaborations · Consequences ·
Implementation · Sample Code · Known Uses · Related Patterns. The pattern files in this folder follow a condensed version:
intent, problem, structure, use when, avoid when, consequences, Java notes, data-structure link, code path, book page.

## 3. Organising the catalogue (ch. 1.5, p. 9–10)

Two axes: **purpose** — creational (object creation), structural (composition of classes/objects), behavioral
(interaction and distribution of responsibility); and **scope** — class patterns (relationships fixed by inheritance at compile
time: Factory Method, class Adapter, Interpreter, Template Method) versus object patterns (relationships between objects that
can change at run time: the rest).

## 4. How patterns solve design problems (ch. 1.6, p. 11–28)

- **Finding the right objects** (p. 11): beyond nouns in the requirements, patterns introduce objects for things that are not
  physical — an algorithm (Strategy), a state (State), a request (Command).
- **Object granularity** (p. 13): Facade, Flyweight, Builder, Visitor, Command each answer "how big should an object be?".
- **Interfaces** (p. 13–15): an object's type is its interface; a class is one implementation of it. Dynamic binding lets
  different objects answer the same request differently (polymorphism).
- **Class inheritance versus interface inheritance** (p. 16–17): inheriting an implementation reuses code; inheriting an
  interface (subtyping) only promises behaviour. Keep them apart in your head even when a language merges them.
- **"Program to an interface, not an implementation"** (p. 18): declare variables with abstract types; let creational patterns
  decide the concrete class in one place. Clients then depend on neither the concrete type nor the class that implements it.
  In this skill: `Queue<E> q = new CircularDeque<>()`; tests drive three tree classes through `OrderedSymbolTable`.
- **"Favor object composition over class inheritance"** (p. 20): inheritance is white-box reuse, decided at compile time, and
  breaks encapsulation (subclasses depend on parent internals); composition is black-box reuse through interfaces, can change
  at run time, and keeps classes small and focused. Inheritance is still the simplest tool when a subclass truly is a
  specialisation designed for.
- **Delegation** (p. 20): composition where the receiver forwards a request to a delegate — the mechanism behind State,
  Strategy and Visitor. Flexible, but harder to follow when overused.
- **Parameterized types** (p. 21): generics as a third reuse technique (Java generics, C++ templates); they fix the type at
  compile time and cannot change behaviour at run time.
- **Run-time vs compile-time structure** (p. 21–23): the class diagram does not show the object network at run time; patterns
  like Composite, Decorator and Chain of Responsibility are mostly about the run-time structure.
- **Designing for change** (p. 23–25): a design must anticipate change, or it will need costly redesign. The book lists common
  causes of redesign and the patterns that protect against each — the table below.

| Cause of redesign (p. 24–25) | Patterns that help |
|---|---|
| Creating an object by naming its class explicitly | Abstract Factory, Factory Method, Prototype |
| Depending on specific operations (hard-coded requests) | Chain of Responsibility, Command |
| Depending on a hardware or software platform | Abstract Factory, Bridge |
| Depending on object representations or implementations | Abstract Factory, Bridge, Memento, Proxy |
| Algorithmic dependencies | Builder, Iterator, Strategy, Template Method, Visitor |
| Tight coupling | Abstract Factory, Bridge, Chain of Responsibility, Command, Facade, Mediator, Observer |
| Extending functionality by subclassing | Bridge, Chain of Responsibility, Composite, Decorator, Observer, Strategy |
| Inability to alter classes conveniently | Adapter, Decorator, Visitor |

- **Applications, toolkits, frameworks** (p. 25–28): applications value internal reuse and maintainability; toolkits (class
  libraries like `java.util`) must avoid assumptions that limit their users; frameworks invert control — the framework calls
  your code — so their design decisions are the hardest to change. Patterns are smaller and more abstract than frameworks.

## 5. Selecting and using a pattern (ch. 1.7–1.8, p. 28–31)

Selecting: consider how patterns solve design problems (§4); scan the intents; study how patterns relate; compare patterns of
the same purpose; look at the causes of redesign; or ask **what should be able to vary** without redesign and encapsulate that
("encapsulate the concept that varies" is a theme of the whole book).

Using, in short: read the pattern for an overview, especially applicability and consequences → study structure, participants
and collaborations → read sample code → name the participants in your domain's terms (e.g. `SimpleLayoutStrategy`, not
`ConcreteStrategyA`) → define the classes and interfaces → name operations consistently → implement.
The book also warns: apply a pattern only when the flexibility it buys is actually needed, because patterns add indirection.

## 6. The case study: a document editor (ch. 2, p. 33–77)

The second chapter designs a WYSIWYG editor ("Lexi") and shows each design problem leading to a pattern:

| Problem (section, page) | Pattern | Data-structure idea underneath |
|---|---|---|
| Representing the document (2.2, p. 35) | Composite | a tree of glyphs: characters, rows, columns, images |
| Line breaking / formatting (2.3, p. 40) | Strategy | interchangeable algorithms over the same tree |
| Borders and scroll bars (2.4, p. 43) | Decorator | wrapping objects that share an interface |
| Several look-and-feel standards (2.5, p. 47) | Abstract Factory | families of matching widgets |
| Several window systems (2.6, p. 51) | Bridge | abstraction and implementation hierarchies kept apart |
| User operations with undo (2.7, p. 58) | Command | a history list of command objects |
| Spell checking and hyphenation (2.8, p. 64) | Iterator + Visitor | traversal separated from the operation performed |

Lesson: patterns were *discovered* by solving concrete problems; the case study shows them arising naturally rather than
being imposed.

## 7. Applying GoF in modern Java — and the main criticism

- Lambdas and functional interfaces turn one-method Strategy, Command, Observer and Template-Method hooks into plain functions
  (`Comparator`, `Runnable`, `Consumer`). Write a class only when the role has state or several methods.
- `enum` is the best Singleton and a compact State machine. Records make Flyweights and value objects trivial.
  Sealed interfaces + pattern matching (Java 21) are often simpler than Visitor.
- Dependency injection (passing collaborators in) replaces most Singletons and many factories.
- **Criticism:** patterns are frequently over-applied — interfaces with one implementation, factories that build one class,
  abstraction layers nobody needs (YAGNI). Some patterns also compensate for missing language features (Norvig's 1996 talk
  showed most become simpler or invisible in dynamic languages). Use a pattern when its consequences solve a real problem
  you have now, and name it in a comment so readers recognise it.

## 8. Critique questions about patterns in code

1. Which concrete problem does this pattern solve here? What varies?
2. Is there more than one implementation (or a concrete plan for one)? If not, is the abstraction premature?
3. Would a lambda, enum or record express it more simply?
4. Are the participants named in domain terms?
5. Did the pattern introduce new risks (global state for Singleton, memory leaks for Observer, god objects for Facade/Mediator)?
