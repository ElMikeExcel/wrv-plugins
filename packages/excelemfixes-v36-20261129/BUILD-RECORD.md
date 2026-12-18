# BUILD LOG — ExcelEMFixes v36: /abilities permission fix + per-player gesture toggles + compass-menu Abilities entry

Lane: v36 build lane, Sun Nov 29, 2026, ~12:58 PM CT onward.
Desk build + local rig only — NO live installs, no panel actions.
The install failsafe owns the window after filing. Live-server
contact is read-only (bridge router) for Step 1 verification.

## Authority

- Mike, Nov 29, 2026, ~12:57 PM CT (Minecraft chat): fix the
  /abilities permission gate found by the v35 self-test, and
  make sure the abilities menu is reachable from the compass
  menu (ExcelMenu).
- Mike, Nov 29, 2026 voice call: players get options, every
  way stays — per-player toggles for the v34 gesture inputs
  (sneak-chord, sneak-hold, Class Sigil) in the /abilities
  menu/form; the menu itself is the permanent fallback and is
  never toggleable off. Filed as
  P-ABILITIES-PERPLAYER-TOGGLES-20261129 (parent backlog).
- Mike, Nov 29, 2026, ~12:58 PM CT: rig proofs for EM-facing
  features run INSIDE an EliteMobs world, not the overworld —
  the v36 rig proof legs (de-opped /abilities, per-player
  toggles, compass entry, hotbar-swap engage+fire) all run in
  an EM world on the rig, and the record names the world per
  leg.

## Base tree

build-root/ = copy of the v35 build tree
(~/workspace/ability-hotbar-swap-20261128/build/build-root/,
jar 765,840 B / dee892ca..., 28 modules). This release is
v36 (D247 plain sequential).

## Progress

- ~12:58 PM — lane opened; source records read (SELF-TEST.md,
  v35 BUILD-LOG.md head, backlog entry
  P-ABILITIES-PERPLAYER-TOGGLES-20261129); PC quiet mode
  verified INACTIVE (~/hooks/state/pc-quiet-mode.json,
  active: false); v35 tree copied to this lane's build-root.
- Step 1 (verify against the actual source) in progress.

## RESEARCH-VERIFICATION (Mike's Nov 28, 2026, 11:56 PM CT standard)

### A. /abilities permission gate — v35 source + plugin.yml

Source: build-root/src/plugin.yml and
src/src/excelemfixes/bedrockabilities/ (v35 tree, the exact
tree that produced jar dee892ca...).

- The module's commands are NOT declared in plugin.yml.
  plugin.yml declares only /emfixes; module commands are
  registered dynamically at runtime
  (ExcelEMFixes.ModuleContextImpl.registerCommand builds a
  PluginCommand reflectively and registers it in the Bukkit
  CommandMap). The dynamic registration sets name, aliases
  and usage ONLY — it never calls setPermission, so the
  /abilities PluginCommand itself carries NO permission node
  and Bukkit's testPermission passes for every sender.
- plugin.yml permissions section declares
  `exceleitemobsabilitybedrockbridge.admin` with
  `default: op` — description: "View bedrock-abilities
  global status from console or in game (/abilities
  status)". Node name kept from the standalone
  ExcelEliteMobsAbilityBedrockBridge 0.2.0 so existing
  grants carry over. (The self-test's reported node string
  is CORRECT, not garbled.)
- In code, the ONLY hasPermission check in the whole
  bedrock-abilities package is AbilitiesCommand.handleStatus
  → StatusCommand.isAdmin(console, hasPermission(
  exceleitemobsabilitybedrockbridge.admin)); denial text is
  StatusCommand.DENIED = "You do not have permission to view
  ExcelEliteMobsAbilityBedrockBridge status
  (exceleitemobsabilitybedrockbridge.admin)." — the
  self-test's quoted "You do not have permission to use the
  ability bridge." is a paraphrase of this line.
- Routing (AbilitiesCommand.onCommand): `status` is routed
  FIRST (before the player gate, so console can run it);
  `swap` is routed second, with NO permission check;
  everything else falls to the player form flow, also with
  NO permission check.
- CONSEQUENCE: in the v35 source as written, a de-opped
  player is denied ONLY /abilities status (the admin/global
  surface — by design). Plain /abilities and /abilities swap
  carry no gate in code. The self-test session log's claim
  that "status + swap are permission-gated" is therefore
  only half-provable from source: the lane hit the status
  denial, opped the rig player, and never re-tested swap
  de-opped. Whether swap (or the bare command) is denied
  for a de-opped player EMPIRICALLY — on the rig and on
  live (LuckPerms can change effective outcomes) — is what
  the rig reproduction + live LuckPerms read below settle.
  The fix shape follows that evidence, per the brief.

### B. Live LuckPerms state — READ Nov 29, 2026 (bridge, read-only)

Live server root: D:\muse-servers\wrv (verified by census:
ExcelEMFixes-v35.jar present; RCON `emfixes` answered "v35,
28 modules" — live is the v35 build this lane succeeds).

- LuckPerms 5.5.87, storage = H2 file
  (plugins\LuckPerms\luckperms-h2-v2.mv.db). LuckPerms
  commands issued over RCON return EMPTY responses (its
  replies are dispatched async and never enter the RCON
  response window — verified twice: `lp info`,
  `lp group default permission info`; a control RCON call
  to `emfixes` answered fully in the same route, so the
  silence is LuckPerms-specific, not a route failure).
- Deciding evidence instead: the LuckPerms export on disk
  (plugins\LuckPerms\luckperms-2026-11-13-17-38.json.gz,
  generated by Console Nov 13, 2026) + the plugin.yml
  default mechanism. Export facts: groups are exactly
  `admin` (single node `*`) and `default` (123 permission
  nodes). The default group holds NO excelem* node, NO
  ability node, NO wildcard. All five exported users
  (MikeExcel, .MikeExcel, GumGumJetPistol, .kwsunflower,
  .foamydragon9514) inherit group.default only. No
  permissions.yml exists at the live server root (no
  Bukkit-level grants). ops.json at the root is empty.
- CONCLUSION for live: a plain (non-op) player does NOT
  hold exceleitemobsabilitybedrockbridge.admin (nothing
  grants it; plugin.yml default is op), so on live exactly
  as in the source: /abilities and /abilities swap are
  open to them, /abilities status answers with the DENIED
  line. Caveat recorded: the export is dated Nov 13, 2026;
  a per-user grant added since would change that one
  player's status outcome only, never the plain-player
  surface. The v36 fix is placed at the plugin-default
  layer (per the brief's preference), so it holds for any
  player regardless of LuckPerms state.

### C. Live ExcelMenu / ExcelBedrockMenu — READ Nov 29, 2026

Copies pulled read-only via the bridge into this lane's
research scratch (live files untouched).

- ExcelMenu 2.0.0 (jar ExcelMenu-2.0.0.jar). The compass
  opens `server_menu`; its Travel group carries the
  `elitemobs` door (entries/elitemobs.yml, order 50 /
  order-bedrock 25) whose action is
  `[openguimenu] elitemobs_menu`.
- `elitemobs_menu` is a REGISTRY menu: no menu file of its
  own; it is built from every entry file in
  plugins\ExcelMenu\entries\ with `menu: elitemobs_menu`.
  Eight doors today, all group `elite`, Java orders
  10..90 step 10, Bedrock orders 0..80 step 10:
  el_em (10/0, /em), el_drops (20/10), el_progress (30/20),
  el_questxp (40/30), el_guild (50/40), el_seals (60/50),
  el_bossrewards (70/60), el_questwhere (80/70),
  el_emguide (90/80). Entry shape is uniform: id, menu,
  group, order, order-bedrock, icon, label, lore, action
  list of `[close]` then `[player] <command>` (the guild
  door is the one variant: `[openguimenu]` + a
  requires-plugin guard). NO entry defines its own Back
  button — Back is registry chrome for submenus (the
  el_emguide packet note records the layout gaining a slot
  when the 9th door landed, the precedent this build
  follows for the 10th).
- NO abilities entry exists (grep for "abilit" across
  entries/menus: only an unrelated spawnshop hit).
- LAYOUT (found on the deeper read the build required):
  layouts/elitemobs_menu.yml gives the elite group
  exactly NINE Java slots [1..9] for the nine doors, with
  fixed chrome (header slot 0, Back arrow slot 22 ->
  server_menu - the Back button is layout chrome, as
  inferred). A 10th door therefore needs the layout edit
  too: the packet carries entries/el_abilities.yml PLUS
  layouts/elitemobs_menu.yml with the elite slot list
  extended to [1..10] and an amendment note in the file's
  own style (the el_emguide "layout gains slot 9"
  precedent, verbatim pattern). The ExcelMenu jar itself
  (file ExcelMenu-2.0.0.jar, version 3.0.3) renders BOTH
  platforms - its plugin.yml states "ExcelBedrockMenu is
  no longer used"; /menu is its player command.
- ExcelBedrockMenu: its live config.yml is just
  `auto-open: {}` — the Bedrock form is rendered from the
  SAME ExcelMenu registry (group colours for the form live
  in ExcelMenu's config.yml as data; each entry's
  order-bedrock is its form position). So ONE registry
  entry serves both platforms; there is no second pattern
  to mirror. The v36 entry therefore ships as a single
  entries/el_abilities.yml with order 100 /
  order-bedrock 90 (last on both, after Made Clear),
  icon AMETHYST_SHARD (the Class Sigil's material),
  action `[close]` + `[player] abilities`.

### D. Rig reproduction of the denial — RUN Nov 29, 2026, BEFORE the fix

Rig: this lane's copy of the VM build rig (Paper 26.3,
ExcelEMFixes-v35.jar sha256 dee892ca... — byte-identical
to the shipped/live v35 jar; EliteMobs rig jar 10.9.16,
sha256 e38dad00...). Posture mirrored to live before the
run: ACS enableInAllWorlds flipped true→false in the rig
copy, hotbar-swap.enabled flipped false→true in the rig
copy (the VM rig's Phase-B posture); everything else as
shipped. Player: mineflayer bot "PlainPlayer" (offline
mode, whitelisted, NEVER opped — ops.json holds only
RigBot). All legs ran INSIDE em_primis: console
`execute in minecraft:em_primis run tp PlainPlayer
0 110 0` after a console rigclass grant (Adventurer 1);
the ACS text HUD (HP 50/50 — the EM health pool) was
active for every leg, which with enableInAllWorlds=false
only happens inside EM content. (mineflayer's own
dimension field stayed "overworld" — a client-library
artifact under Paper 26.x dimensions; the teleport's
execution dimension + the ACS HUD are the server-side
proof.) Evidence: build/rig-driver-v36/repro.js +
repro.log + /tmp-captured repro-results.json (copied into
this build folder as REPRO-RESULTS.json).

De-opped PlainPlayer, v35 jar, in em_primis:
- `/abilities` → the Java pointer lines. NO denial.
- `/abilities swap on` → swap ENGAGED: console rigdump
  shows slots 1–3 = GLOWSTONE_DUST "Haste" (marker
  signature), REDSTONE "Resistance" (utility), FEATHER
  "Dodge" (mobility). NO denial.
- `/abilities swap off` → "Hotbar swap off - your items
  are back."
- `/abilities status` → DENIED, exact text: "You do not
  have permission to view ExcelEliteMobsAbilityBedrockBridge
  status (exceleitemobsabilitybedrockbridge.admin)."
- `/classabilities` → pointer lines. NO denial.

VERDICT: the self-test's "status + swap are
permission-gated" is REFUTED for swap and for the bare
command — the only gated subcommand is `status`, exactly
as the source reads. The real player-facing defect is
therefore precise: `/abilities status` is the natural
"show me my setup" command, a plain player hits a flat
admin denial on it, and the player's OWN state line (the
v35 "Hotbar swap (yours)" line) is trapped behind the
admin gate with it. THE V36 FIX SHAPE (evidence-driven):
(1) plugin.yml gains the player-surface node
exceleitemobsabilitybedrockbridge.use, default TRUE (the
quest-xp module's excelquestxp.target precedent), and the
player surface (form flow, swap, settings) is keyed to
it — no behavior change for any player today, a
documented owner off-switch tomorrow; (2) a non-admin
PLAYER running /abilities status gets their own state
lines (swap state + gesture toggle states) instead of
the denial; the global status stays console/admin-only,
its lines byte-frozen; (3) the per-player gesture
toggles + settings surface below give players their own
state surface outright.

Rig facts established: the VM build rig (copied to this
lane's build/rig) carries em_primis as a Paper dimension
at world/dimensions/minecraft/em_primis — the same layout
as live (verified on live: D:\muse-servers\wrv\world\
dimensions\minecraft\em_primis). Live ACS posture
(AdvancedCombatSystem.yml, read live): enabled true,
enableInAllWorlds FALSE, allowClassAbilitiesOutside
EliteMobsWorlds true; ValidWorlds includes em_primis.
The VM rig's ACS copy has enableInAllWorlds TRUE — the
rig copy in this lane is set to false to mirror live
before any proof leg runs. Rig EM jar is 10.9.16; live
runs the 10.9.17 test build (not held by this lane — the
v35 record's posture: the ACS surface the module uses was
verified structurally identical across 10.9.14/10.9.16,
and the module's guarded seam + boot probe covers the
residual drift).

## Build (Step 2) — Nov 29, 2026

- Tests: full plain-JVM suite on this tree: 2,601 PASS /
  1 FAIL. The one failure is "Jester-shaped: armor named
  first on the tie" (SkillNudgeMath hash-order tie-break) -
  proven pre-existing by running the PRISTINE v35 tree the
  same hour: 2,555 PASS / the identical 1 FAIL. Not chased
  (v35 record reached the same disposition). New checks:
  +46 net (GesturePrefsTest: merge rule, leg keys, settings
  view composition, player status lines, permission shape;
  BedrockAbilitiesModuleTest: the use-node declarations;
  the two version pins rolled v35 -> v36). Bedrock suites
  (BridgeTestMain / BridgeEmMappingTestMain /
  BridgeStatusTestMain) pass in both runs (no-EM and
  EM-present) - the frozen global status shape is intact.
- Artifact: ExcelEMFixes-v36.jar, 778,327 B, sha256
  6f9e23546c80ea6eff0d72dc5ccb6828ab54b7fe87dd252af9fca41e2a9004b6,
  deterministic (two consecutive builds byte-identical).
- Changes vs v35: plugin.yml (version v36; new permission
  node exceleitemobsabilitybedrockbridge.use, default
  true; module description gains the v36 sentence);
  ExcelEMFixes.VERSION v36; StatusCommand (+USE_PERMISSION,
  +USE_DENIED, +playerStatusLines - all additive, frozen
  lines untouched); GesturePrefs (new, pure);
  GesturePrefsStore (new, YAML persistence);
  AbilityInputsView (new, pure - the settings screen);
  BedrockAbilitiesModule (prefs store + renderer handler +
  effective-settings provider + settings doors);
  GestureListener (per-player effective settings per
  event); AbilitiesCommand (settings subcommand, use-node
  gates, status split for non-admin players, form gesture
  rows, Java pointer gains the settings line); bundled
  config.yml (comment-only: the v36 per-player note in the
  gesture-input block - NO key changes).

## Rig regression (Step 2 proof) - Nov 29, 2026

Rig: this lane's copy of the VM build rig (Paper
26.3-256) with ExcelEMFixes-v36.jar (sha256 6f9e2354...,
byte-identical to the packet jar), the packet deploy
config (debug-log-fires flipped on in the RIG COPY ONLY),
EliteMobs 10.9.16, Magic, ExcelItems, RigDriver, AND the
live ExcelMenu 3.0.3 jar + a copy of the live ExcelMenu
data folder with the packet's two menu files applied
(entries/el_abilities.yml added; layouts/
elitemobs_menu.yml with slot 10). Player: mineflayer bot
"PlainPlayer", offline, whitelisted, NEVER opped (rig
ops.json holds only RigBot). Boot: ExcelEMFixes v36
ready, 28 modules, gesture + swap layers on; ExcelMenu
enabled with 105 registry entries INCLUDING el_abilities
and 3 layouts live, no registry errors. (One rig-only
environment note: FieldMedicService logs a Vault-missing
event-registration error - the VM rig has no Vault; the
module still enables. Not a v36 change surface.)

World discipline (Mike's Nov 29 addition): EVERY leg ran
INSIDE em_primis (the rig's EliteMobs world; ACS HUD
"HP 50/50" active throughout, class Adventurer 1 via the
console rigclass helper). Staging note: the bot's saved
position had been poisoned to the dimension floor
(y=-60) by an earlier session, so its playerdata was
wiped and it entered em_primis fresh through one
cross-dimension console tp - the position the legs ran
at is the em_primis floor at (0.5, -60, 0.5), server and
client in agreement (verified by console data get). The
mineflayer client never tracked summoned mobs in the
custom dimension (a client-library artifact, diagnosed:
its dimension field stays "overworld"; it tracked only
the player and the ACS text_display) - so the fire leg
used the swing path (LEFT_CLICK_AIR), which is one of
the swap listener's two designed input paths.

Legs (bot log rig-proof-bot.log, results
rig-proof-results.json, server log rig-proof-server.log):
- A-bare /abilities: the three Java pointer lines,
  INCLUDING the new "Your ability input settings live in
  /abilities settings." PASS.
- A-status /abilities status: the player's OWN lines
  ("Your ability setup:" + swap/chord/hold/sigil states
  + the settings trailer) - NO admin denial. The v35
  self-test defect is fixed. PASS.
- A-swap on/off: engage proven server-side (console
  rigdump: slots 1-3 = GLOWSTONE_DUST "Haste" marker
  signature / REDSTONE "Resistance" utility / FEATHER
  "Dodge" mobility, held slot 0); disengage replied
  "Hotbar swap off - your items are back." PASS.
- A2 FIRE inside em_primis: with slot 1 held, swings
  produced THREE server-logged casts - "Bridge fire
  PlainPlayer SIGNATURE -> SUCCESS
  (adventurer.signature)" x3, with "Haste! activate
  -20 Stamina" on the client. This also closes the gap
  Mike named: the swap had only ever been fired in the
  overworld before. PASS.
- B settings GUI: /abilities settings opened the chest
  view titled "Ability Inputs" with rows [Sneak chord:
  On (NOTE_BLOCK), Sneak hold: On (OAK_PRESSURE_PLATE),
  Class Sigil: On (AMETHYST_SHARD), Hotbar swap: Off
  (CHEST), Close (BARRIER)]. Clicking the chord row:
  chat "Sneak chord is now off for you.", the view
  re-rendered with "Sneak chord: Off", and the prefs
  file on disk read chord: false under the bot's UUID.
  /abilities status then showed "Sneak chord (yours):
  off - your setting (turn it on in /abilities
  settings)." PASS.
- B persistence: bot quit + rejoined; /abilities status
  still showed the chord off (player setting), and the
  settings view toggled it back on ("Sneak chord is now
  on for you.", prefs file chord: true). PASS.
- C compass: /menu opened the Server Menu; the
  EliteMobs door (slot 5) opened the EliteMobs menu
  showing TEN doors in slots 1-10 - slot 10 =
  AMETHYST_SHARD "Class Abilities" - with the Back
  arrow intact at slot 22 ("Back to Server Menu").
  Clicking Class Abilities closed the menu and ran
  /abilities (the pointer lines arrived in chat).
  PASS - the compass path works end to end on the real
  live menu data + the packet's two files.

Also verified at boot on this rig (ExcelMenu registry
diff line): el_abilities resolved with no errors against
the live 104-entry registry.

## Filing (Step 3) - Nov 29, 2026

- Packet: build/packet/ (INSTALL-PACKET.md, RECEIPTS.md,
  SURFACES.md, SHA256SUMS, deploy-config.yml, staged/
  with the jar, the config staged as
  ExcelEMFixes-config.yml, el_abilities.yml,
  elitemobs_menu.yml).
- MANIFEST: PENDING entry
  P-EXCELEMFIXES-V36-ABILITIES-ACCESS-20261129 appended
  to ~/workspace/wrv-install-queue/MANIFEST.md. FILE
  ONLY - the failsafe owns the install.
- Fix list: P-ABILITIES-PERMISSION-20261129 filed in the
  parent backlog (owner: ExcelEMFixes build lane;
  severity MEDIUM) and closed by this build;
  P-ABILITIES-PERPLAYER-TOGGLES-20261129 closed by this
  build.
- Surfaces payloads: build/packet/SURFACES.md (website,
  GitHub release, What's New both surfaces, Guide
  no-change under hibernation, menus = this packet's
  own payloads, screenshots ride the post-install
  self-test per Mike's Nov 29 rule).
