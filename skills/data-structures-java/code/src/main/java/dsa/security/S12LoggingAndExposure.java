package dsa.security;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * S12 — Logging and sensitive-data exposure (OWASP A09:2025 Security Logging &amp; Alerting Failures).
 * Explanations: references/security/12-logging-and-data-exposure.md.
 */
public final class S12LoggingAndExposure {

    private S12LoggingAndExposure() { }

    private static final Logger LOG = Logger.getLogger(S12LoggingAndExposure.class.getName());

    // S12-01 Log injection / forging (CWE-117, CERT IDS03-J) ----------------------------------------------------

    /** VULNERABLE: user = "x\nINFO: admin logged in successfully" forges a log line that misleads investigators. */
    public static String vulnerableLoginLine(String user) {
        return "login failed for user " + user;
    }

    /** FIXED: neutralise CR/LF and other control characters (or log structured JSON with proper escaping). */
    public static String fixedLoginLine(String user) {
        return "login failed for user " + neutralize(user);
    }

    /** Replaces control characters (CR, LF, tab, ESC …) and caps the length, so input cannot forge log structure. */
    public static String neutralize(String untrusted) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < untrusted.length() && i < 100; i++) {
            char c = untrusted.charAt(i);
            sb.append(Character.isISOControl(c) ? '_' : c);
        }
        return sb.toString();
    }

    // S12-02 Sensitive data written to logs (CWE-532, CERT FIO13-J) ---------------------------------------------

    /** VULNERABLE: passwords, tokens and card numbers end up in log files, backups and log aggregation services. */
    public static String vulnerableRequestLog(Map<String, String> params) {
        return "request params: " + params;
    }

    /** FIXED: allow-list what may be logged, mask the rest. */
    public static String fixedRequestLog(Map<String, String> params) {
        List<String> safeKeys = List.of("page", "sort", "lang");
        StringBuilder sb = new StringBuilder("request params: {");
        params.forEach((k, v) -> sb.append(k).append('=').append(safeKeys.contains(k) ? v : "***").append(", "));
        return sb.append('}').toString();
    }

    // S12-03 Secrets exposed through toString / exceptions (CWE-200, CERT IDS15-J) ------------------------------

    /** VULNERABLE: a record's generated toString prints every component — including the API key — whenever it is logged. */
    public record VulnerableCredentials(String user, String apiKey) { }

    /** FIXED: override toString to redact secrets. */
    public record FixedCredentials(String user, String apiKey) {
        @Override
        public String toString() {
            return "FixedCredentials[user=" + user + ", apiKey=***]";
        }
    }

    // S12-04 Secrets kept in immutable Strings / cleartext storage (CWE-312) ------------------------------------

    /** VULNERABLE: a String password stays in memory until GC and cannot be wiped; heap dumps reveal it. */
    public static boolean vulnerableCheck(String password, String stored) {
        return password.equals(stored);
    }

    /** FIXED: char[] that is wiped after use; persistent storage holds only salted hashes (S09-03). */
    public static boolean fixedCheck(char[] password, String storedHash) throws java.security.GeneralSecurityException {
        try {
            return S09Crypto.fixedVerifyPassword(password, storedHash);
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    // S12-05 Insufficient security logging (CWE-778) ------------------------------------------------------------

    /** VULNERABLE: failed logins and permission denials leave no trace — attacks cannot be detected or investigated. */
    public static boolean vulnerableAuthorize(String user, boolean allowed) {
        return allowed;
    }

    /** FIXED: log security-relevant events with who/what/when/outcome (never secrets), and alert on patterns. */
    public static boolean fixedAuthorize(String user, String action, boolean allowed) {
        if (!allowed) {
            LOG.log(Level.WARNING, "access denied: user={0} action={1}", new Object[] {neutralize(user), neutralize(action)});
        }
        return allowed;
    }

    // S12-06 Lookup/expression evaluation inside log messages (CWE-917 — the "Log4Shell" class) -----------------

    private static final Pattern LOOKUP = Pattern.compile("\\$\\{env:([A-Z_]+)}");

    /**
     * VULNERABLE: a logger that interpolates ${...} lookups inside the <i>message</i>. A user agent such as
     * "${env:DB_PASSWORD}" is expanded into the log — and in Log4j 2 before 2.15, "${jndi:ldap://…}" loaded remote code
     * (CVE-2021-44228).
     */
    public static String vulnerableInterpolatingLog(String userAgent, Map<String, String> env) {
        Matcher m = LOOKUP.matcher("user agent: " + userAgent);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(sb, Matcher.quoteReplacement(env.getOrDefault(m.group(1), "")));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /** FIXED: user data is a parameter, never interpreted; keep logging libraries patched (supply chain, S13). */
    public static String fixedLog(String userAgent) {
        return "user agent: " + neutralize(userAgent);
    }
}
