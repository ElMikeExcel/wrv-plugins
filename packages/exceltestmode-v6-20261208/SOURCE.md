# SOURCE — ExcelTestMode v6 records package

- Repo: ElMikeExcel/wrv-plugins
- Branch: record/exceltestmode-v6-20261208 (based on main)
- Package path: packages/exceltestmode-v6-20261208/
- Publication claim: PENDING — filled by the publication amend after the
  draft PR is opened (duplicate check before push: `gh pr list --search
  exceltestmode` returned only the v1/v3/v4/v5 record PRs #316/#317/#319/
  #320 — no v6 record PR existed).
- Contents:
  - README.md — full record write-up / operator Q&A for Combat Mode v6.
  - CHANGELOG.md — detailed v6 changelog.
  - BUILD-RECORD.md — build + verification record.
  - SOURCE.md — this file.
  - source/ — cumulative v6 source tree (src/, tests/, config.yml,
    plugin.yml, build.sh, run-tests.sh; no build/ output, no jars).
  - ExcelTestMode-v6.jar — the v6 jar as built (34,488 B, SHA-256
    ba0606e91a149a29ef8b75b88ef2ae989f31faa220b4f5293d726969f9ccac78).
  - packets/v6/ — the v6 install packet as filed in the install queue
    (INSTALL-PACKET.md, README.md, deploy-config.yml, SHA256SUMS).
    Filed PENDING, not yet installed at deposit time — no INSTALLED
    marker yet.
  - FILE-LIST.txt + SHA256SUMS — package inventory, verified with
    sha256sum -c before transfer.
- Origin build workspace (VM): ~/workspace/combat-mode-20261208/testmode-v6/
- Origin verification evidence (fleet dir):
  evidence-min-FO-DROP-1796793226025.md (Atom A verification) and
  evidence-min-FO-DROP-1796793383678.md (install packet filing).
- No AI attribution: commits carry no Co-Authored-By trailers and no
  generated-with notes (house rule).
