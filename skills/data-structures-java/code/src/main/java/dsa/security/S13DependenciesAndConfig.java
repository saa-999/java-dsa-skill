package dsa.security;

import java.io.IOException;
import java.io.InputStream;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;

/**
 * S13 — Dependencies, integrity and configuration (OWASP A02:2025 Security Misconfiguration, A03:2025 Software Supply
 * Chain Failures, A08:2025 Software or Data Integrity Failures). Explanations:
 * references/security/13-dependencies-and-config.md.
 */
public final class S13DependenciesAndConfig {

    private S13DependenciesAndConfig() { }

    // S13-01 Known-vulnerable or unmaintained components (CWE-1395, CWE-1104) -----------------------------------

    /** Minimal version comparison for "major.minor.patch". */
    static int compareVersions(String a, String b) {
        String[] x = a.split("\\.");
        String[] y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int xi = i < x.length ? Integer.parseInt(x[i]) : 0;
            int yi = i < y.length ? Integer.parseInt(y[i]) : 0;
            if (xi != yi) {
                return Integer.compare(xi, yi);
            }
        }
        return 0;
    }

    /** VULNERABLE: no policy — whatever version is on the classpath is used, however old. */
    public static boolean vulnerableAccept(String library, String version) {
        return true;
    }

    /**
     * FIXED (illustration of a build-time gate): refuse versions below the first fixed release of known advisories.
     * In practice this is done by tooling — OWASP Dependency-Check, GitHub Dependabot, Snyk, `mvn versions:display-dependency-updates`
     * — run in CI, with an SBOM (CycloneDX/SPDX) so you know what you ship.
     */
    public static boolean fixedAccept(String library, String version, Map<String, String> minimumSafeVersions) {
        String minimum = minimumSafeVersions.get(library);
        return minimum == null || compareVersions(version, minimum) >= 0;
    }

    // S13-02 Download without integrity check (CWE-494) ---------------------------------------------------------

    /** VULNERABLE: a plugin/update is executed as downloaded; a compromised mirror or MITM replaces it. */
    public static byte[] vulnerableLoadPlugin(InputStream download) throws IOException {
        return download.readAllBytes();
    }

    /** FIXED: verify a pinned SHA-256 (or better, a signature) before using the bytes. */
    public static byte[] fixedLoadPlugin(InputStream download, String expectedSha256Hex) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes;
            try (DigestInputStream in = new DigestInputStream(download, md)) {
                bytes = in.readAllBytes();
            }
            byte[] expected = HexFormat.of().parseHex(expectedSha256Hex);
            if (!MessageDigest.isEqual(expected, md.digest())) {
                throw new SecurityException("integrity check failed");
            }
            return bytes;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e); // every JDK must provide it
        }
    }

    // S13-03 Debug features left in production (CWE-489, CERT ENV06-J) -----------------------------------------

    /** VULNERABLE: a hidden "debug=1" parameter dumps configuration, or a test login bypass stays enabled. */
    public static String vulnerableHandle(Map<String, String> params, Map<String, String> config) {
        if ("1".equals(params.get("debug"))) {
            return config.toString();
        }
        return "ok";
    }

    /** FIXED: debug endpoints are not compiled/deployed in production builds, and never controlled by request input. */
    public static String fixedHandle(Map<String, String> params) {
        return "ok";
    }

    // S13-04 Insecure defaults (CWE-1188) -----------------------------------------------------------------------

    /** VULNERABLE: secure features are opt-in, so every forgotten setting is an open door. */
    public record VulnerableServerConfig(boolean tls, boolean auth, String adminPassword) {
        public static VulnerableServerConfig defaults() {
            return new VulnerableServerConfig(false, false, "admin");
        }
    }

    /** FIXED: secure by default; insecure options require explicit, logged opt-out; no default credentials. */
    public record FixedServerConfig(boolean tls, boolean auth) {
        public static FixedServerConfig defaults() {
            return new FixedServerConfig(true, true);
        }
    }

    // S13-05 Security decisions based on untrusted environment input (CWE-807, CERT ENV02-J) --------------------

    /** VULNERABLE: whoever starts the process can set USER=admin. */
    public static boolean vulnerableIsAdmin(Map<String, String> env) {
        return "admin".equals(env.get("USER"));
    }

    /** FIXED: identity comes from an authenticated principal, not from environment variables or headers like X-User. */
    public static boolean fixedIsAdmin(S10AuthAndAccess.User authenticated) {
        return authenticated != null && authenticated.roles().contains("ADMIN");
    }
}
