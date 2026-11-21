# S07 — Java serialization (6)

Code: `code/src/main/java/dsa/security/S07Serialization.java`. OWASP A08:2025 Software or Data Integrity Failures.
Best advice: do not use Java native serialization for data that crosses a trust boundary. Use JSON/Protocol Buffers parsed
into simple records, validate against a schema, and never let the input choose which classes are instantiated.

### S07-01 · Deserialization of untrusted data
`CWE-502` (CWE Top 25 #15) · `CERT SER12-J`
- **Why:** `ObjectInputStream.readObject` instantiates any serializable class on the classpath and runs its `readObject`
  logic; chains of such classes ("gadget chains", e.g. in old Commons Collections) lead to code execution.
- **Impact:** remote code execution — some of the most severe Java vulnerabilities of the last decade.
- **Fix:** avoid it; if unavoidable, an allow-list `ObjectInputFilter` (JEP 290, Java 9+; JVM-wide filter factory in Java 17,
  JEP 415) with `!*` at the end, plus limits.
- **Code:** `vulnerableRead` → `fixedRead` (test shows the filter rejecting a non-allowed class).
- **Spot it:** `ObjectInputStream` on network data, cookies, caches, message queues; libraries that wrap it (RMI, some caches).

### S07-02 · Serializing sensitive fields
`CWE-499` · `CERT SER03-J`
- **Why/impact:** passwords, tokens, keys end up in every serialized copy (session stores, caches, files).
- **Fix:** `transient`, or keep secrets out of serializable objects; encrypt if they must be stored (`SER02-J`: sign then seal).
- **Code:** `VulnerableUser` → `FixedUser`.

### S07-03 · Invariants bypassed by deserialization
`CERT SER07-J`, `SER06-J`
- **Why:** deserialization does not call constructors; a crafted stream can create objects that violate invariants or share
  mutable internals with the attacker.
- **Fix:** custom `readObject` that defensively copies and re-validates (throw `InvalidObjectException`), or the
  serialization-proxy pattern (Effective Java item 90).
- **Code:** `VulnerablePeriod` → `FixedPeriod`.

### S07-04 · Overridable methods called from readObject
`CERT SER09-J`
- **Why/impact:** like constructors (S04-11): a subclass override runs on a half-restored object.
- **Fix:** call only private/final methods from `readObject`. **Code:** `VulnerableWidget` → `FixedWidget`.

### S07-05 · Missing serialVersionUID
`CERT SER00-J`
- **Why/impact:** the computed UID changes with harmless edits; stored data fails to load (availability) and teams are
  tempted to weaken checks.
- **Fix:** declare `@Serial private static final long serialVersionUID`. `javac -Xlint:serial` warns.
- **Code:** `VulnerableSettings` → `Settings`.

### S07-06 · Deserialization bombs
`CWE-400`
- **Why:** a few hundred bytes describing deeply nested collections can take exponential time (hash codes of nested sets),
  and declared array lengths can request gigabytes.
- **Fix:** `maxdepth`, `maxrefs`, `maxarray`, `maxbytes` in the filter (`fixedRead`); size limits on the input stream.
- **Code:** `fixedRead` (test shows `maxdepth` rejecting 50 nested lists), `bombNote`.
