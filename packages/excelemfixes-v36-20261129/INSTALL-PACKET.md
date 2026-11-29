# INSTALL PACKET — ExcelEMFixes v36 (abilities access: permission fix + per-player gesture toggles + compass Abilities door)

Packet ID: P-EXCELEMFIXES-V36-ABILITIES-ACCESS-20261129
Built: Nov 29, 2026 (build lane; build record
~/workspace/abilities-v36-20261129/build/BUILD-LOG.md)
Supersedes: ExcelEMFixes v35 (live).

## What this release does

Three player-facing fixes in the bedrock-abilities
module, from Mike's Nov 29, 2026 direction (the v35
self-test find + his voice-call rulings):

1. PERMISSION FIX. The v35 self-test reported
   /abilities as permission-gated. Research against
   the v35 source + live LuckPerms + a rig reproduction
   narrowed it to exactly one gated surface: the bare
   command, swap and the form were never gated; only
   /abilities status denied plain players (it is the
   admin/console global status, node
   exceleitemobsabilitybedrockbridge.admin, default
   op; the live default group holds no ability node).
   v36 declares a player node
   exceleitemobsabilitybedrockbridge.use (default:
   true, so every regular player has it with no grant)
   and gives a non-admin player running /abilities
   status their OWN setup lines (swap state + gesture
   toggle states) instead of the denial. The global
   status stays console/admin-only, byte-unchanged.
2. PER-PLAYER GESTURE TOGGLES (backlog
   P-ABILITIES-PERPLAYER-TOGGLES-20261129). Each player
   can turn each gesture input (sneak-chord, sneak-
   hold, Class Sigil) off/on FOR THEMSELVES: in
   /abilities settings (Java chest view; Bedrock gets
   the same screen through the menu renderer) and as
   toggle rows on the /abilities Bedrock form. Choices
   persist per player in
   plugins/ExcelEMFixes/bedrock-abilities-gesture-
   prefs.yml (absent = all on, the v34/v35 behavior)
   and merge UNDER the server config toggles, which
   stay the master switches. The /abilities menu
   itself is never toggleable - it is the permanent
   fallback (Mike's rule: every way stays).
3. COMPASS DOOR. A Class Abilities door in the
   compass EliteMobs menu: new registry entry
   plugins/ExcelMenu/entries/el_abilities.yml (icon
   AMETHYST_SHARD, order 100 / order-bedrock 90 - last
   on both platforms; action [close] + [player]
   abilities) plus the matching layout edit
   (plugins/ExcelMenu/layouts/elitemobs_menu.yml:
   elite slot list gains slot 10; Back arrow
   untouched). ExcelMenu renders both platforms from
   the one registry (ExcelBedrockMenu is retired), so
   this is Java + Bedrock parity in one payload.

## Payloads (staged/)

1. ExcelEMFixes-v36.jar (778,327 B, sha256
   6f9e23546c80ea6eff0d72dc5ccb6828ab54b7fe87dd252af9fca41e2a9004b6)
   -> plugins/ (replacing ExcelEMFixes-v35.jar;
   standard jar-swap posture: window backup covers
   rollback).
2. ExcelEMFixes-config.yml (113,990 B, sha256
   75bea54647691d0b58992f65346b89c72e928ab069baabc174e51b7e4c069f20)
   -> plugins/ExcelEMFixes/config.yml. The diff vs
   the live (v35) config is COMMENT-ONLY (the v36
   per-player note in the gesture-input block; 13
   added lines, zero key changes) - the placement is
   documentation parity; if the window prefers, the
   jar alone carries the whole behavior change.
3. el_abilities.yml (1,082 B, sha256
   490109403aaa9d1fe921b3fc2c92d07b870ccef27585396567a64cfadc20460e)
   -> plugins/ExcelMenu/entries/el_abilities.yml (NEW
   file).
4. elitemobs_menu.yml (2,246 B, sha256
   bd86fbcf3e797473e20e6c51dc3ae87d52dd8cfd6993c875f6c7d3e26db9869f)
   -> plugins/ExcelMenu/layouts/elitemobs_menu.yml
   (replaces the live file; diff vs live = the slot-10
   list extension + an amendment comment; back up the
   live file in the window backup set).

## Window notes

- No data migration: the gesture prefs file is created
  by the plugin on first toggle; the swap store format
  is unchanged from v35.
- No LuckPerms change is needed or wanted: the fix is
  the plugin.yml default (true) on the new use node.
  If any per-user revoke of the use node exists later,
  that player's /abilities answers with the module's
  plain off line (by design).
- ExcelMenu picks up the entry + layout on its load at
  server start; no separate menu window is needed.
- Boot expectations: "ExcelEMFixes v36 ready" with 28
  modules; bedrock-abilities lines unchanged in shape
  (gesture input on / hotbar swap on); ExcelMenu
  registry count rises by one (104 -> 105 entries)
  with el_abilities in the diff line.
- Post-install self-test (standing rule, Mike Nov 29):
  a staged session exercising /abilities as a plain
  player, the settings toggles, and the compass door,
  with screenshots of the settings view + the compass
  door for Mike. NOT a gate on this filing.

## Tests

- Full plain-JVM suite: 2,601 passed / 1 failed; the
  one failure is the pre-existing intermittent
  SkillNudgeMath tie-break ("Jester-shaped: armor named
  first on the tie"), proven pre-existing the same hour
  against the pristine v35 tree (2,555 / same 1). +46
  net new checks (GesturePrefsTest; module test
  additions; version pins rolled). Bedrock suites pass
  both runs (no-EM and EM-present); the frozen global
  status shape is pinned intact.
- Deterministic build: two consecutive builds
  byte-identical (sha256 above).
- Rig regression (Paper 26.3 rig, v36 jar + deploy
  config + live ExcelMenu stack with the packet's menu
  files; de-opped bot; EVERY leg inside em_primis):
  status returns the player's own lines (no denial);
  swap engage (rigdump-verified icons) + THREE
  server-logged SIGNATURE casts from swings in the EM
  world; settings view opens with the five designed
  rows, chord toggles off with chat confirm + view
  re-render + prefs file write, persists across a
  rejoin, toggles back on; compass /menu -> EliteMobs
  door -> slot 10 Class Abilities -> /abilities fires.
  Full record in the build log's rig section.
