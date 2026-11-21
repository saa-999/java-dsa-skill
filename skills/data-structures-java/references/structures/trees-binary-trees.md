# Trees and binary trees

Code: `code/src/main/java/dsa/tree/BinaryTreeTraversals.java`.
Sources: CLRS ch. 10 (representing rooted trees), ch. 12; Knuth TAOCP vol. 1 §2.3; Goodrich et al. ch. 8; Morris, "Traversing binary
trees simply and cheaply", IPL 1979.

## 1. Vocabulary

A **tree** is a connected graph with no cycles; a **rooted tree** picks one node as the root, so every other node has
exactly one parent. **Depth** of a node = edges from the root. **Height** of a tree = maximum depth (this skill counts
edges: a single node has height 0, the empty tree −1). A **leaf** has no children. A **subtree** is a node plus all its descendants.

General trees (any number of children) model hierarchies: file systems, the DOM, organisation charts, parse trees.
Store children as a list, or with the left-child/right-sibling trick (turns any tree into a binary tree).

## 2. Binary tree shapes

| Shape | Definition | Why it matters |
|---|---|---|
| Full (proper) | every node has 0 or 2 children | leaves = internal nodes + 1 (expression trees, Huffman trees) |
| Complete | all levels full except the last, filled left to right | fits in an array with no gaps — heaps |
| Perfect | all internal nodes have 2 children and all leaves share one depth | 2^(h+1) − 1 nodes |
| Balanced (height-balanced) | at every node subtree heights differ by ≤ 1 | height O(log n) — AVL trees |
| Degenerate | every node has one child | a linked list in disguise, height n − 1 |

Key numbers: a binary tree with n nodes has height between ⌈log₂(n+1)⌉ − 1 and n − 1. A complete tree has height
⌊log₂ n⌋. The number of distinct binary tree shapes with n nodes is the Catalan number Cₙ (`../foundations/math-toolkit.md` §5).

## 3. Representations

1. **Linked nodes** (`Node { value, left, right }`) — general, any shape.
2. **Array (implicit)** — only for complete trees: children of i at 2i+1 and 2i+2, parent at ⌊(i−1)/2⌋. No pointers,
   perfect locality. A sparse shape in an array wastes up to 2^h slots — never store unbalanced trees this way.
3. **Parent pointers** added to nodes when you need to walk up (successor without a stack, deletion in some trees),
   at the cost of one more reference per node and more invariants to keep.

## 4. Traversals (all O(n) time)

| Order | Visit | Typical use |
|---|---|---|
| Preorder | node, left, right | copy/serialize a tree, print a folder listing |
| Inorder | left, node, right | BST → sorted keys |
| Postorder | left, right, node | free a tree, evaluate expressions, compute folder sizes (children first) |
| Level order | depth by depth with a queue | shortest path in edges, print by levels, "right side view" |

Space: recursive and stack-based versions use O(h); level order uses O(maximum width), up to n/2 for a complete tree;
Morris inorder uses O(1) by threading predecessor pointers temporarily.

**Recursion vs iteration — an engineering decision, not taste.** Recursion is clear and fine when the height is
bounded (balanced trees: ~1.44 log₂ n). For arbitrary trees, recursion depth = height, which can be n: a 200,000-node chain
throws `StackOverflowError` (shown in `TreeTests.traversals`; CWE-674). `BinaryTreeTraversals` provides both versions and
the iterative ones are the default for unknown shapes.

Iterative recipes:
- Preorder: stack; push right, then left.
- Inorder: go left pushing nodes; pop, visit, go to the right child.
- Postorder: produce node-right-left with a stack, then reverse (or one stack with a "last visited" pointer).
- Level order: queue; record `queue.size()` at the start of each level to group by depth.

## 5. Common tree computations

| Task | Pattern | Cost |
|---|---|---|
| Height | postorder: 1 + max(h(left), h(right)) | O(n) |
| Balanced check | postorder returning height or a "not balanced" signal (`isHeightBalanced`) | O(n), one pass — calling height() at every node is O(n²) |
| Count / sum | any traversal | O(n) |
| Mirror / invert | swap children in any traversal | O(n) |
| Lowest common ancestor (BST) | walk down while both keys are on the same side | O(h) |
| Lowest common ancestor (general) | postorder: return the node where the two searches meet | O(n) |
| Serialize / deserialize | preorder with null markers | O(n) |
| Rebuild from preorder + inorder | root = first of preorder; split inorder at the root | O(n) with a value→index map |
| Diameter | at each node, h(left) + h(right) + 2 | O(n) |

## 6. Strengths and weaknesses of trees in general

Strengths: natural model for hierarchies; with ordering (BST) or shape rules (heap) they give O(log n) operations;
traversals are uniform and composable.
Weaknesses: pointer-heavy (memory, cache misses); unbalanced trees degrade to lists; recursion depth risks; more invariants
to maintain than arrays.

## 7. Design patterns that fit trees (GoF)

- **Composite** (p. 163): treat a leaf and a subtree through one interface (file and folder, expression and number).
- **Iterator** (p. 257): expose a traversal without exposing nodes — external (the caller pulls `next()`) or internal (pass a lambda).
- **Visitor** (p. 331): add new operations over a fixed set of node types without editing them (pretty-print, evaluate, type-check).
Examples in `../design/gof/patterns-in-data-structures.md` and `code/src/main/java/dsa/patterns/`.

## 8. Critique questions

1. What is the maximum height this code may see? Is recursion safe for it?
2. Are height conventions (edges vs nodes, empty = −1 or 0) consistent?
3. Is any "helper" recomputing subtree data at every node (hidden O(n²))?
4. Does a traversal expose internal nodes to callers (representation exposure)?
5. Is a BST check comparing only parent/child (wrong) instead of passing down min/max bounds (right)?
