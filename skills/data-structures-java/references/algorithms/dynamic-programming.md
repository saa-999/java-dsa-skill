# Dynamic programming

Code: `code/src/main/java/dsa/algo/DynamicProgramming.java`, tests in `code/src/test/java/dsa/algo/DynamicProgrammingTests.java`.
Sources: CLRS (4th ed.) ch. 14 (rod cutting, matrix chain, LCS, elements of DP) and §15.2 (0/1 vs fractional knapsack);
Sedgewick & Wayne, *Algorithms* (4th ed.); Bellman, *Dynamic Programming* (1957); Levenshtein (1966) for edit distance;
Kadane's algorithm as told in Bentley, *Programming Pearls* ch. 8.

## 1. What it is

Dynamic programming (DP) solves a problem by solving smaller versions of it **once each**, storing the answers in a
table, and building the big answer from the stored ones. It applies when two things are true:

1. **Optimal substructure**: the best answer is made of best answers to smaller problems.
   (The shortest path A→C through B contains the shortest path A→B.)
2. **Overlapping subproblems**: plain recursion would solve the same smaller problem many times.

If only (1) holds and the subproblems do not overlap, it is plain divide and conquer (merge sort). If a single local
choice is always safe, a greedy algorithm is enough and DP is overkill.

## 2. The four steps (use them every time)

| Step | Question to answer | Example: fewest coins |
|---|---|---|
| 1. State | What does one table cell mean, in words? | best[a] = fewest coins that make amount a |
| 2. Recurrence | How is a cell built from smaller cells? | best[a] = 1 + min over coins c ≤ a of best[a − c] |
| 3. Base and order | Which cells are known directly? In what order are the rest filled so inputs are ready? | best[0] = 0; a = 1, 2, …, amount |
| 4. Answer | Which cell is the answer? Do we need to walk back to rebuild the solution? | best[amount], −1 if unreachable |

If you cannot say step 1 in one plain sentence, the recurrence will be wrong. Write the sentence first.

## 3. Top-down vs bottom-up ("memory layout")

| | Top-down (memoization) | Bottom-up (tabulation) |
|---|---|---|
| How | the natural recursion + a cache checked before computing | loops fill the table in a fixed order |
| Computes | only the states actually reached | every state, reached or not |
| Memory | table + recursion stack (depth can be large) | table only; often shrinks to one or two rows |
| Risk | `StackOverflowError` on deep recursion (default thread stacks are small) | getting the loop order wrong |
| Example | `fibMemo` | `fibBottomUp`, everything else in the file |

**Shrinking the table.** If row i reads only row i − 1, keep two rows (or one) instead of the full table:
`lcsLength` and `editDistance` use O(min(m, n)) memory, `knapsack` uses one row. The price: you lose the history
needed to rebuild the actual solution, which is why `lcs` and `knapsackItems` keep the full table.

## 4. Operations table (what is in the code)

| Method | Shape | States | Work per state | Time | Memory |
|---|---|---|---|---|---|
| `fibNaive` | plain recursion | — | — | Θ(φⁿ), φ ≈ 1.618 | O(n) stack |
| `fibMemo` / `fibBottomUp` | 1D | n + 1 | O(1) | O(n) | O(n) / O(1) |
| `minCoins`, `countCoinCombinations`, `countCoinSequences` | 1D over an amount | A + 1 | O(k) coins | O(A·k) | O(A) |
| `knapsack` | prefix × capacity, one row kept | n·(W + 1) | O(1) | O(n·W) | O(W) |
| `knapsackItems` | same, full table | n·(W + 1) | O(1) | O(n·W) | O(n·W) |
| `lcsLength` / `lcs` | prefix × prefix | (m + 1)(n + 1) | O(1) | O(m·n) | O(min(m,n)) / O(m·n) |
| `editDistance` | prefix × prefix | (m + 1)(n + 1) | O(1) | O(m·n) | O(min(m,n)) |
| `lisLengthQuadratic` | 1D, look at all earlier cells | n | O(n) | O(n²) | O(n) |
| `longestIncreasingSubsequence` | 1D + binary search | n | O(log n) | O(n log n) | O(n) |
| `matrixChainCost` | intervals [i, j] | ≈ n²/2 | O(n) split points | O(n³) | O(n²) |
| `maxSubarraySum` (Kadane) | 1D, one cell kept | n | O(1) | O(n) | O(1) |

## 5. The math

**The one formula.** Time = (number of states) × (work per state). Every row of the table above is that product.
Memory = number of states you keep at the same time.

**Why naive Fibonacci is exponential.** T(n) = T(n − 1) + T(n − 2) + O(1). T grows like the Fibonacci numbers
themselves, so T(n) = Θ(φⁿ). For n = 40 that is about 3 × 10⁸ calls; with a memo it is 41 cells.

**Why knapsack is not "polynomial".** O(n·W) looks polynomial, but W is a *number*, written in log₂ W bits. Doubling
the number of bits squares W, so the time is exponential in the input size. This is called **pseudo-polynomial**.
0/1 knapsack is NP-hard; the DP is fast only while W stays small. That is also why the code caps the table size.

**Why the LIS binary search is valid.** Let tail[k] be the smallest last value of any increasing subsequence of
length k + 1 seen so far. Claim: tail is strictly increasing. Proof sketch: a subsequence of length k + 2 ending in
value x contains a subsequence of length k + 1 ending in a value < x, so tail[k] < tail[k + 1]. A sorted array allows
binary search, so each element costs O(log n), and n elements cost O(n log n).

**Why matrix chain order matters.** For shapes 10×100, 100×5, 5×50: (AB)C costs 10·100·5 + 10·5·50 = 7,500
multiplications; A(BC) costs 100·5·50 + 10·100·50 = 75,000. Same result, ten times the work. The number of ways to
place the brackets grows like the Catalan numbers (about 4ⁿ / n^1.5), so trying them all is hopeless; the DP is O(n³).

## 6. Strengths and weaknesses

Strengths
- Turns exponential search into polynomial (or pseudo-polynomial) time whenever subproblems overlap.
- The four steps are mechanical: once the state is right, the code follows.
- Correctness proofs are just induction over the fill order.

Weaknesses and when *not* to use it
- Memory: 2D tables grow fast (10,000 × 10,000 ints ≈ 400 MB). Shrink to rows when you only need the value.
- If a greedy choice is provably safe (activity selection, Huffman, fractional knapsack), greedy is simpler and faster.
- If the state needs a subset of n items, there are 2ⁿ states: still exponential (fine for n ≤ ~20, not beyond).
- Pseudo-polynomial algorithms die when the numbers are large (capacity 10⁹).

## 7. Bugs and traps

1. **Wrong loop direction in 0/1 knapsack.** With one row, capacity must go *downward*. Upward reads a cell that already
   contains the current item, so the item can be taken twice: you silently solved the unbounded knapsack.
   `DynamicProgrammingTests.knapsack` has a test that catches this.
2. **Swapped loops in coin counting.** Coins outer → combinations (1+2 = 2+1). Amount outer → ordered sequences.
   Same code, loops swapped, different question. Decide which one the problem asks for *before* writing loops.
3. **Duplicate coin values** make the combination count wrong (the same multiset is counted twice). The code rejects them.
4. **Bad "not computed" marker.** Using 0 as "empty" in a memo fails when 0 is a real answer. Use −1, `null`, or a
   separate boolean array.
5. **Overflow.** Counting problems grow exponentially: coin sequences of 1s and 2s are Fibonacci numbers and overflow a
   `long` at amount 92. Use `Math.addExact` / `Math.multiplyExact` (or `BigInteger`) so overflow throws instead of
   returning a negative count. Also: `INF + 1` overflows if "infinity" is `Integer.MAX_VALUE`; check before adding.
6. **Off-by-one between prefix length and index.** In string DPs, cell [i][j] means "first i chars", so the char
   compared is `charAt(i - 1)`. Mixing the two is the most common bug.
7. **Deep recursion.** Top-down DP on a long chain (n = 100,000) overflows the stack. Prefer bottom-up for large n.
8. **Unicode.** `charAt` compares UTF-16 units, so an emoji is two "chars" and edit distance counts it as two edits.
   Use code points (`String.codePoints()`) when that matters.
9. **Greedy instead of DP.** "Always take the biggest coin" is wrong for coins {1, 3, 4} and amount 6 (greedy 3 coins,
   best 2). Test greedy ideas against a brute force before trusting them.

## 8. Security

A DP table is sized by the input. If a user controls the capacity, the amount or the string lengths, they control your
memory: `capacity = 2_000_000_000` would try to allocate gigabytes. The code caps every table at
`MAX_TABLE_CELLS` and fails fast with `IllegalArgumentException` (this is weakness S03-09, "allocation sized by
untrusted input", in `../security/03-data-structure-attacks.md`). Counts and costs use exact arithmetic so a huge input cannot produce a
wrong-but-plausible answer.

## 9. How the code is tested

There is no JDK class to compare DP answers against, so each method is compared against **brute force**: an
exhaustive search that is obviously correct and only fast on tiny inputs (all subsets for knapsack and LIS, plain
recursion for LCS, edit distance and matrix chain). Hundreds of random small cases per method, plus known textbook
answers, empty / one / two element cases, duplicates, overflow, and the table-size limit.

## 10. Check questions

1. In one sentence, what does cell `best[i][w]` mean in the knapsack table? What two choices build it?
2. Why must the one-row knapsack loop over capacity downward? What problem do you solve if you go upward?
3. Coin counting with coins {1, 2} and amount 4: how many combinations, how many sequences? Which loop order gives which?
4. LCS needs O(m·n) memory to return the string but only O(min(m, n)) for the length. Why the difference?
5. Is O(n·W) polynomial? Explain with the number of bits in W.
6. For a new problem, how do you decide between greedy, divide and conquer, and DP?

## 11. Critique questions (for reviewing DP code)

1. Is the state written down in words, and does the recurrence match it?
2. Are base cases right, including empty inputs and amount/capacity 0?
3. Does the fill order guarantee every cell's inputs are ready?
4. With a shrunk table, is the loop direction correct?
5. Can any sum or product overflow? Is "infinity" ever incremented?
6. Is the table size bounded when the sizes come from untrusted input?
7. Was the result checked against brute force on small random inputs?
