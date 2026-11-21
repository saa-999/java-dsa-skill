# S12 — Logging and sensitive-data exposure (6)

Code: `code/src/main/java/dsa/security/S12LoggingAndExposure.java`. OWASP A09:2025 Security Logging & Alerting Failures;
OWASP Logging Cheat Sheet.

### S12-01 · Log injection / log forging
`CWE-117` · `CERT IDS03-J`
- **Why:** CR/LF and other control characters in logged input create fake log entries; ANSI escapes can manipulate terminals.
- **Impact:** misleading investigations, hidden attacks, broken log parsers.
- **Fix:** neutralise control characters and cap length (`neutralize`), or structured (JSON) logging with proper escaping.
- **Code:** `vulnerableLoginLine` → `fixedLoginLine`.

### S12-02 · Sensitive data written to logs
`CWE-532` · `CERT FIO13-J`
- **Why/impact:** passwords, tokens, card numbers, national ids in logs spread to backups, log platforms and support staff.
- **Fix:** allow-list what is logged, mask the rest, never log request bodies or headers wholesale.
- **Code:** `vulnerableRequestLog` → `fixedRequestLog`.

### S12-03 · Secrets exposed through toString or exceptions
`CWE-200` (CWE Top 25 #20) · `CERT IDS15-J`
- **Why:** records and Lombok `@Data`/`@ToString` print every field; objects are logged or included in exception messages.
- **Fix:** override `toString` to redact; keep secrets in dedicated types that never print their value.
- **Code:** `VulnerableCredentials` → `FixedCredentials`.

### S12-04 · Secrets held as immutable Strings / stored in cleartext
`CWE-312`
- **Why:** `String` cannot be wiped and may be interned; heap dumps and core files reveal it. Plaintext storage leaks everything
  in one breach.
- **Fix:** `char[]`/`byte[]` wiped after use (`Arrays.fill`); store only salted slow hashes (S09-03) or encrypted values with
  keys in a KMS.
- **Code:** `vulnerableCheck` → `fixedCheck`.

### S12-05 · Insufficient security logging and alerting
`CWE-778`
- **Why/impact:** failed logins, access denials, input-validation failures and admin actions leave no trace; breaches go
  unnoticed (industry reports measure dwell times in months).
- **Fix:** log security events with who/what/when/where/outcome (no secrets), protect log integrity, alert on patterns
  (many failures, privilege changes), keep logs long enough for investigations.
- **Code:** `vulnerableAuthorize` → `fixedAuthorize`.

### S12-06 · Lookup / expression evaluation inside log messages
`CWE-917` — the Log4Shell class (CVE-2021-44228, Log4j 2 before 2.15)
- **Why:** the logging library interpreted `${...}` lookups in the *message*, so logging a user agent like `${jndi:ldap://…}`
  made the server load remote code; `${env:SECRET}` leaked environment variables.
- **Fix:** user data only as parameters, never interpreted; keep logging libraries patched (S13-01); disable lookups/JNDI.
- **Code:** `vulnerableInterpolatingLog` (toy lookup engine) → `fixedLog`.
