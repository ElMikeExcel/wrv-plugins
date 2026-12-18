## PENDING — ExcelEMFixes v77 (Dec 7, 2026)
# INSTALL PACKET — ExcelEMFixes v77 (SharedDungeonLoot vote-table poll fix)
Filed Dec 7, 2026 by fleet session worker (task
P-SHAREDLOOT-VOTE-TABLE-FIX-20261207, attempt 2 close-out;
attempt 1 built v77 and was cut by the session timeout before filing).
Defect record: ~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/gap4-party-proof-evidence-P-GAP4-PARTY-PROOF.md
(P-GAP4-PARTY-PROOF on v71: 10/10 party kills eligible=2,
suppressed=0, delivered=0, standDowns={no-vote-table=10} — the
MONITOR +1-tick intercept looked up EliteMobs' SharedLootTable
once and stood down even when EM opened a shared-loot vote
seconds later).
Build evidence: ~/workspace/goals/family-minecraft-server-build/hidden_files/fleet/sharedloot-votefix-evidence-P-SHAREDLOOT-VOTE-TABLE-FIX-20261207.md

## Fix
- DungeonLootListener.intercept no longer stands down on the
  first no-vote-table lookup. SharedLootCore poll policy:
  first lookup at +1 tick, then one retry every 10 ticks, at
  most 21 attempts (last attempt at tick 201) — covers the
  observed ~140-tick vote-announcement lag with margin, well
  inside EliteMobs' vote/distribution deadline. Only after the
  bounded window is exhausted does the module stand down
  no-vote-table (solo behaviour unchanged).

## Candidate
- **Candidate:** ExcelEMFixes-v77.jar
- ExcelEMFixes-v77.jar — 1,414,556 B / sha256
  655723f03ebca7897d6d103dc7e6409051a1b795e35c6a0c50e3306590a86e40
  at ~/workspace/sharedloot-votefix-20261207/build/ExcelEMFixes-v77.jar
- Tests (attempt 2 re-verified Dec 7, 2026): SharedLootCore
  poll tests 30/30 PASS (incl. table at tick 137 found by poll;
  poll bounded at cap), PluginYml 2/2, SeamBind 3/3 against
  pinned EliteMobs 10.9.10; main pack suite run-tests.sh
  exit 0, 0 failures; module suites eliteladder 278/0,
  guildgate ALL PASS, rewardguard PASS, seallog 4/4.
  Known unrelated standalone-suite noise (NOT v77-caused,
  recorded in the build evidence): expansions WatcherTest
  4 stale band-expectation fails (M-29/M-11 data drift after
  the Binder/Diamond band changes) and sealalerts 4 webhook
  stub HttpTimeout fails in the VM test environment.

## Live-jar gate (STOP on mismatch)
- Live plugins/ExcelEMFixes-v76.jar = 1,413,901 B /
  8a5d2be15d669c23649b4c5f8160e142c2affbef1ab9cbfe6484b7544c005fde
  (per MANIFEST-ARCHIVE v76 install record, failsafe run
  20261207-0337). Re-pull and re-hash at window start; STOP
  on mismatch.

## Scope
- JAR-ONLY swap: ExcelEMFixes-v76.jar -> ExcelEMFixes-v77.jar.
  NO config change (the shared-dungeon-loot module section is
  unchanged; poll constants are compiled policy, not config).
  NO data migration.
- Rollback: outgoing v76 jar renamed to
  ExcelEMFixes-v76.jar.bak in plugins/ (plus the byte-identical
  build copy at ~/workspace/sharedloot-votefix-20261207/build/
  ExcelEMFixes-v76.jar). Rollback = restore v76 jar + restart.

## Gates
- Standard failsafe discipline: own v2 marker with re-checks
  before Shut Down and before Start; BACKUP FIRST + cap-at-6;
  emptiness list = 0/10 twice before the swap.

## Boot verify
- Log lines: "Shared Dungeon Loot module enabled"; guild
  OPEN 5 of 5; SEVERE 0 attributable to ExcelEMFixes;
  list-after 0/10.
- Marker: ~/workspace/sharedloot-votefix-20261207/packet-v77/INSTALLED.txt

## After install
- P-GAP4-PARTY-PROOF re-proof (party delivery leg) is blocked
  on this build being LIVE in a snapshot; its recheck fires
  once v77 is installed. Do NOT close that task with this
  packet — it re-runs its own mirror proof.
- Same-pass surfaces owed at install: ExcelWhatsNew in-game
  entry + ExcelGuide note + website What's New for the v77
  party-loot fix (player-facing: party dungeon loot now
  delivers identical copies to the whole party as designed).
