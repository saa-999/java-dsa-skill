# Complexity and Big O

Sources: CLRS ch. 3 and 16 (amortized analysis); Sedgewick & Wayne §1.4; Knuth TAOCP vol. 1 §1.2.11.

## 1. The five asymptotic notations

All of them describe how a function grows when n is large. They say nothing about small n.

| Notation | Meaning | Formal definition |
|---|---|---|
| $f(n) = O(g(n))$ | upper bound ("at most") | ∃ c > 0, n₀ such that $0 \le f(n) \le c\,g(n)$ for all n ≥ n₀ |
| $f(n) = \Omega(g(n))$ | lower bound ("at least") | ∃ c > 0, n₀ such that $0 \le c\,g(n) \le f(n)$ for all n ≥ n₀ |
| $f(n) = \Theta(g(n))$ | tight bound ("exactly, up to constants") | both O and Ω |
| $f(n) = o(g(n))$ | strictly smaller | for every c > 0 there is n₀ with $f(n) < c\,g(n)$ |
| $f(n) = \omega(g(n))$ | strictly larger | for every c > 0 there is n₀ with $f(n) > c\,g(n)$ |

Useful limit test: if $\lim_{n\to\infty} f(n)/g(n) = L$ then L = 0 ⇒ f = o(g); 0 < L < ∞ ⇒ f = Θ(g); L = ∞ ⇒ f = ω(g).

**Why constants are dropped:** a constant factor depends on the machine, the JIT, and the compiler; the growth rate
does not. An algorithm that is 100× slower per step but O(n) beats an O(n²) one once n > 100.
**Why this is not the whole story:** for small n, or when two algorithms share the same Big O, constants, cache behaviour
and allocation decide. See `java-memory-model.md`.

## 2. Best, average, worst case are a different axis

A very common confusion: "O means worst case". It does not.

- **Case** chooses *which input* of size n you look at: the best one, a random one, or the worst one.
- **Notation** chooses *how you bound* the cost for that input: from above (O), below (Ω), or both (Θ).

So "quick sort is Θ(n²) in the worst case and Θ(n log n) in the average case" is a precise sentence.
"Insertion sort is O(n²)" is true but loose: its best case (already sorted) is Θ(n).

Three more kinds of guarantee:

| Guarantee | Meaning | Example |
|---|---|---|
| Worst case | holds for every input, every time | AVL search Θ(log n) |
| Amortized | holds for the *average over a sequence* of operations, even the worst sequence | dynamic array append O(1) amortized |
| Expected | holds *on average over the algorithm's random choices* (or a random input model) | hash table lookup O(1) expected; randomized quick sort O(n log n) expected |

Amortized is a guarantee about sequences; it never relies on luck. Expected relies on randomness and can be broken
by an attacker who controls the input when the randomness is not secret (see hash flooding in
`../security/03-data-structure-attacks.md`).

## 3. The growth ladder

$1 < \log^* n < \log\log n < \log n < \sqrt{n} < n < n\log n < n^2 < n^3 < 2^n < n! < n^n$

Rough budget: a modern JVM does about 10⁸–10⁹ simple operations per second. For a 1-second limit:

| Complexity | Largest n that fits (rough) |
|---|---|
| O(log n), O(1) | anything |
| O(n) | 10⁸ |
| O(n log n) | 10⁷ |
| O(n²) | 10⁴ |
| O(n³) | 500 |
| O(2ⁿ) | 25 |
| O(n!) | 11 |

## 4. How to compute the complexity of code

Rules that cover almost all loop code:

1. **Sequence adds:** O(f) then O(g) costs O(f + g) = O(max(f, g)).
2. **Nesting multiplies** when the inner loop's count does not depend on the outer variable.
3. **When it does depend, write the sum** and evaluate it (see `math-toolkit.md`).
4. **A variable that is multiplied or divided by a constant each step** gives a logarithmic count.
5. **Recursion gives a recurrence.** Solve it with the Master Theorem or a recursion tree.
6. **Library calls are not free.** `list.remove(0)` on an `ArrayList` is O(n); `String +=` in a loop is O(n²) overall;
   `contains` on a `List` is O(n).

Worked examples:

| Code shape | Count | Complexity |
|---|---|---|
| `for (i=0; i<n; i++) for (j=0; j<n; j++)` | n·n | Θ(n²) |
| `for (i=0; i<n; i++) for (j=0; j<i; j++)` | 0+1+…+(n−1) = n(n−1)/2 | Θ(n²) |
| `for (i=1; i<n; i*=2)` | ⌊log₂ n⌋ + 1 | Θ(log n) |
| `for (i=n; i>0; i/=2) for (j=0; j<i; j++)` | n + n/2 + n/4 + … < 2n | Θ(n) |
| `for (i=1; i<=n; i++) for (j=i; j<=n; j+=i)` | n(1 + 1/2 + … + 1/n) = n·Hₙ | Θ(n log n) |
| `for (i=0; i*i<n; i++)` | √n | Θ(√n) |
| `for (i=2; i<n; i=i*i)` | i takes values 2, 4, 16, 256 … | Θ(log log n) |
| binary search | T(n) = T(n/2) + 1 | Θ(log n) |
| merge sort | T(n) = 2T(n/2) + n | Θ(n log n) |
| naive Fibonacci `f(n-1)+f(n-2)` | T(n) = T(n−1) + T(n−2) + 1 | Θ(φⁿ), φ ≈ 1.618 |

**Several inputs, several variables.** Graph algorithms are O(V + E), not O(n). A grid is O(rows · cols).
Do not collapse different sizes into one n; you lose information.

**Pseudo-polynomial.** The 0/1 knapsack DP is O(n·W). W is a *value*, not a size: its input length is log W bits,
so the algorithm is exponential in the input length. Say "pseudo-polynomial" when this applies.

## 5. Space complexity

- **Auxiliary space** is extra memory beyond the input. Merge sort needs Θ(n) auxiliary; heap sort Θ(1).
- **Recursion uses the call stack.** Recursive DFS on a path-shaped graph or a degenerate BST uses Θ(n) stack and can
  throw `StackOverflowError` (default thread stacks are typically 512 KB–1 MB; adjustable with `-Xss`).
  This is both a correctness and a security issue (CWE-674).
- **Count words, not objects.** In Java an `Integer` costs 16 bytes, an `int` 4 (see `java-memory-model.md`).

## 6. Amortized analysis — three methods, one example

Example: a dynamic array that doubles its capacity when full. One `append` that triggers a resize copies k elements,
which is Θ(k) for that single call. Over n appends:

**Aggregate method.** Copies happen at sizes 1, 2, 4, …, up to n. Total copy work
$\sum_{i=0}^{\lfloor\log_2 n\rfloor} 2^i < 2n$. Plus n writes. Total < 3n ⇒ amortized cost per append < 3 = O(1).

**Accounting method.** Charge 3 coins per append: 1 pays for the write, 2 are stored on the new element.
When the array of size k doubles, the k/2 elements added since the last resize hold k coins — exactly enough
to pay for copying all k elements. The bank never goes negative ⇒ 3 coins = O(1) amortized.

**Potential method.** Define $\Phi = 2\cdot size - capacity$ (≥ 0 after the first resize). Amortized cost =
actual cost + ΔΦ. A normal append: 1 + 2 = 3. A resizing append at size = capacity = k: actual k + 1,
ΔΦ = (2(k+1) − 2k) − (2k − k) = 2 − k, total 3. Every append costs exactly 3 amortized.

**Growth factor choice.** Any factor > 1 gives O(1) amortized. Doubling wastes up to 50 % memory; `java.util.ArrayList`
grows by 1.5×, trading slightly more copying for less waste.
**Shrinking:** shrink to half when the array is one quarter full, not one half. Shrinking at one half lets an
alternating push/pop at the boundary trigger a resize on every call — Θ(n) per operation ("thrashing").

## 7. Lower bounds you should know

- **Comparison sorting is Ω(n log n).** A comparison sort is a binary decision tree with at least n! leaves, so its
  height is at least $\log_2(n!) = n\log_2 n - n\log_2 e + O(\log n) \approx n\log_2 n - 1.44n$.
  Counting sort and radix sort escape the bound because they do not compare; they use the key's digits.
- **Searching a sorted array by comparisons is Ω(log n)** for the same decision-tree reason.
- **Finding the maximum needs n − 1 comparisons**: every non-maximum element must lose at least once.
- **Any algorithm that must read its whole input is Ω(n).**

## 8. Mistakes to catch in reviews

1. Calling something O(1) that hides a loop (`list.contains`, `String.indexOf`, `List.remove(0)`, regex matching).
2. Forgetting the cost of building the input (sorting first costs n log n).
3. Treating expected O(1) hashing as a worst-case guarantee in code exposed to attackers.
4. Ignoring recursion stack space.
5. Saying "O(n) for a graph" without saying whether n is V, E or V + E.
6. Comparing two O(n log n) algorithms by Big O alone; measure instead (`../algorithms/sorting.md`, JMH).
7. Writing `O(2n)` or `O(n + 5)`; simplify to O(n).
8. Mixing up log bases as if they mattered inside O: $\log_a n = \log_b n / \log_b a$, a constant factor.
