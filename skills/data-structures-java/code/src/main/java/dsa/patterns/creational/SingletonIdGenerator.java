package dsa.patterns.creational;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Singleton (GoF p. 127): exactly one instance, with a global access point.
 *
 * <p>The best Java form is a single-element enum (Effective Java item 3): the JVM guarantees one instance, thread-safe
 * lazy class initialisation, and protection against reflection and serialization attacks that can create a second
 * instance of a class-based singleton (CERT MSC07-J).
 *
 * <p>The counter is an {@link AtomicLong}: {@code id++} on a plain long field is three steps (read, add, write), so two
 * threads can receive the same id (CERT VNA02-J, CWE-362).
 *
 * <p>Use sparingly. A singleton is global mutable state: it hides dependencies, couples every caller to one concrete
 * class, and makes tests interfere with each other. Prefer creating one instance at startup and passing it to the
 * objects that need it (dependency injection). Reasonable uses: truly process-wide, stateless or append-only services.
 */
public enum SingletonIdGenerator {
    INSTANCE;

    private final AtomicLong next = new AtomicLong(1);

    /** Thread-safe, never returns the same id twice (until 2^63 ids). */
    public long nextId() {
        return next.getAndIncrement();
    }
}
