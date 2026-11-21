# Arrays (static, dynamic, multi-dimensional, sparse, circular) and strings

Code: `code/src/main/java/dsa/linear/DynamicArray.java`, `ArrayPatterns.java`, `CircularDeque.java` (ring buffer).
Sources: CLRS ch. 10, §16.4 (dynamic tables); Sedgewick & Wayne §1.3; Bloch *Effective Java* items 7, 28; JDK `ArrayList`, `ArraysSupport`.

## 1. What an array is

A fixed number of slots of the same type, stored **contiguously**. The address of slot i is
`base + i × slotSize`, one multiplication and one addition, so access by index is O(1) no matter how large the array is.
That single property explains every strength and weakness below.

In Java: arrays are objects with a `length` field, every access is bounds-checked (`ArrayIndexOutOfBoundsException`
instead of silent memory corruption as in C), and new arrays are zero-filled (`0`, `false`, `null`).

## 2. Operations

| Operation | Static array | Dynamic array (`ArrayList`, `DynamicArray`) |
|---|---|---|
| get / set by index | O(1) | O(1) |
| append at end | impossible (fixed size) | O(1) amortized, O(n) when it resizes |
| insert / delete at i | O(n − i) shift | O(n − i) shift |
| search unsorted | O(n) | O(n) |
| search sorted | O(log n) binary search | O(log n) |
| space | exactly n | between n and 4n slots (doubling + quarter shrink) |

Why append is O(1) amortized and why the array shrinks at ¼, not ½: `../foundations/complexity-big-o.md` §6.

## 3. Strengths

1. O(1) random access.
2. Best possible cache behaviour: sequential scans are the fastest thing a CPU does (`../foundations/java-memory-model.md` §2).
3. Smallest memory per element (no per-element pointers; `int[]` has no boxing either).
4. Simple and predictable; `System.arraycopy` / `Arrays.copyOf` are intrinsics.

## 4. Weaknesses — "the problems of arrays"

| Problem | Why it happens | Remedy |
|---|---|---|
| Fixed size | memory is reserved up front | dynamic array with geometric growth |
| Costly middle insert/delete | everything after i must move | linked list, gap buffer, or a tree if order matters |
| Resize spikes | one append copies everything | pre-size (`new ArrayList<>(n)`), or a linked/chunked structure when latency matters |
| Wasted capacity | up to half the slots may be empty after doubling | `trimToSize()`, growth factor 1.5 |
| Index out of bounds | off-by-one, negative index from `%`, unchecked user index | `Objects.checkIndex`, `Math.floorMod`, validate input (CWE-129) |
| Integer overflow in sizes | `capacity * 2`, `size + 1`, `rows * cols` exceed 2³¹−1 | `long` arithmetic, `Math.multiplyExact`, clamp to `MAX_VALUE − 8` (CWE-190) |
| Loitering references | removed slots still point to objects | set the slot to `null` (Effective Java item 7) |
| Exposing internals | returning the internal array lets callers change it | return a copy or an unmodifiable view (CWE-495, CERT OBJ05-J) |
| `array.equals` compares identity | arrays do not override `equals` | `Arrays.equals`, `Arrays.deepEquals` (CERT EXP02-J) |
| Covariance | `Object[] a = new String[1]; a[0] = 1;` compiles, then throws `ArrayStoreException` | prefer `List<E>` (Effective Java item 28) |
| No generic arrays | `new E[n]` is illegal (type erasure) | `(E[]) new Object[n]` kept private, as in `DynamicArray` |
| Jagged 2D arrays | `int[][]` is an array of row arrays; rows may differ in length or be null | validate shape (`ArrayPatterns.rotateClockwise`) |
| Shallow copy | `clone()` copies references, not the objects | deep copy when elements are mutable |

## 5. Variants

- **Dynamic array:** `DynamicArray.java` — doubling via `grownCapacity` (overflow-safe), shrink at ¼, fail-fast iterator via `modCount`.
- **2D arrays:** row-major in Java (each row is its own array). Iterate `for r … for c …` (row by row) for cache friendliness;
  column-first loops on a large matrix can be several times slower. A dense matrix can be flattened into one array: `a[r * cols + c]`.
- **Sparse arrays/matrices:** when most entries are zero, store only the non-zeros: a `HashMap<Long, Double>` keyed by
  `r * cols + c`, coordinate lists, or CSR (compressed sparse row: values, column indices, row pointers). Space O(nnz).
- **Circular buffer (ring buffer):** head index + size, indices wrap with `& (capacity − 1)`. O(1) at both ends, no shifting.
  The basis of `ArrayDeque`, bounded producer/consumer queues, audio and network buffers. See `CircularDeque.java`.
- **Bit arrays:** one bit per boolean (`java.util.BitSet`), 8× smaller than `boolean[]` (which uses a byte per element).
- **Strings:** an immutable array of chars (Latin-1 bytes or UTF-16 since Java 9). Concatenation creates a new array, so
  building strings in a loop needs `StringBuilder` (a dynamic char array). `char` is a UTF-16 unit, not a full character
  (CERT STR01-J).

## 6. Classic array techniques (all in `ArrayPatterns.java`)

| Technique | Recognise it when … | Method | Cost |
|---|---|---|---|
| Prefix sums | many range-sum queries on fixed data | `prefixSums`, `rangeSum` | O(n) build, O(1) query |
| Two pointers | sorted array, pair/triple with a target, or in-place compaction | `pairWithSum` | O(n) |
| Fixed sliding window | best sum/average over every window of size k | `maxWindowSum` | O(n) |
| Variable sliding window | longest/shortest subarray satisfying a condition | `longestUniqueSubstring` | O(n) |
| Kadane | maximum-sum contiguous subarray | `maxSubarraySum` | O(n) |
| Three-way partition | group by < = > a pivot, many duplicates | `partitionThreeWay` | O(n), O(1) space |
| Reversal trick | rotate in place | `rotateRightInPlace` | O(n), O(1) space |
| Merge | combine sorted sequences | `mergeSorted` | O(n + m) |
| Binary search | sorted data or a monotone condition | `../algorithms/searching.md` | O(log n) |

## 7. When to use / not use

Use an array (or `ArrayList`) by default for sequences: it is the right answer far more often than a linked list.
Do not use it when you need frequent inserts/deletes in the middle of a large sequence *at positions you already hold*,
stable element addresses, or O(1) worst-case appends with no resize spikes.

## 8. Critique questions for array code

1. Is every index validated, including indices derived from input, `%`, or subtraction?
2. Can any size computation overflow?
3. Are removed slots nulled?
4. Does any public method return or store the internal array?
5. Is a `List.remove(0)` / `add(0, x)` hiding O(n) inside a loop (O(n²) total)?
6. Is the array pre-sized when the final size is known?
