# S08 — Files and resources (8)

Code: `code/src/main/java/dsa/security/S08FilesAndResources.java`.

### S08-01 · Resource leak
`CWE-772` · `CWE-404` · `CERT FIO04-J`
- **Why:** `close()` is skipped when an exception occurs (or forgotten).
- **Impact:** file-descriptor/connection exhaustion → service outage under load.
- **Fix:** try-with-resources for every `AutoCloseable` (streams, readers, JDBC objects, sockets, locks via wrappers).
- **Code:** `vulnerableFirstLine` → `fixedFirstLine`.

### S08-02 · Zip Slip (archive path traversal)
`CWE-22` · `CERT IDS04-J`
- **Why:** entry names like `../../.bashrc` are resolved against the destination without checks.
- **Impact:** overwrite configuration or code anywhere the process can write.
- **Fix:** normalise each entry path and require `startsWith(destination)`; refuse absolute paths and links.
- **Code:** `vulnerableUnzip` → `fixedUnzip`.

### S08-03 · Zip bomb (decompression amplification)
`CWE-409` · `CERT IDS04-J`
- **Why:** highly compressible data expands enormously (the test packs 5 MB of zeros into a few KB; real bombs reach petabytes).
- **Impact:** disk or memory exhaustion.
- **Fix:** count real decompressed bytes while copying (headers can lie), cap total size and entry count, stream instead of buffering.
- **Code:** `fixedUnzip(maxTotalBytes, maxEntries)`.

### S08-04 · Insecure temporary files
`CWE-377` · `CERT FIO03-J`
- **Why:** predictable names in shared directories can be pre-created or symlinked by another user.
- **Impact:** data disclosure or overwriting files through symlinks.
- **Fix:** `Files.createTempFile` (random name, atomic creation), owner-only permissions, delete explicitly when done.
- **Code:** `vulnerableTempFile` → `fixedTempFile`.

### S08-05 · Overly broad file permissions
`CWE-732` · `CERT FIO01-J`
- **Why/impact:** keys, tokens and logs readable or writable by other local users or services.
- **Fix:** create files with restrictive permissions from the start (no window), private directories, least privilege.
- **Code:** `vulnerableSaveKey` → `fixedSaveKey`.

### S08-06 · Time-of-check to time-of-use (TOCTOU)
`CWE-367`
- **Why:** `exists()` then `write()` — the file system can change in between (attacker creates a symlink at that name).
- **Fix:** atomic operations: `CREATE_NEW`, `Files.move(..., ATOMIC_MOVE)`, opening and then checking the opened handle.
- **Code:** `vulnerableCreate` → `fixedCreate`.

### S08-07 · Following symbolic links
`CWE-59`
- **Why/impact:** a link inside an allowed directory points outside it (another user's file, `/etc/shadow`).
- **Fix:** compare real paths (`toRealPath`) against the real base; refuse links where they are not expected (`NOFOLLOW_LINKS`).
- **Code:** `vulnerableReadUpload` → `fixedReadUpload`.

### S08-08 · Unrestricted upload of dangerous file types
`CWE-434` (CWE Top 25 #12)
- **Why:** user-controlled file names/extensions stored in a web-served directory (`shell.jsp`, `.html` with scripts, `.svg`).
- **Impact:** remote code execution, stored XSS, malware hosting.
- **Fix:** allow-list types, verify magic bytes, size limits, generated names, storage outside the web root, serve with
  explicit `Content-Type` and `Content-Disposition: attachment`, scan where appropriate.
- **Code:** `vulnerableStoreUpload` → `fixedStoreUpload`.

Related: `FIO11-J` always specify a charset when converting bytes ↔ strings (`StandardCharsets.UTF_8`); `FIO08-J` distinguish
a byte value from the end-of-stream `-1`.
