# SOURCE — ExcelTestMode v6 records package

- Repo: ElMikeExcel/wrv-plugins
- Branch: record/exceltestmode-v6-20261208 (based on main)
- Package path: packages/exceltestmode-v6-20261208/
- Publication claim: wrv-plugins PR #374 —
  https://github.com/ElMikeExcel/wrv-plugins/pull/374
  "Record: ExcelTestMode v6 (Combat Mode)", OPEN draft, never merged.
  First deposited Dec 8, 2026 with the original v6 jar (ba0606e9…) and
  pre-install status; updated by a follow-up commit on the same branch
  correcting the package to the packaging-fix jar (99cf7211…), the
  169-test record, and the installed-live status (failsafe
  20261208-2337). Duplicate check before the original push:
  `gh pr list --search exceltestmode` returned only the v1/v3/v4/v5
  record PRs #316/#317/#319/#320 — no v6 record PR existed.
- Contents:
  - README.md — full record write-up / operator Q&A for Combat Mode v6
    (updated through the packaging fix + live install).
  - CHANGELOG.md — detailed v6 changelog incl. the plugin.yml fix.
  - BUILD-RECORD.md — build, proof, fix, and install record.
  - SURFACES.md — player-facing surfaces verdict (none owed; internal
    fleet testing tool).
  - SOURCE.md — this file.
  - source/ — cumulative v6 source tree (plugin.yml, config.yml, src/,
    tests/ incl. PluginYmlParseTest.java, build.sh, run-tests.sh;
    no build/ output, no jars in source/).
  - ExcelTestMode-v6.jar — the CURRENT (packaging-fix) v6 jar as
    installed live: 34,547 B, SHA-256
    99cf7211878c91ac43e0839aba48ebc21a8445a1b860e462f34ba018663ab8c4.
    (The original pre-fix jar ba0606e9… / 34,488 B is recorded in the
    README/CHANGELOG/BUILD-RECORD history; it never loaded on Paper.)
  - packets/v6/ — the v6 install packet as filed and installed
    (INSTALL-PACKET.md, README.md, deploy-config.yml, SHA256SUMS,
    INSTALLED.txt).
  - FILE-LIST.txt + SHA256SUMS — package inventory, verified with
    sha256sum -c before transfer.
- Origin build workspace (VM): ~/workspace/combat-mode-20261208/testmode-v6/
- Origin verification evidence (fleet dir):
  evidence-min-FO-DROP-1796793226025.md (Atom A verification),
  evidence-FO-DROP-1796793226026-attempt2.md (Atom B staging proof),
  evidence-min-FO-DROP-1796794291159.md (plugin.yml fix + rebuild),
  MANIFEST-ARCHIVE.md failsafe 20261208-2337 entry (live install).
- No AI attribution: commits carry no Co-Authored-By trailers and no
  generated-with notes (house rule).
