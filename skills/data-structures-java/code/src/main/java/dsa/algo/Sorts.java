package dsa.algo;

import java.util.Arrays;
import java.util.Comparator;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Eight sorting algorithms, each with its invariant and its trade-offs. All sort ascending, in place
 * unless noted.
 *
 * <pre>
 * algorithm   best        average     worst       extra space  stable  notes
 * bubble      n           n²          n²          1            yes     teaching only; early exit on sorted input
 * selection   n²          n²          n²          1            no      fewest writes (n-1 swaps)
 * insertion   n           n²          n²          1            yes     best for small or nearly sorted arrays
 * merge       n log n     n log n     n log n     n            yes     predictable; basis of TimSort
 * quick       n log n     n log n     n² (rare)   log n stack  no      fastest in practice; random pivot + 3-way
 * heap        n log n     n log n     n log n     1            no      guaranteed n log n with O(1) space
 * counting    n + k       n + k       n + k       n + k        yes     small integer range k only
 * radix (LSD) d(n + b)    d(n + b)    d(n + b)    n + b        yes     fixed-width integer keys
 * </pre>
 * The first six compare elements, so they cannot beat Ω(n log n) in the worst case. Counting and radix sort
 * use the digits of the keys instead of comparisons, which is why they can be linear.
 *
 * <p>What the JDK does: {@code Arrays.sort(int[])} uses dual-pivot quick sort (not stable, primitives have no
 * identity so stability does not matter); {@code Arrays.sort(Object[])} and {@code List.sort} use TimSort
 * (stable merge-sort hybrid that exploits existing runs).
 */
public final class Sorts {

    private Sorts() { }

    // ------------------------------------------------------------------ O(n²) sorts

    /** Invariant: after pass i, the largest i elements are in their final places at the end. */
    public static void bubbleSort(int[] a) {
        Objects.requireNonNull(a, "a");
        for (int end = a.length - 1; end > 0; end--) {
            boolean swapped = false;
            for (int i = 0; i < end; i++) {
                if (a[i] > a[i + 1]) {
                    swap(a, i, i + 1);
                    swapped = true;
                }
            }
            if (!swapped) {
                return; // no swaps in a full pass: already sorted — this is what makes the best case O(n)
            }
        }
    }

    /** Invariant: a[0..i-1] holds the i smallest elements, sorted. Not stable: the long swap can jump over equals. */
    public static void selectionSort(int[] a) {
        Objects.requireNonNull(a, "a");
        for (int i = 0; i < a.length - 1; i++) {
            int min = i;
            for (int j = i + 1; j < a.length; j++) {
                if (a[j] < a[min]) {
                    min = j;
                }
            }
            swap(a, i, min);
        }
    }

    /**
     * Invariant: a[0..i-1] is sorted (a permutation of the original first i elements).
     * Shifts instead of swapping (one write per step). Cost = n + number of inversions, so nearly sorted input is O(n).
     */
    public static void insertionSort(int[] a) {
        Objects.requireNonNull(a, "a");
        insertionSort(a, 0, a.length - 1);
    }

    private static void insertionSort(int[] a, int lo, int hi) {
        for (int i = lo + 1; i <= hi; i++) {
            int key = a[i];
            int j = i - 1;
            while (j >= lo && a[j] > key) { // strict '>' keeps equal elements in order: stable
                a[j + 1] = a[j];
                j--;
            }
            a[j + 1] = key;
        }
    }

    // ------------------------------------------------------------------ merge sort

    /**
     * Top-down merge sort. The auxiliary array is allocated once (not once per call), and small subarrays use
     * insertion sort, which is faster below ~16 elements because of lower overhead.
     * Recurrence T(n) = 2T(n/2) + n ⇒ Θ(n log n) in every case.
     */
    public static void mergeSort(int[] a) {
        Objects.requireNonNull(a, "a");
        int[] aux = new int[a.length];
        mergeSort(a, aux, 0, a.length - 1);
    }

    private static final int INSERTION_CUTOFF = 16;

    private static void mergeSort(int[] a, int[] aux, int lo, int hi) {
        if (hi - lo < INSERTION_CUTOFF) {
            insertionSort(a, lo, hi);
            return;
        }
        int mid = lo + (hi - lo) / 2; // overflow-safe midpoint
        mergeSort(a, aux, lo, mid);
        mergeSort(a, aux, mid + 1, hi);
        if (a[mid] <= a[mid + 1]) {
            return; // halves already in order: skip the merge (makes sorted input O(n))
        }
        System.arraycopy(a, lo, aux, lo, hi - lo + 1);
        int i = lo;
        int j = mid + 1;
        for (int k = lo; k <= hi; k++) {
            if (i > mid) {
                a[k] = aux[j++];
            } else if (j > hi) {
                a[k] = aux[i++];
            } else if (aux[j] < aux[i]) { // take from the right only if strictly smaller: stability
                a[k] = aux[j++];
            } else {
                a[k] = aux[i++];
            }
        }
    }

    /** Generic, stable merge sort with a comparator — stability matters for objects sorted by several keys. */
    public static <T> void mergeSort(T[] a, Comparator<? super T> cmp) {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(cmp, "cmp");
        T[] aux = Arrays.copyOf(a, a.length);
        mergeSortObjects(a, aux, 0, a.length - 1, cmp);
    }

    private static <T> void mergeSortObjects(T[] a, T[] aux, int lo, int hi, Comparator<? super T> cmp) {
        if (hi <= lo) {
            return;
        }
        int mid = lo + (hi - lo) / 2;
        mergeSortObjects(a, aux, lo, mid, cmp);
        mergeSortObjects(a, aux, mid + 1, hi, cmp);
        System.arraycopy(a, lo, aux, lo, hi - lo + 1);
        int i = lo;
        int j = mid + 1;
        for (int k = lo; k <= hi; k++) {
            if (i > mid) {
                a[k] = aux[j++];
            } else if (j > hi) {
                a[k] = aux[i++];
            } else if (cmp.compare(aux[j], aux[i]) < 0) {
                a[k] = aux[j++];
            } else {
                a[k] = aux[i++];
            }
        }
    }

    // ------------------------------------------------------------------ quick sort

    /**
     * Randomized 3-way quick sort.
     * <ul>
     *   <li><b>Random pivot</b>: no fixed input (sorted, reversed, or attacker-crafted) triggers the O(n²) case;
     *       the expected cost is ~1.39 n log₂ n compares for every input.</li>
     *   <li><b>3-way partition</b> (Dijkstra): elements equal to the pivot are excluded from both recursive calls,
     *       so arrays with many duplicates sort in linear time instead of quadratic.</li>
     *   <li><b>Recurse on the smaller part, loop on the larger</b>: the stack depth is O(log n) even in the worst
     *       case, so no StackOverflowError (CWE-674).</li>
     * </ul>
     */
    public static void quickSort(int[] a) {
        Objects.requireNonNull(a, "a");
        quickSort(a, 0, a.length - 1);
    }

    private static void quickSort(int[] a, int lo, int hi) {
        while (hi - lo >= INSERTION_CUTOFF) {
            int p = lo + ThreadLocalRandom.current().nextInt(hi - lo + 1);
            int pivot = a[p];
            int lt = lo;
            int i = lo;
            int gt = hi;
            // Invariant: a[lo..lt-1] < pivot, a[lt..i-1] == pivot, a[gt+1..hi] > pivot.
            while (i <= gt) {
                if (a[i] < pivot) {
                    swap(a, lt++, i++);
                } else if (a[i] > pivot) {
                    swap(a, i, gt--);
                } else {
                    i++;
                }
            }
            if (lt - lo < hi - gt) {
                quickSort(a, lo, lt - 1);
                lo = gt + 1;
            } else {
                quickSort(a, gt + 1, hi);
                hi = lt - 1;
            }
        }
        insertionSort(a, lo, hi);
    }

    // ------------------------------------------------------------------ heap sort

    /**
     * Heap sort: build a max-heap in O(n), then repeatedly swap the max to the end and sift down.
     * Guaranteed O(n log n) and O(1) extra space, but poor cache locality (jumps between i and 2i+1),
     * so it is usually slower than quick sort. Used as the fallback inside introsort.
     */
    public static void heapSort(int[] a) {
        Objects.requireNonNull(a, "a");
        int n = a.length;
        for (int i = n / 2 - 1; i >= 0; i--) {
            siftDown(a, i, n);
        }
        for (int end = n - 1; end > 0; end--) {
            swap(a, 0, end); // largest goes to its final position
            siftDown(a, 0, end);
        }
    }

    private static void siftDown(int[] a, int i, int n) {
        int item = a[i];
        while (2 * i + 1 < n) {
            int child = 2 * i + 1;
            if (child + 1 < n && a[child + 1] > a[child]) {
                child++;
            }
            if (item >= a[child]) {
                break;
            }
            a[i] = a[child];
            i = child;
        }
        a[i] = item;
    }

    // ------------------------------------------------------------------ non-comparison sorts

    /**
     * Counting sort for values in [min, max]. O(n + k) where k = max - min + 1.
     * The range is checked first: an attacker-supplied pair like {0, 2_000_000_000} would otherwise make us
     * allocate gigabytes (CWE-789). Stable when implemented with prefix sums, as here.
     */
    public static void countingSort(int[] a, int maxRange) {
        Objects.requireNonNull(a, "a");
        if (a.length < 2) {
            return;
        }
        int min = Arrays.stream(a).min().getAsInt();
        int max = Arrays.stream(a).max().getAsInt();
        long k = (long) max - min + 1; // long: max - min can overflow int
        if (k > maxRange) {
            throw new IllegalArgumentException("value range " + k + " exceeds the allowed " + maxRange);
        }
        int[] count = new int[(int) k + 1];
        for (int v : a) {
            count[v - min + 1]++;
        }
        for (int r = 0; r < k; r++) {
            count[r + 1] += count[r]; // count[r] = first output position for value min + r
        }
        int[] out = new int[a.length];
        for (int v : a) {
            out[count[v - min]++] = v;
        }
        System.arraycopy(out, 0, a, 0, a.length);
    }

    /**
     * LSD radix sort on 32-bit ints, one byte (base 256) at a time: 4 stable counting-sort passes.
     * Negative numbers: flipping the sign bit maps the int order onto unsigned order, so they sort correctly.
     */
    public static void radixSort(int[] a) {
        Objects.requireNonNull(a, "a");
        int n = a.length;
        int[] aux = new int[n];
        for (int shift = 0; shift < 32; shift += 8) {
            int[] count = new int[257];
            for (int v : a) {
                count[(((v ^ Integer.MIN_VALUE) >>> shift) & 0xFF) + 1]++;
            }
            for (int r = 0; r < 256; r++) {
                count[r + 1] += count[r];
            }
            for (int v : a) {
                aux[count[((v ^ Integer.MIN_VALUE) >>> shift) & 0xFF]++] = v;
            }
            System.arraycopy(aux, 0, a, 0, n);
        }
    }

    // ------------------------------------------------------------------ helpers

    public static boolean isSorted(int[] a) {
        for (int i = 1; i < a.length; i++) {
            if (a[i - 1] > a[i]) {
                return false;
            }
        }
        return true;
    }

    private static void swap(int[] a, int i, int j) {
        int t = a[i];
        a[i] = a[j];
        a[j] = t;
    }
}
