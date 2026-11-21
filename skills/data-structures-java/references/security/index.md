# Security index — 122 weaknesses, each with vulnerable and fixed Java code

Start here for any security question or security review. Find the entry, then open its category file for the full
explanation (why it happens, impact, fix, how to spot it in review). Code pairs live in
`code/src/main/java/dsa/security/S01…S13*.java` as `vulnerableX` / `fixedX` methods; `SecurityTests` proves each fix blocks the
attack and, where safe offline, that the vulnerable version really is vulnerable.

Sources: MITRE CWE (and the 2025 CWE Top 25), SEI CERT Oracle Coding Standard for Java (rule IDs such as IDS00-J),
OWASP Top 10:2025 and the OWASP Cheat Sheet Series, NIST SP 800-63B / 800-38D / 800-132, Bloch *Effective Java*,
Goetz et al. *Java Concurrency in Practice*, and the original advisories named in the entries (Log4Shell CVE-2021-44228,
hashDoS 2011, the 2006 binary-search overflow).

## How to use it in a review

1. Classify the code: does it handle input, sizes/indexes/arithmetic, collections, objects shared with callers, exceptions,
   threads, serialization, files, crypto/randomness, authentication/authorization, HTTP, logs, dependencies/configuration?
2. Read the matching category file's "Spot it" lines and check each against the code.
3. Report findings with the entry ID, the CWE, the exact line, the attack, and the fix (format in `../critique/critique-style.md`).
4. When writing new code, use the `fixed…` method as the pattern.

## OWASP Top 10:2025 → entries

| OWASP category | Entries |
|---|---|
| A01 Broken Access Control (now includes SSRF) | S10-01, S10-02, S10-03, S10-05, S10-09, S11-03, S11-04, S01-08, S08-02, S08-07 |
| A02 Security Misconfiguration | S01-05, S01-06, S11-06, S11-07, S11-08, S13-03, S13-04, S08-05 |
| A03 Software Supply Chain Failures | S13-01, S13-02 |
| A04 Cryptographic Failures | S09-01 … S09-10, S12-04 |
| A05 Injection | S01-01 … S01-15, S11-01, S11-05, S12-01, S12-06 |
| A06 Insecure Design | S03-01 … S03-12, S02-01 … S02-12, S10-06, business-logic state machines (`dsa/patterns/behavioral/StateOrderWorkflow.java`) |
| A07 Authentication Failures | S10-04, S10-06, S10-07, S10-08, S11-07 |
| A08 Software or Data Integrity Failures | S07-01 … S07-06, S13-02 |
| A09 Security Logging & Alerting Failures | S12-01, S12-02, S12-05 |
| A10 Mishandling of Exceptional Conditions | S05-01 … S05-09 |

## CWE Top 25 (2025) coverage

Covered with code: #1 CWE-79 (S11-01), #2 CWE-89 (S01-01), #3 CWE-352 (S11-02), #4 CWE-862 (S10-01), #6 CWE-22 (S01-08,
S08-02), #9 CWE-78 (S01-02), #10 CWE-94 (S01-13), #12 CWE-434 (S08-08), #13 CWE-476 (S05-01), #15 CWE-502 (S07-01),
#17 CWE-863 (S10-03), #18 CWE-20 (S01-11, S02-10, S05-08), #20 CWE-200 (S12-03, S05-07), #21 CWE-306 (S10-05),
#22 CWE-918 (S11-03), #23 CWE-77 (same mechanism as S01-02), #24 CWE-639 (S10-02), #25 CWE-770 (S03-02, S06-09).
Access control in general, #19 CWE-284, is the theme of S10.

Memory-safety entries — #5 CWE-787, #7 CWE-416, #8 CWE-125, #11 CWE-120, #14 CWE-121, #16 CWE-122 — are C/C++ problems.
Pure Java prevents them with bounds checks and garbage collection; they come back through JNI native code, `sun.misc.Unsafe`,
the Foreign Function & Memory API used carelessly, and native libraries your dependencies load. In Java, the same mistakes
show up as `ArrayIndexOutOfBoundsException` denial-of-service (S03-12, S02-06) and logic errors.

## All entries

| ID | Weakness | CWE | CERT | File |
|---|---|---|---|---|
| S01-01 | SQL injection | CWE-89 | IDS00-J | `01-injection-and-input.md` |
| S01-02 | OS command injection | CWE-78 | IDS07-J | `01-injection-and-input.md` |
| S01-03 | LDAP injection | CWE-90 | — | `01-injection-and-input.md` |
| S01-04 | XPath injection | CWE-643 | — | `01-injection-and-input.md` |
| S01-05 | XML External Entity (XXE) | CWE-611 | IDS17-J | `01-injection-and-input.md` |
| S01-06 | XML entity expansion ("billion laughs") | CWE-776 | — | `01-injection-and-input.md` |
| S01-07 | XML injection | CWE-91 | IDS16-J | `01-injection-and-input.md` |
| S01-08 | Path traversal | CWE-22 | FIO16-J | `01-injection-and-input.md` |
| S01-09 | Format string injection | CWE-134 | IDS06-J | `01-injection-and-input.md` |
| S01-10 | ReDoS (regular-expression denial of service) | CWE-1333 | — | `01-injection-and-input.md` |
| S01-11 | Regex injection | CWE-20 | IDS08-J | `01-injection-and-input.md` |
| S01-12 | Unsafe reflection | CWE-470 | — | `01-injection-and-input.md` |
| S01-13 | Template / expression-language injection | CWE-1336, CWE-94, CWE-917 | — | `01-injection-and-input.md` |
| S01-14 | Validating before canonicalising | CWE-180 | IDS01-J | `01-injection-and-input.md` |
| S01-15 | CSV / formula injection | CWE-1236 | — | `01-injection-and-input.md` |
| S02-01 | Integer overflow in arithmetic | CWE-190 | NUM00-J | `02-numeric.md` |
| S02-02 | Overflow in a size or allocation computation | CWE-190, CWE-789 | — | `02-numeric.md` |
| S02-03 | Midpoint overflow | CWE-190 | — | `02-numeric.md` |
| S02-04 | Negative values and wrap-around in limit checks | CWE-191, CWE-190 | — | `02-numeric.md` |
| S02-05 | Division by zero | CWE-369 | NUM02-J | `02-numeric.md` |
| S02-06 | Negative index from hashing or remainder | CWE-129 | — | `02-numeric.md` |
| S02-07 | Narrowing conversion | CWE-197, CWE-681 | NUM12-J | `02-numeric.md` |
| S02-08 | Floating-point equality | CWE-1077 | — | `02-numeric.md` |
| S02-09 | Money in floating point | CWE-1339 | NUM04-J | `02-numeric.md` |
| S02-10 | NaN bypasses range checks | CWE-20 | NUM07-J | `02-numeric.md` |
| S02-11 | Shift distance out of range | CWE-1335 | NUM14-J | `02-numeric.md` |
| S02-12 | BigDecimal from a double | — | NUM10-J | `02-numeric.md` |
| S03-01 | Hash flooding | CWE-407, CWE-400 | — | `03-data-structure-attacks.md` |
| S03-02 | Unbounded growth of caches, queues and maps | CWE-770 | MSC05-J | `03-data-structure-attacks.md` |
| S03-03 | Uncontrolled recursion | CWE-674 | — | `03-data-structure-attacks.md` |
| S03-04 | Worst-case algorithm triggered by crafted input | CWE-407 | — | `03-data-structure-attacks.md` |
| S03-05 | Mutable keys in hash- or tree-based collections | — | MET11-J | `03-data-structure-attacks.md` |
| S03-06 | Inconsistent comparators | CWE-697 | MET10-J | `03-data-structure-attacks.md` |
| S03-07 | Modifying a collection while iterating | — | MSC06-J | `03-data-structure-attacks.md` |
| S03-08 | Loitering references (memory leak) | CWE-401 | MSC04-J | `03-data-structure-attacks.md` |
| S03-09 | Allocation sized by untrusted input | CWE-789 | — | `03-data-structure-attacks.md` |
| S03-10 | Infinite loop on cyclic or malformed structures | CWE-835 | — | `03-data-structure-attacks.md` |
| S03-11 | Wrong argument type in collection methods | — | EXP04-J | `03-data-structure-attacks.md` |
| S03-12 | Off-by-one in bounds | CWE-193 | — | `03-data-structure-attacks.md` |
| S04-01 | Public mutable field | CWE-766 | OBJ01-J | `04-object-design.md` |
| S04-02 | Public static non-final field | CWE-500 | OBJ10-J | `04-object-design.md` |
| S04-03 | Public static final array | CWE-582 | — | `04-object-design.md` |
| S04-04 | Returning references to internal mutable state | CWE-495, CWE-375 | OBJ05-J | `04-object-design.md` |
| S04-05 | Storing a caller's mutable object | CWE-496, CWE-374 | OBJ06-J | `04-object-design.md` |
| S04-06 | equals without hashCode | CWE-581 | MET09-J | `04-object-design.md` |
| S04-07 | equals that breaks symmetry across subclasses | CWE-697 | MET08-J | `04-object-design.md` |
| S04-08 | Comparing strings with == | CWE-597 | — | `04-object-design.md` |
| S04-09 | Comparing boxed values with == | CWE-595 | EXP03-J | `04-object-design.md` |
| S04-10 | Comparing arrays with equals | CWE-595 | EXP02-J | `04-object-design.md` |
| S04-11 | Constructor calls an overridable method | — | MET05-J | `04-object-design.md` |
| S04-12 | 'this' escapes during construction | — | TSM01-J | `04-object-design.md` |
| S05-01 | NULL dereference / unchecked null result | CWE-476, CWE-690 | EXP01-J | `05-null-and-exceptions.md` |
| S05-02 | Swallowed exception | CWE-390 | ERR00-J | `05-null-and-exceptions.md` |
| S05-03 | Catching Exception or Throwable broadly | CWE-396 | ERR07-J | `05-null-and-exceptions.md` |
| S05-04 | Catching NullPointerException to detect null | CWE-395 | ERR08-J | `05-null-and-exceptions.md` |
| S05-05 | return inside finally | CWE-584 | ERR04-J | `05-null-and-exceptions.md` |
| S05-06 | State not restored after failure | CWE-460 | ERR03-J | `05-null-and-exceptions.md` |
| S05-07 | Error messages that expose sensitive information | CWE-209, CWE-200 | ERR01-J | `05-null-and-exceptions.md` |
| S05-08 | Assertions used for validation | CWE-20 | MET01-J | `05-null-and-exceptions.md` |
| S05-09 | Ignored return value | CWE-252 | EXP00-J | `05-null-and-exceptions.md` |
| S06-01 | Race condition on a compound operation | CWE-362, CWE-366 | VNA02-J | `06-concurrency.md` |
| S06-02 | Visibility of shared variables | CWE-567 | VNA00-J | `06-concurrency.md` |
| S06-03 | Check-then-act on a thread-safe collection | CWE-362 | VNA03-J | `06-concurrency.md` |
| S06-04 | Broken double-checked locking | CWE-609 | LCK10-J | `06-concurrency.md` |
| S06-05 | Lazy singleton without synchronisation | CWE-543 | — | `06-concurrency.md` |
| S06-06 | Deadlock from inconsistent lock ordering | CWE-833 | LCK07-J | `06-concurrency.md` |
| S06-07 | Synchronising on shared or reusable objects | CWE-412 | LCK00-J | `06-concurrency.md` |
| S06-08 | Unsynchronised HashMap shared between threads | CWE-567, CWE-820 | — | `06-concurrency.md` |
| S06-09 | Unbounded thread creation or task queues | CWE-770 | TPS00-J | `06-concurrency.md` |
| S06-10 | Unsafe publication of partially constructed objects | — | TSM03-J | `06-concurrency.md` |
| S07-01 | Deserialization of untrusted data | CWE-502 | SER12-J | `07-serialization.md` |
| S07-02 | Serializing sensitive fields | CWE-499 | SER03-J | `07-serialization.md` |
| S07-03 | Invariants bypassed by deserialization | — | SER07-J | `07-serialization.md` |
| S07-04 | Overridable methods called from readObject | — | SER09-J | `07-serialization.md` |
| S07-05 | Missing serialVersionUID | — | SER00-J | `07-serialization.md` |
| S07-06 | Deserialization bombs | CWE-400 | — | `07-serialization.md` |
| S08-01 | Resource leak | CWE-772, CWE-404 | FIO04-J | `08-files-and-resources.md` |
| S08-02 | Zip Slip (archive path traversal) | CWE-22 | IDS04-J | `08-files-and-resources.md` |
| S08-03 | Zip bomb (decompression amplification) | CWE-409 | IDS04-J | `08-files-and-resources.md` |
| S08-04 | Insecure temporary files | CWE-377 | FIO03-J | `08-files-and-resources.md` |
| S08-05 | Overly broad file permissions | CWE-732 | FIO01-J | `08-files-and-resources.md` |
| S08-06 | Time-of-check to time-of-use (TOCTOU) | CWE-367 | — | `08-files-and-resources.md` |
| S08-07 | Following symbolic links | CWE-59 | — | `08-files-and-resources.md` |
| S08-08 | Unrestricted upload of dangerous file types | CWE-434 | — | `08-files-and-resources.md` |
| S09-01 | Non-cryptographic random numbers for secrets | CWE-338 | MSC02-J | `09-crypto-and-randomness.md` |
| S09-02 | Predictable seed | CWE-337 | — | `09-crypto-and-randomness.md` |
| S09-03 | Fast hash for passwords | CWE-916, CWE-328 | — | `09-crypto-and-randomness.md` |
| S09-04 | Hash without a salt | CWE-759 | — | `09-crypto-and-randomness.md` |
| S09-05 | Broken algorithm or mode | CWE-327 | — | `09-crypto-and-randomness.md` |
| S09-06 | Static or reused IV / nonce | CWE-329, CWE-323 | — | `09-crypto-and-randomness.md` |
| S09-07 | Hard-coded cryptographic key | CWE-321 | MSC03-J | `09-crypto-and-randomness.md` |
| S09-08 | Timing side channel in comparisons | CWE-208 | — | `09-crypto-and-randomness.md` |
| S09-09 | Disabled certificate validation | CWE-295 | — | `09-crypto-and-randomness.md` |
| S09-10 | Cleartext transmission | CWE-319 | MSC00-J | `09-crypto-and-randomness.md` |
| S10-01 | Missing authorization | CWE-862 | — | `10-auth-and-access.md` |
| S10-02 | Insecure direct object reference (IDOR) | CWE-639 | — | `10-auth-and-access.md` |
| S10-03 | Authorization based on client-controlled data | CWE-863 | IDS14-J | `10-auth-and-access.md` |
| S10-04 | Hard-coded credentials | CWE-798 | MSC03-J | `10-auth-and-access.md` |
| S10-05 | Missing authentication for a critical function | CWE-306 | — | `10-auth-and-access.md` |
| S10-06 | No limit on authentication attempts | CWE-307 | — | `10-auth-and-access.md` |
| S10-07 | Session fixation | CWE-384 | — | `10-auth-and-access.md` |
| S10-08 | Weak password requirements | CWE-521 | — | `10-auth-and-access.md` |
| S10-09 | Mass assignment | CWE-915 | — | `10-auth-and-access.md` |
| S11-01 | Cross-site scripting (XSS) | CWE-79 | — | `11-web.md` |
| S11-02 | Cross-site request forgery (CSRF) | CWE-352 | — | `11-web.md` |
| S11-03 | Server-side request forgery (SSRF) | CWE-918 | — | `11-web.md` |
| S11-04 | Open redirect | CWE-601 | — | `11-web.md` |
| S11-05 | HTTP header injection / response splitting | CWE-113 | — | `11-web.md` |
| S11-06 | Permissive CORS | CWE-942 | — | `11-web.md` |
| S11-07 | Session cookie without Secure / HttpOnly / SameSite | CWE-614, CWE-1004 | — | `11-web.md` |
| S11-08 | Clickjacking and missing security headers | CWE-1021 | — | `11-web.md` |
| S12-01 | Log injection / log forging | CWE-117 | IDS03-J | `12-logging-and-data-exposure.md` |
| S12-02 | Sensitive data written to logs | CWE-532 | FIO13-J | `12-logging-and-data-exposure.md` |
| S12-03 | Secrets exposed through toString or exceptions | CWE-200 | IDS15-J | `12-logging-and-data-exposure.md` |
| S12-04 | Secrets held as immutable Strings / stored in cleartext | CWE-312 | — | `12-logging-and-data-exposure.md` |
| S12-05 | Insufficient security logging and alerting | CWE-778 | — | `12-logging-and-data-exposure.md` |
| S12-06 | Lookup / expression evaluation inside log messages | CWE-917 | — | `12-logging-and-data-exposure.md` |
| S13-01 | Known-vulnerable or unmaintained components | CWE-1395, CWE-1104 | — | `13-dependencies-and-config.md` |
| S13-02 | Download of code without integrity checking | CWE-494 | — | `13-dependencies-and-config.md` |
| S13-03 | Debug code in production | CWE-489 | ENV06-J | `13-dependencies-and-config.md` |
| S13-04 | Insecure defaults | CWE-1188 | — | `13-dependencies-and-config.md` |
| S13-05 | Security decisions based on untrusted environment input | CWE-807 | ENV02-J | `13-dependencies-and-config.md` |
