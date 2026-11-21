package dsa.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * S10 — Authentication, authorization and secrets (OWASP A01:2025 Broken Access Control, A07:2025 Authentication
 * Failures). Explanations: references/security/10-auth-and-access.md.
 *
 * <p>Framework-free on purpose: the {@link User} and {@link Document} records stand in for whatever your web
 * framework provides. The rules are the same in Spring, Jakarta EE or anything else.
 */
public final class S10AuthAndAccess {

    private S10AuthAndAccess() { }

    public record User(String id, Set<String> roles) { }

    public record Document(String id, String ownerId, String content) { }

    // S10-01 Missing authorization (CWE-862) --------------------------------------------------------------------

    /** VULNERABLE: any logged-in user can delete any account — the check was simply never written. */
    public static boolean vulnerableDeleteAccount(User caller, String accountId, Map<String, ?> accounts) {
        return accounts.remove(accountId) != null;
    }

    /** FIXED: deny by default; check the permission on the server for every sensitive action. */
    public static boolean fixedDeleteAccount(User caller, String accountId, Map<String, ?> accounts) {
        if (caller == null || !caller.roles().contains("ADMIN")) {
            throw new SecurityException("forbidden");
        }
        return accounts.remove(accountId) != null;
    }

    // S10-02 Insecure direct object reference (CWE-639) ---------------------------------------------------------

    /** VULNERABLE: GET /documents/1235 — changing the id in the URL returns someone else's document. */
    public static Document vulnerableGetDocument(User caller, String docId, Map<String, Document> store) {
        return store.get(docId);
    }

    /** FIXED: check ownership (or a sharing rule) for the specific object, not just "is logged in". */
    public static Document fixedGetDocument(User caller, String docId, Map<String, Document> store) {
        Document d = store.get(docId);
        if (d == null || !d.ownerId().equals(caller.id())) {
            throw new SecurityException("not found"); // same answer for "absent" and "not yours": no enumeration
        }
        return d;
    }

    // S10-03 Authorization decided by client-controlled data (CWE-863, CERT IDS14-J) ----------------------------

    /** VULNERABLE: trusts an "isAdmin=true" hidden field / cookie / JWT claim the server never verified. */
    public static boolean vulnerableCanApprove(Map<String, String> requestParams) {
        return "true".equals(requestParams.get("isAdmin"));
    }

    /** FIXED: roles come from the server-side session or a verified token, never from request parameters. */
    public static boolean fixedCanApprove(User authenticatedUser) {
        return authenticatedUser.roles().contains("APPROVER");
    }

    // S10-04 Hard-coded credentials (CWE-798, CERT MSC03-J) -----------------------------------------------------

    /** VULNERABLE: the password ships in every copy of the binary and lives forever in version control. */
    public static String vulnerableDbPassword() {
        return "S3cr3t!2026";
    }

    /** FIXED: injected at deploy time (secret manager, environment, mounted file); rotated; fail closed when missing. */
    public static char[] fixedDbPassword(Map<String, String> environment) {
        String v = environment.get("DB_PASSWORD");
        if (v == null || v.isEmpty()) {
            throw new IllegalStateException("DB_PASSWORD not configured");
        }
        return v.toCharArray();
    }

    // S10-05 Missing authentication for a critical function (CWE-306) -------------------------------------------

    /** VULNERABLE: an "internal" admin endpoint reachable without logging in (security through obscurity). */
    public static String vulnerableResetAllPasswords(User callerOrNull) {
        return "all passwords reset";
    }

    /** FIXED: every entry point authenticates; critical actions also require re-authentication or a second factor. */
    public static String fixedResetAllPasswords(User caller, boolean recentlyReauthenticated) {
        if (caller == null) {
            throw new SecurityException("authentication required");
        }
        if (!caller.roles().contains("ADMIN") || !recentlyReauthenticated) {
            throw new SecurityException("forbidden");
        }
        return "all passwords reset";
    }

    // S10-06 No limit on authentication attempts (CWE-307) ------------------------------------------------------

    /** VULNERABLE: unlimited guesses allow brute force and credential stuffing. */
    public static boolean vulnerableLogin(String user, String password, Map<String, String> passwords) {
        return Objects.equals(passwords.get(user), password);
    }

    /** FIXED: per-account and per-source throttling with growing delays/lockout windows (plus MFA, breached-password checks). */
    public static final class LoginThrottle {
        private final Map<String, int[]> failures = new ConcurrentHashMap<>();
        private final Map<String, Instant> lockedUntil = new ConcurrentHashMap<>();
        private final Clock clock;

        public LoginThrottle(Clock clock) { this.clock = clock; }

        public boolean allowed(String account) {
            Instant until = lockedUntil.get(account);
            return until == null || clock.instant().isAfter(until);
        }

        public void recordFailure(String account) {
            int n = failures.computeIfAbsent(account, a -> new int[1])[0]++ + 1;
            if (n >= 5) {
                long minutes = Math.min(60, 1L << Math.min(n - 5, 6)); // 1, 2, 4 … up to 60 minutes
                lockedUntil.put(account, clock.instant().plus(Duration.ofMinutes(minutes)));
            }
        }

        public void recordSuccess(String account) {
            failures.remove(account);
            lockedUntil.remove(account);
        }
    }

    // S10-07 Session fixation (CWE-384) -------------------------------------------------------------------------

    /** A minimal session store: session id → user id. */
    public static final class Sessions {
        final Map<String, String> byId = new ConcurrentHashMap<>();

        /** VULNERABLE: keeps the pre-login session id, which an attacker may have planted in the victim's browser. */
        public String vulnerableLogin(String existingSessionId, String userId) {
            byId.put(existingSessionId, userId);
            return existingSessionId;
        }

        /** FIXED: invalidate the old id and issue a fresh random one at every privilege change. */
        public String fixedLogin(String existingSessionId, String userId) {
            if (existingSessionId != null) {
                byId.remove(existingSessionId);
            }
            String fresh = S09Crypto.fixedResetToken();
            byId.put(fresh, userId);
            return fresh;
        }
    }

    // S10-08 Weak password requirements (CWE-521) ---------------------------------------------------------------

    /** VULNERABLE: "1234" is accepted. */
    public static boolean vulnerablePasswordOk(String pw) {
        return pw != null && pw.length() >= 4;
    }

    /**
     * FIXED (NIST SP 800-63B Rev. 4, 2025): at least 15 characters when the password is the only factor (8 is the floor
     * only when it is part of MFA), allow long passphrases (at least 64), no composition rules, block common/breached ones.
     * NIST counts Unicode code points, not UTF-16 chars.
     */
    public static boolean fixedPasswordOk(String pw, Set<String> breachedOrCommon) {
        if (pw == null) {
            return false;
        }
        int length = pw.codePointCount(0, pw.length());
        return length >= 15 && length <= 128 && !breachedOrCommon.contains(pw.toLowerCase(java.util.Locale.ROOT));
    }

    // S10-09 Mass assignment (CWE-915) --------------------------------------------------------------------------

    /** A mutable profile as an ORM entity might look. */
    public static final class Profile {
        String displayName;
        String email;
        String role = "USER";

        public String role() { return role; }

        public String displayName() { return displayName; }
    }

    /** VULNERABLE: binds every request field onto the entity — "role=ADMIN" in the form makes the user an admin. */
    public static void vulnerableUpdate(Profile p, Map<String, String> form) {
        form.forEach((k, v) -> {
            switch (k) {
                case "displayName" -> p.displayName = v;
                case "email" -> p.email = v;
                case "role" -> p.role = v;
                default -> { }
            }
        });
    }

    /** FIXED: an explicit allow-list of editable fields (or a dedicated request DTO without sensitive fields). */
    public static void fixedUpdate(Profile p, Map<String, String> form) {
        if (form.containsKey("displayName")) {
            p.displayName = form.get("displayName");
        }
        if (form.containsKey("email")) {
            p.email = form.get("email");
        }
        // role is never taken from user input
    }
}
