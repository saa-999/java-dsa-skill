# S13 — Dependencies, integrity and configuration (5)

Code: `code/src/main/java/dsa/security/S13DependenciesAndConfig.java`. OWASP A02:2025 Security Misconfiguration,
A03:2025 Software Supply Chain Failures, A08:2025 Software or Data Integrity Failures.

### S13-01 · Known-vulnerable or unmaintained components
`CWE-1395` · `CWE-1104`
- **Why:** most application code is third-party; old versions carry public exploits (Log4Shell, Spring4Shell, Commons Text).
- **Fix:** inventory (SBOM in CycloneDX/SPDX), automated scanning in CI (OWASP Dependency-Check, Dependabot, Snyk),
  update policy with deadlines by severity, remove unused dependencies, prefer maintained projects.
- **Code:** `vulnerableAccept` → `fixedAccept` (a minimum-safe-version gate, the idea behind those tools).

### S13-02 · Download of code without integrity checking
`CWE-494`
- **Why/impact:** plugins, updates, scripts or model files fetched over the network and used directly — a compromised mirror,
  registry or MITM substitutes malicious code.
- **Fix:** pinned hashes (SHA-256) or signatures checked before use; lock files for build dependencies; trusted repositories only.
- **Code:** `vulnerableLoadPlugin` → `fixedLoadPlugin`.

### S13-03 · Debug code in production
`CWE-489` · `CERT ENV06-J`
- **Why/impact:** debug parameters, test logins, actuator/management endpoints or verbose error pages expose data and bypasses.
- **Fix:** build-time removal, environment-specific configuration, never toggled by request input; review exposed endpoints.
- **Code:** `vulnerableHandle` → `fixedHandle`.

### S13-04 · Insecure defaults
`CWE-1188`
- **Why/impact:** features secure only if someone remembers to enable them; default passwords; open admin interfaces.
- **Fix:** secure by default (TLS on, auth on, no default credentials); explicit, logged opt-outs; configuration validation at startup.
- **Code:** `VulnerableServerConfig` → `FixedServerConfig`.

### S13-05 · Security decisions based on untrusted environment input
`CWE-807` · `CERT ENV02-J`
- **Why:** environment variables, system properties, `X-User`/`X-Forwarded-For` headers are controlled by whoever sets up the
  process or sends the request.
- **Fix:** identity from authenticated principals; trust proxy headers only from known proxies.
- **Code:** `vulnerableIsAdmin` → `fixedIsAdmin`.
