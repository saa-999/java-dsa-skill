package dsa.tests;

import java.util.Objects;

/**
 * A deliberately tiny assertion helper so the project builds and tests with nothing but a JDK.
 *
 * <p>Why not JUnit? JUnit is the right choice in a real project. Here the goal is that the skill's
 * code runs anywhere, offline, with one {@code javac} call. The API mirrors JUnit 5 names
 * ({@code assertEquals}, {@code assertThrows}) so moving the tests to JUnit later is mechanical.
 */
public final class Check {

    private static int passed;
    private static int failed;

    private Check() { }

    /** Functional interface for code that is expected to throw. */
    @FunctionalInterface
    public interface ThrowingRunnable {
        void run() throws Exception;
    }

    public static void assertTrue(boolean condition, String message) {
        if (condition) {
            passed++;
        } else {
            fail(message);
        }
    }

    public static void assertFalse(boolean condition, String message) {
        assertTrue(!condition, message);
    }

    public static void assertEquals(Object expected, Object actual, String message) {
        // Objects.equals handles null on either side, so a null result does not crash the checker itself.
        if (Objects.equals(expected, actual)) {
            passed++;
        } else {
            fail(message + " (expected <" + expected + "> but was <" + actual + ">)");
        }
    }

    public static void assertNear(double expected, double actual, double tolerance, String message) {
        if (Math.abs(expected - actual) <= tolerance) {
            passed++;
        } else {
            fail(message + " (expected ~" + expected + " but was " + actual + ")");
        }
    }

    public static <T extends Throwable> void assertThrows(Class<T> type, ThrowingRunnable code, String message) {
        try {
            code.run();
            fail(message + " (nothing was thrown, expected " + type.getSimpleName() + ")");
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                passed++;
            } else {
                fail(message + " (expected " + type.getSimpleName() + " but got " + t + ")");
            }
        }
    }

    private static void fail(String message) {
        failed++;
        System.out.println("  FAIL: " + message);
    }

    static int passed() { return passed; }

    static int failed() { return failed; }
}
