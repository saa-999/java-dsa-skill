# S09 — Cryptography and randomness (10)

Code: `code/src/main/java/dsa/security/S09Crypto.java`. OWASP A04:2025 Cryptographic Failures.
Sources: OWASP Password Storage and Cryptographic Storage Cheat Sheets; NIST SP 800-38D (GCM), SP 800-63B (passwords),
SP 800-132 (PBKDF2). Rule zero: never invent cryptography; use vetted primitives with safe parameters or a high-level library.

### S09-01 · Non-cryptographic random numbers for secrets
`CWE-338` · `CERT MSC02-J`
- **Why:** `java.util.Random`/`Math.random` are linear congruential generators: a few outputs reveal the internal state.
- **Impact:** predictable reset tokens, session ids, nonces → account takeover.
- **Fix:** `SecureRandom`, ≥ 128 bits of entropy, URL-safe encoding. **Code:** `vulnerableResetToken` → `fixedResetToken`.

### S09-02 · Predictable seed
`CWE-337`
- **Why/impact:** seeding with time or a constant shrinks the search space to a handful of candidates.
- **Fix:** let `SecureRandom` seed itself; never call `setSeed` for security values. **Code:** `vulnerablePin` → `fixedPin`.

### S09-03 · Fast hash for passwords
`CWE-916` · `CWE-328`
- **Why:** MD5/SHA-1/SHA-256 are designed to be fast; GPUs test billions of guesses per second.
- **Fix:** slow, salted password hashing: Argon2id or bcrypt (library), or PBKDF2-HMAC-SHA256 from the JDK with a high
  iteration count (OWASP currently recommends ≥ 600,000); store algorithm and parameters with the hash so they can be upgraded.
- **Code:** `vulnerableHashPassword` → `fixedHashPassword`, `fixedVerifyPassword`.

### S09-04 · Hash without a salt
`CWE-759`
- **Why/impact:** identical passwords → identical hashes (reveals reuse); precomputed rainbow tables apply.
- **Fix:** unique random salt per password (16+ bytes). **Code:** `fixedHashPassword` (the test shows two hashes of the same password differ).

### S09-05 · Broken algorithm or mode
`CWE-327`
- **Why:** `Cipher.getInstance("AES")` means AES/ECB — identical plaintext blocks give identical ciphertext blocks, and there is
  no integrity; DES/3DES/RC4/MD5-based schemes are obsolete.
- **Fix:** authenticated encryption: AES-GCM (or ChaCha20-Poly1305) with 128-bit tags; always specify the full transformation.
- **Code:** `vulnerableEncrypt` → `fixedEncrypt` / `fixedDecrypt` (test shows ECB leaking repeated blocks and GCM detecting tampering).

### S09-06 · Static or reused IV / nonce
`CWE-329` · `CWE-323`
- **Why/impact:** GCM with a repeated nonce under the same key leaks the XOR of plaintexts and lets attackers forge messages;
  CBC with a predictable IV enables chosen-plaintext attacks.
- **Fix:** fresh random 96-bit nonce per message (or a counter that never repeats), sent alongside the ciphertext; rotate keys
  well before 2³² messages with random nonces.
- **Code:** `vulnerableEncryptStaticIv` → `fixedEncrypt`.

### S09-07 · Hard-coded cryptographic key
`CWE-321` · `CERT MSC03-J`
- **Why/impact:** keys in source/binaries are extracted by decompiling or from Git history; rotating requires a release.
- **Fix:** keys from a secret manager/KMS or deployment-time configuration; fail closed when missing; rotate.
- **Code:** `vulnerableKey` → `fixedKey`.

### S09-08 · Timing side channel in comparisons
`CWE-208`
- **Why:** `equals`/`Arrays.equals` return at the first difference; response time reveals how much of a MAC/token matched.
- **Fix:** `MessageDigest.isEqual` (constant time since Java 6u17) for MACs, tokens, password hashes.
- **Code:** `vulnerableCheckMac` → `fixedCheckMac`.

### S09-09 · Disabled certificate validation
`CWE-295`
- **Why:** "trust-all" `X509TrustManager`s or `HostnameVerifier`s copied from forums to silence errors in testing.
- **Impact:** any network attacker can impersonate the server and read/modify traffic.
- **Fix:** default trust settings; add private CAs to a dedicated trust store; never ship disabled checks (CI grep for them).
- **Code:** `vulnerableTrustAll` (fixed version: the JDK defaults, explained in the code comment).

### S09-10 · Cleartext transmission
`CWE-319` · `CERT MSC00-J`
- **Why/impact:** credentials and data over plain sockets/HTTP can be read and altered in transit.
- **Fix:** TLS everywhere (`HttpClient` with `https`, `SSLSocket`); with raw `SSLSocket`, enable hostname verification
  (`setEndpointIdentificationAlgorithm("HTTPS")`) — it is off by default for raw sockets. HSTS for websites (S11-08).
- **Code:** `vulnerableConnect` → `fixedSecureSocket`.
