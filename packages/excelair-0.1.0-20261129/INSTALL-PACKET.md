# INSTALL PACKET — ExcelAir 0.1.0 (Nov 22, 2026)

A single new jar, no other plugin touched, no config files to
place (the plugin writes its default `config.yml` on first boot).
This is a plain add install at a verified-empty moment.

## Artifact (in ~/workspace/excelair-20261122/)

- `ExcelAir-0.1.0.jar` — 9,220 B — SHA-256
  `e1e226b06563ff987119beeabb7f3775e039599581d270498531cec0c02fab8a`
  (deterministic build: two consecutive builds, identical hash)
  → lands as `plugins/ExcelAir-0.1.0.jar`

Proof on file: BUILD-RECORD.md in the same folder — unit tests
40/40 PASS; mirror rig 9/9 RIGRESULT PASS with the real action-bar
packets captured, SEVERE 0.

## Install sequence (verified-empty gate, backup-first)

1. Snapshot + the usual pre-window backup.
2. Verify the server is empty (the standard two-check gate).
3. Place `ExcelAir-0.1.0.jar` in `plugins/`.
4. Restart the server.
5. Boot verify in the console log:
   - the plugin census carries `ExcelAir (0.1.0)`;
   - the ready line reads `ExcelAir ready (enabled=true,
     refresh=4 ticks, bar=10, warn<=50%, critical<=30%,
     opt-outs=0)`;
   - SEVERE count is 0;
   - `plugins/ExcelAir/config.yml` now exists (defaults:
     everything on, exactly as shipped in the build folder's
     `src/config.yml`).
6. No data migration, no other jar or config changes.

## Rollback

Remove `plugins/ExcelAir-0.1.0.jar` (and, for a fully clean
revert, the `plugins/ExcelAir/` folder it generated) and restart.
Nothing else on the server references ExcelAir; player state is
untouched either way. The only file the plugin ever writes is
its own `optouts.yml`.

## Surfaces owed in the same pass (parent runs at install time)

Per the same-pass surfaces rule, the install is not complete
until these land with it:

- **In-game What's New**: one entry — ExcelAir 0.1.0: an air
  meter now shows on the action bar whenever you are underwater,
  so your oxygen is visible on every client (vanilla, modded
  HUD, Bedrock); /air turns your own meter off or on.
- **Website**: changelog entry for the install, and an ExcelAir
  0.1.0 row in the plugin catalog (standalone general plugin —
  not EliteMobs-coupled, no ExcelEM prefix).
- Guide knowledge/intents and menu surfaces: not applicable —
  /air is a typed toggle, no menu door is part of this build.

## Post-install proof owed (does not gate the install)

- **P-EXCELAIR-LIVE-1**: Marvin's next underwater fight (the
  reporting player): the action-bar meter visible on his modded
  HUD during mariner combat. Mirror proof already covers the
  full behaviour (see BUILD-RECORD.md); this is the player-side
  confirmation on his real client, plus a Bedrock glance if any
  Bedrock player swims before then.
