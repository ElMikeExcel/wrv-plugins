# RECEIPTS - ExcelEMFixes v33 (Skills Menu fix; amended)

Packet: P-EXCELEMFIXES-V33-CALMBARS-20261128
(amended Nov 28, 2026 - CalmBars fold reversed
per Mike's ruling; see INSTALL-PACKET.md)

## G1 live-premise receipts (pulled Nov 28, 2026, ~12:37 PM CT)

Transport: bridge router
~/workspace/cloud-bridge-build-20261126/router/bridge
(all 5 transports up at pull time). PC-side
listing written to
D:\muse-servers\logs\plugins-listing-v33.txt,
copied back. Copies of every pulled file sit in
this packet's pull-g1/.

| Live file | Size | SHA-256 | Pull copy |
|---|---|---|---|
| plugins/ExcelEMFixes-v32.jar | 708,298 B | 0a5815192ca179e255a7a4d62ffe08cf9236bde64972eb2f20874510aab98012 | pull-g1/ExcelEMFixes-v32-live.jar |
| plugins/ExcelEMFixes/config.yml | 108,601 B | 30812b3d0daf3c591ad45f7bad21036c0a81a2728dec1f40598c2656da73ff95 | pull-g1/emfixes-config-live.yml |
| plugins/ExcelCalmBars-0.1.0.jar | 19,006 B | 111794a81c830f6886a5fe5881d358ccfc0387b83ab2d7a58c0ca6f877c899e0 | pull-g1/ExcelCalmBars-0.1.0-live.jar |
| plugins/ExcelCalmBars/config.yml | 2,868 B | dede5592eded53bfa2f045d712c06d6d577aad80fd9d416abc383f5dd741a8f4 | pull-g1/calmbars-config-live.yml |

Derived checks run at the gate (script output,
Nov 28, 2026):
- Live v32 jar is byte-identical to the v32
  packet's installed candidate (same SHA-256).
- Live ExcelEMFixes config vs the v32 packet's
  deploy-config.yml (105,312 B / ccf08517...):
  diff = exactly the 68-line inert test-mode
  section, nothing else.
- Plugins listing: only ACTIVE ExcelEMFixes
  jar is ExcelEMFixes-v32.jar (older jars all
  .bak-*); ExcelCalmBars-0.1.0.jar present;
  data folders ExcelEMFixes + ExcelCalmBars
  present.

## Post-amendment live check (Nov 28, 2026, ~1:19 PM CT)

- Fresh read-only bridge pull of the live
  plugins/ExcelCalmBars-0.1.0.jar: 19,006 B /
  SHA-256 111794a81c830f6886a5fe5881d358ccfc0387
  b83ab2d7a58c0ca6f877c899e0 - byte-identical
  to the G1 pull. The standalone was never
  removed (the packet was never installed)
  and stays the live jar, untouched. Its
  removal is STRUCK from the window scope.

## Candidate verification, amended (script output, Nov 28, 2026)

- Build: build-v33/build.sh, two consecutive
  builds byte-identical (cmp clean).
  ExcelEMFixes-v33.jar - 708,293 B / SHA-256
  7a96368a376bf4247a1cdd8ecc5025319d0d9d15ec8c384c2918ba679f0162fe
  (Pre-amendment candidate was 727,429 B /
  64eeed33... - superseded, do not install.)
- Tree surgery verified by grep: package
  excelemfixes/calmbars deleted; ModuleRegistry
  import + registration removed; plugin.yml
  calm-bars paragraph + excelcalmbars.admin
  node removed; bundled config calm-bars
  section removed; CalmBarsModuleTest, its
  TestMain line and its run-tests.sh compile
  line removed; build.sh calm-bars comment +
  Netty compile-classpath lines removed (no
  remaining source imports io.netty; build
  compiles clean without it). Post-edit grep
  of src/, build.sh, run-tests.sh, README.md
  for "calm": zero matches.
- Jar census (jar tf): zero calmbars classes.
- Bundled plugin.yml (extracted from the jar):
  name ExcelEMFixes, version: v33, zero
  "depend:" lines, no excelcalmbars.admin.
- Bundled config.yml (extracted from the jar,
  YAML parse): exactly 28 module sections;
  calm-bars absent.
- deploy-config.yml - 108,601 B / SHA-256
  30812b3d0daf3c591ad45f7bad21036c0a81a2728dec1f40598c2656da73ff95
  Composition check (script): the pre-amendment
  candidate (113,676 B) was the pulled live
  config as a strict prefix + the calm-bars
  appendix only; the amended candidate is the
  live config byte for byte (cmp clean against
  pull-g1/emfixes-config-live.yml); zero
  "calm" matches.
- Probe fix check (grep): zero remaining
  references to getAllEnabledBonuses in the
  tree; exactly one call site, now
  getAllBonuses() (EmSkillsBridge.java:54).

## Tests, amended (Nov 28, 2026)

- Main suite (run-tests.sh): the only failure
  that ever appears is the pre-existing
  ClassFormTable pin ("Jester-shaped: armor
  named first on the tie"), intermittent per
  JVM run - 2,237 passed / 1 failed on
  pin-failing runs, 2,238 passed / 0 failed on
  pin-passing runs (4-run sample of the same
  compiled classes: 2 of each). Same shape as
  v32's recorded 2,237/1; the +30
  CalmBarsModuleTest checks are gone with the
  module. No other failure in any run.
- Bedrock-abilities suites (run past TestMain's
  exit(1) per house procedure): Run A (no EM
  jar) BridgeTestMain 71 checks 0 failures,
  BridgeStatusTestMain 24/0. Run B (EM jar
  present) BridgeTestMain 71/0,
  BridgeEmMappingTestMain 26/0,
  BridgeStatusTestMain 24/0 (incl. the rolled
  "version: v33" pin).

## Rig proof, amended (Nov 28, 2026; log in the lane folder's rig-proof/boot-amended.log)

Rig: fresh copy of the fleet Paper 26.3-256
rig tree (original untouched), EliteMobs
present, amended jar + deploy-config placed.
- "ExcelEMFixes v33 ready" module list =
  exactly 28, calm-bars absent (counted from
  the boot line).
- "Skills Menu ready" line present; grep count
  of the fallback WARN ("did not answer") = 0.
- "Calm Bars"/"calmbars" line count = 0.
- Done (33.192s); SEVERE count 0.
- Rig stopped cleanly after the checks.
