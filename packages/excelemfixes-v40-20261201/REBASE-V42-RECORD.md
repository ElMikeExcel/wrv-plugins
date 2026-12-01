# GEAR SETS — REBASE ONTO LIVE v41: ExcelEMFixes v42 RECORD

Wink Reyes Valley · Dec 1, 2026, ~3:26–3:35 AM CT · Worker lane
for Board Supervisor run 1288 addendum · Item P-GEAR-SETS-20261130
No install, no MANIFEST write, no GitHub push, no sends.

## HEADLINE VERDICT: v42 BUILT, TESTED, BOOT-PROVEN, PACKET STAGED

The gear-sets delta now sits on the LIVE v41 tree (fall-return +
ghast-settle preserved and test-covered). The fileable candidate
is v42 — the v40 gear-sets jar must never be filed (it is based
on v39 and would regress fall-return and the mount settle fix).

## v41 base identity

- Tree: ~/workspace/bloodtemple-fallreturn-20261130/build/
  emfixes-v41/ (copied to emfixes-v42-gearsets/ in this folder).
- Base jar: ExcelEMFixes-v41.jar — 834,389 B / SHA-256
  96aa657b6e65941facf3f22c0e5955ff58b4e3bfb7b3563fa2fcc7776954b4ee
- Live premise re-verified fresh this run (bridge router,
  chisel, Dec 1 ~03:33 CT): live pull packet-v42/live-pull/
  ExcelEMFixes-v41-LIVE.jar is byte-identical to that candidate
  (834,389 B / 96aa657b…); live config 120,958 B / e53b5ef3…,
  gear-sets count 0, fall-return count 3.
- Lineage note: the v41 tree is v39 -> v40 (ghast settle, never
  installed standalone) -> v41 (fall-return). The gear-sets
  tree was v39-based (its ExcelEMFixes.VERSION read v39, no
  SettlePolicy, no fallreturn package) — the port is additive
  onto v41, nothing from v41 was overwritten by gear-sets files.

## Delta ported (v39 gear-sets tree -> v41 base)

- NEW package src/src/excelemfixes/gearsets/ (11 files):
  GearSetDef, GearSetDefaults, GearSetMath, GearSetsModule,
  grant/ClaimVerification, grant/GearSetGrantDef,
  grant/GearSetGrantDefaults, grant/GearSetGrantService,
  grant/GearSetQuestListener, grant/GrantLedger,
  grant/GrantPolicy. ClaimVerification/GearSetGrantService are
  the scheduler-driven deferred-verification design (pending
  queue + Bukkit scheduler verifier, NO Thread.sleep on the
  dispatch thread; the sleep-poll build 63abae60 was not
  resurrected — its code is not in this tree).
- ModuleRegistry.java: + gearsets import, + GearSetsModule
  after MeleeMitigationModule (fall-return entry untouched).
- ExcelEMFixes.java: VERSION v41 -> v42.
- plugin.yml: version v41 -> v42 only. (The gear-sets lane
  never added a plugin.yml description sentence or command —
  commands register dynamically; the v41 description text is
  carried verbatim.)
- src/config.yml: gear-sets block appended at EOF (158 lines
  from the gear-sets tree, incl. grant.verify-poll-ms: 4000);
  fall-return block intact above it.
- Tests: + GearSetsTest.java + GearSetGrantTest.java;
  run-tests.sh gains the 8 gearsets compile lines + the two
  gear test mains (fall-return + settle lines untouched);
  version pins v41 -> v42 in TimedEventGuideTest (2) and
  BridgeStatusTestMain (2).
- README.md: v41's carried verbatim (the gear-sets README is
  the separate README-gear-sets-draft.md, a surfaces-lane item).
- build.sh: OUT=ExcelEMFixes-v42.jar.

## Tests (run-tests.sh, exit 0)

- Main suite: 2798 passed, 0 failed — includes
  FallReturnPolicyTest (51) and MountSettleTest, i.e. every
  v41 behavior still covered and green.
- GearSetsTest: 19 passed, 0 failed.
- GearSetGrantTest: 54 passed, 0 failed.
- Bedrock suites A/B green (71 + 24 + 71 + 24 checks).
- Log: run-tests-v42.log in this folder.

## Mirror boot proof (copy of rig-eo, Paper 26.2, EM 10.9.8)

Log: mirror-boot-v42.log in this folder. SEVERE 0. Lines:
- "Fall return ready — an elite in combat that falls 6+ blocks
  below its placement point and stays stranded is returned…"
- "Gear Sets grant service ready — ledger holds 4 granted
  pieces." (the rig-eo persisted exactly-once ledger carried)
- "Gear Sets ready — 8 quest-line sets active (bonus at 4 of
  4 worn)."
- "ExcelEMFixes v42 ready — modules: […, fall-return, …,
  gear-sets, …]" — 30 modules; Done (82.400s).

## Final jar (the filed candidate — stamped LAST)

- emfixes-v42-gearsets/ExcelEMFixes-v42.jar (copy also in
  packet-v42/), 877,421 B
- SHA-256 fa3503b3172b92b31781cbbb18dda6d79788503e8a568ec5dba3045dce4d13b2
- mtime 2026-12-01 09:28:15 UTC (03:28:15 CT)
- Reproducibility: built twice from clean via build.sh —
  byte-identical both times (fa3503b3… / 877,421 B).

## The fa5c5586 vs ff881cfc discrepancy — EXPLAINED

EXACTLY-ONCE-RECORD.md stamps the v40 jar 857,615 B /
ff881cfc…; the jar on disk in emfixes-v40-gearsets/ is
857,622 B / fa5c5586…. Both jars survive (record jar in
rig-eo/plugins/, disk jar also in rig-059/plugins/) and were
diffed entry by entry. Exactly two entries differ:

- config.yml (123,302 -> 123,305 B): one comment word —
  "every half second" -> "every quarter second".
- gearsets/grant/GearSetGrantService.class (17,080 -> 17,089 B):
  the deferred verifier's scheduler cadence was tightened from
  every 10 ticks (~500 ms) to every 5 ticks (~250 ms)
  (source: PollTracker cadence constant + javadoc, now
  "every 5 ticks (~250 ms)").

So: after the exactly-once record was written, the verifier
cadence was tightened 10 -> 5 ticks, the jar was rebuilt
(deterministically — a clean rebuild of the current gear-sets
sources this run reproduces fa5c5586… / 857,622 B exactly),
and the rebuilt jar went to rig-059, but EXACTLY-ONCE-RECORD.md
was never re-stamped. Not corruption, not a stray touch: a
real, small post-record source change + rebuild. The v42 port
uses the CURRENT sources, so v42 carries the 5-tick cadence —
the rig-059-proven form. Neither v40 hash is a filing
candidate anymore; v42 supersedes both.

## Packet staged

- ~/workspace/gear-sets-build-20261201/packet-v42/ —
  INSTALL-PACKET.md (Lint: 3051 B / max line 87 /
  non-ASCII 9), RECEIPTS.md (SHA-256
  a5ff919f249bdb3a376fe4a9bca7eda03da9d740997d7c6e28849e6507d051ce),
  ExcelEMFixes-v42.jar, config-v42-candidate.yml
  (128,166 B / 98efc1fe… = live config + gear block append),
  live-pull/ (the two G1 receipts).
- The Supervisor files the MANIFEST pointer stub.

## Follow-ons (D228 drops written this run)

1. MANIFEST filing of packet-v42 (Supervisor).
2. Records PR #339 update must carry the v42 jar/tree, not v40.
3. Post-install EM-world self-test with screenshots (install-
   gated; named in the packet's proof-owed line).
