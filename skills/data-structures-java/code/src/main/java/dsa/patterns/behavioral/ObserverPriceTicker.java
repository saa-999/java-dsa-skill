package dsa.patterns.behavioral;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.DoubleConsumer;

/**
 * Observer (GoF p. 293): a one-to-many dependency — when the subject changes, all registered observers are notified.
 *
 * <p>Example: a price ticker (subject) and any number of listeners (observers) such as a chart, an alert, a logger.
 * The subject knows only the observer interface, not the concrete classes (loose coupling).
 *
 * <p>Engineering details that the textbook version usually omits:
 * <ul>
 *   <li><b>Unsubscribe handle:</b> {@code subscribe} returns an {@link AutoCloseable}. Forgotten listeners are the
 *       classic Java memory leak (the subject keeps them reachable forever, CERT MSC04-J).</li>
 *   <li><b>Safe iteration:</b> {@link CopyOnWriteArrayList} lets a listener unsubscribe during notification without
 *       {@code ConcurrentModificationException}, and is safe across threads. Writes cost O(n), fine for few listeners.</li>
 *   <li><b>Isolation:</b> one failing listener must not stop the others from being notified, and must not break the
 *       subject (TPS03-J spirit: failures must not be silent either — they are counted here).</li>
 * </ul>
 * JDK/ecosystem relatives: {@code java.beans.PropertyChangeSupport}, {@code java.util.concurrent.Flow} (reactive streams).
 */
public final class ObserverPriceTicker {

    private final List<DoubleConsumer> listeners = new CopyOnWriteArrayList<>();
    private volatile double lastPrice;     // volatile: readers on other threads see the latest value (CERT VNA00-J)
    private final AtomicInteger listenerFailures = new AtomicInteger(); // updated from any publishing thread

    public AutoCloseable subscribe(DoubleConsumer listener) {
        Objects.requireNonNull(listener, "listener");
        listeners.add(listener);
        return () -> listeners.remove(listener);
    }

    public void publish(double price) {
        if (!Double.isFinite(price) || price < 0) {
            throw new IllegalArgumentException("invalid price " + price); // NaN would poison every comparison downstream
        }
        lastPrice = price;
        for (DoubleConsumer l : listeners) {
            try {
                l.accept(price);
            } catch (RuntimeException e) {
                listenerFailures.incrementAndGet(); // record and continue; a real system would also log it
            }
        }
    }

    public double lastPrice() { return lastPrice; }

    public int listenerCount() { return listeners.size(); }

    public int listenerFailures() { return listenerFailures.get(); }
}
