# INSTALL PACKET - ExcelEMFixes v33 (Skills Menu fix)

Packet: P-EXCELEMFIXES-V33-CALMBARS-20261128
(packet id kept from the original filing; the
release it names was amended before install -
see the amendment section below)
Lane: build (filed Nov 28, 2026; amended
Nov 28, 2026). Single window, single install
unit.

## AMENDMENT - Nov 28, 2026, ~1:13 PM CT

Mike ruled in chat: "Pull CalmBars back out
standalone." CalmBars holds mcMMO and Jobs XP
boss bars during ANY combat, anywhere on the
server - its spam problem is server-wide, not
EliteMobs-only - so it does NOT fold into
ExcelEMFixes. It is an explicit exception to
the consolidation programme (D245/D246).

Scope changes made by this amendment (the
packet was PENDING and never installed; two
failsafe gate attempts failed on an occupied
server, so the reversal is entirely desk-side):

- The calm-bars module is REMOVED from the
  v33 build. The release's sole payload is
  the Skills Menu probe fix (below). The pack
  stays at 28 modules.
- The deploy-config candidate returns to the
  live config bytes exactly (the calm-bars
  section that had been appended is struck).
- The removal of ExcelCalmBars-0.1.0.jar is
  STRUCK from the window scope. The standalone
  stays live, untouched, exactly as it is now
  (live-verified after the amendment: 19,006 B
  / SHA-256 111794a81c830f6886a5fe5881d358ccfc
  0387b83ab2d7a58c0ca6f877c899e0, byte-identical
  to the G1 pull).

## What ships

ExcelEMFixes v33 = the v32 tree plus ONE
one-line fix. The pack stays 28 modules.

Skills Menu probe fix (P-SKILLSMENU-FIX-
20261128): EmSkillsBridge.probe() called
SkillBonusRegistry.getAllEnabledBonuses(),
a method EliteMobs removed/renamed on
Nov 25, 2026 - the probe has thrown
NoSuchMethodError on every boot since (18
fallback WARNs, one per boot; runtime impact
none). One line: probe now calls
getAllBonuses(). Root cause:
~/workspace/skillsmenu-fallback-20261128/
ROOT-CAUSE.md. Post-install expectation:
boot log shows "Skills Menu ready", fallback
WARN count 0.

Big-release check (programme gate 11): NOT
big. A one-line fix; ships plain "v33", no
star, no short name.

## Live-premise receipts (G1)

Fresh pull, Nov 28, 2026 ~12:37 PM CT via the
bridge router, all 5 transports up (copies in
this packet's pull-g1/; full table in
RECEIPTS.md):
- Live jar: plugins/ExcelEMFixes-v32.jar -
  708,298 B / SHA-256
  0a5815192ca179e255a7a4d62ffe08cf9236bde64972eb2f20874510aab98012
  (byte-identical to the v32 packet's installed
  candidate - v32 is the live jar).
- Live config: plugins/ExcelEMFixes/config.yml -
  108,601 B / SHA-256
  30812b3d0daf3c591ad45f7bad21036c0a81a2728dec1f40598c2656da73ff95
  NOTE: this config still carries the inert
  68-line test-mode section (dead text; no
  test-mode module exists in v32+). The
  deploy-config IS these live bytes (see
  Candidate) and preserves the remnant
  untouched - this release does not clean
  it up.
- Standalone jar (NOT in this window's scope;
  recorded so the window never touches it):
  plugins/ExcelCalmBars-0.1.0.jar - 19,006 B /
  SHA-256
  111794a81c830f6886a5fe5881d358ccfc0387b83ab2d7a58c0ca6f877c899e0
  Re-pulled read-only after the amendment
  (Nov 28, 2026, ~1:19 PM CT): byte-identical.
  It stays live and untouched.
- Positive listing of the live plugins folder
  (pull-g1/plugins-listing.txt): the only
  ACTIVE ExcelEMFixes jar is
  ExcelEMFixes-v32.jar; ExcelCalmBars-0.1.0.jar
  present; data folders ExcelEMFixes and
  ExcelCalmBars present.

## Candidate

- ExcelEMFixes-v33.jar - 708,293 B / SHA-256
  7a96368a376bf4247a1cdd8ecc5025319d0d9d15ec8c384c2918ba679f0162fe
  (deterministic build: two consecutive builds
  byte-identical; staged in this packet's
  staged/). Jar contents verified by command
  output: zero excelemfixes/calmbars classes;
  bundled plugin.yml reads version: v33, no
  depend: line, no excelcalmbars.admin node;
  bundled config.yml parses to exactly 28
  module sections, calm-bars absent.
- deploy-config.yml - 108,601 B / SHA-256
  30812b3d0daf3c591ad45f7bad21036c0a81a2728dec1f40598c2656da73ff95
  = the pulled live config, byte for byte
  (the pre-amendment candidate was verified
  as live bytes + calm-bars appendix only;
  the appendix is struck). Placing it is a
  content no-op; the release is jar-only in
  effect. Do NOT place any build-root config
  on the live server.
- Tests: main plain-JVM suite - the only
  failure that ever appears is the
  PRE-EXISTING ClassFormTable pin ("armor
  named first on the tie"), intermittent per
  JVM run: 2,237 passed / 1 failed on
  pin-failing runs, 2,238 / 0 on pin-passing
  runs (identical shape to v32's recorded
  2,237/1; the +30 CalmBarsModuleTest checks
  are gone with the module). Bedrock-abilities
  suites: Run A (no EM jar) 71/0 + 24/0;
  Run B (EM jar) 71/0 + 26/0 + 24/0, incl. the
  rolled "version: v33" pin. Disclosed, not
  hidden; not introduced by v33.
- Rig proof (local Paper 26.3-256 rig, fresh
  copy of the fleet rig tree; log in the lane
  folder's rig-proof/boot-amended.log):
  amended v33 jar + deploy-config, EliteMobs
  present - "ExcelEMFixes v33 ready" with
  exactly 28 modules (calm-bars absent);
  "Skills Menu ready" present and the fallback
  WARN count 0 (probe fix proven against the
  rig's EliteMobs jar); "Calm Bars" line count
  0; Done (33.192s); SEVERE 0.

## Live-jar gate (STOP on mismatch)

At the swap step the outgoing jar must match,
verified by sha256sum at the swap moment:
- plugins/ExcelEMFixes-v32.jar = 708,298 B /
  0a5815192ca179e255a7a4d62ffe08cf9236bde64972eb2f20874510aab98012
STOP unless it matches; record the pulled
size + SHA-256 in RECEIPTS.md either way.
ExcelCalmBars-0.1.0.jar is NOT a gate and NOT
touched by this window (see Amendment).
Marker re-checks before Shut Down and before
Start per standing discipline; BACKUP FIRST +
cap-at-6; emptiness list = 0/10 twice.

## Scope

Jar swap (ExcelEMFixes-v32.jar -> v33) +
full-config placement of deploy-config.yml
(byte-identical to the live config - a
content no-op kept for packet discipline).
NOTHING ELSE: ExcelCalmBars-0.1.0.jar and the
plugins/ExcelCalmBars data folder are
explicitly out of scope and stay exactly as
they are. Untouched: every other plugin, all
EliteMobs content files and settings, all
player data.
Rollback: restore ExcelEMFixes-v32.jar + the
live config (copy in pull-g1/, 30812b3d...);
remove nothing else. Pre-window state is
restored exactly.

## Boot verify

From the boot log, by grep:
- "ExcelEMFixes v33 ready" with exactly the
  28 modules (no calm-bars).
- "Skills Menu ready" present AND the
  fallback WARN ("did not answer") count 0.
- No "Calm Bars" lines (the standalone
  ExcelCalmBars loads separately, as today).
- Guild state verified OPEN per standing
  check; SEVERE 0 attributable.
Marker on install: INSTALLED.txt written in
this packet folder.

## Same-pass surfaces

Owed with the install - see SURFACES.md in
this packet (website plugin-table row,
GitHub release "ExcelEMFixes v33" with
detailed changelog, What's New BOTH surfaces;
Guide hibernated / no-change; tips and menus
checked no-change).

## Proof owed after install

None gating (Nov 28, 2026 bypass ruling).
Post-install, the first boot's log lines above
are the verification.
