package dsa.algo;

import dsa.tests.Check;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

public final class AlgoTests {

    private AlgoTests() { }

    public static void run() {
        sortsAgainstArraysSort();
        mergeSortIsStable();
        countingSortGuardsRange();
        searching();
        DynamicProgrammingTests.run();
    }

    private static void sortsAgainstArraysSort() {
        List<Consumer<int[]>> sorters = List.of(
            Sorts::bubbleSort, Sorts::selectionSort, Sorts::insertionSort, Sorts::mergeSort,
            Sorts::quickSort, Sorts::heapSort, a -> Sorts.countingSort(a, 1 << 20), Sorts::radixSort);
        String[] names = {"bubble", "selection", "insertion", "merge", "quick", "heap", "counting", "radix"};
        Random rnd = new Random(10);
        int[][] inputs = {
            {}, {1}, {2, 1}, {5, 5, 5, 5},
            randomArray(rnd, 1_000, 1_000_000), randomArray(rnd, 1_000, 5),
            SortBenchmark.generate("sorted", 1_000, 1), SortBenchmark.generate("reversed", 1_000, 1),
        };
        for (int s = 0; s < sorters.size(); s++) {
            for (int[] input : inputs) {
                int[] mine = input.clone();
                int[] ref = input.clone();
                sorters.get(s).accept(mine);
                Arrays.sort(ref);
                Check.assertTrue(Arrays.equals(ref, mine), names[s] + " sorts length " + input.length);
            }
        }
        int[] withNegatives = {3, -1, Integer.MIN_VALUE, 0, Integer.MAX_VALUE, -7};
        int[] expected = withNegatives.clone();
        Arrays.sort(expected);
        Sorts.radixSort(withNegatives);
        Check.assertTrue(Arrays.equals(expected, withNegatives), "radix sort handles negatives and extremes");
    }

    private static int[] randomArray(Random rnd, int n, int bound) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) {
            a[i] = rnd.nextInt(bound) - bound / 2;
        }
        return a;
    }

    private record Student(String name, int grade) { }

    private static void mergeSortIsStable() {
        Student[] s = {
            new Student("Ali", 90), new Student("Sara", 85), new Student("Omar", 90), new Student("Lina", 85),
        };
        Sorts.mergeSort(s, Comparator.comparingInt(Student::grade));
        Check.assertEquals("Sara", s[0].name(), "stable: Sara stays before Lina");
        Check.assertEquals("Lina", s[1].name(), "stable: Lina second");
        Check.assertEquals("Ali", s[2].name(), "stable: Ali stays before Omar");
    }

    private static void countingSortGuardsRange() {
        Check.assertThrows(IllegalArgumentException.class,
                () -> Sorts.countingSort(new int[] {0, 2_000_000_000}, 1 << 20),
                "counting sort refuses a huge value range instead of allocating gigabytes");
    }

    private static void searching() {
        int[] a = {1, 3, 3, 3, 5, 8, 13};
        Check.assertEquals(4, Searching.binarySearch(a, 5), "binary search hit");
        Check.assertEquals(-1, Searching.binarySearch(a, 4), "binary search miss");
        Check.assertEquals(1, Searching.lowerBound(a, 3), "lower bound");
        Check.assertEquals(4, Searching.upperBound(a, 3), "upper bound");
        Check.assertEquals(3, Searching.count(a, 3), "count duplicates");
        Check.assertEquals(7, Searching.lowerBound(a, 100), "lower bound past the end");
        Check.assertEquals(5, Searching.searchRotated(new int[] {4, 5, 6, 7, 0, 1, 2}, 1), "rotated search");
        Check.assertEquals(-1, Searching.searchRotated(new int[] {4, 5, 6, 7, 0, 1, 2}, 3), "rotated miss");
        Check.assertEquals(3_037_000_499L, Searching.integerSqrt(Long.MAX_VALUE), "isqrt(Long.MAX_VALUE)");
        Check.assertEquals(0L, Searching.integerSqrt(0), "isqrt(0)");
        Check.assertEquals(9L, Searching.integerSqrt(99), "isqrt(99)");
        Check.assertEquals(6, Searching.exponentialSearch(a, 13), "exponential search last");
        Check.assertEquals(0, Searching.exponentialSearch(a, 1), "exponential search first");
        // The overflow bug: (lo + hi) / 2 with large ints goes negative, (lo + hi) >>> 1 does not.
        int lo = 1_500_000_000;
        int hi = 2_000_000_000;
        Check.assertTrue((lo + hi) / 2 < 0, "naive midpoint overflows");
        Check.assertEquals(1_750_000_000, (lo + hi) >>> 1, "unsigned shift midpoint is correct");
    }
}
