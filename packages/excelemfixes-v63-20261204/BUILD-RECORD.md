# SIGIL BUILD RECORD - ExcelEMFixes v63, Class Sigil id 8

Lane: Board Supervisor run 1526 worker (build lane).
Item: P-CENSUS-SIGIL-ID8-20261202.
Claim handle: drop-1796392917337.json, claimer
board-supervisor, run 1526 - verified CLAIMED at lane start
(dispatch_claim.py check: result CLAIMED, claimed_at
2026-12-04T14:10:49Z) and re-checked immediately before
build work (same result).
Venue: MIRROR - all proof on the PC mirror (refreshed from
snapshot-12042026.0613); a mirror result closes the test,
nothing was re-run live. No installs, no live edits, no
sends, no MANIFEST edits; parent-backlog.md and
board-manager-state.md untouched. ExcelShops NOT edited.

## VERDICT: BUILT + PROVEN ON MIRROR + PACKET COMPLETE

ExcelEMFixes v63 candidate registers the Class Sigil with
ExcelItems as id 8 at enable, unconditionally, with the
Field Medic-style log line the packet verification greps
for. Packet draft completed at packet-v63/ (candidate line,
tests, G1 receipt, packet_version_check PASS).

## Root cause (refines the r1525 verdict)

The r1525 verdict stands (registry side stale; ExcelShops
id 8 correct). The mechanism, from the live source: a
SigilItems.register() DID exist, but only inside
BedrockAbilitiesModule.enableGestureLayer() - gated on the
bedrock-abilities module being enabled AND a gesture
method being on AND the sigil leg being on - and it logged
NOTHING on success, so the 40-boot census could never see
it and any boot with that module/leg off (e.g. the Dec 1,
2026 enabled:false flip, the two WARN boots) had no id 8
at all. v63 decouples the registration from all of that.

## What was built

- Build tree: ~/workspace/board-r1526-wave/build-emfixes-v63/
  (copy of the v62 tree; the v62 tree was NOT modified).
  Base gate: v62 jar in the copied tree = 1,311,954 B /
  SHA-256 7f7b4eaa89934028b3412239f8913c505533007a4172ede1ded95b72c6e5f04e
  == packet-v62 candidate == the G1 live jar (below).
- NEW module excelemfixes.sigilregistry:
  - SigilRegistryModule (id "class-sigil", display "Class
    Sigil Registry") - imports no ExcelItems type; presence
    check first (Field Medic pattern), then delegates.
    Log lines: REGISTERED -> "Class Sigil registered with
    ExcelItems as id 8 (class_sigil)."; ALREADY_OURS ->
    "Class Sigil already registered as ExcelItems id 8
    (class_sigil)."; CLASH / ExcelItems absent / unusable
    -> one warning, module stands down, registers nothing.
  - SigilRegistryBridge - the module's only ExcelItems-
    naming class; delegates to the existing
    SigilItems.register() so the definition (SigilItem:
    id 8, key class_sigil, handler
    excelemfixes:bedrock-abilities) stays defined in
    exactly one place, unchanged.
  - Registered in ModuleRegistry immediately before
    BedrockAbilitiesModule, so id 8 exists before the
    gesture/claim legs run; their registration attempt
    now resolves ALREADY_OURS.
- BedrockAbilitiesModule: its sigil registration success
  now also logs (REGISTERED / ALREADY_OURS lines) -
  census visibility for the old path too.
- Config: new modules.class-sigil section (enabled: true)
  in the shipped config.yml. The core defaults a missing
  module toggle to ON, so the module runs under a live
  config with no class-sigil section - proven on the
  mirror (snapshot config had 0 class-sigil sections).
  The packet is a jar swap only; no live config placement.
- Version stamps: ExcelEMFixes.VERSION v62 -> v63,
  plugin.yml version v63, build.sh OUT ExcelEMFixes-v63.jar;
  the four version-pin tests re-stamped v62 -> v63
  (TimedEventGuideTest, BridgeStatusTestMain,
  PluginYmlTestMain, RewardGuardStatusTests).
- New test: SigilRegistryTest (5 checks pinning
  REGISTRY_ID 8, KEY class_sigil, definition id/key,
  handler label), wired into TestMain.

## Candidate

- packet-v63/ExcelEMFixes-v63.jar (also in the build tree)
  - 1,315,501 B / SHA-256
    7ce8e33f4286f767c219e1c8fd4d8a8a1aead4a55c75d9cedefcd3553ccb61b3
  - Deterministic: two builds byte-identical (cmp clean;
    build logs build-v63-1.log / build-v63-2.log).

## Tests (this lane, sequential - seal-alerts loopback
## stubs stay pinned to 39117-39121, verified in source)

- Pack main suite (run-tests.sh): 2868 passed, 0 failed
  (2863 v62 baseline + 5 new SigilRegistryTest checks);
  bedrock-abilities Runs A/B pass. Log: run-tests-v63.log.
- expansions PASS; elite-ladder PASS; shared-dungeon-loot
  PASS; reward-guard PASS (39/39 status assertions);
  seal-log PASS; guild-gate PASS (all suites ALL PASS).
- seal-alerts: 24/28 - 4 WebhookSenderTest local-HTTP
  failures. BASELINE-IDENTICAL: the pristine v62 tree in
  this seat fails the same 4 (24/28) - a pre-existing
  environment failure, not a v63 regression.
- PRE-EXISTING FLAKE (not v63-caused, follow-on filed):
  SkillNudgeMathTest "Jester-shaped: armor named first on
  the tie" - SkillNudgeMath.evaluate iterates a Map.of
  (salted iteration order per JVM). Pristine v62 tree,
  6 TestMain runs this lane: 3 PASS / 3 FAIL of that one
  check. v63 runs show the same behaviour; the clean
  2868/2868 run above is the recorded pack result.

## G1 live-jar gate receipt (Dec 4, 2026, bridge, read-only)

- Receipt file: packet-v63/RECEIPTS.md (this folder's
  packet; pull copies in live-pull/).
- Live plugins/ExcelEMFixes-v62.jar: 1,311,954 B /
  SHA-256 7f7b4eaa89934028b3412239f8913c505533007a4172ede1ded95b72c6e5f04e
  == v63 build base. GATE PASS.
- Live plugins/ExcelEMFixes/config.yml: 166,468 B /
  SHA-256 717fcbe624d37aee2272798c6b6f212271e45eb2eaa81153b4f2524d670c3198;
  bedrock-abilities enabled: true today, gesture
  sigil-enabled: true, class-sigil sections: 0.

## Mirror proof (MIRROR - PC wrv-testserver; closes test)

- Refresh: robocopy /MIR from the latest snapshot
  D:\muse-servers\backups\snapshot-12042026.0613 (Dec 4,
  2026 06:13 CST panel snapshot, the v62-window backup).
  Named snapshot: snapshot-12042026.0613. Refreshed state:
  ExcelEMFixes-v61.jar 1,302,166 B / 6f71f8c63dd98637eb...,
  config 165,309 B / af724dc5881088a935... with
  class-sigil sections: 0; ExcelItems-0.1.0.jar and
  ExcelShops-1.3.14.jar present. Game clients: 0.
  (mirror-stage-log-v63.txt)
- Attempt 1 note: the first boot never started - the
  snapshot carries paper-26.3-273.jar while the mirror's
  start-testserver.cmd names paper-26.3-272.jar
  ("Unable to access jarfile", mirror-console-v63-attempt1.log).
  Fix applied mirror-side only in boot2: copied the 273
  jar to the 272 name + moved the stale latest.log aside
  (the attempt-1 "Done" was that stale log); both undone
  at restore. No live file was touched.
- Boot (mirror-boot-log-v63.txt; evidence log
  mirror-latest-v63.log = 149,005 B / SHA-256
  6cf1348fb4b7a80a9ab0f3f30bf7bcd83aeadab153f076ab7654de43cf992e0d):
  - Done line seen; candidate placed at 7ce8e33f... .
  - "Class Sigil registered with ExcelItems as id 8
    (class_sigil)." x1 (the new module, at enable, under
    a config with no class-sigil section).
  - "module enabled: Class Sigil Registry (class-sigil)" x1.
  - "Class Sigil already registered as ExcelItems id 8
    (class_sigil)." x1 (bedrock-abilities leg, ALREADY_OURS).
  - Field Medic lines for ids 6 and 7 present as before.
  - RCON /emfixes status: ExcelEMFixes v63, 39 modules
    incl. class-sigil.
  - ExcelShops "Mobile shop descriptions loaded after all
    plugins enabled: 64 products." with ZERO "unknown
    ExcelItems registry id 8" WARNs (the census's failing
    path, now clean).
  - SEVERE count: 0.
- Restore (mirror-restore-log-v63.txt): candidate removed,
  held jars un-held (held remaining: 0), data folder
  restored from the stage backup, paper-272 copy removed,
  pre-proof latest.log restored; final mirror jar =
  ExcelEMFixes-v61.jar 6f71f8c6... (the refreshed
  pre-proof state). Live server untouched throughout.

## Packet (completed draft - Supervisor files the stub)

- packet-v63/INSTALL-PACKET.md - Lint: 4,561 B / max line
  91 / non-ASCII 0. packet_version_check.py: PASS
  ("ExcelEMFixes candidate version v63 is a plain
  v-number"). This completes the build-gated draft at
  ~/workspace/board-r1525-wave/item4-sigil-id8/INSTALL-PACKET.md
  (candidate line, tests, G1 receipt, version check all
  filled in here in packet-v63/).
- packet-v63/RECEIPTS.md - Lint: 2,004 B / max line 74 /
  non-ASCII 0.
- NOT filed in MANIFEST.md by this lane; NOT installed.

## Follow-ons fired (D228)

- drop-1796394657970.json - Supervisor files packet-v63
  in MANIFEST for the failsafe (jar swap only, live-jar
  gate named).
- drop-1796394657971.json - v63 same-pass surfaces +
  records after install (Guide, website pair, What's New
  BOTH, tips + menus, README, wrv-plugins records).
- drop-1796394657972.json - SkillNudge tie-flake fix
  (pre-existing, baseline-proven; see Tests section).
