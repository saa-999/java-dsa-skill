# S11 — Web application weaknesses (8)

Code: `code/src/main/java/dsa/security/S11Web.java` (framework-free `Response` model). Sources: OWASP Cheat Sheet Series
(XSS Prevention, CSRF Prevention, SSRF Prevention, HTTP Headers), MDN Web Security docs.

### S11-01 · Cross-site scripting (XSS)
`CWE-79` (CWE Top 25 #1) · OWASP A05:2025 Injection
- **Why:** user data inserted into HTML/JS/attributes/URLs without encoding for that context.
- **Impact:** session theft, actions as the victim, defacement, keylogging.
- **Fix:** auto-escaping templates (Thymeleaf, JSP with JSTL `c:out`, React), context-aware encoding (OWASP Java Encoder),
  sanitise rich HTML with an allow-list sanitizer, Content-Security-Policy as defence in depth, HttpOnly cookies.
- **Code:** `vulnerableGreetingHtml` → `fixedGreetingHtml`, `escapeHtml` (HTML body context only).

### S11-02 · Cross-site request forgery (CSRF)
`CWE-352` (CWE Top 25 #3)
- **Why:** browsers attach cookies to cross-site requests automatically; a hidden form on another site can trigger actions.
- **Fix:** synchronizer tokens (compared in constant time) or framework CSRF protection; `SameSite=Lax/Strict` cookies;
  never change state with GET.
- **Code:** `vulnerableTransfer` → `fixedTransfer`.

### S11-03 · Server-side request forgery (SSRF)
`CWE-918` (CWE Top 25 #22) · OWASP A01:2025 (merged into Broken Access Control)
- **Why:** the server fetches a user-supplied URL; attackers target internal services and cloud metadata
  (`169.254.169.254`, which can hand out credentials).
- **Fix:** allow-list schemes and hosts; resolve and reject private/loopback/link-local addresses; re-validate after every
  redirect (or disable redirects); use the resolved IP for the connection (DNS rebinding); network egress filtering.
- **Code:** `vulnerableFetchTarget` → `fixedFetchTarget`.

### S11-04 · Open redirect
`CWE-601`
- **Why/impact:** `?next=https://evil.example` makes phishing links look like they belong to your site; can leak tokens.
- **Fix:** only relative paths (`/` but not `//` or `\`), or ids mapped to server-side URLs.
- **Code:** `vulnerableRedirect` → `fixedRedirect`.

### S11-05 · HTTP header injection / response splitting
`CWE-113`
- **Why:** CR/LF in a header value starts a new header (Set-Cookie) or a fake response body.
- **Fix:** allow-list values; reject control characters; modern containers reject CR/LF but do not rely on it.
- **Code:** `vulnerableSetLanguage` → `fixedSetLanguage`.

### S11-06 · Permissive CORS
`CWE-942`
- **Why:** reflecting any `Origin` with `Allow-Credentials: true` lets every website read authenticated API responses.
- **Fix:** explicit allow-list of origins, `Vary: Origin`, never `*` with credentials.
- **Code:** `vulnerableCors` → `fixedCors`.

### S11-07 · Session cookie without Secure / HttpOnly / SameSite
`CWE-614` · `CWE-1004`
- **Why/impact:** without HttpOnly, any XSS reads the session; without Secure, it travels over HTTP; without SameSite, CSRF is easier.
- **Fix:** `Secure; HttpOnly; SameSite=Lax` (or Strict), `__Host-` prefix, `Path=/`.
- **Code:** `vulnerableSetSession` → `fixedSetSession`.

### S11-08 · Clickjacking and missing security headers
`CWE-1021` · OWASP A02:2025 Security Misconfiguration
- **Why:** pages can be framed invisibly and users tricked into clicking.
- **Fix:** `Content-Security-Policy: frame-ancestors 'none'` (plus `X-Frame-Options: DENY` for old browsers); baseline headers:
  `X-Content-Type-Options: nosniff`, `Strict-Transport-Security`, `Referrer-Policy`, a real CSP.
- **Code:** `vulnerableHeaders` → `fixedHeaders`.
