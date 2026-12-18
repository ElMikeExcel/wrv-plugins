# INSTALL PACKET — ExcelTDGuard 0.1.1 (DRAFT, not filed)

- Prepared by: board supervisor run 607, worker W4 (build).
- Date prepared: Thu Nov 19, 2026.
- Lint: 5922 B / max line 158 / non-ASCII 19 (em-dashes only; the
  proposed MANIFEST entry's Notes line is wrapped to the same
  words — the triage's entry text is otherwise verbatim)
- Packet folder: ~/workspace/tdguard-011-fix-20261119/
- Build record: BUILD-RECORD.md in this folder.
- Status: DRAFT ONLY. The parent seat files this packet to the
  MANIFEST; this build did not file it, install it, or touch the
  live server or panel.

## Candidate

- Artifact: ~/workspace/tdguard-011-fix-20261119/ExcelTDGuard-0.1.1.jar
  33,995 B / SHA-256
  5200f3b1b2aa8cce20de46f8d0bccb1951f96f6d3d8233b82d59673c09ec2c5b
- Build: ExcelTDGuard-0.1.1, deterministic (double-build +
  clean-room rebuild byte-identical; base gate: 0.1.0 rebuilt
  byte-identical first). Unit tests 159/159.
  See BUILD-RECORD.md.
- Rig: mirror load proof PASS, 23 pass / 0 fail, SEVERE 0 on every
  boot; boots with EternalTD absent (idles, loads clean) and
  present (loads after it, softdepend ordering proven). See
  RIG-REPORT.md in this folder. The first candidate jar
  (SHA-256 0c81d1d5…) failed to load on the rig (invalid
  plugin.yml — a ": " in the description) and was superseded;
  only the fixed jar above is the candidate.
- Source zip: ExcelTDGuard-0.1.1-source.zip in this folder,
  81,639 B, SHA-256
  12fdf7b3bcc53341cc5465b7d63fa1bee8c2fc71f5532c5a0214c0718042c083

## What it fixes (Marvin Nov 19, TRIAGE-RECORD.md)

1. Hunger/saturation not restored after a TD match or /etd quit
   — session-clone to hub crossings now restore the pre-entry
   food trio exactly (Bug 2, TDGuard-side).
2. Player can fly at match start if they move before touching
   ground — a bounded entry flight guard forces flying off until
   first ground contact on session entry (Bug 3, TDGuard-side).
   Neither fix needs a MagmaGuy-side EternalTD change; neither
   was dropped. Full diagnosis in BUILD-RECORD.md.

## Live-premise receipts (G1) — same-day, Nov 19, 3:50 PM CST

Fresh pull via Homebase rclone (method copied from the sibling
W3 pull, proven the same day); pulled files in `live-pull/`
beside this packet, hashes verified on the PC and again locally
after download:

- Live ExcelTDGuard jar: plugins/ExcelTDGuard-0.1.0.jar,
  29,983 B / SHA-256
  738aae7f35bf05ae5411cd0ecb61635fbb6f641ea0afe6326e3be4b0eabb742e
  — EXACT vs the 0.1.0 build of record (and byte-identical to
  this build's base-gate rebuild).
- Live EternalTD jar: plugins/EternalTD-1.7.10.jar, 4,491,584 B /
  SHA-256
  3e0a14bacd31d6ea3d4c57fbbea6a89963d38790ba40134f6255d7eab8180c48
  — EXACT vs the SCOPE installed-bytes hash.
- Live TDGuard config: plugins/ExcelTDGuard/config.yml, 2,153 B /
  SHA-256
  e4284b1c78b125b60677221ddfdaa077018893dd4a30c98925373e2009c5a3ff
  — 0.1.0 shape (sweep 100, max-age 30, no
  `entry-flight-guard-max-ticks` key; the new key reads as its
  default 200, so no config replacement is needed).

## Live-jar gate

- This is a REPLACEMENT, not a new plugin. STOP if no
  ExcelTDGuard jar is live at gate time (premise void; re-base
  before proceeding).
- STOP if the live jar is not 0.1.0 at the hash above (a
  different live version voids the replacement premise; re-base).
- Softdepend premise (ordering only, not a stop gate): live
  EternalTD-1.7.10.jar at the hash above. If EternalTD is
  absent or differs at gate time, note it and proceed — the
  0.1.0 rig proved the plugin enables and idles without it.

## Scope

- ONE gated unit: replace ONE jar,
  plugins/ExcelTDGuard-0.1.0.jar, with
  plugins/ExcelTDGuard-0.1.1.jar (bytes per Candidate above);
  remove the 0.1.0 jar in the same window (no two versions live).
- No config replacement: the live plugins/ExcelTDGuard/config.yml
  keeps its values. The new key entry-flight-guard-max-ticks is
  absent live and reads as its default (200 ticks) — verified in
  code (null key = default); no config file is touched.
- Existing snapshots.yml is kept as-is: a player holding a live
  0.1.0 snapshot keeps it across the jar swap, and 0.1.1 reads
  the same entry shape (no schema change).
- Marker: ~/workspace/tdguard-011-fix-20261119/INSTALLED.txt
  (written by the install lane at install time, per the 0.1.0
  pattern — not present now).

## Proof owed after install (D122, not a gate)

Marvin's Test 5B sequence re-run after release: enter TD at
full hunger, play until hunger drops, quit — food bar back to
exactly full; enter a match, move immediately without touching
ground — no flight; flight state after exit matches pre-entry
state. Surfaces owed at install: What's New BOTH (website
section + in-game changelog) + website pair; Guide held under
hibernation. Installs in any verified-empty window; backup-first.

## Proposed MANIFEST PENDING entry (parent seat files)

```
## PENDING — ExcelTDGuard 0.1.1 (Nov 19, 2026)
- Packet: ~/workspace/tdguard-011-fix-20261119/INSTALL-PACKET.md
- Artifacts: ~/workspace/tdguard-011-fix-20261119/ExcelTDGuard-0.1.1.jar — 33,995 B / SHA-256 5200f3b1b2aa8cce20de46f8d0bccb1951f96f6d3d8233b82d59673c09ec2c5b
- Marker: ~/workspace/tdguard-011-fix-20261119/INSTALLED.txt
- Notes: Fixes both Marvin Nov 19 TD custody bugs: (1) hunger/saturation not restored after a TD match
  or /etd quit — restore pre-entry food + saturation exactly on match end and on quit; (2) player can
  fly at match start if they move before touching ground — suppress flight on TD match entry until
  grounded / restore pre-entry flight state. Source: Marvin's 11:39 AM email (msg 1a1f4e43b2fb4653) +
  TRIAGE-RECORD.md in ~/workspace/marvin-triage-20261119/. Build gates per D122 ship-it; post-install
  proof is Marvin's Test 5B sequence re-run, after release. Installs in any verified-empty window;
  backup-first. Same-pass surfaces in the same pass.
```
