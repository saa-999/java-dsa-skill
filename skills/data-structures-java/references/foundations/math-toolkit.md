# Math toolkit for data structures

Sources: CLRS ch. 4 (recurrences), Appendix A (sums), ch. 11 (hashing), ch. 13 (red-black trees), ch. 18 (B-trees),
ch. 19 (disjoint sets); Knuth TAOCP vol. 3 §6.4 (hashing analysis); Bloom (1970); Adelson-Velsky & Landis (1962).
Every formula below that a test can check is checked numerically in `code/src/test/java/dsa/tests/MathFormulaTests.java`.

## 1. Logarithms

- $\log_b(xy) = \log_b x + \log_b y$, $\log_b(x^k) = k\log_b x$, $\log_a n = \dfrac{\log_b n}{\log_b a}$.
- Inside Big O the base does not matter (it is a constant factor), so we write $\log n$.
  Outside Big O it matters: a balanced binary tree of 10⁶ keys has height ≈ $\log_2 10^6 \approx 20$; a B-tree with
  branching 1000 has height ≈ $\log_{1000} 10^6 = 2$. That difference is why databases use B-trees.
- $\log_2 n$ answers "how many times can I halve n before reaching 1?" — the reason halving loops are logarithmic.
- Stirling: $\ln n! = n\ln n - n + O(\log n)$, so $\log n! = \Theta(n\log n)$.
- Iterated logarithm $\log^* n$: how many times you apply log until the result ≤ 1. For any real n, $\log^* n \le 5$.

## 2. Sums that appear again and again

| Sum | Closed form | Where it appears |
|---|---|---|
| $\sum_{i=1}^{n} i$ | $\dfrac{n(n+1)}{2}$ | nested loop `j < i`, insertion/selection/bubble sort |
| $\sum_{i=1}^{n} i^2$ | $\dfrac{n(n+1)(2n+1)}{6}$ | triple nested triangular loops |
| $\sum_{i=0}^{k} r^i$ (r ≠ 1) | $\dfrac{r^{k+1}-1}{r-1}$ | dynamic array copies, perfect tree node counts |
| $\sum_{i=0}^{k} 2^i$ | $2^{k+1}-1$ | nodes in a perfect binary tree of height k |
| $\sum_{i=0}^{\infty} r^i$ (0 < r < 1) | $\dfrac{1}{1-r}$ | geometric decrease: `n + n/2 + n/4 …` < 2n |
| $\sum_{i=0}^{\infty} \dfrac{i}{2^i}$ | 2 | bottom-up heap construction is O(n) |
| $H_n = \sum_{i=1}^{n} \dfrac{1}{i}$ | $\ln n + \gamma + O(1/n)$, γ ≈ 0.5772 | quick sort average, coupon collector, `j += i` loops |

**Why heap construction is O(n):** a heap of height h has at most $\lceil n/2^{k+1}\rceil$ nodes at height k, and
sifting one down costs O(k). Total $\sum_{k=0}^{h} \dfrac{n}{2^{k+1}}\,O(k) = O\!\left(n \sum_k \dfrac{k}{2^k}\right) = O(2n) = O(n)$.

## 3. Recurrences

### Master Theorem (CLRS form)
For $T(n) = a\,T(n/b) + f(n)$ with a ≥ 1, b > 1, compare f(n) with $n^{\log_b a}$ (the cost of the leaves):

1. If $f(n) = O(n^{\log_b a - \varepsilon})$ for some ε > 0 → leaves dominate → $T(n) = \Theta(n^{\log_b a})$.
2. If $f(n) = \Theta(n^{\log_b a}\log^k n)$ with k ≥ 0 → every level costs the same → $T(n) = \Theta(n^{\log_b a}\log^{k+1} n)$.
3. If $f(n) = \Omega(n^{\log_b a + \varepsilon})$ and $a f(n/b) \le c f(n)$ for some c < 1 (regularity) → root dominates → $T(n) = \Theta(f(n))$.

| Algorithm | Recurrence | Case | Result |
|---|---|---|---|
| Binary search | T(n) = T(n/2) + 1 | 2 (k=0) | Θ(log n) |
| Merge sort | T(n) = 2T(n/2) + n | 2 (k=0) | Θ(n log n) |
| Tree traversal (balanced) | T(n) = 2T(n/2) + 1 | 1 | Θ(n) |
| Karatsuba multiplication | T(n) = 3T(n/2) + n | 1 | Θ(n^1.585) |
| Strassen | T(n) = 7T(n/2) + n² | 1 | Θ(n^2.807) |
| Quick select (good pivot) | T(n) = T(n/2) + n | 3 | Θ(n) |

Recurrences the Master Theorem cannot solve directly:

| Recurrence | Method | Result |
|---|---|---|
| T(n) = T(n−1) + 1 (linear recursion) | unroll | Θ(n) |
| T(n) = T(n−1) + n (quick sort worst case) | unroll: n + (n−1) + … | Θ(n²) |
| T(n) = 2T(n−1) + 1 (Towers of Hanoi) | unroll | $2^n - 1$ |
| T(n) = T(n/3) + T(2n/3) + n (unbalanced split) | recursion tree: each level ≤ n, depth $\log_{3/2} n$ | Θ(n log n) |
| T(n) = 2T(√n) + log n | substitute m = log n, S(m) = 2S(m/2) + m | Θ(log n · log log n) |

### Recursion tree method
Draw the tree of calls, write the cost of each level, sum the levels. Use it to *guess*, then confirm by induction.

### Substitution (induction) method
Guess the form, then prove it. Example: show merge sort T(n) ≤ c·n·log₂ n.
Assume it for n/2: T(n) ≤ 2·c(n/2)log₂(n/2) + n = c·n·log₂ n − c·n + n ≤ c·n·log₂ n when c ≥ 1. ∎

## 4. Proving code correct: loop invariants

A loop invariant is a statement true before each iteration. Prove three things (CLRS §2.1):

1. **Initialization:** true before the first iteration.
2. **Maintenance:** if true before an iteration, still true after it.
3. **Termination:** when the loop stops, the invariant plus the exit condition give the result you want.

Insertion sort invariant: "at the start of iteration i, `a[0..i-1]` holds the original first i elements, in sorted order".
Binary search invariant: "if the key is in the array, it is in `a[lo..hi]`". Write the invariant as a comment
above every non-trivial loop in this skill's code.

## 5. Tree formulas

| Fact | Formula |
|---|---|
| Nodes in a perfect binary tree of height h | $2^{h+1} - 1$ |
| Height of a complete binary tree with n nodes | $\lfloor \log_2 n \rfloor$ |
| Minimum height of any binary tree with n nodes | $\lceil \log_2(n+1) \rceil - 1$ |
| Full binary tree (0 or 2 children) | leaves = internal nodes + 1 |
| Number of distinct BST shapes with n keys (Catalan) | $C_n = \dfrac{1}{n+1}\dbinom{2n}{n}$: 1, 1, 2, 5, 14, 42 … |
| Array heap, 0-based | parent(i) = ⌊(i−1)/2⌋, left = 2i+1, right = 2i+2 |
| Array heap, 1-based | parent(i) = ⌊i/2⌋, left = 2i, right = 2i+1 |
| Random BST average node depth | ≈ $2\ln n \approx 1.39\log_2 n$ |
| AVL: min nodes for height h | N(h) = N(h−1) + N(h−2) + 1, N(0)=1, N(1)=2 — a Fibonacci recurrence |
| AVL height bound | $h < 1.4405\log_2(n+2) - 0.3277$ |
| Red-Black height bound | $h \le 2\log_2(n+1)$ |
| B-tree (min degree t) height bound | $h \le \log_t\!\dfrac{n+1}{2}$ |

**Why AVL height is logarithmic:** N(h) grows like Fibonacci numbers, $N(h) \approx \varphi^{h}$ with φ = (1+√5)/2.
Inverting gives $h \approx \log_\varphi n = 1.44\log_2 n$.
**Why Red-Black height ≤ 2 log₂(n+1):** every root-to-leaf path has the same number b of black nodes, so the
subtree has at least $2^b - 1$ nodes; no red node has a red child, so at least half the nodes on any path are black,
b ≥ h/2, hence $n \ge 2^{h/2} - 1$.

## 6. Hashing and probability

Load factor $\alpha = n/m$ (n keys, m slots). Assumes simple uniform hashing (each key equally likely in every slot,
independently) — real code approximates this with a good hash function plus mixing.

| Quantity | Formula |
|---|---|
| Separate chaining, expected search (hit or miss) | $\Theta(1 + \alpha)$ |
| Uniform open addressing, miss | $\le \dfrac{1}{1-\alpha}$ probes |
| Uniform open addressing, hit | $\le \dfrac{1}{\alpha}\ln\dfrac{1}{1-\alpha}$ probes |
| Linear probing, miss (Knuth) | $\approx \tfrac12\left(1 + \dfrac{1}{(1-\alpha)^2}\right)$ |
| Linear probing, hit (Knuth) | $\approx \tfrac12\left(1 + \dfrac{1}{1-\alpha}\right)$ |
| Longest chain, n keys in n slots | $\Theta\!\left(\dfrac{\log n}{\log\log n}\right)$ with high probability |
| Birthday bound: P(at least one collision) | $\approx 1 - e^{-n^2/(2m)}$ ; 50 % at n ≈ $1.18\sqrt{m}$ |

Plug in: at α = 0.5 linear probing needs ≈ 2.5 probes on a miss; at α = 0.9 it needs ≈ 50.5. That is why
linear-probing tables resize at about half full while chaining tables (like `java.util.HashMap`, 0.75) can go higher.

**Bloom filter** with m bits, k hash functions, n inserted items:
- False-positive rate $p \approx \left(1 - e^{-kn/m}\right)^k$
- Best k: $k = \dfrac{m}{n}\ln 2$
- Bits needed for target p: $m = -\dfrac{n\ln p}{(\ln 2)^2} \approx 9.59\,n$ bits for p = 1 %.

**Skip list** with promotion probability p = 1/2: expected levels $\log_2 n$, expected search cost $O(\log n)$,
expected space 2n pointers.

## 7. Graph formulas

- Simple undirected graph: $|E| \le \dfrac{V(V-1)}{2}$; directed: $|E| \le V(V-1)$.
- Handshake lemma: $\sum_v \deg(v) = 2|E|$ — so the number of odd-degree vertices is even.
- A tree on V vertices has exactly V − 1 edges and one path between any two vertices.
- Dense vs sparse: E = Θ(V²) is dense (matrix fine); E = O(V) is sparse (lists win).

## 8. Disjoint sets
With union by rank and path compression, m operations on n elements cost $O(m\,\alpha(n))$ where α is the inverse
Ackermann function; α(n) ≤ 4 for every n that fits in this universe (Tarjan 1975).

## 9. Bit tricks used in the code

| Trick | Expression | Used in |
|---|---|---|
| Lowest set bit | `i & -i` | Fenwick tree |
| Power of two test (x > 0) | `(x & (x - 1)) == 0` | hash table capacity |
| Index from hash when m is a power of two | `h & (m - 1)` (never negative) | hash tables |
| Overflow-safe midpoint | `lo + (hi - lo) / 2` or `(lo + hi) >>> 1` | binary search |
| Ceiling division (a ≥ 0, b > 0) | `(a + b - 1) / b` (watch overflow) or `Math.ceilDiv` (Java 18+) | paging, buckets |
| Spread high bits into low bits | `h ^ (h >>> 16)` | `java.util.HashMap.hash()` |
