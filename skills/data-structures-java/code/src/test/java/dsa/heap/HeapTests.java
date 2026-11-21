package dsa.heap;

import dsa.tests.Check;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;

public final class HeapTests {

    private HeapTests() { }

    public static void run() {
        heapAgainstPriorityQueue();
    }

    private static void heapAgainstPriorityQueue() {
        Random rnd = new Random(9);
        BinaryHeap<Integer> mine = new BinaryHeap<>();
        PriorityQueue<Integer> ref = new PriorityQueue<>();
        for (int step = 0; step < 50_000; step++) {
            if (rnd.nextInt(3) > 0 || ref.isEmpty()) {
                int v = rnd.nextInt(1_000);
                mine.offer(v);
                ref.offer(v);
            } else {
                Check.assertEquals(ref.poll(), mine.poll(), "heap poll order");
            }
        }
        List<Integer> items = new ArrayList<>();
        for (int i = 0; i < 1_000; i++) {
            items.add(rnd.nextInt());
        }
        BinaryHeap<Integer> max = new BinaryHeap<>(items, Comparator.reverseOrder());
        Check.assertTrue(max.isHeap(), "O(n) heapify produces a valid heap");
        Check.assertEquals(items.stream().max(Integer::compare).get(), max.peek(), "max-heap via comparator");
    }
}
