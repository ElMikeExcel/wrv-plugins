# INSTALL PACKET — Class Sigil distribution + EliteMobs shop tab + mount overworld rule

Filed Nov 29, 2026 by the sigil distribution build lane.
Build record: `~/workspace/sigil-distribution-20261129/BUILD-LOG.md`
(research-verification, live baseline, rig results, corrections).
MANIFEST entry id: **P-SIGIL-DISTRIBUTION-20261129**.

## What this installs (three parts, one window)

**Part 1 — the Class Sigil becomes obtainable (Mike, Nov 29, 2026,
4:25–4:29 PM CT: FREE for anyone who has a class, in BOTH shops).**
- ExcelEMFixes v38 adds the claim flow to the bedrock-abilities
  module: `/classsigil claim` (console form = the ExcelShops
  delivery; player form `claim npc` = the guild vendor NPC) arms a
  30-second review; `/classsigil confirm` re-checks the gate and
  delivers. Gate: class held (the module gateway's own ClassView
  determination) + no sigil possessed (inventory + armor + offhand
  + ender chest). Lost sigils re-claimable; duplicates refused.
  No economy is touched anywhere in the flow.
- ExcelShops 1.3.13 adds the compiled-in **EliteMobs tab**
  (`elitemobs` category) and a listing-price parser that allows a
  $0 listing (Money.parseListingPrice, listing sites only — every
  money-moving price keeps the positive rule).

**Part 2 — the mount charms move tabs (Mike, 4:34 PM CT).**
Mount Charm ($15,000) and Ghast Charm ($50,000) move from Travel &
Animals into the EliteMobs tab. Category change only: prices,
delivery commands, buy-flow protections and the Ghast D204 quest
gate are byte-identical. Guild-vendor NPC mount listings do NOT
move (they already sell there at the 25% discount).

**Part 3 — mounts are not callable in the overworld (Mike,
4:35 PM + 4:38 PM CT), with player-readable messaging.**
- Deploy config: `summon-mount.worlds.blocked-names` gains
  `world` (name-exact: nether/end/em_primis/every other world stay
  allowed) + `overworld-names: [world]` messaging selector.
- v38 code: a refused summon in the overworld answers on chat AND
  the action bar — "Mounts can't be called in the Overworld. They
  work in EliteMobs worlds." (throttled 5 s per player); a ride-in
  dismissal announces "Your mount was dismissed. Mounts can't be
  in the Overworld." and settles the rider gently (fall distance
  cleared + Slow Falling while airborne — no fall death from a
  ghast despawn). Other blocked worlds keep the existing generic
  refusal; other world changes keep the silent despawn.
- The rule is printed up front: both charm items' registry lore,
  both new-tab menu blocks (jar + ExcelMenu), and both guild
  vendor dialogs carry "Works in EliteMobs worlds. Can't be
  called in the Overworld."

## Live baseline (pulled Nov 29, 2026 via the bridge router — re-verify at window time)

| Live artifact | Live hash (sha256) | Candidate |
|---|---|---|
| ExcelEMFixes-v37.jar (778,845 B) | 3ede2630c316c2a94f823bc6e8aedc6ce250b1b59521b5c4ba4bd1ae440d9fac | ExcelEMFixes-v38.jar |
| ExcelShops-1.3.12.jar (276,462 B) | 0cc4e8daba22ea2ee936fc358c3bee47003428000349d7b47da34637acfd6caf | ExcelShops-1.3.13.jar |
| ExcelShops config.yml (3,055 B) | e3714dd3c574dc4761d6cc4d5f967df2591d9481b4a4d21e865ea5871c327857 | staged/ExcelShops-config.yml |
| ExcelEMFixes config.yml (113,990 B) | 75bea54647691d0b58992f65346b89c72e928ab069baabc174e51b7e4c069f20 | staged/ExcelEMFixes-config.yml |
| ExcelMenu menus/spawnshop.yml | 8e5bc61576698097fdd7649eb803974ea9b7aa27fada924c1b9f5f9733089ff5 | staged/ExcelMenu/menus/spawnshop.yml |
| ExcelMenu menus/spawnshop_travel_animals.yml | f4499be4b4de64afa9c961bc23822460f2f63bd12e058b7987490d8eafc4433f | staged/ExcelMenu/menus/spawnshop_travel_animals.yml |
| EliteMobs npcs/guild_vendor_mount.yml | c2364e57b5edc718c565368139087cc3a440c43ebc1d28ca0110a892e94ded01 | staged/EliteMobs/npcs/guild_vendor_mount.yml |
| EliteMobs npcs/guild_vendor_ghast.yml | ecf9d759262b65bf595d99bb8e332d589a5ac8b8f3005dfbb7bdbd93a16e4518 | staged/EliteMobs/npcs/guild_vendor_ghast.yml |

WINDOW GATE: if any live hash differs from the table, STOP and
re-check lineage with the build lane's records — the staged files
were built from these exact bytes. `guild_vendor_sigil.yml` is
NEW (no live file). ExcelShops spawn-catalog.yml is NOT touched.

## Install steps (one window, server empty per the standing gate)

1. Backup first (snapshot of plugins/ExcelEMFixes, plugins/
   ExcelShops, plugins/ExcelMenu/menus, plugins/EliteMobs/npcs,
   per the standing backup discipline). Record the backup id in
   the run record.
2. Swap jars: ExcelEMFixes-v37.jar -> ExcelEMFixes-v38.jar;
   ExcelShops-1.3.12.jar -> ExcelShops-1.3.13.jar. (Both swaps and
   all placements below land BEFORE the boot — the sigil listing's
   delivery command exists only in v38, and the elitemobs catalog
   category only in 1.3.13; either one alone leaves a dangling
   half. Never boot between the swaps.)
3. Place configs: staged/ExcelShops-config.yml ->
   plugins/ExcelShops/config.yml; staged/ExcelEMFixes-config.yml
   -> plugins/ExcelEMFixes/config.yml.
4. Place ExcelMenu menus (3 files) -> plugins/ExcelMenu/menus/.
5. Place NPC files (3 files) -> plugins/EliteMobs/npcs/.
6. Boot. Verify in the log:
   - "ExcelEMFixes v38 ready" with 28 modules; bedrock-abilities
     bridge online line; "Bedrock gesture input on: ... sigil on"
   - "ExcelShops" 1.3.13 enabling; "Mobile shop descriptions
     loaded after all plugins enabled" (product count will differ
     from the rig's 57 — live catalog derives more offers; the
     line must be the SUCCESS line, and there must be NO
     "Mobile shop descriptions unavailable" / protection-only
     entry caused by this packet)
   - summon-mount ghast quest-gate census line (primis count
     matches live quest files)
   - SEVERE count 0
7. Post-install self-test (parent-owned, per the standing rule —
   Iris in game herself, screenshots to the Minecraft chat):
   - Shop (Java): /shop -> EliteMobs door -> sigil + both charms
     listed; travel shelf no longer shows the charms.
   - Shop (Bedrock): the EliteMobs category appears on the form
     with the same three listings.
   - Claim: with a class, claim the sigil from the tab (review ->
     /classsigil confirm -> item in inventory); second claim
     refused; guild vendor: talk to the NEW Class Sigil vendor
     (vendor row, x=284.5 — verify the stall spawned at the row's
     west end, facing the row) and claim there after losing the
     first; a classless alt is refused at both venues.
   - Mounts: summon in the overworld -> refusal on chat + action
     bar (screenshot both); summon in em_primis works; ride/fly
     into the overworld -> dismissal message (screenshot) and a
     safe landing; ghast ride-in dismissal with an owned charm
     (the rig could not stage this leg — the purchase gate
     correctly blocked the test bot; close it here).
   - Ghast gate: a player short of the D204 gate is refused from
     the new tab with the quest-progress line.
8. Write the marker: `~/workspace/sigil-distribution-20261129/
   INSTALLED.txt` (window id, backup id, boot lines, self-test
   results).

## Rollback

Restore the backup's two jars + two configs + two ExcelMenu menus
+ two NPC files, delete npcs/guild_vendor_sigil.yml and
menus/spawnshop_elitemobs.yml, reboot. No data migration exists
in this packet (the claim writes no files; ExcelShops' stores are
untouched by a category move — listings are config, and the old
config restores the old shelves exactly).

## Proof summary (detail in BUILD-LOG.md)

- ExcelEMFixes suite 2661/0 (48 new checks: claim gate four cases
  + loss-reclaim + review window; WorldRules overworld cases;
  message selection + throttle). ExcelShops JUnit 461/461 (4 new:
  $0 shelf, drift fail-closed, missing-block fail-closed, money
  boundary). Deployment harness on the final jar vs the staged
  config: 11/11.
- Rig (local copy of the v36 rig, bot-driven): boot clean;
  claim four cases end-to-end PASS; ghast D204 refusal PASS
  ("0 of 104 quests in primis — 52 needed"); overworld refusal
  chat+action bar PASS; em_primis summon PASS; ride-in dismissal
  chat+action bar PASS, rider unharmed.
- Known unproven legs are listed in the BUILD-LOG rig section
  (ghast ride-in dismissal, ExcelShops in-game tap under
  GriefPrevention, Bedrock form rendering) — all three are in
  the self-test checklist above.
