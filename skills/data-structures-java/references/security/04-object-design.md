# S04 — Object design and encapsulation (12)

Code: `code/src/main/java/dsa/security/S04ObjectDesign.java`. Background: `../design/class-design.md`.
Encapsulation is a security boundary: whoever can reach internal state can break the invariants that checks rely on.

### S04-01 · Public mutable field
`CWE-766` · `CERT OBJ01-J`
- **Why/impact:** any code can set any value (negative balance, admin flag); no validation point exists.
- **Fix:** private fields, behaviour methods that enforce invariants. **Code:** `VulnerableAccount` → `FixedAccount`.

### S04-02 · Public static non-final field
`CWE-500` · `CERT OBJ10-J`
- **Why/impact:** global mutable state any library or plugin can change (limits, flags), also a thread-safety hazard.
- **Fix:** `static final` constants; configuration objects passed explicitly. **Code:** `vulnerableMaxLoginAttempts` → `FIXED_MAX_LOGIN_ATTEMPTS`.

### S04-03 · Public static final array
`CWE-582`
- **Why/impact:** `final` freezes the reference, not the contents; anyone can rewrite elements.
- **Fix:** `List.of(...)`, or a private array returned as a copy. **Code:** `VULNERABLE_ADMINS` → `FIXED_ADMINS`.

### S04-04 · Returning references to internal mutable state
`CWE-495` · `CWE-375` · `CERT OBJ05-J`
- **Why/impact:** callers modify the "private" list/array/Date and bypass validation.
- **Fix:** unmodifiable views or copies; immutable types (`Instant`, records with immutable fields).
- **Code:** `VulnerableGroup` → `FixedGroup`; `Graph.neighbors()` returns a view.

### S04-05 · Storing a caller's mutable object
`CWE-496` · `CWE-374` · `CERT OBJ06-J`
- **Why/impact:** the caller keeps a reference and changes the data after it was validated (a TOCTOU on objects).
- **Fix:** copy first, validate the copy, store the copy (`List.copyOf`, `array.clone()` for primitives/immutables).
- **Code:** `VulnerablePermissions` → `FixedPermissions`.

### S04-06 · equals without hashCode
`CWE-581` · `CERT MET09-J`
- **Why/impact:** equal objects land in different buckets; `HashSet` holds duplicates, `HashMap.get` misses existing keys.
- **Fix:** override both consistently, or use records. `javac -Xlint:overrides` warns. **Code:** `VulnerableToken` → `FixedToken`.

### S04-07 · equals that breaks symmetry across subclasses
`CWE-697` · `CERT MET08-J`
- **Why/impact:** `point.equals(colorPoint)` but not the reverse; collections behave differently depending on argument order.
- **Fix:** value classes final (records); add state by composition (Effective Java item 10). **Code:** `VulnerablePoint/ColorPoint` → `FixedPoint`, `FixedColorPoint`.

### S04-08 · Comparing strings with ==
`CWE-597`
- **Why/impact:** compares references; role/permission checks fail for equal text read from input (or pass for interned literals only).
- **Fix:** `"admin".equals(role)` (constant first, null-safe). **Code:** `vulnerableIsAdmin` → `fixedIsAdmin`.

### S04-09 · Comparing boxed values with ==
`CWE-595` · `CERT EXP03-J`
- **Why/impact:** works for −128…127 (Integer cache, a Flyweight) and fails above — passes tests, fails in production.
- **Fix:** `Objects.equals` or unbox deliberately. **Code:** `vulnerableSameId` → `fixedSameId`.

### S04-10 · Comparing arrays with equals
`CWE-595` · `CERT EXP02-J`
- **Why/impact:** arrays inherit identity `equals`; identical contents compare unequal.
- **Fix:** `Arrays.equals` / `Arrays.deepEquals`; for secrets, constant-time `MessageDigest.isEqual` (S09-08).
- **Code:** `vulnerableSamePin` → `fixedSamePin`.

### S04-11 · Constructor calls an overridable method
`CERT MET05-J`
- **Why/impact:** the subclass override runs before subclass fields are initialised — it sees nulls/zeros; a malicious subclass
  can observe or capture a half-built object.
- **Fix:** constructors call only private/final methods; make classes final. `javac -Xlint:this-escape` (JDK 21+) warns.
- **Code:** `VulnerableBase/Child` → `FixedService`; `FactoryMethodWordCounter` calls its factory method lazily for this reason.

### S04-12 · 'this' escapes during construction
`CERT TSM01-J`
- **Why/impact:** registering `this` (listener, registry, thread start) inside the constructor lets other threads use an object
  whose final fields are not yet guaranteed visible.
- **Fix:** construct fully, then publish through a static factory. **Code:** `VulnerableListener` → `FixedListener.create`.

Related CERT rules worth knowing (no separate code here): `MET12-J` do not use finalizers (deprecated for removal since
Java 18; use `try-with-resources`/`Cleaner`); `OBJ07-J` sensitive classes must not be copyable (`Cloneable`, serialization);
`OBJ09-J` compare classes, not class names (`CWE-486`).
