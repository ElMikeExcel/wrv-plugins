# GEAR SETS — GRANT SERVICE RECORD (§6.3, completion of v1)

Wink Reyes Valley · Dec 1, 2026 · Worker lane for Board Supervisor run 1288
(D228 drop-1796107948516; item P-GEAR-SETS-20261130)
Completes the half of v1 that BUILD-RECORD.md left owed. No install,
no MANIFEST filing, no sends/posts — the Supervisor files.

## What was built (in emfixes-v40-gearsets/, on the v40 tree)

New package `src/src/excelemfixes/gearsets/grant/`:

- `GearSetGrantDef.java` — one quest line mapped to one set, as data:
  trigger quest files, completion mode (ALL / ANY), the 4 EliteMobs
  item filenames (HEAD/CHEST/LEGS/FEET, parallel to the set's piece
  names), grant switch, sweep eligibility. Completion permission =
  `elitequest.<questfile>` (the packs' own questLockoutPermission).
- `GearSetGrantDefaults.java` — 3 lines, sweep order Primis first:
  pontis-mille (grant ON, sweep-eligible, ALL of primis_main_quest_.yml
  + _10 + _11 + _12 — the quests that pay the chest/helmet/boots/
  leggings at chance 1.0), kingdom-miners (grant ON, ANY of the chain's
  terminal branch quests 7a/7b/7c), tricksters (grant OFF, mirroring
  the disabled set; mapping verified and ready).
- `GrantPolicy.java` — pure decisions: line completion from held
  lockout permissions; missing pieces = not provably owned (inventory +
  armour + ender chest display names, markup-stripped) and not already
  ledger-granted; the route command builder.
- `GrantLedger.java` — persisted exactly-once ledger
  (`gear-set-grants.yml` in the plugin data folder), BackpayLedger
  pattern: write-through save after EVERY routed piece, atomic
  tmp+rename, corrupt file throws on load and the service refuses to
  grant rather than risk a double grant.
- `GearSetGrantService.java` — Bukkit half. Triggers: QuestCompleteEvent
  on a trigger quest → completion re-check 10 ticks later (EliteMobs
  settles its markers first); retroactive sweep on join (60 ticks,
  Primis first) and via `/gearsets sweep [player]`; `/gearsets status`
  for players/console. Routing is ONLY the standing item route —
  console dispatch of ExcelBossTrial's claims form
  `bosstrial grantclaim {player} emloot {file} 1` (the 0.5.8 emloot
  form proven Nov 24, 2026 on the Alanus' Dagger credit: builds the
  genuine EM item, stores it in the player's /bossrewards chest,
  offline-safe, auto-presented at join). The service never adds an
  item to an inventory. A piece is ledgered only when the dispatch
  returns success; a failed route retries on the next sweep. On a
  grant the player gets a chat line + title naming /bossrewards
  (BossTrial adds its own presentation at claim time).
- `GearSetQuestListener.java` — the only grant class touching
  EliteMobs types; registered only when EliteMobs is present.

Wiring: `GearSetsModule` starts the service on enable (config
`modules.gear-sets.grant`: enabled / sweep-on-join / notify-player /
bossrewards-command-template — block added to src/config.yml),
registers the completion listener + the `gearsets` command, and runs
the join sweep. Module javadoc updated (the "NOT YET IN THIS BUILD"
note is gone).

## Piece-name verification (§6.3 task 3) — from the pack files

Source: extracted packs in ~/workspace/gearsets-scratch-20261130/
(the same extraction the Nov 30 inventory was parsed from).

- Kingdom Miner's — VERIFIED, names unchanged. All 4 exist with the
  coded slots by material: Claim-Jumper's Lampguard
  (GK_loot_C_dps_helmets.yml, DIAMOND_HELMET), Vein-Chaser's Vest
  (GK_loot_C_dps_chestplates.yml, DIAMOND_CHESTPLATE), Tunnel Dispute
  Trousers (GK_loot_C_dps_leggings.yml, DIAMOND_LEGGINGS), Deep-Shift
  Boots (GK_loot_C_tank_boots.yml, DIAMOND_BOOTS). Note: the set mixes
  the dps family (3 pieces) with the tank boots — that is BRIEF
  §3.1's own designation, kept. The names carry <gradient:…> markup
  in the files; GrantPolicy strips markup for ownership matching, and
  GearSetMath matching keys on the plain display name in game.
  CAVEAT: these are CLASS_LOOT templates; whether BossTrial's
  grantclaim emloot form constructs a class-loot template the way it
  constructs a unique item is NOT proven (see follow-on drop 2).
- Trickster's — VERIFIED, names FIXED. The shipped registry held only
  fragments ("Trickster's", "Prankster's", "Mischief's", "Loki's")
  that could never match. Actual main-quest item files:
  Trickster's Hood (em_yggdrasil_main_quest_helmet.yml, DIAMOND_HELMET,
  Prot 5), Prankster's Garb (…_chestplate.yml, DIAMOND_CHESTPLATE),
  Mischief's Trousers (…_leggings.yml, DIAMOND_LEGGINGS), Loki's Steps
  (…_boots.yml, DIAMOND_BOOTS) — paid by Yggdrasil main quests 1–4 at
  chance 1.0. Defaults + config updated to the full names. The set
  STAYS DISABLED (config + defaults): verification is now on record,
  and enabling is a release-pass decision shipped with its surfaces
  (follow-on drop 3).

## Incidental fix (recorded, in scope of "full regression pass")

plugin.yml still read `version: v39` in a v40 jar, and two test
expectations disagreed with each other (v37 vs v39). plugin.yml now
reads v40; BridgeStatusTestMain + TimedEventGuideTest expectations
updated to v40. The core's enable banner still prints "v39 ready"
(hardcoded string in ExcelEMFixes core, pre-existing, cosmetic —
not touched).

## Structured results

- Build: `bash build.sh` → SUCCESS. ExcelEMFixes-v40.jar,
  847,573 bytes, SHA-256
  4d74e36a53bdebf730c1f8dd7f458ddba21fba86541c925c7844f32213d0ca8b
  (supersedes the bonus-engine-only jar 829,928 B / e6ce7528… in
  PR #339 — the records follow-on must push this updated jar).
  Jar verified to contain all 8 grant classes + the config grant
  block + plugin.yml version v40.
- Full regression: `bash run-tests.sh` → exit 0.
  Main bundle TOTAL: 2723 passed, 0 failed. GearSetsTest: 19 passed,
  0 failed (was 18; +1 Trickster verified-names check).
  GearSetGrantTest (NEW): 21 passed, 0 failed — line registry shape,
  Primis-first sweep order, ALL/ANY completion, trigger recognition,
  missing-piece computation (owned skip, ledger idempotence, markup
  stripping), route-command shape, ledger round-trip + corrupt-file
  refusal. Bedrock suites: 71/24/71/26/24 checks, 0 failures.
  run-tests.sh now compiles the gearsets pure sources and runs both
  gear-set suites (they were not wired into the bundle before).
  Honest note: one intermediate run showed a single unrelated
  SkillNudge tie-break failure ("armor named first on the tie",
  expected ARMOR actual WANDS) that passed in the runs before and
  after it with no related code change — recorded as a one-run
  flake in a pre-existing suite, not hidden.
  Evidence: run-tests-final.log (this folder).
- Mirror load proof: local Paper mirror (copy of the
  excelrewardguard test-server rig, EM 10.9.8, port 25611, in /tmp —
  the Homebase mirror was not needed for a load proof):
  Boot 1 (mirror-boot1.log): `Done (44.082s)!`, SEVERE count 0,
  `[ExcelEMFixes] Gear Sets grant service ready - ledger holds 0 granted pieces.`,
  `[ExcelEMFixes] Gear Sets ready - 8 quest-line sets active (bonus at 4 of 4 worn).`,
  `module enabled: Gear Sets (gear-sets)`.
  Boot 2 (mirror-boot2.log): `Done (38.905s)!`; console
  `gearsets status` → `Gear Sets grant ledger: 0 piece(s) granted total.`;
  `gearsets sweep` with no player → usage line. Command surface live.
  NOT proven on this mirror: an actual grant dispatch (the rig has
  no ExcelBossTrial plugin and no player with Primis completions) —
  that is follow-on drop 2, a BossTrial-equipped rig proof, owed
  before install.

## What remains (follow-on drops written, D228)

1. Records: push the updated v40 tree (grant service; new jar hash
   above) into the existing OPEN DRAFT PR #339 in wrv-plugins —
   update it, do not open a second PR.
2. Rig proof of a real grant dispatch on a BossTrial-equipped rig:
   a staged Primis completion → 4 pieces in /bossrewards via
   grantclaim emloot, ledger write-through, re-sweep grants 0;
   plus the Kingdom class-loot construction question.
3. Trickster's enable decision + surfaces (names verified; set and
   grant both ready to flip together with its release surfaces).
