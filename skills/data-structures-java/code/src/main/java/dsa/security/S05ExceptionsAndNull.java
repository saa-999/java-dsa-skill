package dsa.security;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.locks.Lock;

/**
 * S05 — Null handling and exceptional conditions (OWASP A10:2025 Mishandling of Exceptional Conditions).
 * Explanations: references/security/05-null-and-exceptions.md.
 */
public final class S05ExceptionsAndNull {

    private S05ExceptionsAndNull() { }

    // S05-01 NULL dereference / unchecked null return (CWE-476, CWE-690, CERT EXP01-J) --------------------------

    /** VULNERABLE: an unknown user makes get() return null; unboxing throws NullPointerException (a crash/DoS). */
    public static int vulnerableCredits(Map<String, Integer> credits, String user) {
        return credits.get(user);
    }

    /** FIXED: decide the absent case explicitly. */
    public static int fixedCredits(Map<String, Integer> credits, String user) {
        return credits.getOrDefault(user, 0);
    }

    /** FIXED alternative for APIs: make absence part of the type. */
    public static Optional<Integer> fixedFindCredits(Map<String, Integer> credits, String user) {
        return Optional.ofNullable(credits.get(user));
    }

    // S05-02 Swallowed exception (CWE-390, CERT ERR00-J) --------------------------------------------------------

    /** VULNERABLE: the failure disappears; the caller believes the audit record was written. */
    public static boolean vulnerableWriteAudit(Path file, String line) {
        try {
            Files.writeString(file, line);
        } catch (IOException e) {
            // ignored
        }
        return true;
    }

    /** FIXED: propagate (or translate) the exception so callers can react; never report success on failure. */
    public static void fixedWriteAudit(Path file, String line) throws IOException {
        Files.writeString(file, line);
    }

    // S05-03 Catching Exception/Throwable broadly (CWE-396) -----------------------------------------------------

    /** VULNERABLE: catches programming errors and even OutOfMemoryError, then continues in a corrupted state. */
    public static int vulnerableParse(String s) {
        try {
            return Integer.parseInt(s);
        } catch (Throwable t) {
            return 0;
        }
    }

    /** FIXED: catch only the specific, expected exception. */
    public static int fixedParse(String s, int defaultValue) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    // S05-04 Catching NullPointerException to detect null (CWE-395, CERT ERR08-J) -------------------------------

    /** VULNERABLE: hides real bugs anywhere inside the block, and is slow. */
    public static boolean vulnerableIsBlank(String s) {
        try {
            return s.trim().isEmpty();
        } catch (NullPointerException e) {
            return true;
        }
    }

    /** FIXED: test for null explicitly. */
    public static boolean fixedIsBlank(String s) {
        return s == null || s.isBlank();
    }

    // S05-05 return inside finally (CWE-584, CERT ERR04-J) ------------------------------------------------------

    /** VULNERABLE: the return in finally silently discards the exception thrown by the try block. */
    @SuppressWarnings("finally")
    public static boolean vulnerableTransfer(long amount) {
        try {
            if (amount <= 0) {
                throw new IllegalArgumentException("bad amount");
            }
            return true;
        } finally {
            return true;
        }
    }

    /** FIXED: finally only cleans up; it never returns or throws. */
    public static boolean fixedTransfer(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("bad amount");
        }
        return true;
    }

    // S05-06 State not restored after failure (CWE-460, CERT ERR03-J, LCK08-J) ----------------------------------

    /** VULNERABLE: if work throws, the lock is never released and every later caller blocks forever. */
    public static void vulnerableLocked(Lock lock, Runnable work) {
        lock.lock();
        work.run();
        lock.unlock();
    }

    /** FIXED: release in finally. */
    public static void fixedLocked(Lock lock, Runnable work) {
        lock.lock();
        try {
            work.run();
        } finally {
            lock.unlock();
        }
    }

    // S05-07 Exception messages that expose sensitive data (CWE-209, CERT ERR01-J) ------------------------------

    /** VULNERABLE: the full path, account number and stack trace reach the user. */
    public static String vulnerableErrorResponse(Exception e) {
        java.io.StringWriter sw = new java.io.StringWriter();
        e.printStackTrace(new java.io.PrintWriter(sw));
        return "Error: " + e.getMessage() + "\n" + sw;
    }

    /** FIXED: generic message plus a correlation id for the user; details go to the server log only. */
    public static String fixedErrorResponse(Exception e, java.util.logging.Logger log) {
        String id = java.util.UUID.randomUUID().toString();
        log.log(java.util.logging.Level.WARNING, "request failed, id=" + id, e);
        return "Something went wrong. Reference: " + id;
    }

    // S05-08 Assertions used for validation (CWE-20, CERT MET01-J) ----------------------------------------------

    /** VULNERABLE: assertions are disabled by default in production, so the check simply does not run. */
    public static void vulnerableSetAge(int[] holder, int age) {
        assert age >= 0 && age < 150 : "bad age";
        holder[0] = age;
    }

    /** FIXED: always-on validation at public boundaries. */
    public static void fixedSetAge(int[] holder, int age) {
        if (age < 0 || age >= 150) {
            throw new IllegalArgumentException("age out of range: " + age);
        }
        holder[0] = age;
    }

    // S05-09 Ignored return value (CWE-252, CERT EXP00-J) -------------------------------------------------------

    /** VULNERABLE: File.delete() returns false on failure; the "deleted" secret file may still exist. */
    public static void vulnerableDeleteSecret(java.io.File f) {
        f.delete();
    }

    /** FIXED: use an API that throws, or check the result. */
    public static void fixedDeleteSecret(Path p) throws IOException {
        Files.deleteIfExists(Objects.requireNonNull(p));
    }
}
