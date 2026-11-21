# S05 — Null handling and exceptional conditions (9)

Code: `code/src/main/java/dsa/security/S05ExceptionsAndNull.java`.
OWASP A10:2025 *Mishandling of Exceptional Conditions* (new in 2025): failing open, leaking details, or leaving state
inconsistent when something goes wrong.

### S05-01 · NULL dereference / unchecked null result
`CWE-476` (CWE Top 25 #13) · `CWE-690` · `CERT EXP01-J`
- **Why:** `map.get` returns null for unknown keys; unboxing or calling a method on it throws.
- **Impact:** request crashes (DoS); sometimes a security check is skipped because an exception path "fails open".
- **Fix:** `getOrDefault`, `Optional` for absent results, null policies documented and enforced at boundaries.
- **Code:** `vulnerableCredits` → `fixedCredits`, `fixedFindCredits`.

### S05-02 · Swallowed exception
`CWE-390` · `CERT ERR00-J`
- **Why/impact:** the error vanishes; callers believe an audit write, payment, or permission change succeeded.
- **Fix:** propagate, translate to a domain exception, or handle meaningfully — and never report success after a failure.
- **Code:** `vulnerableWriteAudit` → `fixedWriteAudit`.

### S05-03 · Catching Exception or Throwable broadly
`CWE-396` · related `CERT ERR07-J`
- **Why/impact:** catches programming errors and `Error`s (OOM, StackOverflow) and continues in a corrupted state.
- **Fix:** catch the specific expected exception; let unexpected ones reach a top-level handler that logs and fails safely.
- **Code:** `vulnerableParse` → `fixedParse`.

### S05-04 · Catching NullPointerException to detect null
`CWE-395` · `CERT ERR08-J`
- **Why/impact:** hides unrelated null bugs inside the try block; slow.
- **Fix:** explicit null checks. **Code:** `vulnerableIsBlank` → `fixedIsBlank`.

### S05-05 · return inside finally
`CWE-584` · `CERT ERR04-J`
- **Why/impact:** discards the exception from the try block — a rejected transfer is reported as successful.
- **Fix:** `finally` only releases resources; never `return`/`throw`/`break` from it. **Code:** `vulnerableTransfer` → `fixedTransfer`.

### S05-06 · State not restored after failure
`CWE-460` · `CERT ERR03-J`, `LCK08-J`
- **Why/impact:** an exception between `lock()` and `unlock()` leaves the lock held forever (DoS); partially applied updates
  leave invariants broken.
- **Fix:** `try/finally` (or try-with-resources); apply changes atomically (compute, then commit).
- **Code:** `vulnerableLocked` → `fixedLocked`.

### S05-07 · Error messages that expose sensitive information
`CWE-209` · `CERT ERR01-J` · related `CWE-200` (CWE Top 25 #20)
- **Why/impact:** stack traces, file paths, SQL, versions and identifiers help attackers map the system.
- **Fix:** generic message + correlation id to the user; full details only in server logs (without secrets).
- **Code:** `vulnerableErrorResponse` → `fixedErrorResponse`.

### S05-08 · Assertions used for validation
`CWE-20` · `CERT MET01-J`
- **Why/impact:** `assert` is disabled by default (`-ea` is rarely set in production), so the check never runs.
- **Fix:** always-on argument checks (`if … throw`, `Objects.requireNonNull`, `Objects.checkIndex`). Use `assert` only for
  internal invariants during development. **Code:** `vulnerableSetAge` → `fixedSetAge`.

### S05-09 · Ignored return value
`CWE-252` · `CERT EXP00-J`
- **Why/impact:** `File.delete()`, `File.mkdirs()`, `Lock.tryLock()`, `InputStream.read(byte[])` report failure or partial
  success through their return value; ignoring it leaves secrets on disk or data half-read.
- **Fix:** check results or use APIs that throw (`Files.delete`, `Files.createDirectories`, `readNBytes`).
- **Code:** `vulnerableDeleteSecret` → `fixedDeleteSecret`.
