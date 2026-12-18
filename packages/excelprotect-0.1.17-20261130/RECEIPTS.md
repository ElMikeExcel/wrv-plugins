# RECEIPTS — P-AUDIT-PROTECT-LOG-STORE-20261130 (Nov 30, 2026)

Build lane records of record:
~/workspace/server-audit-20261130/PROTECT-LOG-STORE-BUILD.md (the
0.1.16 first build) and
~/workspace/protect-logstore-rebase-20261130/REBASE-RECORD.md (the
0.1.17 re-base). Install record of record:
~/workspace/wrv-install-queue/runs/20261130-0504-failsafe/RUN-RECORD.md.

## Artifacts
- ExcelProtect-0.1.17.jar — 310,803 B — sha256
  d217c84b2d9141eb09afa47d95fd90ebc07ff2d2706a9556d516feb67d27cd65
  (build tree jar == installed jar byte-for-byte, re-hashed on the
  VM by the install window and again at records time).
- Determinism: local-build.sh run twice on the final tree —
  byte-identical; fingerprint gate PASS
  (EXC-PROTECT-0.1.17-WRV-20261130-01-a17117).

## Live-lineage baseline (before any change)
- The 0.1.16 label-fix tree (PR #334's tree of record) rebuilt
  UNMODIFIED with its own local-build.sh: jar byte-identical to the
  installed 0.1.16 jar (305,806 B, sha256 d59057e3...),
  JUnit 136/136. The lineage is the live source, proven, not assumed.
- G1 live pull (bridge, session-less, 2026-11-30 04:46 CST): live
  jar D:/muse-servers/wrv/plugins/ExcelProtect-0.1.16.jar 305,806 B
  / d59057e3... == installed 0.1.16 jar of record; live config
  16,002 B / c17204010170fe09d67bfeea348e89f50da071e3526bc834ee1897af69c98a9b
  (no log-store section — merge-only at install, never blind-replace).

## Tests (changed tree)
- ExcelProtect 0.1.17 `bash local-build.sh` (JUnit ProtectTest):
  144 found, 144 successful, 0 failed (135 base + 1 label-fix
  registration check + 8 new log-store checks).

## Install verification (live, Nov 30, 2026, failsafe window 0504)
- Boot: Done (32.252s) at 05:11:57 CT; "Enabling ExcelProtect
  v0.1.17"; "[ExcelProtect] log store: ON
  drop-plain-after-verified-gzip (0.1.17)"; "READY version=0.1.17";
  /excelprotect status version=0.1.17; SEVERE 0.
- Label-fix regression trio PASS: `deathrecord restore MikeExcel`
  answered by ExcelDeathRecord, NOT Protect; `excelprotect deaths
  MikeExcel` parity with the proven 0.1.16 install;
  `excelprotect status` answers as above.
- Housekeeping census after boot: data folder 810 files /
  174,605,679 B -> 612 files / 69,225,510 B (reclaimed
  105,380,169 B); .jsonl 219 -> 20 files (today's streams kept);
  .jsonl.gz 580 files unchanged; dual-format pairs for pre-install
  days 199 -> 0.
- Gzip spot checks: players-2026-11-29.jsonl.gz decompresses to
  38,569 B / 135 lines = the pre-install plain file byte-exact;
  snapshots-2026-11-28.jsonl.gz decompresses to 73,781 B =
  pre-install plain size byte-exact.
