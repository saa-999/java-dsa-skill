package dsa.patterns.behavioral;

import dsa.algo.Sorts;

import java.util.Objects;

/**
 * Strategy (GoF p. 315): define a family of algorithms, encapsulate each one, and make them interchangeable.
 *
 * <p>Example: the {@link Sorter} context picks a sorting strategy from the data's properties — insertion sort for tiny
 * arrays, counting sort for a small value range, quick sort otherwise — and callers can also inject their own.
 * In Java 8+, a strategy with one method is just a functional interface, so strategies can be method references
 * ({@code Sorts::mergeSort}) or lambdas.
 *
 * <p>Everywhere in the JDK: {@code Comparator} is a strategy for ordering; {@code ThreadPoolExecutor}'s
 * {@code RejectedExecutionHandler}; the operation passed to {@code SegmentTree} in this project.
 *
 * <p>Strategy vs State: both swap an object's behaviour through composition. A strategy is usually chosen by the
 * client and does not change itself; states replace each other as the object's lifecycle advances.
 */
public final class StrategySorting {

    private StrategySorting() { }

    @FunctionalInterface
    public interface SortStrategy {
        void sort(int[] a);
    }

    public static final SortStrategy INSERTION = Sorts::insertionSort;
    public static final SortStrategy QUICK = Sorts::quickSort;
    public static final SortStrategy MERGE = Sorts::mergeSort;
    public static final SortStrategy COUNTING = a -> Sorts.countingSort(a, 1 << 16);

    /** Context: owns the selection policy; callers just call sort(). */
    public static final class Sorter {
        private final SortStrategy override;
        private String lastChoice = "none";

        public Sorter() {
            this(null);
        }

        /** @param override a fixed strategy, or null to choose automatically */
        public Sorter(SortStrategy override) {
            this.override = override;
        }

        public void sort(int[] a) {
            Objects.requireNonNull(a, "a");
            SortStrategy s = override != null ? override : choose(a);
            s.sort(a);
        }

        private SortStrategy choose(int[] a) {
            if (a.length <= 16) {
                lastChoice = "insertion";
                return INSERTION;
            }
            int min = Integer.MAX_VALUE;
            int max = Integer.MIN_VALUE;
            for (int v : a) {
                min = Math.min(min, v);
                max = Math.max(max, v);
            }
            long range = (long) max - min + 1;
            if (range <= a.length && range <= 1 << 16) { // small range: counting sort is linear and safe to allocate
                lastChoice = "counting";
                return COUNTING;
            }
            lastChoice = "quick";
            return QUICK;
        }

        public String lastChoice() { return lastChoice; }
    }
}
