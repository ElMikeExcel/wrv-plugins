# INSTALL PACKET - ExcelEMFixes v34 (Bedrock abilities v2: gesture input)

Packet: P-EXCELEMFIXES-V34-BEDROCK-GESTURES-20261128
Lane: build (filed Nov 28, 2026). Single window,
single install unit. Build record:
~/workspace/bedrock-abilities-v2-design-20261128/build/BUILD-LOG.md
Design: ~/workspace/bedrock-abilities-v2-design-20261128/DESIGN.md.
Input probe: ~/workspace/bedrock-abilities-v2-design-20261128/PROBE.md.

## What ships

ExcelEMFixes v34 = the live v33 tree (28 modules,
unchanged) plus the v2 gesture input layer inside the
existing bedrock-abilities module. No module is added
or removed; the pack stays at 28 modules.

Mike's ruling, Nov 28, 2026, 8:09 PM CT: build ALL
THREE menu-free Bedrock ability inputs, each
toggleable, /abilities menu stays as fallback. The
three inputs, all firing through the module's existing
gateway (the same EliteMobs useAbility entry the
form's buttons call - EliteMobs still enforces class,
cost, cooldown and targeting):

1. Sneak-chord window (gesture-input.chord-enabled,
   default on): double-tap sneak (two presses within
   double-tap-window-ms, default 600) opens a window
   (open-window-ticks, default 20). Inside it: attack
   fires Signature, use fires Utility, a third sneak
   tap fires Mobility. An action-bar cue naming the
   player's live abilities shows while the window is
   open.
2. Sneak-hold modifier (gesture-input.hold-enabled,
   default on): while sneaking, attack fires
   Signature and use fires Utility. Mobility is
   DELIBERATELY unbound on this leg - no pattern for
   it is false-fire-safe; it stays with the chord, the
   sigil or the form. Documented in the config
   comments and the module javadoc.
3. Class Sigil item (gesture-input.sigil-enabled,
   default on): a new ExcelItems custom item,
   registry ID 8, key class_sigil (IDs in use: 1-4
   builtins, 5 mount charm, 6 field bandage, 7 strong
   healing potion, 9 ghast charm; 8 was free). While
   it is the held item: left-click fires Signature,
   right-click fires Utility, sneak + left-click
   fires Mobility. Registered through the ExcelItems
   API at module enable, exactly like the pack's
   other custom items; it is NOT mirrored into
   ExcelItems' config.yml (that would disable
   ExcelItems - the registry trap the field-medic
   tests pin). Without ExcelItems, only this leg
   stands down. Distribution rides the registry:
   shops, menus and loot reference ID 8 in their own
   configs, like every other custom item - no shop
   listing is part of this packet.

Probe-driven mapping decisions (PROBE.md, Nov 28,
2026 - the probe overrides the design where they
differ):
- Jump binds NOTHING. The probe could not produce a
  jump from a Bedrock client (28 desktop-client space
  taps, zero signal; the phone touch-jump path is
  untested), so Mobility rides the third sneak tap,
  not jump as the design first drew it.
- Use-click IS reliable enough for Utility inside
  the window (rod casts 5/5 on air, potions 2/2,
  block interactions reached the server), so the
  third-tap Utility fallback is not the primary
  binding - it ships as the toggle
  gesture-input.third-tap-utility (default off),
  which SWAPS the two: third tap fires Utility,
  use-click fires Mobility. Every slot stays
  reachable in both modes.

False-fire guards (the layer's release gate,
implemented in the pure state machine and pinned by
unit tests): the double-tap opener (a single sneak
press never fires or opens anything); one fire per
window; a reopen cooldown (reopen-cooldown-ticks,
default 10) after every window, fired or expired;
window expiry is silent and total; with hold off,
sneak+attack and sneak+use are ordinary play,
byte for byte. Java players are never touched by
the layer. With all three toggles off, the module
behaves exactly as v25 (rig Phase C below).

Big-release check (programme gate 11): this is a
player-facing feature addition to an existing
module. It ships plain "v34" - the build lane does
not judge it a named milestone release; if Mike
wants the star + short name treatment (e.g.
"v34 * Gestures"), that is his call at the window.

## Live-premise receipts (G1)

See RECEIPTS.md in this packet. Summary:
- Live jar: plugins/ExcelEMFixes-v33.jar -
  708,293 B / SHA-256
  7a96368a376bf4247a1cdd8ecc5025319d0d9d15ec8c384c2918ba679f0162fe
  (v33 install record, Nov 28, 2026).
- Live config: plugins/ExcelEMFixes/config.yml -
  108,601 B / SHA-256
  30812b3d0daf3c591ad45f7bad21036c0a2728dec1f40598c2656da73ff95
  (v33 lane pull Nov 28, 2026; re-verified at the
  v25 proof close-out, Nov 28, 2026, 6:31 PM CT).
  This lane made no live contact; the window
  re-pulls fresh and STOPs on mismatch.

## Candidate

- ExcelEMFixes-v34.jar - 724,568 B / SHA-256
  193792779ed6fd0568ce089c5e8ae54662c3bd75347d8c1355609b2277df1c06
  (deterministic build: two consecutive builds
  byte-identical; staged in this packet's staged/).
  Jar contents verified by command output: plugin.yml
  reads version: v34, no depend: line; the seven new
  bedrockabilities classes are present (GestureSettings,
  GestureMachine, GestureCue, GestureListener,
  SigilItem, SigilItems, SigilRegistration); bundled
  config.yml parses to exactly 28 module sections
  with the gesture-input section under
  bedrock-abilities; no calmbars content anywhere.
- deploy-config.yml - 112,181 B / SHA-256
  e230ccdf0b27d4de7672e1168c444a86b09c0cbdb6393d8c38acebd6578918c5
  = the pulled live config bytes plus exactly 71
  added lines (the gesture-input block inside the
  bedrock-abilities section, after debug-log-fires),
  zero lines removed or changed (diff-verified).
  The inert test-mode remnant is preserved untouched.
  Do NOT place any build-root config on the live
  server.
- Tests: main plain-JVM suite 2,325 passed / 0
  failed (v33 baseline on the same tree: 2,238 / 0;
  +87 new checks in GestureMachineTest - chord
  mapping, third-tap + swap, timing edges incl. the
  probed 550 ms pair, reopen cooldown after fire and
  after expiry, and the false-fire worst cases:
  sneak spam yields exactly one fire, sneak held
  through a fight fires nothing with hold OFF and
  fires as documented with hold ON, single-tap +
  ordinary play fires nothing, per-player isolation).
  Bedrock-abilities suites: Run A (no EM jar) 71/0 +
  24/0; Run B (EM jar) 71/0 + 26/0 + 24/0, incl. the
  rolled "version: v34" pin. No ClassFormTable pin
  failure appeared in this lane's runs (it is
  intermittent and pre-existing; disclosed as usual).
- Rig proof (local Paper 26.3-256 rig, fresh copy of
  the fleet rig tree; logs in the build folder's
  rig/bootA-D.log):
  - Phase A (EliteMobs present, no ExcelItems): v34
    jar + deploy-config - "ExcelEMFixes v34 ready"
    with exactly the 28 modules; "Bedrock gesture
    input on: chord on, hold on, sigil off
    (unavailable), third-tap-utility off -
    double-tap 600 ms, window 1000 ms"; the sigil
    leg's ExcelItems stand-down line present;
    "Skills Menu ready" present; Done (36.900s);
    SEVERE 0.
  - Phase B (EliteMobs + ExcelItems 0.1.0 present):
    "Bedrock gesture input on: chord on, hold on,
    sigil on, ..." - the Class Sigil registered as
    ID 8 beside the bandage (6) and potion (7), no
    clash, no stand-down; Done (32.240s); SEVERE 0.
  - Phase C (all three gesture toggles off in the
    rig config): NO gesture line at all - the boot
    output is the v25/v33 shape exactly; Done
    (35.090s); SEVERE 0.
  - Phase D (EliteMobs absent): "Bedrock ability
    bridge standing down (bedrock-abilities inert)",
    pack boots clean; Done (29.245s); SEVERE 0.

## Live-jar gate (STOP on mismatch)

At the swap step the outgoing jar must match,
verified by sha256sum at the swap moment:
- plugins/ExcelEMFixes-v33.jar = 708,293 B /
  7a96368a376bf4247a1cdd8ecc5025319d0d9d15ec8c384c2918ba679f0162fe
STOP unless it matches; record the pulled size +
SHA-256 in RECEIPTS.md either way. Config gate:
plugins/ExcelEMFixes/config.yml must hash
30812b3d... (see RECEIPTS.md) before the
deploy-config is placed; STOP on mismatch.
Marker re-checks before Shut Down and before
Start per standing discipline; BACKUP FIRST +
cap-at-6; emptiness list = 0/10 twice.

## Scope

Jar swap (ExcelEMFixes-v33.jar -> v34) +
full-config placement of deploy-config.yml (live
bytes + the gesture-input block). NOTHING ELSE:
ExcelCalmBars-0.1.0.jar stays live and untouched
(standalone per Mike's Nov 28 ruling); ExcelItems'
own config.yml is NOT edited (the sigil registers
through its API at boot); every other plugin, all
EliteMobs content files and settings, and all
player data are untouched.
Rollback: restore ExcelEMFixes-v33.jar + the live
config (copy in pull-g1/, 30812b3d...); the sigil
registration is runtime-only (ExcelItems holds it
in memory from the module's enable call), so the
rollback removes it with the jar - no ExcelItems
file changes to unwind. Pre-window state is
restored exactly.

## Boot verify

From the boot log, by grep:
- "ExcelEMFixes v34 ready" with exactly the 28
  modules (bedrock-abilities present, no new
  module).
- "Bedrock gesture input on: chord on, hold on,
  sigil on, third-tap-utility off - double-tap
  600 ms, window 1000 ms." (sigil must read ON on
  live - ExcelItems is installed there; a sigil
  stand-down line instead means the registration
  failed and must be reported, though the rest of
  the release still stands).
- "Skills Menu ready" present (v33 fix intact).
- Guild state verified OPEN per standing check;
  SEVERE 0 attributable.
Marker on install: INSTALLED.txt written in this
packet folder.

## Same-pass surfaces

Owed with the install - see SURFACES.md in this
packet (website plugin-table row + a player-facing
What's New on BOTH surfaces, GitHub release with
detailed changelog, Guide checked, tips and menus
checked).

## Proof owed after install

None gating (Nov 28, 2026 bypass ruling). Named
post-install proofs for the record, when a Bedrock
session next runs (NOT on Mike's account until the
probe session's inventory-swap flag clears):
- a Bedrock player fires all three slots by chord
  (attack / use / third tap) in EliteMobs content;
- the deliberate false-fire pass from DESIGN.md
  section 6: ordinary fighting, crouch-fighting,
  eating and block placing with the layer on,
  confirming zero unintended casts;
- sneak-hold fires Signature/Utility; the sigil
  fires all three slots while held and nothing
  while it is not held.
If the gesture layer proves out live, it becomes a
second field report to MagmaGuy in the style of
the v25 note (issue #249) - a DRAFT for Mike's
approval at that time, never sent by the install
window.
