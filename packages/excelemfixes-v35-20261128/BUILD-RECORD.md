# BUILD LOG — Ability hotbar swap (ExcelEMFixes v35, bedrock-abilities module)

Lane: Hotbar swap build lane, Sat Nov 28, 2026, ~11:50 PM CT onward.
Desk build + local rig only — NO live server contact, no panel,
no installs. The install failsafe owns the window after filing.

## Authority

- Mike's ruling, Nov 28, 2026, 11:40 PM CT: no enchant, no
  special item — any weapon works once the player has a class;
  gating follows EliteMobs' own ability decisions exactly.
- Design: ../DESIGN.md (build-ready). Research addendum:
  ../RESEARCH-ADDENDUM.md (exactly 3 ability slots; Mobility
  from the root class, Signature+Utility from the current
  form; the swap reads the player's CURRENT three abilities
  from EM via the gateway's classView/SlotView, never a
  fixed per-class list — the design already does this).

## Base tree

build-root/ = copy of the v34 build tree
(~/workspace/bedrock-abilities-v2-design-20261128/build/,
jar 724,568 B / 19379277..., 28 modules). This release is
v35 (D247 plain sequential).

## Pre-build checks (design §6 / §12 obligations)

- COOLDOWN READ — SETTLED, fallback branch: javap against
  the pack's EliteMobs jar shows
  AdvancedCombatModule.AbilityResourceSnapshot =
  (abilityId, cost, affordable) and
  ClassResourceController.Snapshot = (type, amount,
  maximum). NO cooldown field exists in either snapshot
  the gateway touches. Per the design: SlotView gains no
  field, icons show name/cost/affordability only, EM's
  fire-time refusal carries cooldown truth, and NO local
  cooldown mirror is built.
- MAGIC WAND IDENTITY — SETTLED, primary branch: Magic's
  own test is Wand.isWand(item) = the item carries the
  root NBT tag "wand" (Wand.WAND_KEY = "wand";
  Magic source, wand/Wand.java:300,3319). The seam calls
  Wand.isWand reflectively through the Magic plugin's
  classloader when Magic is present (guarded; absent
  Magic = no wands = check false). The sweep-repair
  fallback (design risk 2) also ships, as I7/I12 already
  specify it.

## Progress

- ~11:50 PM — build folder created, v34 tree copied in,
  design + addendum read in full, log started.

## RESEARCH-VERIFICATION (Mike's Nov 28, 2026, 11:56 PM CT standard)

Every EliteMobs-facing assumption in DESIGN.md, checked
against the actual jars - bytecode (javap) of the pack's
compile jar (file EliteMobs-10.9.10.jar, reports version
10.9.14) and the rig jar (10.9.16), plus the rig's
AdvancedCombatSystem.yml. Live runs the 10.9.17 test
build, which this lane does not hold (no live contact);
where the two in-hand versions agree structurally, that
is stated, and the module's guarded-seam + boot-probe
posture covers the residual drift. Ability counts are
already jar-proven in ../RESEARCH-ADDENDUM.md (cited,
not redone).

1. THE READ (classView / SlotView returns the player's
   CURRENT three abilities as EM decides them) - MATCH,
   one sharpening.
   - abilityResourceSnapshot(player, slot) maps over
     activeClassLineageSnapshot(uuid): the player's
     progression snapshot -> active lineage -> catalog
     lineage for the active form id. Inside, the ability
     id is abilityId(lineage, slot) = lineage.mobility()
     / .signature() / .utility().id(), resolved through
     FixedAbilityRegistry.require; cost = abilityCost(
     player, spec); affordable = ClassResourceController
     .canAfford(player, cost). Exactly the gateway's
     read, no caching anywhere - every call rebuilds
     from the live progression snapshot.
   - ClassLineage.mobility() = rootKit().mobility()
     (ROOT class kit); signature()/utility() =
     activeForm().signature()/.utility(), and
     activeForm() = forms.getLast(). So Mobility is the
     root class's, Signature+Utility are the CURRENT
     form's - the addendum's structure, now proven at
     the method level. The swap reads the SlotViews and
     never a per-class list. MATCH.
   - No-class state: hasActiveClass = activeSnapshot
     present AND its activeLineage non-null. No lineage
     -> every slot snapshot empty -> the gateway's
     noClass view. MATCH.
   - SHARPENING (recorded, behavior unchanged): there
     is NO "class selected but one slot empty" state in
     EM's model. A lineage always contains its root
     form, so a classed player resolves ALL THREE
     slots; a slot is "absent" only when there is no
     lineage at all, when all three are absent and
     hasClass is false. "Unlocked" in Mike's ruling is
     FORM-level in EM: an un-unlocked form is never the
     active form (selectForm only lands on unlocked
     forms), and the active form always carries its
     Signature/Utility pair. The design's locked
     placeholder (section 6) therefore cannot occur
     with today's EM content; it stays in IconRenderer
     as defensive rendering for a future content state,
     and its javadoc + the packet now say so instead of
     presenting it as a normal state. (If a lineage
     ever named an ability the registry lacks, EM's
     require() throws inside the snapshot call and the
     gateway's catch collapses the view to noClass -
     fail-safe: no engage, no fire, same as EM's own
     useAbility hitting the same require().)

2. ELIGIBILITY (ClassAbilityEligibility - the swap's
   gating must be EM's decision, not a re-implementation)
   - MATCH, mechanism now exact.
   - ClassAbilityEligibility.isEligible(player) =
     Policy(eligibleCombatContent, outsideControlOptIn)
     .isEligible = eligible OR optIn. Installed at
     AdvancedCombatModule.initialize with method refs
     resolved from the constant pool:
     eligibleCombatContent = AdvancedCombatModule::
     controlsAlwaysAvailable, outsideControlOptIn =
     ClassAbilityInputRouter::controlsEnabled.
   - controlsAlwaysAvailable(player) = waiting for a
     match OR in eligible EM combat content
     (10.9.14: DungeonCombatRuntime.isEligiblePlayer;
     10.9.16: AdvancedCombatScope.covers - same role,
     implementation moved).
   - useAbility's own fire gate is router
     .controlsEnabled(player, hasLineage) = hasLineage
     AND controlModeEnabled, where controlModeEnabled =
     controlsAlwaysAvailable OR (outsideControlsAllowed
     AND the player's per-session opt-in is on).
     outsideControlsAllowed() = the config's
     allowClassAbilitiesOutsideEliteMobsWorlds (live:
     true; the config's own comment: "Players opt in
     per session by double-tapping F while sneaking.
     EliteMobs combat content is always enabled.").
   - The swap implements NONE of this: engage checks
     only hasClass (EM's own read), and every fire ends
     at useAbility, which re-decides all of it per fire.
     One consequence, surfaced for the packet (not a
     design change - the design's section 5.2 already
     predicts the outcome): outside EM content, a fire
     from ANY leg (form, gestures, sigil, swap) needs
     the player's per-session EM opt-in; without it EM
     refuses with its own "Class controls are not
     active here." Icons display regardless. That is
     EM deciding, per the ruling.

3. useAbility REFUSALS (cost, cooldown, world scope
   inherited unchanged) - MATCH, enumerated from the
   bytecode, identical gate order in 10.9.14 and
   10.9.16 (10.9.16 adds an additive CustomClassAbilities
   addon lookup before the registry require; the gates
   do not move):
   a. In transport -> failure INVALID_PLAYER, EM sends
      "Class skills are unavailable during transport."
   b. No active snapshot, or controlsEnabled false ->
      INVALID_PLAYER, "Class controls are not active
      here."
   c. Snapshot without lineage -> INVALID_PLAYER,
      "Select an unlocked class with /em class first."
   d. canAfford false -> INVALID_PLAYER, EM sends its
      own resource line (resource name, current amount,
      cost). There is NO cost-specific failure reason.
   e. Engine execution -> the AbilityFailureReason set
      (targeting and execution failures); the enum is
      byte-identical between the two jars and
      BridgeFailure mirrors it one-for-one by name.
      No cooldown-specific reason exists at this level;
      any cooldown lives inside the engine's execute,
      inside the same call every leg makes.
   f. Success -> the resource is spent AFTER execution
      (trySpend; a mid-cast resource change throws
      IllegalStateException, which the gateway already
      catches into an unreachable outcome).
   World scope enters only through gate (b) above -
   exactly the AdvancedCombatSystem.yml posture the
   brief cites (enabled true, enableInAllWorlds false,
   allowClassAbilitiesOutsideEliteMobsWorlds true;
   enableInAllWorlds false is what scopes "eligible
   combat content" to EM dungeons/worlds). The swap
   inherits every refusal unchanged by construction:
   it calls the same fireAbility -> AcsGateway.fire ->
   useAbility as the form and the v34 legs.

4. OTHER DESIGN ASSERTIONS:
   - One resource per root class: lineage
     .resourceType() = rootKit().resourceType(). MATCH.
   - Form switching mid-session: reads are live (no
     cache in EM or the gateway); selectForm changes
     the active form and the next classView - and the
     swap sweep's next re-render - shows the new pair.
     MATCH.
   - Class change / forget: forgetClass /
     clearSelectedForm drop the lineage ->
     hasActiveClass false -> the sweep's R2 restore
     fires within one refresh interval. MATCH.
   - Gateway surface stability: abilityResource
     Snapshot, hasActiveClass and outsideControls
     Allowed have identical call structure in 10.9.14
     and 10.9.16; useAbility's gates are identical in
     order and reason. Recorded under the version
     spread note at the top of this section.

VERDICT: no assumption failed materially; the build
proceeds on the design as written, with the item-1
sharpening recorded in IconRenderer's javadoc and the
packet, and the item-2 opt-in consequence carried into
the packet's player-facing notes.

## Progress (build)

- ~12:05 AM — code complete. New pure classes in
  excelemfixes/bedrockabilities: SwapSlots (geometry +
  PDC key + materials), SwapSettings, SwapMachine
  (NORMAL/SWAPPED, engage legality, both death branches),
  SwapVault<T> (originals + overflow, idempotent restore
  plans), IconPolicy (the section 4.6 leak matrix as one
  pure function), IconRenderer (SlotView -> icon spec +
  engage cue), FireArbiter (one accepted fire per player
  per tick). Seams: SwapStore (write-ahead persisted
  vaults + preferences, bedrock-abilities-swap.yml),
  SwapManager (the only writer of slots 1-3 / the store;
  engage transaction, all R-paths, death drops rewrite,
  join recovery + icon sweep, validation sweep with I7
  repair and the I13 wand yield), SwapListener (fire
  inputs at HIGH priority so the swap claims its slots
  before the gesture legs; the leak-matrix events routed
  through IconPolicy; lifecycle events), WandCheck
  (Magic's Wand.isWand called reflectively through
  Magic's classloader - the primary branch of design
  risk 2 shipped; the sweep-repair fallback ships too).
  Module wiring mirrors enableGestureLayer; fireAbility
  now passes the FireArbiter so every leg inherits the
  one-fire-per-tick rule; GestureListener gained
  dropState (the swap's precedence claim closes a chord
  window without firing it). /abilities swap [on|off]
  routed in AbilitiesCommand for both platforms; the
  Bedrock form gains the toggle row (inserted before
  Close in the command glue - FormModel's frozen shape
  untouched); /abilities status gains one additive line
  for player senders with their own swap state
  (StatusCommand's pinned lines untouched). Config:
  hotbar-swap subsection with the design's creation-
  reason comments. Version pins rolled to v35
  (plugin.yml, ExcelEMFixes.VERSION, BridgeStatus
  TestMain, TimedEventGuideTest); README bedrock-
  abilities section extended.
- ~12:07 AM — suites: main plain-JVM 2,555 passed with
  ONE failure that is PRE-EXISTING and intermittent:
  SkillNudgeMathTest "Jester-shaped: armor named first
  on the tie" (a hash-order tie-break). Proven
  pre-existing by running the pristine v34 tree's
  suites in the same hour: same single failure there
  (2,324/1), while the v34 baseline run at this lane's
  start passed 2,325/0 - it flips run to run, in the
  same family as the known ClassFormTable pin
  flakiness. Disclosed, not chased. New checks: +230
  over the v34 baseline (SwapMachine, IconPolicy with
  the leak matrix as an executable table, SwapVault,
  IconRenderer, FireArbiter, SwapSettings suites).
  Bedrock-abilities suites identical to v34: Run A
  71/0 + 24/0, Run B 71/0 + 26/0 + 24/0 (the v35
  version pin passes). Note: run-tests.sh stops after
  TestMain when the flake fails (set -e), so the
  bedrock suites were run with the script's own
  commands manually for this record.
- ~12:08 AM — artifact: ExcelEMFixes-v35.jar, 764,702 B,
  sha256 72de5d575e1b16f5a4ba2e54c7e011d9fa7e507550798b0f1198a5dd37b65442,
  deterministic (three builds byte-identical). Jar
  contents verified: plugin.yml version v35, all 11 new
  bedrockabilities classes present, bundled config =
  28 module sections with the hotbar-swap section.
- ~12:09 AM — deploy-config composed on the LIVE
  config bytes (the v34 packet's deploy-config,
  e230ccdf...): + exactly 24 added lines (the
  hotbar-swap block), zero removed/changed
  (diff-verified); parses clean; the inert test-mode
  remnant preserved. 113,405 B / a2894fde7861c3abebb6666cc7c96e7fb6599903abf4c35b9f88bc9bf03fefd1.

## Rig phases (local Paper 26.3 rig, EM 10.9.16)

- Phase A (v35 + EM + ExcelItems, defaults): PASS -
  28 modules, gesture line, swap ready line exact
  ("Hotbar swap on: use-click on, refresh 20t - ..."),
  SEVERE 0. The FieldMedic/Vault registration ERROR in
  the log is pre-existing rig noise (present in the
  v34 lane's bootB/C/D logs too; Vault is not on the
  rig).
- Phase B (hotbar-swap.enabled: false): PASS - no swap
  line, gesture line present, 28 modules, SEVERE 0.
- Phase C (EliteMobs absent): PASS - "EliteMobs not
  found or not enabled - Bedrock ability bridge
  standing down (bedrock-abilities inert)", no swap
  line, 28 modules, SEVERE 0.
- Phase D (ExcelItems absent): PASS - sigil off
  (unavailable), swap line present and unaffected,
  SEVERE 0.
- Phase E (ExcelDowned co-residency): PASS - ExcelDowned
  hard-depends on Magic, so the rig gained Magic
  11.2.5 (the live version's jar from the workspace);
  Magic + ExcelDowned 1.0.4 (live runs 1.0.5; 1.0.4 is
  the newest build in the workspace) + v35 all enable
  together, swap line present, SEVERE 0, no
  ExcelDowned errors.
- Parity (chord/hold/sigil off + swap off): PASS - no
  gesture line, no swap line, the ready module list is
  the v34 list verbatim, SEVERE 0: the v34/v25 boot
  shape with the whole input family off.

## Rig matrix — first run + debug findings

- First full run: PASS on rows 4, 5, 6, 7, 8, 12, 13,
  14, 18, 20 (incl. the loss-critical row 12,
  SIGKILL-mid-swap recovery, byte-exact). The ten
  failures split into harness bugs and rig staging
  facts, each isolated in debug runs:
  - Rows 2/3 "no fire": the driver's evidence call used
    a method signature that does not exist in 10.9.16
    (abilityEvidence(UUID)); the real surface is the
    static drainAbilityEvidence(UUID). With the driver
    fixed, the use-click fire shows EM evidence
    (MODIFIER_APPLIED + RESOURCE_SPENT
    adventurer.utility, "Resistance! activate -30
    Stamina") and an entity attack shows the same for
    adventurer.signature plus the pack's own log line
    "Bridge fire RigBot SIGNATURE -> SUCCESS". A bare
    arm-swing packet from the headless mineflayer
    client does not raise the server animation event
    through ViaBackwards; real-client swings were
    probe-proven against this stack in the v34 lane
    (PROBE.md), so the matrix drives attack clicks as
    attacks on a summoned target.
  - Row 1: restore WAS byte-exact; the failing check
    counted the player's UUID in the store's
    preferences section (the persisted toggle, by
    design). Check narrowed to the vaults section.
  - Rows 9/21: death drops were exact, but the vanilla
    respawn radius left the bot several blocks from
    its drops, so nothing was picked up inside the
    wait. The rows now teleport the bot back to the
    death spot (the driven equivalent of a player
    walking back) and compare the full item multiset,
    since a pickup does not restore offhand placement.
  - Row 10: post-respawn dump could be read before the
    respawn settled; the row now polls for the settled
    state.
  - Row 11: Paper 26.3 stores player data at
    world/players/data/<uuid>.dat (not
    world/playerdata/). The relog half already passed
    byte-exact.
  - Row 15: the yield WORKED in run 1 (chat: "Hotbar
    swap off - your items are back." the moment the
    wand was held); the compare failed because the
    baseline predated the wand. The wand is now staged
    before the baseline.
  - Row 17: 12 cobblestone gives only filled 17 slots
    (stack merging); now 34 gives.
  - Row 19: EM form gating is real progression -
    Guardian is a tier-2 form (band includes 35) whose
    cap keys off foundation skill levels. With the rig
    profile's foundation skill XP seeded in EM's
    database (rig-only staging), the proven recipe is
    paladin 30 -> guardian 35 -> select. Debug run:
    Guardian icons Intercession / Guardian Ring /
    Divine Steed; a mid-swap select back to Paladin
    re-rendered Provoke / Repulse / Divine Steed inside
    one sweep interval, Mobility (root class) unchanged
    - the design's core read-path claim, live-proven.
  - Difficulty: the row-12 server restart resets the
    runtime difficulty to normal; main2 now re-applies
    peaceful/day/clear (a zombie had killed the bot
    mid-debug before this fix).

## Rig matrix — completion

- Final tally: 21 of 21 rows PASS. Runs: main runs 1-3
  (rows 1-8, 10, 11, 14, 17-20), the hardened fix run
  (rows 9, 12, 13, 15), the standalone row-21 run, and
  matrix2 on the ExcelDowned boot (row 16). Every
  failure along the way traced to the harness or the
  rig, never the product: the evidence method
  signature, the 26.x keep_inventory gamerule rename
  (camelCase silently no-ops), the respawn radius vs
  drop pickup, Magic binding its wand on first hold,
  the gamerule reverting across the row-12 SIGKILL
  (runtime gamerules are not in level.dat until a
  save), and ground litter at the rig spawn. The
  loss-critical rows: 1 PASS (byte-exact restore,
  vault written then cleared), 9 PASS (the Bukkit
  drop list at death equals the staged items
  byte-for-byte; pickup restores all), 11 PASS
  (player.dat holds the real items, no icon data;
  relog byte-exact), 12 PASS (vault record present
  pre-kill; restart + rejoin restores byte-exact and
  clears the record).
- Row 16 (ExcelDowned 1.0.4 co-residency, final jar):
  PASS - the bot was genuinely downed by a husk
  ("You are DOWN. You will bleed out in 5:00"), icons
  intact while downed, still swapped after
  /downed revive, byte-exact after toggle off.
- Phase B addendum: with hotbar-swap.enabled false,
  /abilities swap answers "Hotbar swap is off on this
  server." (legoff run).
- ExcelDowned state read (design section 5.2's open
  item): ExcelDowned ships a clean public API,
  ExcelDownedAPI.isDowned(Player). The build wires it
  as a guarded reflective seam (DownedCheck, the
  WandCheck pattern - no hard dependency): engage
  refuses while downed, and the fire path never fires
  from inside the downed state. Absent ExcelDowned
  reads as not-downed.

## Final artifact

- After the DownedCheck seam: ExcelEMFixes-v35.jar,
  765,840 B, sha256
  dee892caf1a44f39cd72a1f8510dc78364b5f07e58bf8f86b06113cecb70ed5d,
  deterministic (consecutive builds byte-identical).
  Main suite re-run on the final tree: 2,555 passed /
  1 failed - the same pre-existing intermittent
  SkillNudgeMath tie-break, nothing new.
- The final jar was re-verified on the rig in the
  row-16 boot (matrixM2.log): swap ready line,
  ExcelDowned co-resident, SEVERE 0.
- Packet filed at
  ~/workspace/ability-hotbar-swap-20261128/build/packet/
  and in the MANIFEST as
  P-EXCELEMFIXES-V35-HOTBAR-SWAP-20261128.
- Filed: MANIFEST PENDING entry
  P-EXCELEMFIXES-V35-HOTBAR-SWAP-20261128 added under
  "## PENDING entries"; activity-feed line (lane
  "Hotbar swap build") and the daily memory line
  written; one D228 follow-on drop filed for the
  post-install surfaces (SURFACES.md). The install
  failsafe owns the window from here. Lane complete.
