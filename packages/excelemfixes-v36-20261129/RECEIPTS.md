# RECEIPTS - ExcelEMFixes v36 (build lane)

## Live reads (session-less, bridge router, read-only,
## Nov 29, 2026)

- Live root D:\muse-servers\wrv confirmed (RCON
  `emfixes` answered v35 / 28 modules before the
  reads).
- plugins\ExcelEMFixes\config.yml: 113,547 B, sha256
  8f9e1ca2a0df3f9fbc26a24f9e1a5aef2b2ce1c97a5c7b3a
  bff04a60d3b5e50b6b - byte-identical to the v35
  packet's deploy-config.yml (the live config IS the
  v35 deploy config). bedrock-abilities posture read
  from it: module on, debug-oracle off, ACS on /
  enableInAllWorlds FALSE / outside-worlds abilities
  allowed, gestures chord+hold+sigil on, third-tap
  off, hotbar swap on, fire-on-use-click on.
- Live jar: ExcelEMFixes-v35.jar sha256
  dee892ca01a5d7bf2d2d2b6a7a5f30f6a94f6a5f9d2aa
  15b9f4cae6b6eff6c4e9c1b (= the v35 build hash).
- LuckPerms 5.5.87 (H2). Export
  luckperms-2026-11-13-17-38.json.gz read: groups
  admin (node *) and default (123 nodes, NO ability /
  excelem node, NO wildcard); 5 exported users, all
  default-group only. No permissions.yml at the live
  root; ops.json EMPTY.
- ExcelMenu data folder read in full (config,
  entries/, layouts/, menus/): 9 elitemobs_menu doors,
  no abilities entry; layout elite slots [1..9], Back
  arrow slot 22 -> server_menu. ExcelMenu jar
  plugin.yml: version 3.0.3, renders Java + Bedrock
  itself ("ExcelBedrockMenu is no longer used");
  ExcelBedrockMenu live config is auto-open: {} only.

## Research verification

Full text in BUILD-LOG.md (RESEARCH-VERIFICATION
sections A-D): v35 source read (plugin.yml, command
routing, the single hasPermission call site); the
self-test's quoted denial text was a paraphrase and
its "swap is gated" claim was REFUTED by the rig
reproduction (only status denies; swap engaged for
the de-opped bot on the byte-identical v35 jar inside
em_primis).

## Build

- ExcelEMFixes-v36.jar: 778,327 B, sha256
  6f9e23546c80ea6eff0d72dc5ccb6828ab54b7fe87dd252af9fca41e2a9004b6
  (two consecutive builds byte-identical).
- Tests: 2,601 passed / 1 failed (the failure is the
  pre-existing intermittent SkillNudgeMath tie-break,
  reproduced identically on the pristine v35 tree:
  2,555 / same 1). Bedrock suites pass both runs.
- Deploy config: 113,990 B, sha256
  75bea54647691d0b58992f65346b89c72e928ab069baabc174e51b7e4c069f20;
  diff vs the live config = 13 added comment lines,
  zero key changes.

## Rig proof

Rig + bot + server logs and the structured results
are in the build folder (rig-proof-results.json,
rig-proof-bot.log, rig-proof-server.log). Every leg
inside em_primis; de-opped player; PASS on: status
player lines, swap engage + 3 logged SIGNATURE casts,
settings view + chord toggle + prefs persistence
across rejoin, compass door end to end (slot 10).
Disclosed rig artifacts: the mineflayer client does
not track summoned mobs in the custom dimension
(swing path used for the fire leg - a designed input
path), and the bot's saved position sat at the
em_primis floor after a playerdata wipe + fresh entry.
