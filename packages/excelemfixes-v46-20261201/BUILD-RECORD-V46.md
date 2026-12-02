# BUILD RECORD - ExcelEMFixes v46 (gear-sets auto-register + sweep-reply fix)

Date: Dec 1, 2026 (build lane 17:31-18:05 CT / 23:31-00:05 UTC)
Lane: WRV build worker for the Board Supervisor; follow-on
drop ~/hooks/state/followon-drops/drop-1796167822197.json.
Desk/build only - NO install, no live changes, no sends.
Install is failsafe-owned via the filed MANIFEST entry.

## What was completed (carrier completion of the partial v46 tree)

1. RUNTIME WIRING (was: PackState/PackBindings referenced by
   nothing): GearSetsModule now runs the auto-register pass -
   - PackState.activeSets(...) (new pure helper) gates every
     bound set: ACTIVE only when the definition ships enabled
     AND its pack is live (PackState.verdict: ExcelExpansions
     released OR descriptor isEnabled).
   - The module reads plugins/ExcelExpansions/release-state.txt
     and each bound descriptor under plugins/EliteMobs/
     content_packages/, logs one auto-register line per bound
     set at enable, and rechecks every 60 s (config
     auto-register.recheck-seconds), logging only changes.
   - Config binding overrides supported (auto-register.packs.*
     via PackBindings.withOverrides, new pure helper).
   - Grant runtime wired too: the grant service receives the
     pack-gated set list (inactive sets cannot grant), and its
     lines' milestone spacing is computed from the LOADED
     quest count (PackState.loadedLine over a recursive scan
     of EliteMobs' customquests folder).
   - /gearsets status now also prints the per-set pack state.
2. TESTS: GearSetAutoRegisterTest written (39 checks: overlay
   parse, effective state, descriptor parse, verdict OR-logic,
   registration pass incl. the live-shaped 8-active case,
   descriptor-only and overlay-only release, shipped-disabled
   stays off, unbound passthrough, overrides, loadedLine,
   withActive). GearSetsTest's 2 stale Trickster's pins fixed
   (ships ENABLED now; pack-inactive copy never activates).
   Version pins updated (plugin.yml / ExcelEMFixes.VERSION /
   TimedEventGuideTest / BridgeStatusTestMain) v45 -> v46.
3. VERSION + JAR NAME: plugin.yml v46, build.sh OUT =
   ExcelEMFixes-v46.jar. The misnamed fold-in jar in the v46
   tree (ExcelEMFixes-v45.jar, 905,733 B / aa37385b...) was
   RENAMED to ExcelEMFixes-v45.jar.DO-NOT-INSTALL-foldin-precarrier
   in emfixes-v46-gearsets-autoregister/ - it can no longer be
   mistaken for the installed v45 (898,461 B / 77c5b8b4...).
4. CONFIG: shipped config + packet candidate both carry the
   new auto-register block and tricksters enabled: true.
   Packet candidate built on the same-day live pull; diff vs
   live = exactly those two gear-sets changes.
5. GrantDefaults javadoc corrected: it claimed Eternity/Oasis
   grant defs had been added; they had not (native-pay lines
   carry no grant defs - their registration is the bonus
   engine's, via PackBindings). No quest filenames invented.

## Structured evidence

- Full suite (run-tests.sh, canonical run): 3,063 checks,
  0 failures - TestMain 2,847/0; GearSetsTest 20/0;
  GearSetGrantTest 79/0; GearSetAutoRegisterTest 39/0;
  bedrock-abilities sections 78/0. Log: run-tests-v46.log.
  Known flake: TestMain "Jester-shaped: armor named first
  on the tie" failed 2 of 3 runs this lane (pre-existing,
  on record since the fold-in); canonical saved run green.
- Jar: emfixes-v46-gearsets-autoregister/ExcelEMFixes-v46.jar
  = packet-v46/ExcelEMFixes-v46.jar - 910,300 B / SHA-256
  201b1742322cdf0af83f948a3d3ae680df561d927d1fdef56c7d5a38087f20e0.
  Deterministic: two consecutive builds byte-identical
  (verified twice, before and after the log-spam fix).
- Mirror proof (PC mirror, MIRROR-BOOT-PROCEDURE.md):
  refreshed from latest snapshot snapshot-12012026.1638
  (robocopy /MIR; the snapshot carried live v45 jar +
  config, verified on removal), candidate jar + config
  placed, ExcelRestartCountdown held (DungeonRig absent
  from the snapshot - nothing to hold), mirror ports
  re-pointed 25566 / RCON 25511 after the snapshot's live
  ports (20795) conflicted, start cmd updated to the
  snapshot's paper-26.3-272.jar. Final-bytes boot:
  Done (46.001s); "ExcelEMFixes v46 ready" (31 modules);
  exactly 9 auto-register lines - 8 ACTIVE (pontis-mille,
  eternity, oasis x5, kingdom-miners), tricksters ->
  inactive (ExcelExpansions=unreleased, descriptor=
  disabled); "Gear Sets ready - 8 quest-line sets
  active"; grant service ready; SEVERE 0; recheck silent
  at +75 s (still 9 lines). Mirror stopped via RCON;
  held jar restored; 0 .held files remain (verified).
  Log: packet-v46/mirror-boot-v46.log.
  Note: the task brief's "Trickster's active" expectation
  is contradicted by the live evidence - Yggdrasil is NOT
  live (descriptor false, no overlay row), so the correct
  proven behavior is Trickster's INACTIVE until release;
  the unit suite proves it registers the moment either
  release signal flips.
  Also noted: on the mirror, non-Primis packs printed
  ExcelExpansions=released (the snapshot's ExcelExpansions
  state as booted there); on the live pull only M-02 is
  released and the other live packs register via their
  enabled descriptors - either signal alone is sufficient
  by design, and the verdicts agree.
- G1 receipts: packet-v46/RECEIPTS.md (bridge pulls
  Dec 1, 2026, 23:40 UTC: live v45 jar 898,461 B /
  77c5b8b4...; live config 131,396 B / b1c3a9e8... -
  changed since the v45 install record, candidate built
  on this pull; release-state.txt 709 B / a8908f66...;
  descriptors primis/story/oasis/goblin true, yggdrasil
  false).

## Filing

- Packet: ~/workspace/gear-sets-build-20261201/packet-v46/
  INSTALL-PACKET.md - lint: 3,906 B / max line 86 /
  non-ASCII 0 (targets met); RECEIPTS.md beside it
  (4,941 B / b69a0e62...).
- MANIFEST: PENDING pointer stub filed in
  ~/workspace/wrv-install-queue/MANIFEST.md under
  "## PENDING entries" (ExcelEMFixes v46, Dec 1, 2026).
- Surfaces staged (NOT published): packet-v46/surfaces/
  SURFACES-V46-STAGED.md (README addendum, What's New
  website + in-game drafts incl. the fold-in's sweep-reply
  line, Guide note, tips + menus no-change verdicts).
  Post-install surfaces execution remains the already-
  filed drop-1796167822198; the in-game What's New TEXT
  entry is already PENDING in the MANIFEST, gated on the
  v46 install marker + self-test.

## Follow-ons owed at finish

- None new from this lane: install (failsafe, via the
  filed entry), post-install self-test, and surfaces +
  records publication are all already owned/filed (the
  self-test + surfaces ride the install chain and
  drop-1796167822198). No new D228 drop was written, to
  avoid duplicating drop-1796167822198.
