package dsa.linear;

import dsa.adt.Queue;

import java.util.Iterator;
import java.util.NoSuchElementException;

/**
 * FIFO queue on singly linked nodes: enqueue at the tail, dequeue at the head.
 *
 * <p>Why this direction: removing from the head of a singly linked list is O(1), removing from the tail is O(n)
 * (no back pointer). So the end we remove from must be the head.
 *
 * <p>Every operation is O(1) worst case — no resizing spikes. That makes linked queues useful when latency must be
 * predictable; otherwise {@link CircularDeque} is faster and smaller.
 *
 * @param <E> element type
 */
public final class LinkedQueue<E> implements Queue<E> {

    private static final class Node<E> {
        final E item;
        Node<E> next;

        Node(E item) { this.item = item; }
    }

    private Node<E> head; // dequeue side
    private Node<E> tail; // enqueue side
    private int size;

    @Override
    public void enqueue(E item) {
        Node<E> node = new Node<>(item);
        if (tail == null) {
            head = node;
        } else {
            tail.next = node;
        }
        tail = node;
        size++;
    }

    @Override
    public E dequeue() {
        if (head == null) {
            throw new NoSuchElementException("queue underflow");
        }
        E item = head.item;
        Node<E> old = head;
        head = head.next;
        old.next = null;
        if (head == null) {
            tail = null; // the classic bug: forgetting this leaves tail pointing at a removed node
        }
        size--;
        return item;
    }

    @Override
    public E peek() {
        if (head == null) {
            throw new NoSuchElementException("queue is empty");
        }
        return head.item;
    }

    @Override
    public int size() { return size; }

    @Override
    public Iterator<E> iterator() {
        return new Iterator<>() {
            private Node<E> cur = head;

            @Override
            public boolean hasNext() { return cur != null; }

            @Override
            public E next() {
                if (cur == null) {
                    throw new NoSuchElementException();
                }
                E item = cur.item;
                cur = cur.next;
                return item;
            }
        };
    }
}
