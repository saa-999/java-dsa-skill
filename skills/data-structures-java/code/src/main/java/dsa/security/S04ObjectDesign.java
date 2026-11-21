package dsa.security;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * S04 — Object design and encapsulation weaknesses. Explanations: references/security/04-object-design.md.
 *
 * <p>Encapsulation is a security boundary: if callers can reach your internal state, they can break your invariants,
 * including the ones your security checks rely on.
 */
public final class S04ObjectDesign {

    private S04ObjectDesign() { }

    // S04-01 Public mutable field (CWE-766, CERT OBJ01-J) -------------------------------------------------------

    /** VULNERABLE: anyone can set balance = 1_000_000 or a negative value; no validation is possible. */
    public static final class VulnerableAccount {
        public long balance;
    }

    /** FIXED: private state, behaviour-based API that enforces invariants. */
    public static final class FixedAccount {
        private long balance;

        public long balance() { return balance; }

        public void deposit(long amount) {
            if (amount <= 0) {
                throw new IllegalArgumentException("amount must be positive");
            }
            balance = Math.addExact(balance, amount);
        }
    }

    // S04-02 Public static non-final field (CWE-500, CERT OBJ10-J) ----------------------------------------------

    /** VULNERABLE: any code (including a plugin) can change the global limit. */
    public static int vulnerableMaxLoginAttempts = 5;

    /** FIXED: a constant. */
    public static final int FIXED_MAX_LOGIN_ATTEMPTS = 5;

    // S04-03 Public static final array (CWE-582) ----------------------------------------------------------------

    /** VULNERABLE: final protects the reference, not the contents: VULNERABLE_ADMINS[0] = "attacker" works. */
    public static final String[] VULNERABLE_ADMINS = {"saud"};

    private static final String[] ADMINS = {"saud"};

    /** FIXED: expose an unmodifiable list (or a copy of the array). */
    public static final List<String> FIXED_ADMINS = List.of(ADMINS);

    // S04-04 Returning a reference to internal mutable state (CWE-495, CWE-375, CERT OBJ05-J) -------------------

    /** VULNERABLE: callers can add themselves to the member list or change the creation date. */
    public static final class VulnerableGroup {
        private final List<String> members = new ArrayList<>();
        private final Date created = new Date();

        public List<String> members() { return members; }

        public Date created() { return created; }
    }

    /** FIXED: unmodifiable view or copy; immutable types (Instant) instead of mutable Date. */
    public static final class FixedGroup {
        private final List<String> members = new ArrayList<>();
        private final java.time.Instant created = java.time.Instant.now();

        public void addMember(String name) { members.add(Objects.requireNonNull(name)); }

        public List<String> members() { return Collections.unmodifiableList(members); }

        public java.time.Instant created() { return created; }
    }

    // S04-05 Storing a caller's mutable object (CWE-496, CWE-374, CERT OBJ06-J) ---------------------------------

    /** VULNERABLE: the caller keeps the array and can change the "validated" permissions after construction. */
    public static final class VulnerablePermissions {
        private final String[] allowed;

        public VulnerablePermissions(String[] allowed) {
            for (String a : allowed) {
                if (a.equals("root")) {
                    throw new IllegalArgumentException("root not allowed");
                }
            }
            this.allowed = allowed;
        }

        public boolean has(String p) { return Arrays.asList(allowed).contains(p); }
    }

    /** FIXED: copy first, then validate the copy (prevents TOCTOU), store only the copy. */
    public static final class FixedPermissions {
        private final List<String> allowed;

        public FixedPermissions(String[] allowed) {
            List<String> copy = List.of(allowed.clone()); // immutable copy; also rejects null elements
            if (copy.contains("root")) {
                throw new IllegalArgumentException("root not allowed");
            }
            this.allowed = copy;
        }

        public boolean has(String p) { return allowed.contains(p); }
    }

    // S04-06 equals without hashCode (CWE-581, CERT MET09-J) ----------------------------------------------------

    /** VULNERABLE: two equal tokens have different hash codes, so a HashSet holds "duplicates" and lookups miss. */
    @SuppressWarnings("overrides") // intentionally vulnerable: javac -Xlint flags exactly this mistake
    public static final class VulnerableToken {
        private final String value;

        public VulnerableToken(String value) { this.value = value; }

        @Override
        public boolean equals(Object o) { return o instanceof VulnerableToken t && t.value.equals(value); }
        // hashCode() not overridden: identity hash
    }

    /** FIXED: a record generates consistent equals and hashCode. */
    public record FixedToken(String value) { }

    // S04-07 Asymmetric equals across subclasses (CWE-697, CERT MET08-J) ----------------------------------------

    /** VULNERABLE: base.equals(sub) is true but sub.equals(base) is false — sets and maps behave unpredictably. */
    public static class VulnerablePoint {
        protected final int x;
        protected final int y;

        public VulnerablePoint(int x, int y) {
            this.x = x;
            this.y = y;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof VulnerablePoint p && p.x == x && p.y == y;
        }

        @Override
        public int hashCode() { return Objects.hash(x, y); }
    }

    public static final class VulnerableColorPoint extends VulnerablePoint {
        private final String color;

        public VulnerableColorPoint(int x, int y, String color) {
            super(x, y);
            this.color = color;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof VulnerableColorPoint p && p.x == x && p.y == y && p.color.equals(color);
        }

        @Override
        public int hashCode() { return Objects.hash(x, y, color); }
    }

    /** FIXED: value classes are final (records), and extra state is added by composition, not subclassing. */
    public record FixedPoint(int x, int y) { }

    public record FixedColorPoint(FixedPoint point, String color) { }

    // S04-08 Comparing strings with == (CWE-597) ----------------------------------------------------------------

    /** VULNERABLE: == compares references; a role read from input is a different object than the literal. */
    public static boolean vulnerableIsAdmin(String role) {
        return role == "admin";
    }

    /** FIXED: equals, with the constant first so a null role cannot throw. */
    public static boolean fixedIsAdmin(String role) {
        return "admin".equals(role);
    }

    // S04-09 Comparing boxed values with == (CWE-595, CERT EXP03-J) ---------------------------------------------

    /** VULNERABLE: true for values in the Integer cache (−128..127), false above — a bug that hides in tests. */
    public static boolean vulnerableSameId(Integer a, Integer b) {
        return a == b;
    }

    /** FIXED. */
    public static boolean fixedSameId(Integer a, Integer b) {
        return Objects.equals(a, b);
    }

    // S04-10 Arrays compared with equals (CWE-595, CERT EXP02-J) ------------------------------------------------

    /** VULNERABLE: arrays inherit identity equals; two identical PIN arrays are "different". */
    public static boolean vulnerableSamePin(char[] a, char[] b) {
        return a.equals(b);
    }

    /** FIXED: compare contents (for secrets also use a constant-time comparison, see S09-08). */
    public static boolean fixedSamePin(char[] a, char[] b) {
        return Arrays.equals(a, b);
    }

    // S04-11 Constructor calls an overridable method (CERT MET05-J) ---------------------------------------------

    /** VULNERABLE: the subclass override runs before the subclass's fields are initialised. */
    @SuppressWarnings("this-escape") // intentionally vulnerable: javac -Xlint (JDK 21+) flags exactly this mistake
    public static class VulnerableBase {
        protected VulnerableBase() {
            init();
        }

        protected void init() { }
    }

    public static final class VulnerableChild extends VulnerableBase {
        private final List<String> log = new ArrayList<>();
        private boolean sawNull;

        @Override
        protected void init() {
            sawNull = (log == null); // runs during super(): log is still null here
        }

        public boolean sawUninitialisedField() { return sawNull; }
    }

    /** FIXED: constructors call only private or final methods; configuration happens after construction. */
    public static final class FixedService {
        private final List<String> log = new ArrayList<>();

        public FixedService() {
            initInternal();
        }

        private void initInternal() { log.add("ready"); }

        public List<String> log() { return List.copyOf(log); }
    }

    // S04-12 'this' escapes during construction (CERT TSM01-J) --------------------------------------------------

    /** A registry that other threads read. */
    public static final List<Object> REGISTRY = Collections.synchronizedList(new ArrayList<>());

    /** VULNERABLE: another thread can see the object in REGISTRY before 'limit' is assigned. */
    public static final class VulnerableListener {
        private final int limit;

        public VulnerableListener(int limit) {
            REGISTRY.add(this);
            this.limit = limit;
        }

        public int limit() { return limit; }
    }

    /** FIXED: finish construction, then publish via a static factory. */
    public static final class FixedListener {
        private final int limit;

        private FixedListener(int limit) { this.limit = limit; }

        public static FixedListener create(int limit) {
            FixedListener l = new FixedListener(limit);
            REGISTRY.add(l);
            return l;
        }

        public int limit() { return limit; }
    }
}
