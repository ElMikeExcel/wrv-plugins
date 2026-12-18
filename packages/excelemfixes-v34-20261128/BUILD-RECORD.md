# BUILD LOG — Bedrock abilities v2 (ExcelEMFixes v34, bedrock-abilities module)

Lane: Bedrock abilities v2 build lane, Sat Nov 28, 2026, ~9:35 PM CT onward.
Desk work only — build + rig + file. NO live installs, NO live staging
on Mike's account (inventory-swap flag from the probe session is under
investigation; the account is off-limits for staging until it clears).

## Authority

- Mike's ruling, Nov 28, 2026, 8:09 PM CT: build ALL THREE menu-free
  Bedrock ability inputs (sneak-chord window, sneak-hold modifier,
  sigil item), each toggleable, /abilities menu stays as fallback.
- Design: ../DESIGN.md. Probe verdicts: ../PROBE.md (probe OVERRIDES
  the design where they differ).

## Probe verdicts baked into this build

- Sneak press/release, double-sneak (~350 ms and ~550 ms pairs),
  sneak-held+attack, attack (10/10), hotbar changes, use-clicks
  (rod 5/5 on air, potions 2/2, block interactions reached the
  server) all ARRIVE through our Geyser/Floodgate stack.
- Use-click IS reliable enough for Utility inside the chord window.
  The third-sneak-tap Utility fallback stays available as a config
  toggle (mapping swap, see GestureSettings), not the primary binding.
- JUMP IS NOT PROVEN (28 desktop-client space taps produced nothing;
  phone touch-jump untested). Mobility in the chord window binds to
  a THIRD SNEAK TAP inside the window, NOT jump. Nothing in v2 binds
  to jump.

## Base tree

build-root/ = copy of the live v33 build tree
(~/workspace/emfixes-v33-calmbars-20261128/build-v33/, jar
708,293 B / 7a96368a376bf4247a1cdd8ecc5025319d0d9d15ec8c384c2918ba679f0162fe,
28 modules). This release is v34 (D247 plain sequential).

## Plan

1. Baseline: unmodified tree builds + suites run (record the known
   intermittent ClassFormTable pin shape before touching anything).
2. New pure logic in excelemfixes/bedrockabilities: GestureSettings,
   GestureMachine (per-player state machine: chord + hold),
   GestureCue (action-bar text), SigilItem/SigilItems (ExcelItems
   registry ID 8, key class_sigil — IDs 1-4 builtins, 5 mount charm,
   6 bandage, 7 strong healing potion, 9 ghast charm; 8 is free).
3. GestureListener (Bukkit seam) + module wiring; config
   gesture-input subsection with creation-reason comments.
4. Unit suites for the machine incl. the false-fire worst cases;
   full pack suites re-run.
5. Rig regression: v34 jar boots clean on the local Paper rig with
   EliteMobs present (co-residency = the v33 tree + this module
   change); gesture-off boot behaves exactly as v25/v33.
6. FILE: packet/ (jar + deploy-config composed on the LIVE config
   bytes 30812b3d… + INSTALL-PACKET.md) + MANIFEST PENDING entry.

## Progress

- ~9:35 PM — build folder created, v33 tree copied in, log started.
- ~9:40 PM — baseline established on the unmodified copy: build
  reproduces the v33 jar byte-identically (7a96368a…); main suite
  2238 passed / 0 failed (pin-passing run of the known intermittent
  ClassFormTable pin); bedrock-abilities runs A + B clean, zero FAIL
  lines anywhere in the log.
- ~9:45 PM — design decisions recorded: sigil = ExcelItems registry
  ID 8 / key class_sigil (field-medic/mount registration pattern);
  third-tap-utility toggle is a MAPPING SWAP (on: third tap fires
  Utility and use-click fires Mobility) so all three slots stay
  reachable in both modes; chord window wins over hold while open;
  sigil held takes precedence over both gesture legs.
- ~9:50 PM — code complete. New classes in
  excelemfixes/bedrockabilities: GestureSettings (pure settings
  + clamps), GestureMachine (pure per-player state machine:
  chord + hold + the sigil mapping as a pure function),
  GestureCue (action-bar text from the gateway's live
  ClassView), GestureListener (Bukkit seam: sneak toggles,
  interact clicks, entity-damage attacks; main-hand only;
  Bedrock verdict cached per session; consumed clicks
  cancelled, landed damage NOT cancelled except for the
  sigil, which is not a weapon), SigilItem (registry ID 8,
  key class_sigil, AMETHYST_SHARD), SigilItems +
  SigilRegistration (ExcelItems bridge, loaded only when
  ExcelItems is present - the module class names no
  ExcelItems type). BedrockAbilitiesModule wires it: settings
  from the gesture-input config section (absent section =
  shipped defaults, documented), sigil registration with
  stand-down on absence/clash, listener registered only when
  a method is on, reload rebuilds the layer and drops state,
  disable unregisters. Fires go through the existing public
  fireAbility - the same method the form's tap handler ends
  at. Status surface untouched (frozen shape).
  HOLD LEG, Mobility decision (per the brief): NOT bound.
  The candidate patterns (sneak-release-then-tap,
  double-press while held) either collide with the chord
  opener or occur in ordinary crouch play, so none is
  false-fire-safe. Mobility on the hold leg stays with the
  chord window, the sigil, or the form. Recorded in
  GestureMachine's javadoc, the config comments and the
  packet.
  THIRD-TAP-UTILITY semantics: a mapping swap (on = third
  tap fires Utility, use-click fires Mobility), default off.
- ~9:55 PM — config: gesture-input subsection added to the
  bundled src/config.yml inside bedrock-abilities (full
  creation-reason comments); README bedrock-abilities
  section extended (gesture paragraph + sub-toggle list);
  plugin.yml version v34 + one description sentence;
  version pins rolled (ExcelEMFixes.VERSION, BridgeStatus-
  TestMain, TimedEventGuideTest).
- ~10:00 PM — tests: GestureMachineTest added (registered
  in TestMain; pure classes added to run-tests.sh). Full
  suites: main plain-JVM 2,325 passed / 0 failed (baseline
  2,238 + 87 new); bedrock-abilities Run A 71/0 + 24/0,
  Run B 71/0 + 26/0 + 24/0. No ClassFormTable pin failure
  this run (intermittent, pre-existing, disclosed).
- ~10:05 PM — artifact: ExcelEMFixes-v34.jar, 724,568 B,
  sha256 193792779ed6fd0568ce089c5e8ae54662c3bd75347d8c1355609b2277df1c06,
  deterministic (three builds byte-identical, incl. after a
  comment-only source edit). Jar contents verified:
  plugin.yml version v34, no depend line, 7 new classes
  present, bundled config = 28 module sections with the
  gesture-input section, no calmbars content.
- ~10:10 PM — deploy-config composed on the LIVE config
  bytes (30812b3d..., copy from the v33 packet's pull-g1):
  live bytes + exactly 71 added lines (the gesture-input
  block), zero removed/changed (diff-verified); parses
  clean; the inert test-mode remnant is preserved.
  112,181 B / e230ccdf0b27d4de7672e1168c444a86b09c0cbdb6393d8c38acebd6578918c5.
- ~10:15 PM — rig regression (local Paper 26.3-256, rig/
  in this folder, logs bootA-D.log):
  A (EM, no ExcelItems): v34 ready, 28 modules, gesture
  line "chord on, hold on, sigil off (unavailable)",
  sigil stand-down line present, Skills Menu ready,
  Done 36.900s, SEVERE 0.
  B (EM + ExcelItems): gesture line "sigil on" - ID 8
  registered beside bandage 6 / potion 7, no clash,
  Done 32.240s, SEVERE 0.
  C (all toggles off): no gesture line at all - v25/v33
  boot shape exactly, Done 35.090s, SEVERE 0.
  D (EM absent): module leg inert line, pack clean,
  Done 29.245s, SEVERE 0.
- ~10:20 PM — FILED: packet at packet/ (INSTALL-PACKET.md,
  RECEIPTS.md, SURFACES.md, SHA256SUMS, deploy-config.yml,
  staged jar, pull-g1 live-config copy) and a PENDING entry
  in ~/workspace/wrv-install-queue/MANIFEST.md
  (P-EXCELEMFIXES-V34-BEDROCK-GESTURES-20261128). NOT
  installed - the failsafe owns the window. No live contact
  was made by this lane at any point.
