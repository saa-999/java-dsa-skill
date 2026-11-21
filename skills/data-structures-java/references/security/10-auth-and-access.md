# S10 — Authentication, authorization and secrets (9)

Code: `code/src/main/java/dsa/security/S10AuthAndAccess.java`. OWASP A01:2025 Broken Access Control (the most common risk
category) and A07:2025 Authentication Failures. Sources: OWASP Authorization, Authentication and Session Management Cheat
Sheets; NIST SP 800-63B Rev. 4 (2025).

### S10-01 · Missing authorization
`CWE-862` (CWE Top 25 #4)
- **Why:** the endpoint checks that the user is logged in but never checks that they may perform this action.
- **Fix:** deny by default; central authorization checks on the server for every action (method-level security, policy objects).
- **Code:** `vulnerableDeleteAccount` → `fixedDeleteAccount`.

### S10-02 · Insecure direct object reference (IDOR)
`CWE-639` (CWE Top 25 #24)
- **Why:** the object id comes from the request (`/documents/1235`) and ownership is never checked.
- **Fix:** check access to the specific object; query with the owner in the WHERE clause; return "not found" for both absent and
  forbidden (no enumeration). Random ids are not access control.
- **Code:** `vulnerableGetDocument` → `fixedGetDocument`.

### S10-03 · Authorization based on client-controlled data
`CWE-863` (CWE Top 25 #17) · `CERT IDS14-J`
- **Why:** roles/prices/flags taken from hidden fields, cookies, headers or unverified token claims.
- **Fix:** derive authorization from server-side session state or cryptographically verified tokens (validate signature,
  algorithm, issuer, audience, expiry).
- **Code:** `vulnerableCanApprove` → `fixedCanApprove`.

### S10-04 · Hard-coded credentials
`CWE-798` · `CERT MSC03-J`
- **Why/impact:** passwords in code/config files leak through repositories, builds and decompilation; cannot be rotated quickly.
- **Fix:** secret managers or deploy-time injection, rotation, secret scanning in CI (e.g. gitleaks), fail closed when missing.
- **Code:** `vulnerableDbPassword` → `fixedDbPassword`.

### S10-05 · Missing authentication for a critical function
`CWE-306` (CWE Top 25 #21)
- **Why:** "internal" or "admin" endpoints assumed unreachable.
- **Fix:** authenticate every entry point; re-authentication or MFA for critical actions; network controls as a second layer.
- **Code:** `vulnerableResetAllPasswords` → `fixedResetAllPasswords`.

### S10-06 · No limit on authentication attempts
`CWE-307`
- **Why/impact:** unlimited guesses enable brute force and credential stuffing.
- **Fix:** per-account and per-source throttling with growing delays, MFA, breached-password checks, alerting (S12-05).
  Avoid permanent lockout that attackers can use to lock out real users.
- **Code:** `vulnerableLogin` → `LoginThrottle` (uses an injected `Clock` so tests are deterministic).

### S10-07 · Session fixation
`CWE-384`
- **Why:** the session id is kept across login; an attacker who planted it in the victim's browser shares the logged-in session.
- **Fix:** issue a new random session id at login and every privilege change; invalidate the old one; idle and absolute
  timeouts (CWE-613).
- **Code:** `Sessions.vulnerableLogin` → `Sessions.fixedLogin`.

### S10-08 · Weak password requirements
`CWE-521`
- **Why/impact:** short or common passwords fall to guessing in seconds.
- **Fix (NIST SP 800-63B Rev. 4, August 2025):** at least 15 characters when the password is the only factor (at least 8
  when it is part of MFA); accept at least 64 characters and all printable characters (length counted in Unicode code points);
  check against breached/common lists; no composition rules and no forced periodic rotation; allow paste and password managers.
- **Code:** `vulnerablePasswordOk` → `fixedPasswordOk`.

### S10-09 · Mass assignment
`CWE-915`
- **Why:** frameworks bind every request field onto an entity, including `role`, `isAdmin`, `balance`.
- **Fix:** request DTOs/records containing only editable fields, or explicit allow-lists in the binder.
- **Code:** `vulnerableUpdate` → `fixedUpdate`.
