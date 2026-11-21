package dsa.linear;

import dsa.tests.Check;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.SplittableRandom;
import java.util.TreeMap;

/** Tests for dsa.linear. Lives in the same package so it can call package-private checkInvariants(). */
public final class LinearTests {

    private LinearTests() { }

    public static void run() {
        dynamicArrayAgainstArrayList();
        dynamicArrayEdgeCases();
        singlyLinkedList();
        doublyLinkedListAgainstArrayDeque();
        skipListAgainstTreeMap();
        stacksAndQueues();
        circularDequeAgainstArrayDeque();
        arrayPatterns();
    }

    private static void dynamicArrayAgainstArrayList() {
        Random rnd = new Random(1);
        DynamicArray<Integer> mine = new DynamicArray<>();
        List<Integer> ref = new ArrayList<>();
        for (int step = 0; step < 20_000; step++) {
            int op = rnd.nextInt(4);
            if (op == 0 || ref.isEmpty()) {
                int v = rnd.nextInt(100);
                mine.add(v);
                ref.add(v);
            } else if (op == 1) {
                int i = rnd.nextInt(ref.size() + 1);
                mine.add(i, step);
                ref.add(i, step);
            } else if (op == 2) {
                int i = rnd.nextInt(ref.size());
                Check.assertEquals(ref.remove(i), mine.remove(i), "DynamicArray.remove");
            } else {
                int i = rnd.nextInt(ref.size());
                Check.assertEquals(ref.get(i), mine.get(i), "DynamicArray.get");
            }
        }
        mine.checkInvariants();
        Check.assertEquals(ref.size(), mine.size(), "DynamicArray size after random ops");
        List<Integer> iterated = new ArrayList<>();
        mine.forEach(iterated::add);
        Check.assertEquals(ref, iterated, "DynamicArray iteration order");
    }

    private static void dynamicArrayEdgeCases() {
        DynamicArray<String> a = new DynamicArray<>();
        Check.assertThrows(IndexOutOfBoundsException.class, () -> a.get(0), "get on empty");
        Check.assertThrows(IllegalArgumentException.class, () -> new DynamicArray<String>(-1), "negative capacity");
        for (int i = 0; i < 100; i++) {
            a.add("x" + i);
        }
        Iterator<String> it = a.iterator();
        it.next();
        a.add("late");
        Check.assertThrows(ConcurrentModificationException.class, it::next, "fail-fast iterator");
        Iterator<String> remover = a.iterator();
        while (remover.hasNext()) {
            if (remover.next().endsWith("0")) {
                remover.remove();
            }
        }
        Check.assertFalse(a.contains("x10"), "iterator.remove removed x10");
        while (!a.isEmpty()) {
            a.remove(a.size() - 1);
        }
        a.checkInvariants();
        Check.assertEquals(8, a.capacity(), "array shrinks back to minimum capacity");
        Check.assertEquals(Integer.MAX_VALUE - 8, DynamicArray.grownCapacity(1 << 30, (1 << 30) + 1),
                "growth clamps instead of overflowing");
    }

    private static void singlyLinkedList() {
        SinglyLinkedList<Integer> list = new SinglyLinkedList<>();
        Check.assertThrows(NoSuchElementException.class, list::removeFirst, "removeFirst on empty");
        for (int i = 1; i <= 5; i++) {
            list.addLast(i);
        }
        Check.assertEquals(3, list.middle(), "middle of 1..5");
        Check.assertEquals(4, list.kthFromEnd(2), "2nd from end");
        list.reverse();
        list.checkInvariants();
        Check.assertEquals(5, list.get(0), "reverse puts 5 first");
        Check.assertEquals(1, list.removeLast(), "removeLast after reverse");
        Check.assertTrue(list.remove((Object) 3), "remove(Object)");
        list.checkInvariants();
        Check.assertEquals(3, list.size(), "size after removals");

        SinglyLinkedList.Cell<Integer> a = new SinglyLinkedList.Cell<>(1);
        SinglyLinkedList.Cell<Integer> b = new SinglyLinkedList.Cell<>(2);
        SinglyLinkedList.Cell<Integer> c = new SinglyLinkedList.Cell<>(3);
        a.next = b;
        b.next = c;
        Check.assertFalse(SinglyLinkedList.hasCycle(a), "no cycle");
        c.next = b;
        Check.assertTrue(SinglyLinkedList.hasCycle(a), "cycle detected");
        Check.assertTrue(SinglyLinkedList.cycleStart(a) == b, "cycle starts at b");
    }

    private static void doublyLinkedListAgainstArrayDeque() {
        Random rnd = new Random(2);
        DoublyLinkedList<Integer> mine = new DoublyLinkedList<>();
        List<Integer> ref = new ArrayList<>();
        for (int step = 0; step < 10_000; step++) {
            int op = rnd.nextInt(5);
            if (op <= 1 || ref.isEmpty()) {
                int i = rnd.nextInt(ref.size() + 1);
                mine.add(i, step);
                ref.add(i, step);
            } else if (op == 2) {
                Check.assertEquals(ref.remove(0), mine.removeFirst(), "DLL removeFirst");
            } else if (op == 3) {
                Check.assertEquals(ref.remove(ref.size() - 1), mine.removeLast(), "DLL removeLast");
            } else {
                int i = rnd.nextInt(ref.size());
                Check.assertEquals(ref.remove(i), mine.remove(i), "DLL remove(i)");
            }
        }
        mine.checkInvariants();
        Check.assertEquals(ref.size(), mine.size(), "DLL size");
    }

    private static void skipListAgainstTreeMap() {
        Random rnd = new Random(3);
        SkipList<Integer, Integer> mine = new SkipList<>(new SplittableRandom(3));
        TreeMap<Integer, Integer> ref = new TreeMap<>();
        for (int step = 0; step < 20_000; step++) {
            int key = rnd.nextInt(2_000);
            int op = rnd.nextInt(3);
            if (op == 0) {
                mine.put(key, step);
                ref.put(key, step);
            } else if (op == 1) {
                Check.assertEquals(ref.remove(key), mine.remove(key), "SkipList.remove");
            } else {
                Check.assertEquals(ref.get(key), mine.get(key), "SkipList.get");
                Check.assertEquals(ref.floorKey(key), mine.floor(key), "SkipList.floor");
                Check.assertEquals(ref.ceilingKey(key), mine.ceiling(key), "SkipList.ceiling");
            }
        }
        mine.checkInvariants();
        Check.assertEquals(ref.size(), mine.size(), "SkipList size");
        Check.assertEquals(new ArrayList<>(ref.keySet()), mine.keys(), "SkipList keys sorted");
        Check.assertEquals(ref.firstKey(), mine.min(), "SkipList min");
        Check.assertEquals(ref.lastKey(), mine.max(), "SkipList max");
    }

    private static void stacksAndQueues() {
        ArrayStack<Integer> s = new ArrayStack<>();
        LinkedQueue<Integer> q = new LinkedQueue<>();
        for (int i = 0; i < 1000; i++) {
            s.push(i);
            q.enqueue(i);
        }
        Check.assertEquals(999, s.pop(), "stack is LIFO");
        Check.assertEquals(0, q.dequeue(), "queue is FIFO");
        while (!q.isEmpty()) {
            q.dequeue();
        }
        Check.assertThrows(NoSuchElementException.class, q::peek, "peek on empty queue");
        q.enqueue(7);
        Check.assertEquals(7, q.peek(), "queue reusable after emptying (tail reset)");
        Check.assertTrue(ArrayStack.isBalanced("{[()()]}"), "balanced brackets");
        Check.assertFalse(ArrayStack.isBalanced("([)]"), "crossed brackets");
        Check.assertFalse(ArrayStack.isBalanced("(("), "unclosed brackets");
    }

    private static void circularDequeAgainstArrayDeque() {
        Random rnd = new Random(4);
        CircularDeque<Integer> mine = new CircularDeque<>();
        ArrayDeque<Integer> ref = new ArrayDeque<>();
        for (int step = 0; step < 20_000; step++) {
            int op = rnd.nextInt(4);
            if (op == 0) {
                mine.addFirst(step);
                ref.addFirst(step);
            } else if (op == 1) {
                mine.addLast(step);
                ref.addLast(step);
            } else if (!ref.isEmpty() && op == 2) {
                Check.assertEquals(ref.removeFirst(), mine.removeFirst(), "deque removeFirst");
            } else if (!ref.isEmpty()) {
                Check.assertEquals(ref.removeLast(), mine.removeLast(), "deque removeLast");
            }
        }
        mine.checkInvariants();
        Check.assertEquals(ref.size(), mine.size(), "deque size");
        Check.assertThrows(IllegalArgumentException.class, () -> mine.addLast(null), "deque rejects null");
    }

    private static void arrayPatterns() {
        long[] p = ArrayPatterns.prefixSums(new int[] {3, 1, 4, 1, 5});
        Check.assertEquals(6L, ArrayPatterns.rangeSum(p, 1, 3), "range sum 1..3");
        Check.assertTrue(java.util.Arrays.equals(new int[] {1, 3},
                ArrayPatterns.pairWithSum(new int[] {1, 2, 4, 7, 11}, 9)), "two pointers");
        Check.assertEquals(12L, ArrayPatterns.maxWindowSum(new int[] {1, 5, 2, 3, 7, 1}, 3), "window sum");
        Check.assertEquals(3, ArrayPatterns.longestUniqueSubstring("abcabcbb"), "longest unique substring");
        Check.assertEquals(6L, ArrayPatterns.maxSubarraySum(new int[] {-2, 1, -3, 4, -1, 2, 1, -5, 4}), "Kadane");
        Check.assertEquals(-1L, ArrayPatterns.maxSubarraySum(new int[] {-3, -1, -2}), "Kadane all negative");
        int[] flag = {2, 0, 1, 2, 1, 0};
        ArrayPatterns.partitionThreeWay(flag, 1);
        Check.assertTrue(java.util.Arrays.equals(new int[] {0, 0, 1, 1, 2, 2}, flag), "Dutch flag");
        int[] rot = {1, 2, 3, 4, 5};
        ArrayPatterns.rotateRightInPlace(rot, 7);
        Check.assertTrue(java.util.Arrays.equals(new int[] {4, 5, 1, 2, 3}, rot), "rotate by 7 == rotate by 2");
        Check.assertTrue(java.util.Arrays.equals(new int[] {1, 2, 2, 3, 4},
                ArrayPatterns.mergeSorted(new int[] {1, 2, 4}, new int[] {2, 3})), "merge sorted");
        int[][] m = ArrayPatterns.rotateClockwise(new int[][] {{1, 2}, {3, 4}});
        Check.assertTrue(java.util.Arrays.deepEquals(new int[][] {{3, 1}, {4, 2}}, m), "rotate matrix");
        Check.assertThrows(IllegalArgumentException.class,
                () -> ArrayPatterns.rotateClockwise(new int[][] {{1, 2}, {3}}), "jagged matrix rejected");
    }
}
