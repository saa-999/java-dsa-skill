# Design before code: the required design phase

Sources: Pólya, *How to Solve It* (1945); Wirth, "Program Development by Stepwise Refinement" (CACM 1971);
Parnas, "On the Criteria To Be Used in Decomposing Systems into Modules" (CACM 1972); Liskov & Guttag, *Program
Development in Java* (2000); Meyer, *Object-Oriented Software Construction* (2nd ed., 1997); Ousterhout, *A Philosophy of
Software Design* (2nd ed., 2021); Bloch, "How to Design a Good API and Why it Matters" (OOPSLA 2006 companion);
Skiena, *The Algorithm Design Manual* (3rd ed., 2020) ch. 1 and 3; Kleinberg & Tardos, *Algorithm Design* (2005) ch. 1;
Fagan, "Design and Code Inspections" (IBM Systems Journal 1976); Nygard, "Documenting Architecture Decisions" (2011).

**Rule:** no code is written until the design below exists and has passed its review gate. For a one-line fix the
design is one sentence. For a new structure, class or algorithm it is the full template. The point is not paperwork:
choosing between two designs on paper costs minutes; switching after the code exists costs hours.

---

## 1. The six steps

### Step 1. Understand the problem (Pólya: "What is the unknown? What are the data? What is the condition?")

Write down, in your own words:
- **Inputs and outputs**, with types and sizes. "n up to 10⁶ keys, each a string of up to 64 characters."
- **The operations** the caller needs, and **how often** each one runs. This is the most important line in the design:
  the dominant operation decides the structure.
- **Constraints**: time limit per operation, memory limit, ordering needs, duplicates, null, concurrency, persistence,
  whether input is trusted.
- **Two or three concrete examples**, worked by hand, including one edge case (empty, one element, all equal).

If any of this is unknown, ask, or state the assumption explicitly. A design built on an unstated assumption is a bug
waiting for the input that breaks it.

### Step 2. Define the abstract data type (the contract) before any representation

- The interface: method names, parameter and return types, exceptions.
- For each method: precondition, postcondition, and the complexity you need (not the one you have).
- The abstract value: what the object *means* to the caller ("a set of disjoint ranges", "a sequence with a cursor"),
  independent of fields.

Liskov & Guttag call this "specify first": the specification is the thing you design; the code is one way to satisfy it.

### Step 3. Generate at least two candidate designs

Never compare one design with nothing. For each candidate write:
- the representation (which structures, how they point to each other);
- the cost of every operation from Step 1 (best / average / worst; amortized where it applies);
- memory;
- implementation risk (how much tricky code; how easy to test);
- what change in the requirements would break it.

Ways to generate candidates (detail in `design-approaches.md`):
1. **Start from brute force.** Write the obviously correct, slow version. It becomes the test oracle, and its cost
   shows what must be improved (Skiena ch. 1).
2. **Ask which operation is slow, then which structure makes exactly that operation fast** (`../structures/choosing-a-structure.md`).
3. **Combine structures** so each covers the other's weakness: hash map + linked list = LRU; hash map + tree = leaderboard.
4. **Augment a known structure** with extra fields (subtree size, min, sum) maintained on every update (CLRS ch. 17).
5. **Move work** between the hot path and the cold path: precompute, cache, or do it lazily.
6. **Use the problem's bounds**: small key range → counting array or bitset; small n → simple quadratic code; static
   data → sort once and binary search.
7. **Relax the requirement** if allowed: approximate (Bloom filter, sketch), amortized instead of worst case,
   eventually consistent instead of exact.

### Step 4. Compare and decide

Put the candidates in a table (rows = designs, columns = operations, memory, risk). Pick the one that is best on the
**dominant** operations, then simplest. Write a one-paragraph **decision record** (after Nygard's ADR):
- *Context:* the forces (sizes, frequencies, constraints).
- *Decision:* the chosen design.
- *Consequences:* what becomes easy, what becomes hard, and when to revisit (for example "if keys become bounded
  integers, switch to a Fenwick tree").

### Step 5. Detail the chosen design

- **Representation invariant:** the facts about the fields that hold between public calls (`../design/class-design.md` §1).
- **Abstraction function:** how the fields map to the abstract value.
- **Algorithm sketch** for every non-trivial method, in pseudo-code or numbered steps, with the loop invariant of every
  non-trivial loop (`../foundations/math-toolkit.md` §4).
- **Proof sketch** of each claimed bound (a recurrence, a sum, or an amortized argument).
- **Failure behaviour:** what each method does on bad input; which exception; what state is left.
- **Security review of the design** (`../security/index.md`): untrusted sizes, hash flooding, unbounded growth,
  recursion depth, integer overflow in sizes and indexes, exposure of internal state.
- **Test plan:** edge cases, the brute-force oracle from Step 3, the invariant checker, and any performance check
  (for example "tree height ≤ 2 log₂ n after 10⁵ sorted inserts").

### Step 6. Review the design (the gate)

Before coding, answer every question in §3 below. If any answer is "no" or "not sure", fix the design first. Then
implement in this order: interface → `checkInvariants()` → private helpers → public methods → iterator → tests →
self-critique (`../critique/critique-style.md`).

---

## 2. The design document template

Copy this and fill it in. Keep it short: a half page for a class, one page for a small system.

```
DESIGN: <name>

1. Problem
   Inputs / outputs / sizes:
   Operations and frequency:   (mark the dominant ones)
   Constraints:                (time, memory, order, duplicates, null, threads, trust)
   Examples (incl. one edge case):

2. Contract (ADT)
   interface ... {
       // pre / post / complexity for each method
   }
   Abstract value:

3. Candidates
   | Design | op1 | op2 | op3 | memory | risk |
   |--------|-----|-----|-----|--------|------|
   | A (brute force) |     |     |     |        |      |
   | B      |     |     |     |        |      |
   | C      |     |     |     |        |      |

4. Decision
   Chosen: ...  because ...
   Revisit if: ...

5. Detail
   Fields:
   Rep invariant:
   Abstraction function:
   Algorithms (+ loop invariants):
   Bounds (+ one-line proofs):
   Errors:
   Security:
   Tests: oracle = ..., edge cases = ..., invariants checked after ...

6. Review gate: all questions in §3 answered yes
```

---

## 3. Design review gate (answer before coding)

**Problem fit**
1. Are the dominant operations named, with their frequencies and input sizes?
2. Does the chosen design make the dominant operations meet the required bound?
3. Was at least one alternative costed, and is the reason for rejecting it written down?

**Contract**
4. Does every public method have a precondition, postcondition and complexity?
5. Is the behaviour on empty input, null, duplicates and out-of-range arguments decided?
6. Is the abstract value described without mentioning fields?

**Representation**
7. Is the representation invariant written, and can a `checkInvariants()` method test it?
8. Does any field duplicate information held elsewhere? If so, is keeping them in sync part of the invariant
   (and of every method that touches them)?
9. Can a caller break the invariant through a returned reference, a passed-in mutable object, or a subclass?

**Complexity and math**
10. Is each bound justified (recurrence, sum, amortized argument), not just asserted?
11. Are the hidden costs counted: hashing, comparisons of long keys, boxing, copying, recursion depth?
12. Does memory stay bounded for the worst input, including after many deletes (lazy deletion, tombstones)?

**Robustness and security**
13. Can any size, index or sum overflow an `int` or `long`?
14. Can untrusted input force worst-case behaviour (hash flooding, sorted input to an unbalanced tree, deep recursion)?
15. Is concurrency decided: not thread-safe (and documented), confined, synchronized, or lock-free?

**Simplicity and change**
16. Is this the simplest design that meets the requirements? (YAGNI: no feature nobody asked for.)
17. Is the representation hidden, so it can change without changing callers (Parnas)?
18. Which requirement change would hurt most, and how much would it cost?

**Testability**
19. Is there a brute-force oracle for differential tests?
20. Can time, randomness and I/O be injected (a clock as `LongSupplier`, a seeded `Random`)?

---

## 4. Worked example: designing a "top-k frequent words in a stream" component

**1. Problem.** Words arrive one at a time (up to 10⁸ per day, about 10⁶ distinct). Every few seconds a dashboard asks
for the 10 most frequent words so far. Words are user input. Single thread.
Dominant operation: `add(word)` (10⁸/day); `topK()` is rare (about 10⁴/day).
Example: add a, b, a, c, a, b → top 2 = [a (3), b (2)]. Edge case: fewer than k distinct words → return all.

**2. Contract.**
```java
interface FrequencyTracker {
    void add(String word);          // pre: word non-null, 1..64 chars; post: count(word) grows by 1; O(1) expected
    List<String> topK(int k);       // most frequent first, ties alphabetical; O(d log k), d = distinct words
    long count(String word);        // O(1) expected
}
```

**3. Candidates.**

| Design | add | topK | memory | risk |
|---|---|---|---|---|
| A. List of all words; count on query | O(1) | O(N log N), N = all words ever | O(N) = 10⁸ strings | low code, impossible memory |
| B. HashMap word → count; on query a size-k min-heap over all entries | O(1) | O(d log k) | O(d) | low |
| C. HashMap + TreeSet ordered by (count, word), kept up to date | O(log d) | O(k) | O(d), about 3× B per entry | medium (remove-update-reinsert on every add) |
| D. Count-Min sketch + heap of candidates | O(1) | O(k log k) | fixed, tiny | approximate answers |

**4. Decision.** B. The dominant operation is `add`, and B makes it O(1) with one hash lookup; C makes every add
O(log d) to speed up a query that runs 10⁴ times less often. Cost check per day: B spends about
10⁴ × 10⁶ × log₂10 ≈ 3.3·10¹⁰ steps on queries. That is too slow if queries become frequent, so the revisit rule is:
"if `topK` runs more than about 1 % as often as `add`, switch to C". Revisit also if memory for 10⁶ distinct words
(roughly 100–150 MB with Java object overhead, see `../foundations/java-memory-model.md`) is too much; then D.

**5. Detail.** Fields: `HashMap<String, Long> counts`. Invariant: every count ≥ 1. `topK`: scan entries, keep a min-heap
of size k ordered by (count, reverse word); loop invariant: the heap holds the best k among entries seen so far. Bound:
d insertions into a heap of size ≤ k → O(d log k). Security: reject words over 64 chars (memory, CWE-770); `String`
hashing in `HashMap` falls back to tree bins under collision attacks (`../structures/hash-tables.md`), so flooding costs
O(log n) per operation, not O(n). Tests: oracle = sort all entries; edge cases k = 0, k > d, ties.

**6. Gate.** All 20 questions answered; questions 12 (memory bounded) and 14 (flooding) were the ones that changed the
design (the length limit was added because of them).

Only now is code written.

---

## 5. How to present a design in an answer

When the user asks for code, the answer starts with a short design section, then the code:

1. **Requirements I assumed** (one or two lines).
2. **Candidates** (a table of two to four rows).
3. **Decision and why** (two or three sentences, naming the dominant operation).
4. **Invariants** (one to three lines).
5. **The code.**
6. **Self-critique** (what would break it, what I would change at 100× the size).

For a small function this is four lines. Skip it only when the user explicitly asks for code with no explanation, and
even then do the design silently before writing.
