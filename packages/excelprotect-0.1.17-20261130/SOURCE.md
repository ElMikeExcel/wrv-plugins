# excelprotect-0.1.17-20261130 — SOURCE record

ExcelProtect 0.1.17 — log-store cleanup (re-based), built Nov 30, 2026.

- **What it is:** full detail in BUILD-RECORD.md in this package.
- **Provenance:** source tree of record =
  `~/workspace/protect-logstore-build-20261130/protect-0.1.17/`
  (fleet workspace) — the live 0.1.16 DeathRecord label-fix tree
  (recorded in PR #334,
  `~/workspace/protect-deathrecord-label-fix-20261129/tree/`) PLUS
  the log-store delta; the pristine label-fix tree rebuilds the
  installed 0.1.16 jar byte-identically, JUnit 136/136. The first
  log-store build (0.1.16 off the 0.1.15 tree) was superseded by
  this re-base and was never installed.
- **This package's source tree** was verified against the tree of
  record at records time, Nov 30, 2026: full recursive comparison
  of src/ + tests/ + bundled files (README.md, plugin.yml,
  config.yml, local-build.sh) — byte-exact. The candidate jar in
  the tree matches the installed jar byte-for-byte (310,803 B,
  sha256 d217c84b...).
  libs/ (build-time dependency jars) is not part of the record
  package, matching the PR #334 specimen shape.
- **Install status:** INSTALLED Nov 30, 2026 by wrv-install-failsafe
  window wrv-install-failsafe-20261130-0504, boot-verified ~05:11 CT.
  See INSTALLED.txt in this package.
- **Records note:** jar NOT in git (hash-referenced in
  FINGERPRINTS.md). Jar + source zip also deposited to Google Drive
  ("Minecraft WRV": jar in "Build files", source zip + SOURCE.md in
  "Source"), following the prior ExcelProtect deposit pattern.
- Publication claim: wrv-plugins record PR for ExcelProtect 0.1.17
  (duplicate checks for '0.1.17' and 'ExcelProtect' run before
  assembly — NO MATCH for a 0.1.17 record — and re-run immediately
  before push; lane: Homebase git). The PR number/URL are recorded
  in the build folder's GITHUB-RECORD-PR.md
  (~/workspace/protect-logstore-surfaces-20261130/RECORDS-PACKAGE-RECORD.md).
