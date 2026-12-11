# Worked examples: 36 short problems, each designed before it is coded

Each example follows the short form of `../design/design-before-code.md` §5: the dominant operation, the candidates,
the choice, the invariant, then the code. Use them to illustrate an explanation, as practice, or as a starting point
when the user's problem looks similar. Code is Java 17; each snippet is self-contained apart from imports from
`java.util`.

Contents: arrays and strings (1–7) · hashing (8–12) · stacks and queues (13–18) · linked lists (19–21) ·
trees (22–26) · heaps (27–29) · graphs (30–33) · dynamic programming (34–36).

---

## Arrays and strings

### 1. Range sum queries on a fixed array
**Dominant op:** many `sum(i, j)` queries, no updates. **Candidates:** loop per query O(n); prefix sums O(1) per query
after O(n) setup; Fenwick tree O(log n) (only needed with updates). **Choice:** prefix sums. **Invariant:**
`pre[i] = a[0] + … + a[i-1]`, so `sum(i, j) = pre[j+1] - pre[i]`.
```java
final class PrefixSums {
    private final long[] pre;                       // long: sums of ints can overflow int
    PrefixSums(int[] a) {
        pre = new long[a.length + 1];
        for (int i = 0; i < a.length; i++) pre[i + 1] = pre[i] + a[i];
    }
    long sum(int i, int j) {                        // inclusive [i, j]
        Objects.checkFromToIndex(i, j + 1, pre.length - 1);
        return pre[j + 1] - pre[i];
    }
}
```

### 2. Longest substring without repeated characters
**Signal:** contiguous window + a property that breaks when the window grows (a duplicate) → sliding window.
**Candidates:** all substrings O(n³); window + set O(n); window + last-seen index O(n) with one pass of `right`.
**Invariant:** `s[left..right]` has no repeats.
```java
static int longestUnique(String s) {
    Map<Character, Integer> last = new HashMap<>();
    int best = 0, left = 0;
    for (int right = 0; right < s.length(); right++) {
        Integer seen = last.put(s.charAt(right), right);
        if (seen != null && seen >= left) left = seen + 1;   // jump past the earlier copy
        best = Math.max(best, right - left + 1);
    }
    return best;
}
```

### 3. Rotate an array by k in place
**Candidates:** k single shifts O(n·k); extra array O(n) space; three reversals O(n) time, O(1) space.
**Why reversals work:** reversing the whole array puts the last k elements first, but backwards; reversing each part
fixes the order.
```java
static void rotateRight(int[] a, int k) {
    int n = a.length;
    if (n == 0) return;
    k = Math.floorMod(k, n);                 // handles k > n and negative k
    reverse(a, 0, n - 1); reverse(a, 0, k - 1); reverse(a, k, n - 1);
}
static void reverse(int[] a, int i, int j) { while (i < j) { int t = a[i]; a[i++] = a[j]; a[j--] = t; } }
```

### 4. Merge two sorted arrays
**Invariant:** `out[0..k)` holds the k smallest elements of both, in order. O(n + m). Taking from `a` on ties keeps the
merge stable (the base of a stable merge sort).
```java
static int[] merge(int[] a, int[] b) {
    int[] out = new int[Math.addExact(a.length, b.length)];
    int i = 0, j = 0, k = 0;
    while (i < a.length && j < b.length) out[k++] = (a[i] <= b[j]) ? a[i++] : b[j++];
    while (i < a.length) out[k++] = a[i++];
    while (j < b.length) out[k++] = b[j++];
    return out;
}
```

### 5. Majority element (appears more than n/2 times)
**Candidates:** sort and take the middle O(n log n); hash counts O(n) time, O(n) space; Boyer–Moore voting O(n) time,
O(1) space. **Why voting works:** pair each majority element with a different element and cancel both; the majority
has more than half, so some of it survives. A second pass verifies when a majority is not guaranteed.
```java
static OptionalInt majority(int[] a) {
    int candidate = 0, count = 0;
    for (int x : a) {
        if (count == 0) candidate = x;
        count += (x == candidate) ? 1 : -1;
    }
    int occurrences = 0;
    for (int x : a) if (x == candidate) occurrences++;
    return occurrences > a.length / 2 ? OptionalInt.of(candidate) : OptionalInt.empty();
}
```

### 6. Build a big string
**Trap:** `s += part` in a loop copies the whole string each time: O(n²) characters copied. **Choice:** `StringBuilder`,
amortized O(1) per character (the same doubling argument as a dynamic array), or `String.join` / `Collectors.joining`.
```java
static String csvLine(List<String> fields) {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < fields.size(); i++) {
        if (i > 0) sb.append(',');
        sb.append(fields.get(i).replace("\"", "\"\""));   // escape quotes (CSV); see security/01 for formula injection
    }
    return sb.toString();
}
```

### 7. Matrix search in a row- and column-sorted matrix
**Candidates:** scan O(rows·cols); binary search each row O(rows log cols); staircase from the top-right O(rows + cols).
**Invariant:** the target, if present, lies in rows `≥ r` and columns `≤ c`; each step removes a row or a column.
```java
static boolean contains(int[][] m, int target) {
    int r = 0, c = m.length == 0 ? -1 : m[0].length - 1;
    while (r < m.length && c >= 0) {
        if (m[r][c] == target) return true;
        if (m[r][c] > target) c--; else r++;
    }
    return false;
}
```

---

## Hashing

### 8. First non-repeating character
**Two passes over a count table.** Bounded alphabet → `int[]` instead of a `HashMap` (no boxing, data-oriented).
```java
static int firstUnique(String s) {                  // lowercase a-z only; validate at the boundary
    int[] count = new int[26];
    for (int i = 0; i < s.length(); i++) count[s.charAt(i) - 'a']++;
    for (int i = 0; i < s.length(); i++) if (count[s.charAt(i) - 'a'] == 1) return i;
    return -1;
}
```

### 9. Subarray with sum k (count them)
**Idea:** `sum(i..j) = pre[j+1] - pre[i]`, so count earlier prefixes equal to `pre - k`. O(n) expected.
Works with negative numbers, unlike the sliding window.
```java
static long countSubarraysWithSum(int[] a, long k) {
    Map<Long, Integer> prefixCount = new HashMap<>();
    prefixCount.put(0L, 1);                         // the empty prefix
    long pre = 0, count = 0;
    for (int x : a) {
        pre += x;
        count += prefixCount.getOrDefault(pre - k, 0);
        prefixCount.merge(pre, 1, Integer::sum);
    }
    return count;
}
```

### 10. Deduplicate while keeping first-seen order
**Choice:** `LinkedHashSet`: O(1) expected per element and keeps insertion order (a hash table threaded with a linked list).
```java
static <T> List<T> distinctInOrder(List<T> items) { return new ArrayList<>(new LinkedHashSet<>(items)); }
```

### 11. A correct key class for a HashMap
**Design rule:** key fields final; `equals` and `hashCode` use the same fields. A record does both.
```java
record GridCell(int row, int col) { }               // immutable, correct equals/hashCode for free
Map<GridCell, Integer> visits = new HashMap<>();
visits.merge(new GridCell(2, 3), 1, Integer::sum);
```
Trap: a mutable key changed after insertion is lost in the map (its bucket no longer matches); `../design/class-design.md` §5.

### 12. Detect a duplicate within distance k
**Window of the last k elements in a set:** O(n) expected, O(k) memory.
```java
static boolean nearbyDuplicate(int[] a, int k) {
    Set<Integer> window = new HashSet<>();
    for (int i = 0; i < a.length; i++) {
        if (!window.add(a[i])) return true;
        if (i >= k) window.remove(a[i - k]);        // keep at most k elements
    }
    return false;
}
```

---

## Stacks and queues

### 13. Balanced brackets
**Signal:** "the most recent unmatched opener must close first" → LIFO → stack. Use `ArrayDeque`, not legacy `Stack`.
```java
static boolean balanced(String s) {
    Deque<Character> open = new ArrayDeque<>();
    for (char ch : s.toCharArray()) {
        switch (ch) {
            case '(', '[', '{' -> open.push(ch);
            case ')' -> { if (open.isEmpty() || open.pop() != '(') return false; }
            case ']' -> { if (open.isEmpty() || open.pop() != '[') return false; }
            case '}' -> { if (open.isEmpty() || open.pop() != '{') return false; }
            default -> { }
        }
    }
    return open.isEmpty();
}
```

### 14. Evaluate a postfix expression
Stack of operands; each operator pops two. Validate stack size before popping (malformed input).
```java
static long evalPostfix(String[] tokens) {
    Deque<Long> st = new ArrayDeque<>();
    for (String t : tokens) {
        switch (t) {
            case "+", "-", "*", "/" -> {
                if (st.size() < 2) throw new IllegalArgumentException("missing operand before " + t);
                long b = st.pop(), a = st.pop();
                st.push(switch (t) {
                    case "+" -> Math.addExact(a, b);
                    case "-" -> Math.subtractExact(a, b);
                    case "*" -> Math.multiplyExact(a, b);
                    default -> { if (b == 0) throw new ArithmeticException("division by zero"); yield a / b; }
                });
            }
            default -> st.push(Long.parseLong(t));
        }
    }
    if (st.size() != 1) throw new IllegalArgumentException("malformed expression");
    return st.pop();
}
```

### 15. Next greater element (monotonic stack)
**Candidates:** for each i scan right, O(n²); monotonic stack O(n), each index pushed and popped once.
**Invariant:** the stack holds indexes whose next greater element is not found yet, with decreasing values.
```java
static int[] nextGreater(int[] a) {
    int[] res = new int[a.length];
    Arrays.fill(res, -1);
    Deque<Integer> st = new ArrayDeque<>();
    for (int i = 0; i < a.length; i++) {
        while (!st.isEmpty() && a[st.peek()] < a[i]) res[st.pop()] = a[i];
        st.push(i);
    }
    return res;
}
```

### 16. Sliding window maximum (monotonic deque)
O(n) total: each index enters and leaves the deque once. **Invariant:** deque indexes are inside the window and their
values are decreasing, so the front is the maximum.
```java
static int[] windowMax(int[] a, int k) {
    if (k <= 0 || k > a.length) throw new IllegalArgumentException("need 1 <= k <= n");
    int[] out = new int[a.length - k + 1];
    Deque<Integer> dq = new ArrayDeque<>();
    for (int i = 0; i < a.length; i++) {
        if (!dq.isEmpty() && dq.peekFirst() <= i - k) dq.pollFirst();       // left the window
        while (!dq.isEmpty() && a[dq.peekLast()] <= a[i]) dq.pollLast();    // can never be the max again
        dq.addLast(i);
        if (i >= k - 1) out[i - k + 1] = a[dq.peekFirst()];
    }
    return out;
}
```

### 17. Queue from two stacks
**Design:** push to `in`; pop from `out`, refilling `out` from `in` only when `out` is empty. Each element moves at most
twice: O(1) amortized (aggregate argument).
```java
final class TwoStackQueue<E> {
    private final Deque<E> in = new ArrayDeque<>(), out = new ArrayDeque<>();
    void add(E e) { in.push(e); }
    E poll() {
        if (out.isEmpty()) while (!in.isEmpty()) out.push(in.pop());
        return out.poll();                           // null when empty, like Queue.poll
    }
}
```

### 18. Bounded producer–consumer buffer
**Choice:** `ArrayBlockingQueue` (a ring buffer with a lock and two conditions). Bounded = back-pressure instead of
`OutOfMemoryError` (CWE-770).
```java
BlockingQueue<Job> jobs = new ArrayBlockingQueue<>(1_000);
// producer: if (!jobs.offer(job, 100, TimeUnit.MILLISECONDS)) reject(job);   // never blocks forever
// consumer: Job j = jobs.take();
```

---

## Linked lists

### 19. Reverse a singly linked list
**Invariant:** `prev` is the reversed prefix; `cur` is the untouched rest. O(n) time, O(1) space; iterative, so no
stack overflow on long lists.
```java
static <E> Node<E> reverse(Node<E> head) {
    Node<E> prev = null, cur = head;
    while (cur != null) { Node<E> next = cur.next; cur.next = prev; prev = cur; cur = next; }
    return prev;
}
```

### 20. Detect a cycle (Floyd)
**Candidates:** a visited `HashSet` O(n) space; tortoise and hare O(1) space. If there is a cycle, the fast pointer
gains one step per iteration on the slow one inside the cycle, so they meet.
```java
static <E> boolean hasCycle(Node<E> head) {
    Node<E> slow = head, fast = head;
    while (fast != null && fast.next != null) {
        slow = slow.next; fast = fast.next.next;
        if (slow == fast) return true;
    }
    return false;
}
```

### 21. Middle node in one pass
Same two-pointer idea: when `fast` reaches the end, `slow` is at the middle. Used by merge sort on linked lists.
```java
static <E> Node<E> middle(Node<E> head) {
    Node<E> slow = head, fast = head;
    while (fast != null && fast.next != null) { slow = slow.next; fast = fast.next.next; }
    return slow;
}
```

---

## Trees

### 22. Validate a BST
**Trap:** checking only `left.key < node.key < right.key` misses a deep violation. **Invariant:** every node's key lies
in the open interval inherited from its ancestors. Pass the bounds down.
```java
static boolean isBst(TreeNode n, Long lo, Long hi) {
    if (n == null) return true;
    if ((lo != null && n.key <= lo) || (hi != null && n.key >= hi)) return false;
    return isBst(n.left, lo, (long) n.key) && isBst(n.right, (long) n.key, hi);
}
```

### 23. Level-order traversal
**Queue = BFS.** O(n) time, O(width) memory. Snapshot the queue size to separate levels.
```java
static List<List<Integer>> levels(TreeNode root) {
    List<List<Integer>> out = new ArrayList<>();
    Deque<TreeNode> q = new ArrayDeque<>();
    if (root != null) q.add(root);
    while (!q.isEmpty()) {
        List<Integer> level = new ArrayList<>();
        for (int i = q.size(); i > 0; i--) {
            TreeNode n = q.poll();
            level.add(n.key);
            if (n.left != null) q.add(n.left);
            if (n.right != null) q.add(n.right);
        }
        out.add(level);
    }
    return out;
}
```

### 24. Lowest common ancestor in a BST
Use the order: both keys smaller → go left; both larger → go right; otherwise this node splits them. O(h), iterative.
```java
static TreeNode lcaBst(TreeNode root, int a, int b) {
    TreeNode x = root;
    while (x != null) {
        if (a < x.key && b < x.key) x = x.left;
        else if (a > x.key && b > x.key) x = x.right;
        else return x;
    }
    return null;
}
```

### 25. Floor, ceiling and range queries with TreeMap
**Signal:** "the closest key at or below x", "all keys between a and b" → ordered map, O(log n).
```java
NavigableMap<Integer, String> grades = new TreeMap<>(Map.of(90, "A", 80, "B", 70, "C", 60, "D", 0, "F"));
String g = grades.floorEntry(84).getValue();                    // "B"
NavigableMap<Integer, String> passing = grades.subMap(60, true, 100, true);
```

### 26. Count words with a given prefix (augmented trie)
**Augmentation:** each node stores how many words pass through it; `countPrefix` becomes O(p).
```java
final class PrefixCounter {
    private static final class Node { final Map<Character, Node> next = new HashMap<>(); int pass; }
    private final Node root = new Node();
    void add(String w) {
        Node x = root;
        for (char c : w.toCharArray()) { x = x.next.computeIfAbsent(c, k -> new Node()); x.pass++; }
    }
    int countPrefix(String p) {
        Node x = root;
        for (char c : p.toCharArray()) { x = x.next.get(c); if (x == null) return 0; }
        return p.isEmpty() ? -1 : x.pass;             // define the empty prefix explicitly in the contract
    }
}
```

---

## Heaps

### 27. k largest elements of a stream
**Candidates:** sort everything O(n log n) and O(n) memory; min-heap of size k O(n log k) and O(k) memory.
**Invariant:** the heap holds the k largest seen so far; its top is the smallest of them, the one to beat.
```java
static List<Integer> topK(Iterable<Integer> stream, int k) {
    PriorityQueue<Integer> heap = new PriorityQueue<>(k + 1);
    for (int x : stream) {
        heap.offer(x);
        if (heap.size() > k) heap.poll();
    }
    List<Integer> out = new ArrayList<>(heap);
    out.sort(Comparator.reverseOrder());
    return out;
}
```

### 28. Merge k sorted lists
Heap of the current head of each list: O(N log k) for N total elements.
```java
static List<Integer> mergeK(List<List<Integer>> lists) {
    record Head(int value, int list, int index) { }
    PriorityQueue<Head> pq = new PriorityQueue<>(Comparator.comparingInt(Head::value));
    for (int i = 0; i < lists.size(); i++) if (!lists.get(i).isEmpty()) pq.add(new Head(lists.get(i).get(0), i, 0));
    List<Integer> out = new ArrayList<>();
    while (!pq.isEmpty()) {
        Head h = pq.poll();
        out.add(h.value());
        List<Integer> src = lists.get(h.list());
        if (h.index() + 1 < src.size()) pq.add(new Head(src.get(h.index() + 1), h.list(), h.index() + 1));
    }
    return out;
}
```

### 29. Task scheduling by priority, FIFO among equals
**Trap:** `PriorityQueue` is not stable. **Fix:** add a sequence number to the comparator.
```java
record Task(String name, int priority, long seq) { }
PriorityQueue<Task> tasks = new PriorityQueue<>(
        Comparator.comparingInt(Task::priority).reversed().thenComparingLong(Task::seq));
```

---

## Graphs

### 30. Shortest path in a grid (unweighted)
**Unweighted → BFS**, O(rows·cols). Dijkstra would be correct but slower.
```java
static int shortestPath(char[][] grid, int sr, int sc, int tr, int tc) {
    int R = grid.length, C = grid[0].length;
    int[][] dist = new int[R][C];
    for (int[] row : dist) Arrays.fill(row, -1);
    Deque<int[]> q = new ArrayDeque<>();
    dist[sr][sc] = 0; q.add(new int[] {sr, sc});
    int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    while (!q.isEmpty()) {
        int[] p = q.poll();
        if (p[0] == tr && p[1] == tc) return dist[tr][tc];
        for (int[] d : dirs) {
            int r = p[0] + d[0], c = p[1] + d[1];
            if (r >= 0 && r < R && c >= 0 && c < C && grid[r][c] != '#' && dist[r][c] < 0) {
                dist[r][c] = dist[p[0]][p[1]] + 1;     // mark on enqueue, not on dequeue: no duplicates
                q.add(new int[] {r, c});
            }
        }
    }
    return -1;
}
```

### 31. Course schedule (can all courses be finished?)
**Reduction:** prerequisites = directed graph; finishable ⇔ no cycle ⇔ Kahn's algorithm removes every vertex. O(V + E).
```java
static boolean canFinish(int n, int[][] prereq) {
    List<List<Integer>> adj = new ArrayList<>();
    for (int i = 0; i < n; i++) adj.add(new ArrayList<>());
    int[] indeg = new int[n];
    for (int[] p : prereq) { adj.get(p[1]).add(p[0]); indeg[p[0]]++; }
    Deque<Integer> q = new ArrayDeque<>();
    for (int i = 0; i < n; i++) if (indeg[i] == 0) q.add(i);
    int done = 0;
    while (!q.isEmpty()) {
        int u = q.poll(); done++;
        for (int v : adj.get(u)) if (--indeg[v] == 0) q.add(v);
    }
    return done == n;
}
```

### 32. Number of connected groups (friend circles)
**Candidates:** DFS from each unvisited vertex O(V + E); union-find O(E α(V)), better when edges arrive online.
```java
static int groups(int n, int[][] edges) {
    int[] parent = new int[n];
    for (int i = 0; i < n; i++) parent[i] = i;
    int count = n;
    for (int[] e : edges) {
        int a = find(parent, e[0]), b = find(parent, e[1]);
        if (a != b) { parent[a] = b; count--; }
    }
    return count;
}
static int find(int[] p, int x) { while (p[x] != x) { p[x] = p[p[x]]; x = p[x]; } return x; }  // path halving
```
Full version with union by rank: `dsa/graph/DisjointSet.java`.

### 33. Cheapest flight with at most k stops
**Trap:** plain Dijkstra ignores the stop limit. **Choice:** Bellman–Ford limited to k + 1 rounds, copying the distance
array each round so one round uses at most one more edge. O(k·E).
```java
static long cheapest(int n, int[][] flights, int src, int dst, int k) {
    long INF = Long.MAX_VALUE / 4;
    long[] dist = new long[n];
    Arrays.fill(dist, INF);
    dist[src] = 0;
    for (int round = 0; round <= k; round++) {
        long[] next = dist.clone();
        for (int[] f : flights) if (dist[f[0]] < INF) next[f[1]] = Math.min(next[f[1]], dist[f[0]] + f[2]);
        dist = next;
    }
    return dist[dst] >= INF ? -1 : dist[dst];
}
```

---

## Dynamic programming

### 34. Climbing stairs (1 or 2 steps)
**Recurrence:** `ways(n) = ways(n-1) + ways(n-2)`. Only the last two values are needed: O(n) time, O(1) space. Use
`long`/`addExact`: the answer grows like Fibonacci and overflows `long` near n = 91.
```java
static long ways(int n) {
    long a = 1, b = 1;                               // ways(0), ways(1)
    for (int i = 2; i <= n; i++) { long c = Math.addExact(a, b); a = b; b = c; }
    return b;
}
```

### 35. House robber (no two adjacent)
**State:** best total using houses `0..i`. **Choice at i:** skip it (`best[i-1]`) or take it (`best[i-2] + a[i]`).
```java
static long rob(int[] a) {
    long prev2 = 0, prev1 = 0;
    for (int x : a) { long cur = Math.max(prev1, prev2 + x); prev2 = prev1; prev1 = cur; }
    return prev1;
}
```

### 36. Word break
**State:** `ok[i]` = the prefix of length i can be split into dictionary words. O(n · L) with L = longest word,
because only the last L positions can start the final word.
```java
static boolean wordBreak(String s, Set<String> dict) {
    int maxLen = dict.stream().mapToInt(String::length).max().orElse(0);
    boolean[] ok = new boolean[s.length() + 1];
    ok[0] = true;
    for (int i = 1; i <= s.length(); i++)
        for (int j = Math.max(0, i - maxLen); j < i && !ok[i]; j++)
            ok[i] = ok[j] && dict.contains(s.substring(j, i));
    return ok[s.length()];
}
```
More DP with full derivations: `../algorithms/dynamic-programming.md` and `dsa/algo/DynamicProgramming.java`.
