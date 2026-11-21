package dsa.algo;

import java.util.Arrays;
import java.util.Locale;
import java.util.Random;
import java.util.function.Consumer;

/**
 * A small, honest benchmark for comparing sorting algorithms on different input shapes.
 *
 * <p>What makes naive benchmarks lie, and what this class does about it:
 * <ul>
 *   <li>JIT warm-up: the first runs are interpreted. → Several warm-up rounds are discarded.</li>
 *   <li>Noise from GC and the OS. → Each case runs several times and the <b>median</b> is reported.</li>
 *   <li>Sorting an already sorted array on the second run. → Every run sorts a fresh copy.</li>
 *   <li>Dead-code elimination. → The result is checked ({@code isSorted}), so the work is observable.</li>
 *   <li>Same data for all algorithms. → One seeded generator per shape, so results are reproducible.</li>
 * </ul>
 * For publishable numbers use JMH. This is good enough to see the shape of the curves (for a course project).
 */
public final class SortBenchmark {

    private SortBenchmark() { }

    private record Algorithm(String name, Consumer<int[]> sorter, int maxN) { }

    public static void main(String[] args) {
        Algorithm[] algorithms = {
            new Algorithm("insertion", Sorts::insertionSort, 20_000),
            new Algorithm("selection", Sorts::selectionSort, 20_000),
            new Algorithm("merge", Sorts::mergeSort, Integer.MAX_VALUE),
            new Algorithm("quick", Sorts::quickSort, Integer.MAX_VALUE),
            new Algorithm("heap", Sorts::heapSort, Integer.MAX_VALUE),
            new Algorithm("radix", Sorts::radixSort, Integer.MAX_VALUE),
            new Algorithm("JDK Arrays.sort", Arrays::sort, Integer.MAX_VALUE),
        };
        String[] shapes = {"random", "sorted", "reversed", "few-unique"};
        int[] sizes = {1_000, 10_000, 100_000};

        System.out.printf(Locale.ROOT, "%-16s %-11s %10s %12s%n", "algorithm", "input", "n", "median ms");
        for (String shape : shapes) {
            for (int n : sizes) {
                int[] data = generate(shape, n, 42L);
                for (Algorithm alg : algorithms) {
                    if (n > alg.maxN()) {
                        continue; // O(n²) sorts would take too long on big inputs
                    }
                    double ms = medianMillis(alg.sorter(), data, 3, 7);
                    System.out.printf(Locale.ROOT, "%-16s %-11s %10d %12.3f%n", alg.name(), shape, n, ms);
                }
            }
        }
    }

    static int[] generate(String shape, int n, long seed) {
        Random rnd = new Random(seed); // seeded: reproducible experiments (never use this generator for security)
        int[] a = new int[n];
        switch (shape) {
            case "random" -> {
                for (int i = 0; i < n; i++) {
                    a[i] = rnd.nextInt();
                }
            }
            case "sorted" -> {
                for (int i = 0; i < n; i++) {
                    a[i] = i;
                }
            }
            case "reversed" -> {
                for (int i = 0; i < n; i++) {
                    a[i] = n - i;
                }
            }
            case "few-unique" -> {
                for (int i = 0; i < n; i++) {
                    a[i] = rnd.nextInt(10);
                }
            }
            default -> throw new IllegalArgumentException("unknown shape " + shape);
        }
        return a;
    }

    static double medianMillis(Consumer<int[]> sorter, int[] data, int warmups, int runs) {
        for (int i = 0; i < warmups; i++) {
            sorter.accept(data.clone());
        }
        double[] times = new double[runs];
        for (int r = 0; r < runs; r++) {
            int[] copy = data.clone();
            long start = System.nanoTime();
            sorter.accept(copy);
            times[r] = (System.nanoTime() - start) / 1e6;
            if (!Sorts.isSorted(copy)) {
                throw new AssertionError("sorter produced unsorted output");
            }
        }
        Arrays.sort(times);
        return times[runs / 2];
    }
}
