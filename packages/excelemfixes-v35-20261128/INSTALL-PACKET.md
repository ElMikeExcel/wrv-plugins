# INSTALL PACKET - ExcelEMFixes v35 (ability hotbar swap)

Packet: P-EXCELEMFIXES-V35-HOTBAR-SWAP-20261128
Lane: build (filed Nov 28, 2026). Single window,
single install unit. Build record:
~/workspace/ability-hotbar-swap-20261128/build/BUILD-LOG.md
Design: ~/workspace/ability-hotbar-swap-20261128/DESIGN.md.
Research addendum:
~/workspace/ability-hotbar-swap-20261128/RESEARCH-ADDENDUM.md.

## What ships

ExcelEMFixes v35 = the live v34 tree (28 modules,
unchanged) plus the ability hotbar swap inside the
existing bedrock-abilities module. No module is added
or removed; the pack stays at 28 modules.

Mike's ruling, Nov 28, 2026, 11:40 PM CT: the swap
needs no enchant and no special item - any weapon
works once the player has a class, and gating follows
EliteMobs' own ability decisions exactly. The feature:

- A persisted per-player toggle, default OFF, set by
  /abilities swap [on|off] or by the "Hotbar swap"
  toggle row in the /abilities Bedrock form. Both
  doors end at the same module method; the choice
  survives relogs (stored in the module's own
  bedrock-abilities-swap.yml in the plugin data
  folder).
- While on, hotbar slots 1-3 show the player's
  CURRENT class abilities as marker-carrying icons -
  slot 1 Signature, slot 2 Utility, slot 3 Mobility -
  read live from EliteMobs on every refresh, never
  from a fixed per-class list (Mobility comes from
  the root class; Signature/Utility from the current
  form; a mid-swap form change re-renders the icons,
  rig-proven). Slots 4-9 are never touched.
- The real items from slots 1-3 are held in a
  write-ahead persisted vault (saved to disk BEFORE
  the icons are placed; the engage aborts if the save
  fails) and restored byte-for-byte on every exit
  path: toggle off, death (both keepInventory
  branches, with the death drop list rewritten so
  the real items drop and the icons never do),
  logout (the saved player.dat holds the real items,
  never icons), plugin reload, plugin disable,
  server crash (recovered at next login from the
  persisted record), gamemode change, class loss,
  and a validation sweep that also repairs any icon
  slot a third party disturbed.
- Firing: attack click (and use click, toggleable)
  on an ability slot fires through the module's
  existing gateway - the same EliteMobs useAbility
  entry the form's buttons and the v34 gestures call.
  EliteMobs owns cost, cooldown, world scope and
  every refusal. Precedence across the input family
  is swap > sigil > chord > hold, enforced by a
  same-tick arbiter: one accepted fire per player per
  tick across ALL legs.
- Icons are identified ONLY by the PDC marker
  excelemfixes:ability_icon on inert materials. The
  leak matrix (clicks, drags, drops, swap-hands,
  container moves, hopper-style paths) is cancelled
  or swept by marker, so an icon can never be kept,
  traded, dropped or duplicated; the rig matrix
  drove every row.
- Icon display: name, resource cost and affordability
  from EliteMobs' own snapshot. EliteMobs exposes NO
  cooldown field in its snapshots (verified by
  bytecode, see the research-verification section of
  the build log), so icons carry no cooldown display
  and no local cooldown mirror exists - EM's
  fire-time refusal is the cooldown truth, exactly
  as it is for the form and the gestures.
- ExcelDowned seam: ExcelDowned's public API
  (ExcelDownedAPI.isDowned) is read through a guarded
  reflective seam - engage refuses while a player is
  downed and the fire path never fires from inside
  the downed state. No hard dependency; absent
  ExcelDowned changes nothing.
- Magic seam: while swapped, holding a Magic wand
  (identified by Magic's own Wand.isWand test, called
  reflectively) yields the swap first - the real
  items come back, then Magic owns the hand.

Config (modules.bedrock-abilities.hotbar-swap):
enabled: true, fire-on-use-click: true,
refresh-ticks: 20, each with its creation-reason
comment. Gating and restore behaviour are NOT
configurable, deliberately.

Player-facing notes the window should know:
- The toggle defaults OFF; nothing changes for any
  player until they turn it on.
- Outside EliteMobs content, the icons still display,
  but firing follows EliteMobs' own controls rule -
  the same per-session opt-in EliteMobs requires of
  every input there (its F-key scheme). Without it,
  EliteMobs answers "Class controls are not active
  here." That is EM's decision inherited unchanged,
  verified against the jar (build log,
  RESEARCH-VERIFICATION item 2).
- With today's EliteMobs content a classed player
  always has all three abilities (the lineage always
  contains its root form), so the greyed "not learned
  yet" icon is defensive rendering only - it cannot
  occur unless EM content changes.

Big-release check (programme gate 11): this is a
player-facing feature addition to an existing
module. It ships plain "v35" - the build lane does
not judge it a named milestone release; if Mike
wants the star + short name treatment (e.g.
"v35 * Hotbar Swap"), that is his call at the window.

## Live-premise receipts (G1)

See RECEIPTS.md in this packet. Summary:
- Live jar: plugins/ExcelEMFixes-v34.jar -
  724,568 B / SHA-256
  193792779ed6fd0568ce089c5e8ae54662c3bd75347d8c1355609b2277df1c06
  (v34 install record, Nov 28, 2026, 9:54 PM CT).
- Live config: plugins/ExcelEMFixes/config.yml -
  112,181 B / SHA-256
  e230ccdf0b27d4de7672e1168c444a86b09c0cbdb6393d8c38acebd6578918c5
  (the v34 packet's deploy-config, placed at the v34
  install). This lane made no live contact; the
  window re-pulls fresh and STOPs on mismatch.

## Candidate

- ExcelEMFixes-v35.jar - 765,840 B / SHA-256
  dee892caf1a44f39cd72a1f8510dc78364b5f07e58bf8f86b06113cecb70ed5d
  (deterministic build: consecutive builds
  byte-identical; staged in this packet's staged/).
  Jar contents verified by command output: plugin.yml
  reads version: v35; the twelve new bedrockabilities
  classes are present (SwapSlots, SwapSettings,
  SwapMachine, SwapVault, IconPolicy, IconRenderer,
  FireArbiter, SwapStore, SwapManager, SwapListener,
  WandCheck, DownedCheck); bundled config.yml parses
  to exactly 28 module sections with the hotbar-swap
  section under bedrock-abilities; no calmbars
  content anywhere.
- deploy-config.yml - 113,405 B / SHA-256
  a2894fde7861c3abebb6666cc7c96e7fb6599903abf4c35b9f88bc9bf03fefd1
  = the live config bytes plus exactly 24 added lines
  (the hotbar-swap block inside the bedrock-abilities
  section, after the gesture-input block), zero lines
  removed or changed (diff-verified). The inert
  test-mode remnant is preserved untouched. Do NOT
  place any build-root config on the live server.
- Tests: main plain-JVM suite 2,555 passed / 1
  failed. The one failure is PRE-EXISTING and
  intermittent: SkillNudgeMathTest "Jester-shaped:
  armor named first on the tie" (a hash-order
  tie-break). Proven pre-existing in this lane by
  running the pristine v34 tree in the same hour
  (2,324 passed / same 1 failed there, while the
  v34 baseline at lane start passed 2,325 / 0 - it
  flips run to run, same family as the known
  ClassFormTable pin flakiness). Disclosed, not
  chased. New checks: +230 over the v34 baseline in
  the six new suites (SwapMachine, IconPolicy with
  the leak matrix as an executable table, SwapVault,
  IconRenderer, FireArbiter, SwapSettings).
  Bedrock-abilities suites identical to v34: Run A
  (no EM jar) 71/0 + 24/0; Run B (EM jar) 71/0 +
  26/0 + 24/0, incl. the rolled "version: v35" pin.
- Research verification (Mike's Nov 28, 11:56 PM
  standard): every EliteMobs-facing assumption in
  the design was re-verified against the actual jars
  (the pack's compile jar, reporting 10.9.14, and the
  rig's 10.9.16; live runs the 10.9.17 test build,
  covered by the guarded-seam + boot-probe posture).
  Full section in BUILD-LOG.md. Verdict: no
  assumption failed materially; two sharpenings are
  recorded (no classed-but-slot-empty state exists in
  EM; the outside-content opt-in is EM's own and is
  inherited, not re-implemented).
- Rig proof (local Paper 26.3-256 rig, EliteMobs
  10.9.16; logs in the build folder's rig/):
  - Phase A (EM + ExcelItems, leg on): 28 modules,
    gesture line, "Hotbar swap on: use-click on,
    refresh 20t - ..." exact; SEVERE 0.
  - Phase B (hotbar-swap.enabled false): no swap
    line, boot shape = v34's; /abilities swap
    answers "Hotbar swap is off on this server."
  - Phase C (EliteMobs absent): bridge standing
    down line, leg inert, pack clean, SEVERE 0.
  - Phase D (ExcelItems absent): sigil stands down,
    swap line present and unaffected, SEVERE 0.
  - Phase E (ExcelDowned 1.0.4 + Magic 11.2.5
    co-resident): all enable together, SEVERE 0.
    (Live runs ExcelDowned 1.0.5; 1.0.4 is the
    newest build in the workspace. The swap's only
    Downed contact is the public isDowned API,
    unchanged between them.)
  - Parity (chord/hold/sigil off + swap off): no
    gesture line, no swap line, the ready module
    list is the v34 list verbatim - the v34/v25
    boot shape with the whole input family off.
  - The 21-row driven item-safety matrix
    (DESIGN.md section 10.3): 21 of 21 PASS,
    including the loss-critical rows - toggle-off
    restore byte-exact (1), death drops equal the
    real items byte-for-byte with icons never
    dropping (9), logout player.dat holding the
    real items with no icon data (11), and
    SIGKILL-mid-swap recovery byte-exact at next
    login (12). Also proven live on the rig:
    attack and use fires through EM's gateway with
    EM evidence (2, 3), form-change icon re-render
    with root Mobility unchanged (19), Magic wand
    yield (15), downed-while-swapped integrity
    under ExcelDowned (16), and two-player
    independence (20). Harness record:
    build/rig-driver/ (matrix results JSON files +
    BUILD-LOG.md's matrix sections).

## Live-jar gate (STOP on mismatch)

At the swap step the outgoing jar must match,
verified by sha256sum at the swap moment:
- plugins/ExcelEMFixes-v34.jar = 724,568 B /
  193792779ed6fd0568ce089c5e8ae54662c3bd75347d8c1355609b2277df1c06
STOP unless it matches; record the pulled size +
SHA-256 in RECEIPTS.md either way. Config gate:
plugins/ExcelEMFixes/config.yml must hash
e230ccdf... (see RECEIPTS.md) before the
deploy-config is placed; STOP on mismatch.
Marker re-checks before Shut Down and before
Start per standing discipline; BACKUP FIRST +
cap-at-6; emptiness list = 0/10 twice.

## Scope

Jar swap (ExcelEMFixes-v34.jar -> v35) +
full-config placement of deploy-config.yml (live
bytes + the hotbar-swap block). NOTHING ELSE:
ExcelCalmBars stays live and untouched (standalone
per Mike's Nov 28 ruling); ExcelTestMode is not in
this pack; every other plugin, all EliteMobs
content files and settings, and all player data
are untouched. The swap creates one new runtime
file at first toggle (plugins/ExcelEMFixes/
bedrock-abilities-swap.yml - preferences + vault
records); it is the plugin's own data, created by
the plugin, not placed by the window.
Rollback: restore ExcelEMFixes-v34.jar + the live
config (copy in the v34 packet / window pull).
The install gate is a verified-empty server, and
v35 restores every swapped player at disable, so
no vault can be occupied at the swap; a leftover
bedrock-abilities-swap.yml is inert under v34
(it is never read) and would be picked up again
by a later v35 reinstall. Pre-window state is
restored exactly.

## Boot verify

From the boot log, by grep:
- "ExcelEMFixes v35 ready" with exactly the 28
  modules (bedrock-abilities present, no new
  module).
- "Bedrock gesture input on: chord on, hold on,
  sigil on, third-tap-utility off - double-tap
  600 ms, window 1000 ms." (v34 layer intact).
- "Hotbar swap on: use-click on, refresh 20t -
  slots 1-3 become class abilities while a player
  has it on; real items are held in a persisted
  store and restored on every exit path."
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

None gating (Nov 28, 2026 bypass ruling; the
item-safety matrix - this release's exception -
was driven on the rig before filing, per the
design). Named post-install proofs for the record,
when a Bedrock session next runs (NOT on Mike's
account until the inventory-swap flag clears):
- a Bedrock player turns the swap on from the
  /abilities form, fires all three slots in
  EliteMobs content, toggles off and confirms the
  real items are back;
- a Java player does the same from a hotbar slot
  with attack and use clicks;
- ordinary play with the swap on (fighting,
  eating, opening chests from real slots) shows
  no unintended casts and no item oddities.
