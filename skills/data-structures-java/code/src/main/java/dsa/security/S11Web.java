package dsa.security;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * S11 — Web application weaknesses. Framework-free: {@link Response} stands in for the servlet/HTTP response.
 * Explanations: references/security/11-web.md.
 */
public final class S11Web {

    private S11Web() { }

    /** Minimal response model: headers plus a body. */
    public static final class Response {
        public final Map<String, String> headers = new LinkedHashMap<>();
        public String body = "";
    }

    // S11-01 Cross-site scripting (CWE-79) ----------------------------------------------------------------------

    /** VULNERABLE: name = "<script>steal(document.cookie)</script>" runs in every visitor's browser. */
    public static String vulnerableGreetingHtml(String name) {
        return "<p>Hello, " + name + "</p>";
    }

    /** FIXED: context-aware output encoding (HTML body context here); prefer an auto-escaping template engine + CSP. */
    public static String fixedGreetingHtml(String name) {
        return "<p>Hello, " + escapeHtml(name) + "</p>";
    }

    public static String escapeHtml(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#x27;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    // S11-02 Cross-site request forgery (CWE-352) ---------------------------------------------------------------

    /** VULNERABLE: a state-changing POST accepted with only the session cookie, which browsers attach automatically. */
    public static boolean vulnerableTransfer(String sessionUser, Map<String, String> form) {
        return sessionUser != null;
    }

    /** FIXED: require a per-session secret token in the form/header (synchronizer token) and SameSite cookies. */
    public static boolean fixedTransfer(String sessionUser, String sessionCsrfToken, Map<String, String> form) {
        String sent = form.get("csrf");
        if (sessionUser == null || sent == null || sessionCsrfToken == null) {
            return false;
        }
        return MessageDigest.isEqual(sessionCsrfToken.getBytes(StandardCharsets.UTF_8),
                sent.getBytes(StandardCharsets.UTF_8));
    }

    // S11-03 Server-side request forgery (CWE-918) --------------------------------------------------------------

    /** VULNERABLE: "fetch this image URL" lets attackers reach http://169.254.169.254/ (cloud metadata) or internal admin. */
    public static URI vulnerableFetchTarget(String url) {
        return URI.create(url);
    }

    /**
     * FIXED: allow-list schemes and hosts; resolve the host and reject private, loopback, link-local and wildcard addresses;
     * do not follow redirects blindly (re-check every hop). Network-level egress filtering is the second layer.
     */
    public static URI fixedFetchTarget(String url, Set<String> allowedHosts) throws UnknownHostException {
        URI u = URI.create(url);
        if (!"https".equals(u.getScheme()) || u.getHost() == null || !allowedHosts.contains(u.getHost())) {
            throw new SecurityException("destination not allowed");
        }
        for (InetAddress a : InetAddress.getAllByName(u.getHost())) {
            if (a.isLoopbackAddress() || a.isSiteLocalAddress() || a.isLinkLocalAddress() || a.isAnyLocalAddress()) {
                throw new SecurityException("internal address not allowed");
            }
        }
        return u;
    }

    // S11-04 Open redirect (CWE-601) ----------------------------------------------------------------------------

    /** VULNERABLE: /login?next=https://evil.example sends users to a phishing page that looks like a continuation. */
    public static void vulnerableRedirect(Response r, String next) {
        r.headers.put("Location", next);
    }

    /** FIXED: only relative paths on this site (no scheme, no "//" host prefix, no backslashes). */
    public static void fixedRedirect(Response r, String next) {
        boolean safe = next != null && next.startsWith("/") && !next.startsWith("//") && !next.contains("\\")
                && !next.contains("\r") && !next.contains("\n");
        r.headers.put("Location", safe ? next : "/");
    }

    // S11-05 HTTP header injection / response splitting (CWE-113) -----------------------------------------------

    /** VULNERABLE: lang = "en\r\nSet-Cookie: session=attacker" adds a header (or a whole fake response). */
    public static void vulnerableSetLanguage(Response r, String lang) {
        r.headers.put("Content-Language", lang);
    }

    /** FIXED: validate against an allow-list (modern servlet containers also reject CR/LF, but do not rely on it). */
    public static void fixedSetLanguage(Response r, String lang) {
        r.headers.put("Content-Language", Set.of("en", "ar", "fr").contains(lang) ? lang : "en");
    }

    // S11-06 Permissive CORS (CWE-942) --------------------------------------------------------------------------

    /** VULNERABLE: reflects any Origin and allows credentials — every website can read the user's private API data. */
    public static void vulnerableCors(Response r, String origin) {
        r.headers.put("Access-Control-Allow-Origin", origin);
        r.headers.put("Access-Control-Allow-Credentials", "true");
    }

    /** FIXED: an explicit allow-list of origins; Vary: Origin so caches do not mix responses. */
    public static void fixedCors(Response r, String origin, Set<String> trustedOrigins) {
        if (origin != null && trustedOrigins.contains(origin)) {
            r.headers.put("Access-Control-Allow-Origin", origin);
            r.headers.put("Access-Control-Allow-Credentials", "true");
        }
        r.headers.put("Vary", "Origin");
    }

    // S11-07 Session cookie without Secure / HttpOnly / SameSite (CWE-614, CWE-1004) ----------------------------

    /** VULNERABLE: readable by JavaScript (stolen by any XSS) and sent over plain HTTP. */
    public static void vulnerableSetSession(Response r, String id) {
        r.headers.put("Set-Cookie", "SESSION=" + id);
    }

    /** FIXED. __Host- prefix also forces Secure, Path=/ and no Domain attribute. */
    public static void fixedSetSession(Response r, String id) {
        r.headers.put("Set-Cookie", "__Host-SESSION=" + id + "; Path=/; Secure; HttpOnly; SameSite=Lax");
    }

    // S11-08 Clickjacking (CWE-1021) ----------------------------------------------------------------------------

    /** VULNERABLE: no framing policy — the page can be loaded invisibly inside an attacker's page and clicked through. */
    public static void vulnerableHeaders(Response r) {
        r.headers.put("Content-Type", "text/html; charset=UTF-8");
    }

    /** FIXED: forbid framing (CSP frame-ancestors; X-Frame-Options for old browsers) and add a baseline of security headers. */
    public static void fixedHeaders(Response r) {
        r.headers.put("Content-Type", "text/html; charset=UTF-8");
        r.headers.put("Content-Security-Policy", "default-src 'self'; frame-ancestors 'none'");
        r.headers.put("X-Frame-Options", "DENY");
        r.headers.put("X-Content-Type-Options", "nosniff");
        r.headers.put("Referrer-Policy", "strict-origin-when-cross-origin");
        r.headers.put("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
    }
}
