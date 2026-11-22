---
name: data-structures-java
description: Saud's data structures and clean-code skill for Java. Use when explaining, choosing, writing or reviewing data structures, algorithms, Big O and their math, Java class and project design, the 23 GoF design patterns, secure coding (122 known weaknesses with vulnerable and fixed code), or when critiquing code.
---

# Data Structures in Java — map of the skill

This file is a map. It holds the rules that always apply and tells you which file to open.
Do not load every file. Open only the files the current question needs.

All paths below are relative to this skill's folder.

## Always-on rules

1. **Choose before you code.** Before writing any data structure or algorithm, state which structure you chose,
   why, and its time and space cost (best / average / worst). If two choices are close, say what tips the balance.
   Use `references/structures/choosing-a-structure.md` when the choice is not obvious.
2. **Show the math when it matters.** Any Big O claim beyond the obvious gets a one-line justification
   (a recurrence, a sum, or an amortized argument). Tools are in `references/foundations/math-toolkit.md`.
3. **Write code the way this skill's code is written.** Java 17+, generics, interfaces for the abstract data type,
   invariants checked, inputs validated, no raw types, English comments that explain *why*, not *what*.
   Full conventions: `references/design/project-structure.md` and `references/design/class-design.md`.
4. **Security is part of correctness.** Every piece of code that touches input, sizes, indexes, files, threads,
   hashing or serialization is checked against `references/security/index.md`.
5. **Critique your own code before you hand it over**, using `references/critique/critique-style.md`.
   When asked to review someone's code, use the same file and `references/critique/review-checklists.md`.
6. **Explaining to Saud:** answer in the language he writes in. When he writes Arabic, explain in plain, clear
   Arabic with the full reasoning behind each idea (he needs the "why" to accept and learn a concept),
   avoid jargon-heavy wording, and keep code identifiers and code comments in English.
   For diagrams use real drawing tools, never ASCII art. For written exam answers in English, keep sentences short and simple.

## Where to look

| The question is about | Open | Working code |
|---|---|---|
| Big O, Ω, Θ, best/average/worst, amortized cost, analysing a loop | `references/foundations/complexity-big-o.md` | — |
| Sums, logs, recurrences, Master Theorem, induction, loop invariants, probability for hashing | `references/foundations/math-toolkit.md` | — |
| Why arrays beat linked lists in practice, object size, boxing, cache | `references/foundations/java-memory-model.md` | — |
| Arrays, dynamic arrays, 2D, sparse, circular buffers, strings, array problem patterns | `references/structures/arrays.md` | `code/src/main/java/dsa/linear/DynamicArray.java`, `ArrayPatterns.java` |
| Singly, doubly, circular linked lists, skip lists | `references/structures/linked-lists.md` | `dsa/linear/SinglyLinkedList.java`, `DoublyLinkedList.java`, `SkipList.java` |
| Stacks, queues, deques, ring buffers | `references/structures/stacks-queues-deques.md` | `dsa/linear/ArrayStack.java`, `LinkedQueue.java`, `CircularDeque.java` |
| Hash tables, collisions, load factor, LRU cache, Bloom filter | `references/structures/hash-tables.md` | `dsa/hash/ChainingHashMap.java`, `LinearProbingHashMap.java`, `LRUCache.java`, `BloomFilter.java` |
| Trees in general, binary trees, traversals | `references/structures/trees-binary-trees.md` | `dsa/tree/BinaryTreeTraversals.java` |
| BST, AVL, Red-Black, Splay, Treap | `references/structures/search-trees.md` | `dsa/tree/BinarySearchTree.java`, `AVLTree.java`, `RedBlackTree.java` |
| B-Tree, B+ Tree, disk-based indexes | `references/structures/b-trees.md` | `dsa/tree/BTree.java` |
| Heaps and priority queues | `references/structures/heaps-priority-queues.md` | `dsa/heap/BinaryHeap.java` |
| Tries and radix trees | `references/structures/tries.md` | `dsa/tree/Trie.java` |
| Segment tree, Fenwick tree, interval tree, sparse table | `references/structures/range-query-trees.md` | `dsa/tree/SegmentTree.java`, `FenwickTree.java` |
| Graphs, BFS, DFS, Dijkstra, topological sort, MST | `references/structures/graphs.md` | `dsa/graph/Graph.java`, `GraphAlgorithms.java` |
| Union-Find (disjoint sets) | `references/structures/disjoint-set.md` | `dsa/graph/DisjointSet.java` |
| k-d trees, suffix arrays, bitsets, persistent structures, ropes | `references/structures/specialized.md` | — (uses JDK where possible) |
| Which JDK class to use and how it works inside | `references/structures/java-collections.md` | — |
| Picking the right structure for a problem | `references/structures/choosing-a-structure.md` | — |
| Sorting algorithms, stability, comparing sorts | `references/algorithms/sorting.md` | `dsa/algo/Sorts.java`, `SortBenchmark.java` |
| Binary search and its variants | `references/algorithms/searching.md` | `dsa/algo/Searching.java` |
| Dynamic programming: the four steps, memo vs table, knapsack, coins, LCS, edit distance, LIS, matrix chain | `references/algorithms/dynamic-programming.md` | `dsa/algo/DynamicProgramming.java` |
| OOP principles, SOLID, coupling and cohesion | `references/design/oop-and-solid.md` | — |
| Packages, interface vs implementation, generics, iterators, exceptions, test layout | `references/design/project-structure.md` | `dsa/adt/*` |
| Designing one class: contracts, invariants, equals/hashCode, immutability | `references/design/class-design.md` | — |
| GoF principles (program to an interface, composition over inheritance, causes of redesign) | `references/design/gof/gof-foundations.md` | — |
| Creational patterns (Abstract Factory, Builder, Factory Method, Prototype, Singleton) | `references/design/gof/creational.md` | `dsa/patterns/creational/*` |
| Structural patterns (Adapter, Bridge, Composite, Decorator, Facade, Flyweight, Proxy) | `references/design/gof/structural.md` | `dsa/patterns/structural/*` |
| Behavioral patterns (Chain of Responsibility … Visitor) | `references/design/gof/behavioral.md` | `dsa/patterns/behavioral/*` |
| Which patterns live inside data structures and the JDK | `references/design/gof/patterns-in-data-structures.md` | — |
| Any security question, or reviewing code for weaknesses | `references/security/index.md` (then the category file it points to) | `dsa/security/S01…S13*.java` |
| How to critique code, severity, feedback format | `references/critique/critique-style.md` | — |
| Ready-made review checklists | `references/critique/review-checklists.md` | — |

Code paths in the table that start with `dsa/` live under `code/src/main/java/`.
Tests mirror the packages under `code/src/test/java/dsa/` (same package as the class they test, so they can call the
package-private `checkInvariants()` methods); the runner is `dsa.tests.AllTests`. How to build and run: `code/README.md`.

## How to answer a question about one data structure

Use this order, and skip parts the question does not need:

1. What it is, in one or two sentences, and the problem it solves.
2. How it is laid out in memory (draw it with a real diagram tool when a picture helps).
3. Operations table: time (best / average / worst) and space.
4. The math behind the key bounds.
5. Strengths, weaknesses, and when *not* to use it.
6. Common bugs and security traps.
7. The Java code (from `code/` — read the file, do not rewrite it from memory), then walk through the important parts.
8. A short self-critique or a question that checks understanding.

## How to write new code with this skill

1. Write the contract first: interface, preconditions, postconditions, invariants, complexity of every public method.
2. Implement inside-out: core private helpers, then public methods, then the iterator.
3. Validate every argument at the public boundary. Fail fast with a clear exception.
4. Add a private `checkInvariants()` (or `isValid()`) for any structure with non-trivial invariants, and call it from tests.
5. Test: empty, one element, two elements, duplicates, boundaries, large random input compared against a JDK reference.
6. Run the self-critique.

## Sources this skill is built on

CLRS *Introduction to Algorithms* (4th ed.), Sedgewick & Wayne *Algorithms* (4th ed., Java), Goodrich, Tamassia & Goldwasser
*Data Structures and Algorithms in Java* (6th ed.), Knuth *TAOCP*, Bloch *Effective Java* (3rd ed.), the Java SE API docs and OpenJDK source,
Gamma, Helm, Johnson & Vlissides *Design Patterns* (the GoF book; page numbers in the pattern files refer to it),
the SEI CERT Oracle Coding Standard for Java, OWASP Top 10:2025, the 2025 CWE Top 25, and the original papers named in each file.
