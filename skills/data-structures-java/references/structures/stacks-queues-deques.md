# Stacks, queues, deques, ring buffers

Code: `code/src/main/java/dsa/adt/Stack.java`, `Queue.java` (interfaces); `dsa/linear/ArrayStack.java`,
`LinkedQueue.java`, `CircularDeque.java`.
Sources: Sedgewick & Wayne §1.3; CLRS ch. 10; JDK `ArrayDeque`, `java.util.concurrent.BlockingQueue` docs.

## 1. The abstract data types

| ADT | Rule | Core operations |
|---|---|---|
| Stack | last in, first out (LIFO) | push, pop, peek |
| Queue | first in, first out (FIFO) | enqueue, dequeue, peek |
| Deque | both ends | addFirst/Last, removeFirst/Last |
| Priority queue | smallest (or largest) first | offer, poll — see `heaps-priority-queues.md` |

They are *interfaces*: the rule says nothing about storage. That separation (ADT vs implementation) is why this project
defines `dsa.adt.Stack` and `dsa.adt.Queue` and lets clients depend only on them (GoF: program to an interface).

## 2. Implementations and costs

| Implementation | push/enqueue | pop/dequeue | Memory | Notes |
|---|---|---|---|---|
| `ArrayStack` (top at the end of an array) | O(1) amortized | O(1) amortized | compact | top at index 0 would make push O(n) |
| Linked stack (push/pop at head) | O(1) | O(1) | node per element | no resize spikes |
| `LinkedQueue` (enqueue at tail, dequeue at head) | O(1) | O(1) | node per element | dequeue must be at the head: removing a singly-linked tail is O(n) |
| `CircularDeque` (ring buffer) | O(1) amortized | O(1) amortized | compact | indices wrap with a power-of-two mask |
| Two stacks as a queue | O(1) | O(1) amortized | compact | pour the in-stack into the out-stack only when it is empty |

**Ring buffer details.** Keep `head` and `size`; slot of element i is `(head + i) & (capacity − 1)`. With a power-of-two
capacity, `(head − 1) & mask` wraps 0 to capacity−1 correctly. With `%`, `-1 % n == -1` in Java — a negative index.
When full, copy the two wrapped parts into a bigger array starting at index 0 (`growIfFull`).

## 3. Strengths and weaknesses

Strengths: every operation O(1); tiny, obvious code; natural fit for many algorithms.
Weaknesses: access only at the ends; an unbounded queue between a fast producer and a slow consumer grows until memory
runs out (CWE-770) — production queues are bounded (`ArrayBlockingQueue`) and apply back-pressure or reject work.

## 4. What they are used for

| Stack | Queue / deque |
|---|---|
| Function calls (the call stack) | BFS (`../structures/graphs.md`) |
| Iterative DFS and tree traversals | Task scheduling, buffers, producer/consumer |
| Undo/redo (Command pattern, GoF p. 233) | Level-order traversal |
| Expression parsing, balanced brackets (`ArrayStack.isBalanced`) | Sliding-window maximum (monotonic deque) |
| Backtracking | Rate limiting, request queues |
| Monotonic stack: next greater element, largest rectangle in a histogram | 0-1 BFS (deque) |

**Monotonic stack in one sentence:** keep a stack whose values are increasing; when a new value breaks the order, pop —
each popped element has just found its "next smaller/greater" element. Every element is pushed and popped once: O(n).

**Monotonic deque for the sliding-window maximum:** keep indices whose values are decreasing; drop indices that left the
window from the front and smaller values from the back. The front is the window's maximum. O(n) total.

## 5. Java choices

- `ArrayDeque` for both stacks and queues (no capacity limit, no nulls, not thread-safe).
- Do not use the legacy `java.util.Stack` (extends `Vector`: synchronized on every call and exposes index access that
  breaks the LIFO abstraction) — a design mistake often cited as inheritance misuse (`../design/oop-and-solid.md`).
- `LinkedList` implements `Deque` but is slower and larger than `ArrayDeque`.
- Concurrent: `ArrayBlockingQueue` (bounded), `LinkedBlockingQueue` (optionally bounded), `ConcurrentLinkedQueue`
  (lock-free, unbounded).

## 6. Bugs and traps

1. Pop/peek on empty: decide the contract (exception vs null) and document it; this project throws `NoSuchElementException`.
2. Loitering: after pop, null the slot (`ArrayStack.pop`).
3. Linked queue: when the last element is dequeued, reset `tail` to null (`LinkedQueue.dequeue`).
4. Ring buffer: never use `%` with a possibly negative index; keep the capacity a power of two or use `Math.floorMod`.
5. Recursion as an implicit stack has a small fixed limit (CWE-674); convert deep recursion to an explicit stack.
6. Unbounded queues fed by untrusted input: bound them.

## 7. Critique questions

1. Is the right end used for each operation (top at array end; dequeue at list head)?
2. What happens on empty, on full, and after the structure empties and refills?
3. Is the queue bounded where input is untrusted?
4. Could `ArrayDeque` replace a hand-written structure here?
