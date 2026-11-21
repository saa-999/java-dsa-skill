# Tries and radix trees

Code: `code/src/main/java/dsa/tree/Trie.java`.
Sources: Sedgewick & Wayne §5.2; Knuth TAOCP vol. 3 §6.3; Fredkin, "Trie memory", CACM 1960; Morrison, "PATRICIA", JACM 1968;
Leis et al., "The Adaptive Radix Tree", ICDE 2013.

## 1. Idea

A tree where each edge is one character and each word is a path from the root. Words with a common prefix share the
nodes of that prefix. A flag marks nodes where a word ends.

## 2. Operations (L = length of the string)

| Operation | Trie | Balanced BST of strings | Hash set of strings |
|---|---|---|---|
| insert / contains | O(L) child lookups | O(L log n) (each compare can read L chars) | O(L) to hash, O(1) expected |
| startsWith(prefix) | O(L) | O(L log n) | O(n·L) — no structure for prefixes |
| all words with a prefix | O(L + output) | O(L log n + output) | O(n·L) |
| sorted iteration | yes (with ordered children) | yes | no |
| longest common prefix, longest prefix match | natural | awkward | no |

Cost does not depend on n — only on the length of the string.

## 3. Child storage: the key design decision

| Choice | Lookup | Memory | Order |
|---|---|---|---|
| Array of σ references (σ = alphabet size, e.g. 26) | O(1) | σ references per node, mostly null | yes |
| `HashMap<Character, Node>` | O(1) expected | proportional to real children | no |
| `TreeMap<Character, Node>` (used in `Trie.java`) | O(log σ) | proportional to real children | yes — alphabetical autocomplete for free |
| Sorted small arrays / adaptive nodes (ART) | O(log σ) or O(1) | compact | yes |

A 26-way array trie of a large dictionary can use hundreds of MB, mostly null slots. Choose by alphabet size and density.

## 4. Variants

- **Radix / compressed trie (PATRICIA):** collapse every chain of single-child nodes into one edge labelled with a string.
  Node count drops from O(total characters) to O(number of words). Used in IP routing tables (longest-prefix match),
  the Linux kernel's routing code, and Ethereum's Merkle-Patricia trie.
- **Ternary search tree:** each node has one character and three links (less, equal, greater). Memory close to a BST,
  prefix operations of a trie.
- **Suffix trie / suffix tree:** a trie of all suffixes of a text; any substring query in O(pattern length).
  Suffix arrays are the practical, compact alternative (`specialized.md`).
- **Bitwise trie:** keys as bits (σ = 2); used for XOR-maximisation problems and integer sets.

## 5. Uses

Autocomplete and search suggestions, spell checkers, dictionary/word games, IP routing (longest prefix), URL routers
in web frameworks (path segments as edges), T9 input, counting words with a prefix (`countWithPrefix` uses a per-node
counter so the answer is O(L)).

## 6. Implementation notes for `Trie.java`

- Every method is iterative; `keysWithPrefix` uses an explicit stack and pushes children in reverse to emit alphabetical
  order. A recursive DFS would recurse once per character and could overflow on very long strings.
- `maxWordLength` rejects oversized input: one insert of a 10 MB string would otherwise create 10 million nodes (CWE-770).
- Deletion decrements `wordsBelow` along the path and cuts the first child whose count reaches zero — the rest of that
  path served only the deleted word.
- `char` is a UTF-16 code unit. For full Unicode correctness (emoji, some scripts), walk `codePoints()` instead (CERT STR01-J);
  for user-facing search also normalise text (CERT IDS01-J) so visually identical strings match.

## 7. Strengths and weaknesses

Strengths: prefix queries, ordered output, lookup independent of n, no hashing (no collisions to attack).
Weaknesses: memory-hungry (many small node objects), poor cache locality, slower than a hash set for plain membership.

## 8. Critique questions

1. Is a trie needed (prefix queries) or would a `HashSet` do?
2. Is child storage appropriate for the alphabet and density?
3. Is input length bounded and is the code iterative?
4. Is text normalised and are code points handled where users type the input?
