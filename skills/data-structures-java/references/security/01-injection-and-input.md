# S01 — Injection and input handling (15)

Code: `code/src/main/java/dsa/security/S01Injection.java`. OWASP A05:2025 Injection unless noted.
Root cause of every entry: untrusted data reaches an interpreter (SQL engine, shell, LDAP, XPath, XML parser, file system,
regex engine, template engine) mixed with code. The cure is always the same idea: keep data and code in separate channels,
validate with allow-lists, and canonicalise before validating.

### S01-01 · SQL injection
`CWE-89` · `CERT IDS00-J` · CWE Top 25 2025 #2
- **Why:** the query is built by string concatenation, so quotes in the input end the literal and add SQL.
- **Impact:** read/modify/delete any data, bypass login, sometimes run OS commands through database features.
- **Fix:** `PreparedStatement` with `?` placeholders for every value. Identifiers (column names, ORDER BY) cannot be
  parameters: map user choices to an allow-list. ORMs are safe only when you do not concatenate into JPQL/HQL either.
- **Code:** `vulnerableFindUser` → `fixedFindUser`, `fixedOrderByClause`.
- **Spot it:** `+` or `String.format` near `executeQuery`, `createQuery`, `createNativeQuery`.

### S01-02 · OS command injection
`CWE-78` · `CERT IDS07-J` · CWE Top 25 #9
- **Why:** passing a command string to a shell (`sh -c`, `cmd /c`) lets `;`, `&&`, `|`, backticks start new commands.
- **Impact:** full control of the server account.
- **Fix:** avoid external commands (use a Java API); if unavoidable, `ProcessBuilder` with an argument list (no shell),
  strict allow-list validation, reject values starting with `-` (argument injection).
- **Code:** `vulnerablePing` → `fixedPing`.
- **Spot it:** `Runtime.exec(String)`, `"sh", "-c"`, user data inside a single command string.

### S01-03 · LDAP injection
`CWE-90`
- **Why:** `*`, `(`, `)`, `\` and NUL change the meaning of an LDAP filter.
- **Impact:** authentication bypass, directory data disclosure.
- **Fix:** escape per RFC 4515 (or use a library's filter builder); validate the expected format (e.g. user ids).
- **Code:** `vulnerableLdapFilter` → `fixedLdapFilter`.
- **Spot it:** filters assembled with `+` and passed to `DirContext.search`.

### S01-04 · XPath injection
`CWE-643`
- **Why:** quotes in the input change the XPath predicate.
- **Impact:** read any node of the XML document (often credentials or configuration).
- **Fix:** constant expression with variables (`$name`) bound through `XPathVariableResolver`.
- **Code:** `vulnerableXPath` → `fixedXPath`.
- **Spot it:** `xpath.evaluate("..." + input + "...")`.

### S01-05 · XML External Entity (XXE)
`CWE-611` · `CERT IDS17-J` · OWASP A02:2025 Security Misconfiguration
- **Why:** default Java XML parsers process DOCTYPE declarations, including external entities that load files or URLs.
- **Impact:** read local files (`file:///etc/passwd`), SSRF to internal services, denial of service.
- **Fix:** disallow DOCTYPE (`disallow-doctype-decl`), enable secure processing, empty `ACCESS_EXTERNAL_DTD/SCHEMA`,
  no XInclude. Apply to every parser type you use (DOM, SAX, StAX, Transformer, Validator).
- **Code:** `vulnerableParse` → `fixedParse` (the test proves the vulnerable parser reads a local file).
- **Spot it:** `DocumentBuilderFactory.newInstance()` without feature settings.

### S01-06 · XML entity expansion ("billion laughs")
`CWE-776`
- **Why:** nested internal entities expand exponentially: a 1 KB document becomes gigabytes in memory.
- **Impact:** denial of service.
- **Fix:** same as S01-05 (no DOCTYPE); `FEATURE_SECURE_PROCESSING` also enforces JDK entity-expansion limits.
- **Code:** `fixedParse`.
- **Spot it:** any XML from users parsed with defaults.

### S01-07 · XML injection
`CWE-91` · `CERT IDS16-J`
- **Why:** building XML text by concatenation lets input close a tag and add elements (e.g. a new `<price>`).
- **Impact:** business-logic tampering, broken downstream processing.
- **Fix:** build XML with an API that escapes (DOM, StAX, JAXB/Jackson XML); parse typed values (a quantity is an int).
- **Code:** `vulnerableOrderXml` → `fixedOrderXml`.
- **Spot it:** `"<tag>" + input + "</tag>"`.

### S01-08 · Path traversal
`CWE-22` · `CERT FIO16-J` · CWE Top 25 #6
- **Why:** `../` sequences (or absolute paths) in a file name walk out of the intended directory.
- **Impact:** read or overwrite arbitrary files (configuration, keys, code).
- **Fix:** normalise, resolve against the base, then require `target.startsWith(base)` using `Path` (element-wise, not string
  prefix); for existing files compare `toRealPath()` to defeat symlinks (S08-07); better still, never use user input as a
  path — map it to an id.
- **Code:** `vulnerableResolve` → `fixedResolve`.
- **Spot it:** `new File(dir, userInput)`, `Paths.get(base + input)`.

### S01-09 · Format string injection
`CWE-134` · `CERT IDS06-J`
- **Why:** user text used as the format of `String.format`/`printf`/`MessageFormat`.
- **Impact:** exceptions (DoS), disclosure of other arguments; in C, memory corruption.
- **Fix:** constant format strings; user data only as arguments.
- **Code:** `vulnerableGreeting` → `fixedGreeting`.
- **Spot it:** `String.format(input, ...)`, `logger.info(input, args)` with user-controlled patterns.

### S01-10 · ReDoS (regular-expression denial of service)
`CWE-1333`
- **Why:** backtracking engines can take exponential time on ambiguous patterns (nested quantifiers, overlapping
  alternatives, backreferences) when the input almost matches.
- **Note on Java:** since JDK 9 the engine memoizes many simple group loops, so the textbook `^(a+)+$` is fast on modern
  JDKs (measured while building this skill). Patterns with backreferences still explode (`^((a+)\2?)+$`: about 60 ms at 18
  characters and over 1.6 s at 22, doubling per character), and the classic forms remain dangerous on older JDKs and in
  other engines your regex may be copied to.
- **Fix:** unambiguous patterns without nested quantifiers; possessive quantifiers/atomic groups where needed;
  length limits before matching; for untrusted patterns, a linear-time engine (RE2/J).
- **Code:** `VULNERABLE_REGEX` → `FIXED_REGEX`, `fixedMatches`.
- **Spot it:** `(x+)+`, `(x*)*`, `(a|a)*`, backreferences, regexes applied to unbounded input.

### S01-11 · Regex injection
`CWE-20` · `CERT IDS08-J`
- **Why:** user input compiled as a pattern: metacharacters change meaning, and the user can submit a ReDoS pattern.
- **Impact:** wrong matches (authorization filters, search scoping), DoS.
- **Fix:** `Pattern.quote(input)` or plain `String.contains`.
- **Code:** `vulnerableContains` → `fixedContains`.
- **Spot it:** `Pattern.compile(userInput)`, `String.matches(userInput)`, `replaceAll(userInput, …)`.

### S01-12 · Unsafe reflection
`CWE-470`
- **Why:** `Class.forName(userInput)` lets the attacker choose which class to load and instantiate.
- **Impact:** unexpected code paths, gadget invocation, DoS, sometimes code execution.
- **Fix:** allow-list mapping from names to known factories (or enums).
- **Code:** `vulnerableCreateHandler` → `fixedCreateHandler`.
- **Spot it:** reflection driven by request parameters or configuration that users can edit.

### S01-13 · Template / expression-language injection
`CWE-1336` · `CWE-94` (code injection, CWE Top 25 #10) · related `CWE-917`
- **Why:** user input becomes part of a template or expression (EL, SpEL, OGNL, Freemarker, Velocity) instead of a value.
- **Impact:** data disclosure; in powerful engines, remote code execution.
- **Fix:** templates are constants written by developers; user data enters only as variables; sandbox or disable dangerous features.
- **Code:** `vulnerableWelcome` → `fixedWelcome` (toy engine `render`).
- **Spot it:** `parser.parseExpression(input)`, templates loaded from user-supplied strings.

### S01-14 · Validating before canonicalising
`CWE-180` · `CERT IDS01-J`, `IDS11-J`
- **Why:** checks run on the raw form; later normalisation (Unicode NFKC, URL decoding, path normalisation) turns harmless
  text into the forbidden value (`＜script＞` → `<script>`).
- **Impact:** filter bypass leading to XSS, traversal, injection.
- **Fix:** decode/normalise first, validate the canonical form, then use only that form; prefer allow-lists.
- **Code:** `vulnerableSanitize` → `fixedSanitize`.
- **Spot it:** validation followed by `Normalizer.normalize`, `URLDecoder.decode`, `Path.normalize`.

### S01-15 · CSV / formula injection
`CWE-1236`
- **Why:** spreadsheet programs execute cells starting with `=`, `+`, `-`, `@` (and tab/CR) as formulas.
- **Impact:** data exfiltration or command execution on the machine of whoever opens the export.
- **Fix:** prefix such cells with `'`, quote every cell, escape quotes (OWASP CSV injection guidance).
- **Code:** `vulnerableCsvCell` → `fixedCsvCell`.
- **Spot it:** CSV/Excel exports containing user-entered text.
