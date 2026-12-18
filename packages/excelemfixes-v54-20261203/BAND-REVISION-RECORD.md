# BAND-REVISION RECORD - ExcelEMFixes v54b: M-29 Binder of Worlds
# asserts band 100-150 (supersedes the v54 contentLevel-50 floor)
Item: Revise the ExcelEMFixes v54 build (ExcelExpansions fold-in
module) so M-29 asserts band 100-150, per Mike's ruling
Dec 3, 2026, 6:07 PM CT (tap card, adopting his own proposal
after the binder-of-worlds investigation,
~/workspace/binder-of-worlds-investigation-20261203/REPORT.md:
pack content uniformly level 100 - 18 bosses + 34 items;
descriptor contentLevel 50 is MagmaGuy's stale shipped field
that nothing reads; levelSync 205/200/195 is legitimate; the
real defect was M-29's NULL band in releases data, which made
the watcher return NOT_EVALUABLE forever).
Lane: WRV worker, Board Supervisor run 1481, claim handle
drop-1796341175178.json, claimer board-supervisor, run 1481.
Venue: MIRROR (closes the test; no live re-run).

## Verdict: REVISED + PROVEN ON MIRROR + PACKET-V54B READY
## (Supervisor re-files the MANIFEST stub in place of the
## current v54 stub; this lane did not edit MANIFEST and did
## not install anything. packet-v54 is SUPERSEDED by packet-v54b.)

## What changed (all inside build-emfixes-v54/)
1. src/expansions-releases.yml (57,132 B / SHA-256
   8e45305975187318dc45f63aca63e51e53b9095eaf0ac903c374948e1fa1f81e)
   - M-29 row: band_min null -> 100, band_max null -> 150,
     band_kind stays "fixed-band". band_source / band_note /
     band_text / trigger_text rewritten: asserted band 100-150
     per the Dec 3, 2026, 6:07 PM CT ruling, citing the
     investigation; the LOCK-PREP #8 "discrepancy stands / no
     single band asserted" wording is retired (contentLevel 50
     remains only as a records note: stale upstream metadata).
   - The asserted band lives in the build's releases data, not
     in the pack descriptor (the live descriptor is untouched).
   - Embedded copy verified inside the candidate jar:
     expansions-releases.yml lines 636-637 read band_min: 100 /
     band_max: 150 for M-29.
2. src/src/excelemfixes/expansions/core/Watcher.java (10,676 B /
   e1acde6a3f047897885bc3eb01e582b1b7949f41651ac6acafbaad130eb33906)
   - EXISTING_BAND_FLOORS {M-29: 50} -> {M-29: 100}: the map now
     mirrors the ASSERTED floor as a fallback only; evaluate()
     prefers band_min (now 100), so M-29's DUE test is: strict
     majority of actives with HighestLevelKilled >= 100.
     band_max (150) never bounds DUE (floor test only, as
     before). The DUE reason for M-29 now reads "(asserted band
     100-150 for M-29)".
3. Proposer.java (167085a4ce4e18a82678a30803a7311a12addb4579ba5be7450450ba495a8262)
   + ReleaseService.java (00fea18a662817e1b3e1d3340dfb740ed195ec494da8cecc095f71a8c101f071)
   - Fallback band-label / scope comments updated from
     "contentLevel 50" to the asserted 100-150 band. No logic
     change (bandLabel prefers bandMin-bandMax when present).
4. Tests: tests-expansions/FixedBandAutoReleaseTest.java
   (9,021 B / 27f9db7be8270a46bbacc7ca6d8ab3702358981019bb7a7f2c8deb93ace4146d)
   and tests-expansions/WatcherTest.java
   (acaa6730cad30306c0948c3abced92977a29c18112032323d9cbd39591dcbb0e).
   - FixedBand: M-29 checks now assert bandMin 100 / bandMax 150
     and floor 100 (was: band_min stays null + floor 50).
   - WatcherTest: "M-29 band asserted 100-150" replaces
     "M-29 no single band asserted".

## The two NEW watcher tests (FixedBandAutoReleaseTest, verbatim)
- PASS "M-29 DUE at HLK 100/100 actives (asserted band 100-150)"
  - verdict DUE and reason contains "asserted band 100-150"
    (roster jester HLK 100 / marvin HLK 100, 2 of 2 in band).
- PASS "M-29 NOT_DUE at HLK 100/99 actives (1 of 2 at/above 100,
  no strict majority)" (jester 100 / marvin 99).
Ordering note (from the investigation, unchanged by the band):
Diamond League M-27 shares floor 100 (band 100-150, phase 6)
but proposes first in storyline order; M-29 (phase 7, last
headline) stays behind M-23 (gate 115) / M-28 (gate 120) while
they are unreleased - the phase-order gate in evaluate().

## Tests (structured counts, this lane)
- Expansions suites (run-tests-expansions.sh): 181/181 PASS -
  WatcherTest 60, ReleaseTest 41, MirrorProof 7, LadderTest 23,
  AutoReleaseTest 15, FixedBandAutoReleaseTest 28 (incl. the two
  new M-29 tests above), MigrationTest 7. (Total unchanged vs
  v54: the new tests replace the old 50-band M-29 tests.)
- Pack suites (run-tests.sh): re-run 2863/2863 PASS
  (run-tests-v54b-r2.log). First v54b run: 2862/2863 - the single
  failure was the pre-existing flaky "Jester-shaped: armor named
  first on the tie", which also fails in v53's own baseline runs
  and passed on re-run; unrelated to this module.
- Candidate: packet-v54b/ExcelEMFixes-v54.jar - 1,039,718 B /
  SHA-256 bf6eaf18af6dfbd30539890e1092970efc8d045a676e1f56a35a9394c9b3af7b,
  deterministic (rebuild byte-identical, verified this lane).

## Mirror proof (MIRROR - PC wrv-testserver; refresh: the
## mirror's standing snapshot state, refreshed from
## D:\muse-servers\backups\snapshot-12032026.0230 in the
## mirror-prep lineage, verified at stage by pre-state hashes -
## ExcelEMFixes-v53.jar 969,133 B / 804ffa56... and
## ExcelExpansions-0.1.3.jar 68,624 B / 33c967bf..., both exact
## at stage 18:27 CT; hold jars per MIRROR-BOOT-PROCEDURE:
## DungeonRig absent, ExcelRestartCountdown held)
Evidence folder: mirror-stage-v54b/ (stage-log.txt, boot-log.txt,
boot-B-log.txt, boot-B3-log.txt, module-release-state*.txt,
restore-log-*.txt, release-state-B.txt, level-store-L100.txt).
- Boot 1 (revised jar, real mirror roster HLK 25/25, fixture
  state A): PASS - migration copies byte-identical (release-state
  4259 B / 0cf2f107..., level-store 1306 B / 7436370a...), settings
  imported from legacy config, enable line "57 manifest rows
  loaded ... dynamic floor: 25; per-pack dynamic floors:
  M-03=35 ... M-28=120", SEVERE 0, nothing released at HLK 25
  (correct: every gate is above the roster). Restore verified.
- Boot B3 (M-29 proof boot): EM signal staged AT ITS SOURCE -
  mirror EM player_data.db HighestLevelKilled for Jester/Marvin
  set 25/25 -> 100/100 (backup taken first:
  fold54-stage/backup/player_data.db.v54b-bak, 131,072 B);
  fixture release-state-B releases every earlier storyline row
  (M-01..M-28 incl. utility M-25/M-26, so M-29 is next headline);
  L100 level-store fixture. Verbatim log lines:
  "AUTO-RELEASE M-29 Binder of Worlds - 2 of 2 active person(s)
  in band (asserted band 100-150 for M-29) | Binder of Worlds
  auto-released by auto-release 2026-12-03 (ExcelExpansions
  0.1.5; Mike Dec 3 2026 ruling - DUE pack, no tap)"
  + "AUTO-RELEASE flip EliteMobs/content_packages/
  binder_of_worlds_sanctum.yml - FLIPPED (isEnabled -> true)";
  binder isEnabled: true after; module release-state carries
  M-29|released with releasedBy auto-release
  (module-release-state-B-final.txt, SHA-256
  5e02d96173f4c4ada09cc6bbc575137e37a0ab53fb8c895d3e236eb71a35ad3f);
  SEVERE 0; mirror stopped cleanly.
  (Two earlier B attempts are banked honestly in boot-B-log.txt:
  B1 proposed tap-held M-25 first because the fixture had not
  released the utility rows - phase-order working as designed;
  B2 aborted on the module folder left by B1 and was restored
  before B3. No bridge boot call was ever re-fired on an
  ambiguous result; completions were verified by log read-back.)
- Restore (final): mirror restored byte-identical
  (restore-log-final.txt: both jars + all EE data files
  match=True, iron match=True, 0 .held files, module expansions
  folder removed); binder_of_worlds_sanctum.yml restored from
  its stage backup (hash 226DC99BA59C9F4D23DF116141D56B8505F739F9F89A790CF7BA253C27CFFFD2,
  isEnabled: false); EM player_data.db restored from backup
  (HLK verified back at 25/25 for both players).

## Revised packet (ready for the Supervisor to re-file)
packet-v54b/INSTALL-PACKET.md: 8,258 B / SHA-256
b5f6713381ea87310358bf6ec9048b1055159f564b2486c4922a5cc7a3af42dc
P3 lint: 8258 B / max line 75 / non-ASCII 0 (P3 PASS)
packet-v54b/ also carries ExcelEMFixes-v54.jar (hash above) +
config-addition-expansions-section.yml (6,971 B /
8edacee0574fe603f2cc43a03f294c223adce807eeccde9598d80d8aba0c33eb,
unchanged from v54). packet-v54/ is SUPERSEDED - do not file it.

Exact MANIFEST stub text for the Supervisor to file IN PLACE OF
the current v54 stub (this lane did not edit MANIFEST):
## PENDING - ExcelEMFixes v54 REVISED v54b (ExcelExpansions fold-in module + fixed-band auto-release; M-29 band asserted 100-150) - Dec 3, 2026
- **Packet:** `~/workspace/excelexpansions-fold-v54-20261203/packet-v54b/INSTALL-PACKET.md`
- **Candidate:** `packet-v54b/ExcelEMFixes-v54.jar` - 1,039,718 B / SHA-256 `bf6eaf18af6dfbd30539890e1092970efc8d045a676e1f56a35a9394c9b3af7b`; tests: expansions 181/181 (incl. new M-29 DUE at HLK 100/100 + NOT_DUE at 100/99), pack 2863/2863; mirror proof PASS (migration byte-identical, legacy gates floor 25 + ladder, AUTO-RELEASE M-29 at HLK 100/100 with asserted-band reason + binder flip, SEVERE 0, restore byte-identical)
- **Live-jar gates (STOP on mismatch):** live `plugins/ExcelEMFixes-v53.jar` = 969,133 B / `804ffa561f020944c0199a42229d1b7e4e9cf91cb990863a396b783ae298528d`; live `plugins/ExcelExpansions-0.1.4.jar` = 69,733 B / `0fc8d82e3eaf7a789ed6042bf39d40084991448b1dd5a20a33fbf3fc313de4ca` (receipts in `~/workspace/excelexpansions-fold-v54-20261203/RECEIPTS.md` + the fixedband folder's RECEIPTS.md)
- **Scope:** ONE window - append modules.expansions section to EMFixes config, swap v53 jar to v54 (v54b candidate), move the standalone ExcelExpansions jar out of plugins/ in the same shutdown (never both running); module migrates release-state + level-store byte-identical on first enable; standalone data folder stays as rollback net until post-install verify passes. SUPERSEDES the packet-v54 stub filed run 1480 - file this stub in its place; do not file both.
- **Marker on install:** `~/workspace/excelexpansions-fold-v54-20261203/INSTALLED.txt`
- **Proof owed after install:** post-install verification leg (LIVE exception 1, data-side) + retire-standalone close-out after it passes (the run-1481 sequenced drops drop-1796343402825 / drop-1796343402826 carry over to v54b unchanged).

## Follow-ons
None new fired by this lane: the v54 post-install verification
and retire-standalone close-out drops already sequenced under
run 1481 (drop-1796343402825 / drop-1796343402826) apply to the
v54b candidate unchanged, and the records-publication lane for
v54 (drop-1796343402827) should publish the v54b hashes from
this record instead of the superseded v54 jar hash - named here
for the Supervisor to reconcile; no duplicate drops written.
