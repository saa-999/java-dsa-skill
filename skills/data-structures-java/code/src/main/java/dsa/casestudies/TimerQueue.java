package dsa.casestudies;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.PriorityQueue;

/**
 * Timers that can be scheduled and cancelled: retries, session timeouts, delayed jobs.
 *
 * <h2>Design (see references/examples/design-case-studies.md §8)</h2>
 * Cancellation is the hard part: most timeouts are cancelled before they fire (the request succeeded).
 * <ul>
 *   <li>{@code PriorityQueue.remove(Object)}: O(n) per cancel. Too slow when cancels dominate.</li>
 *   <li>Indexed heap (each entry knows its array slot): O(log n) cancel, more code.</li>
 *   <li><b>Lazy deletion (chosen)</b>: cancel only marks the entry, O(1); marked entries are skipped when they
 *       reach the top. Risk: a heap full of dead entries (a memory leak). Fix: when dead entries outnumber live
 *       ones, rebuild the heap from the live ones in O(n). Each rebuild is paid for by the cancels before it,
 *       so cancel stays O(1) amortized.</li>
 *   <li>Hashed timing wheel (Varghese and Lauck, 1987): O(1) schedule and cancel when timeouts fall in a known
 *       range; what Netty and Kafka use. More parameters to tune.</li>
 * </ul>
 * Timers due at the same time fire in schedule order (a sequence number breaks ties), so behaviour is
 * deterministic.
 *
 * <p>Not thread-safe.
 *
 * @param <T> the payload delivered when the timer fires
 */
public final class TimerQueue<T> {

    /** Returned by {@link #schedule}; pass it to {@link #cancel}. */
    public static final class Handle<T> {
        private final long due;
        private final long seq;
        private final T payload;
        private final TimerQueue<T> owner;
        private boolean done; // fired or cancelled

        private Handle(long due, long seq, T payload, TimerQueue<T> owner) {
            this.due = due;
            this.seq = seq;
            this.payload = payload;
            this.owner = owner;
        }

        public long due() {
            return due;
        }
    }

    private final PriorityQueue<Handle<T>> heap = new PriorityQueue<>((a, b) -> {
        int c = Long.compare(a.due, b.due);
        return c != 0 ? c : Long.compare(a.seq, b.seq);
    });
    private long nextSeq;
    private int live;

    /** O(log n). */
    public Handle<T> schedule(long due, T payload) {
        Objects.requireNonNull(payload, "payload");
        Handle<T> h = new Handle<>(due, nextSeq++, payload, this);
        heap.add(h);
        live++;
        return h;
    }

    /**
     * O(1) amortized.
     *
     * @return true if the timer was pending and is now cancelled; false if it already fired or was cancelled
     */
    public boolean cancel(Handle<T> handle) {
        Objects.requireNonNull(handle, "handle");
        if (handle.owner != this) {
            throw new IllegalArgumentException("handle belongs to another TimerQueue");
        }
        if (handle.done) {
            return false;
        }
        handle.done = true;
        live--;
        int dead = heap.size() - live;
        if (dead > 64 && dead > live) {
            compact();
        }
        return true;
    }

    /** Removes and returns the payloads of all live timers due at or before {@code now}, in firing order. */
    public List<T> pollDue(long now) {
        List<T> fired = new ArrayList<>();
        while (!heap.isEmpty() && heap.peek().due <= now) {
            Handle<T> h = heap.poll();
            if (!h.done) {
                h.done = true;
                live--;
                fired.add(h.payload);
            }
        }
        return fired;
    }

    /** Pending (not fired, not cancelled) timers. */
    public int size() {
        return live;
    }

    /** Entries physically in the heap, dead ones included; tests use it to check that memory stays bounded. */
    int heapSize() {
        return heap.size();
    }

    private void compact() {
        List<Handle<T>> keep = new ArrayList<>(live);
        for (Handle<T> h : heap) {
            if (!h.done) {
                keep.add(h);
            }
        }
        heap.clear();
        heap.addAll(keep);
    }

    void checkInvariants() {
        int counted = 0;
        for (Handle<T> h : heap) {
            if (!h.done) {
                counted++;
            }
        }
        if (counted != live) {
            throw new IllegalStateException("live count " + live + " but heap holds " + counted);
        }
    }
}
