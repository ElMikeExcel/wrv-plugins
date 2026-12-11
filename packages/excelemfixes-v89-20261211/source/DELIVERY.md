# DELIVERY — ExcelEMFixes v87: One Rewards Inbox

Built Dec 10, 2026 from the v86 tree in this folder, against BRIEF.md.
Artifact: `ExcelEMFixes-v87.jar`, 1,532,165 B, SHA-256
`3571cbd6bd37ba5d4304b4e31fd8a1d777a0cb994de55ea943c53de07b14add2`.
The build is deterministic: two consecutive builds gave byte-identical jars.
That hash is from this Windows machine's library set (see "Build + test
environment"), so the canonical Homebase build will hash differently.

## What was built

A new module, `rewards-inbox` (package `excelemfixes.rewardsinbox`), adds one
player command, **`/rewards`**. It opens one screen listing everything saved
for the player. Each entry shows the item, where it came from, and when it
arrived. The player can claim one item, or claim everything after a confirm
step. The screen is one shared `Views` definition, drawn by the pack's
`MenuRenderer` as a Java chest GUI or a Bedrock form, the same way /skillmenu
and /abilities work.

- `/rewardschest`, `/bossrewards` and `/exceldrops claim` open the same inbox.
- Login reminder: 5 seconds after join (configurable), one line, "You have N
  rewards waiting — /rewards", only when N > 0. Nothing is sent when the inbox
  is empty.
- Mid-session heads-up: when chest overflow lands in an online player's boss
  loot pouch, that player gets one line naming the item and /rewards.
- Excel menu count: a PlaceholderAPI expansion `excelrewards` publishes
  `%excelrewards_waiting%`, `%excelrewards_status%` and `%excelrewards_button%`.
  A ready ExcelMenu registry entry is included as an install drop-in.
- Config: a module toggle, plus `login-reminder`, `reminder-delay-seconds`,
  `arrival-notice`, `open-from-old-commands`, and one `providers.<id>.enabled`
  per source. All default to on.

Storage stays exactly where it was. This is a display merge only.

## Files added or changed

**Added: the module (`src/src/excelemfixes/rewardsinbox/`)**
- `RewardProvider.java`: the provider interface (id, available, waiting list,
  count, claim one, claim all). This is the future-proof contract.
- `WaitingReward.java`: one waiting item (provider, id, item name, source
  label, arrival time, icon, whether claiming opens the source's own screen).
- `ClaimOutcome.java`: the result of one claim (claimed / opens source /
  nothing / already claimed / kept / unavailable) plus the plain player line.
- `RewardRegistry.java`: the one registry every surface reads. It counts and
  lists across providers (fail-soft per provider), routes "claim one" to
  exactly one provider once, and calls each provider's "claim all" exactly
  once.
- `RewardProviders.java`: the provider list, one line per source, in the
  ModuleRegistry style.
- `ProviderContext.java`: what a provider is built with (plugin, logger,
  live module lookup, plugins folder).
- `ExcelDropsPouchProvider.java`: the boss loot pouch. It wraps the
  excel-drops module's `claimPendingRow` (one item) and `claimAllPending` (the
  v86 /exceldrops claim body).
- `RewardsChestProvider.java`: ExcelBossTrial's rewards chest. It reads
  team-rewards.dat back (read-only) and hands claims to BossTrial's own chest
  screen.
- `RewardsChestFile.java`: a pure, fail-closed, read-only decoder of
  BossTrial's TRW1 v2 claims file, plus source labels and arrival times.
- `QuestWeaponPickProvider.java`: pending quest weapon picks. Claiming opens
  the existing /rewardchoice pick screen.
- `RewardsChestCommand.java`: a runtime wrap of BossTrial's `/rewardschest`
  executor so the bare command opens the inbox. The original executor is kept
  for the hand-off and restored on disable. No BossTrial file is touched.
- `InboxMenuModel.java`: the shared menu definition (inbox, pages, confirm
  step) and every player-facing line. Pure, so it is unit-tested.
- `LoginReminder.java`: the pure reminder decision (one line only when the
  registry total is > 0).
- `RewardArrivals.java`: the arrival-notice seam. Sources call it; it does
  nothing when the inbox module is off.
- `RewardsInboxExpansion.java`: the PlaceholderAPI expansion `excelrewards`,
  which reads the registry.
- `RewardsInboxModule.java`: the FixModule wiring (command, action handler,
  join reminder, BossTrial wrap install/uninstall, PlaceholderAPI hook, config).

**Added: support files**
- `src/src/excelemfixes/exceldrops/PouchRowClaim.java`: claims one pouch row
  by the same rule the claim path uses (hand the real stack over first, remove
  the row only after). The hand-over is injected so the exactly-once rule can
  be tested on a plain JVM.
- `src/src/excelemfixes/shared/ItemNames.java`: plain item names for player
  text (display name, or "DIAMOND_SWORD" → "Diamond Sword").
- `tests-rewardsinbox/excelemfixes/rewardsinbox/RewardsInboxHarness.java`:
  71-check harness (registry count/list, exactly-once routing per provider,
  login reminder, menu definition, future provider, plain-language scan).
- `tests-rewardsinbox/excelemfixes/rewardsinbox/RewardsInboxWiringTest.java`:
  32-check wiring test, including SHA-256 byte-identity of the untouched v86
  claim-path files.
- `run-tests-rewardsinbox.sh`: the runner, a copy of run-tests-exceldrops.sh
  pointed at the new suites.
- `install/excelmenu-entries/rewards_inbox.yml`: an ExcelMenu registry-entry
  drop-in for the Rewards button with the waiting count. It is an
  install-packet file; ExcelMenu's own files were not edited.
- `DELIVERY.md`: this file.

**Changed**
- `src/src/excelemfixes/exceldrops/ExcelDropsFixModule.java`: four changes.
  1. `/exceldrops claim` opens the inbox. If the inbox is off, or the pouch
     source is switched off, it claims exactly as v86 did.
  2. The v86 claim body was moved verbatim into `claimAllPending()`, with the
     same `deliverPendingFor(player, "claim")` → `claimPouch` order and the
     same messages for the no-inbox path.
  3. Added `claimPendingRow()` and `waitingRows()` for the provider.
  4. The sweep is wrapped: rows are snapshotted before `sweepExpired`, and new
     OVERFLOW rows are announced afterwards.

  `deliverPendingFor`, login drain, `deliverWon` and the GUI paths are
  untouched.
- `src/src/excelemfixes/questclassrewards/QuestClassRewardsModule.java`: keeps
  the choice store in a field and exposes read-only `choiceStore()` /
  `choiceMenu()` accessors for the picks provider. Behavior is unchanged.
- `src/src/excelemfixes/ModuleRegistry.java`: one line, `new
  RewardsInboxModule()`.
- `src/src/excelemfixes/ExcelEMFixes.java`: `VERSION` changed to `"v87"`.
  It had been left at `"v85"` in v86.
- `plugin.yml`, `src/plugin.yml`: `version: v87`, plus a module sentence in
  the description. The two files are kept identical.
- `build.sh`: output `ExcelEMFixes-v87.jar` (header comment and `OUT=`).
- `src/config.yml`: new `modules.rewards-inbox` section, commented in house
  style, all defaults on.
- `README.md`: new "rewards-inbox — Rewards Inbox" section with player Q&A
  and owner questions.

**Byte-identical to v86** (asserted by `RewardsInboxWiringTest`):
`ExcelDropsModule.java` (including `claimPouch`), `ExcelDropsStateStore.java`,
`ExcelDropsDelivery.java`, `ClaimRouter.java`, `ClaimVerification.java`,
`GearSetGrantService.java`, `VaultService.java`, `FarmableGrantService.java`.

## How the registry works

1. `RewardProviders.all(ctx)` lists every provider. It is the inbox's
   ModuleRegistry.
2. On enable and on reload, `RewardsInboxModule` builds one `RewardRegistry`
   from that list. It keeps the providers whose
   `modules.rewards-inbox.providers.<id>.enabled` is on (default on; an
   unlisted id counts as on).
3. Every player surface asks only the registry:
   - inbox screen: `allWaiting`
   - login reminder: `totalWaiting`, via `LoginReminder`
   - menu count: `totalWaiting`, via the PlaceholderAPI expansion
   - claims: `claimOne` / `claimAll`
   - arrival notice: checks the provider is registered before telling the
     player.
4. The registry is fail-soft. A provider that is unavailable (its plugin or
   module is off) or that throws counts 0, lists nothing, and is logged.
   Providers may only list rows tagged with their own id, because that id
   routes the claim back.
5. Claims never bypass a source:
   - The provider runs the source's existing path.
   - Sources whose items must be taken in their own screen return
     `OPENS_SOURCE` with a hand-off. The inbox closes itself and opens that
     screen on the next tick, never inside the click.
   - "Claim everything" opens at most one such screen. Anything left stays in
     the inbox.

### Steps to add a future reward source

1. Create `src/src/excelemfixes/rewardsinbox/<Name>Provider.java` implementing
   `RewardProvider`:
   - `id()`: a stable, config-safe id, e.g. `"mail"`.
   - `isAvailable()`: true while the source's plugin or module answers.
   - `waiting(uuid)`: one `WaitingReward` per waiting item, with `providerId =
     id()`, a plain item name, a plain source label, the arrival time (0 if
     unknown), an icon, and `opensSource`.
   - Optionally override `waitingCount(uuid)` with a cheap count.
   - `claimOne` / `claimAll`: call the source's own existing claim path and
     return a `ClaimOutcome`. Never deliver by a new route. Never add a
     command, box or inventory.
   - A public constructor taking `ProviderContext` (look up modules through
     `ctx.module(id)` at call time). Optionally add a second constructor
     taking a small port interface for tests, as the three launch providers
     do.
2. Add one line to `RewardProviders.all`: `new <Name>Provider(ctx)`.
3. Done. The provider now appears in /rewards, the login reminder, the
   claim-everything pass and `%excelrewards_waiting%`, with toggle
   `providers.<id>.enabled` (on by default, so no config edit is needed).
   Optionally list it in config.yml for visibility.
4. Optional: if the source can tell when something new lands, call
   `RewardArrivals.announce(<id>, playerUuid, itemName)` for a mid-session
   heads-up.

The harness proves step 3 with an extra provider defined only in the test
(`future-provider-*` checks): adding it to a registry is enough for it to show
in the count, list, reminder, menu count, inbox view and claim routing.

## Build + test results

### Build + test environment (please read)

The scripts hard-code Linux paths (`~/workspace/.jdk25`,
`/home/hatch/workspace/...`), which do not exist on this Windows machine. I
did not edit the scripts. Instead, a scratch runner outside the tree
(`C:\Users\MikeExcel\muse-tools\v87-localrun\localize.sh`) copies each script
and swaps only those paths:

- JDK: Temurin 25.0.5. A small shim converts `:` classpaths to Windows form
  and passes javac arguments through an @argfile.
- LIBS/RT: jars from this machine's Paper server
  (`muse-tools/vanilla-control/libraries`).

The libraries are not the canonical set:

| Expected (canonical) | Used here |
|---|---|
| Paper API 1.21.x build-libs `paper-api.jar` | paper-api 26.3.build.256 |
| adventure 4.20.0 | adventure 5.2.0 (copied under the 4.20.0 file names) |
| examination-api / examination-string 1.3.0 (not in Adventure 5) | adventure-text-serializer-commons and adventure-text-logger-slf4j |
| gson 2.11.0 | gson 2.14.0 |
| guava 33.3.1 | guava 33.6.0 |
| option 1.0.0 | option 1.1.0 |
| joml 1.10.8 | joml 1.10.9 |
| fastutil 8.5.19 | fastutil 8.5.18 |
| brigadier 1.3.10 | brigadier 1.3.11 |
| slf4j 2.0.18 | slf4j 2.0.17 |
| netty 4.2.15 | netty 4.2.16 |
| snakeyaml 2.6 (eliteladder) | snakeyaml 2.2 |
| jetbrains annotations | none (no source uses them) |

Every javac/java step is otherwise the script's own. The canonical build on
Homebase should be re-run with the real library set before install.

I ran the untouched v86 tree first through the same runner as a baseline,
then v87.

**Build:** `build.sh` succeeded for both v86 (baseline) and v87. There were
deprecation/unchecked notes only, the same set before and after.

### Suite results

| Suite | v86 baseline (this machine) | v87 |
|---|---|---|
| **run-tests-rewardsinbox.sh** (new) | — | **RewardsInboxHarness 71/71, RewardsInboxWiringTest 32/32 — PASS** |
| run-tests-exceldrops.sh | ExcelDropsHarness 47/47, ExcelDropsWiringTest 42/42 | **same — PASS** |
| run-tests-eliteladder.sh | 278 passed, 0 failed | **same — PASS** |
| run-tests.sh, TestMain | 2703 passed, 9 failed | 2703 passed, 9 failed (same 9) |
| run-tests.sh, GearSetsTest | 20/0 | **20/0** |
| run-tests.sh, GearSetGrantTest | 79/0 | **79/0** |
| run-tests.sh, GearSetAutoRegisterTest | 52/0 | **52/0** |
| run-tests.sh, FarmableSetsTest | 69/0 | **69/0** |
| run-tests.sh, VaultFormPathTest | 9/0 | **9/0** |
| run-tests.sh, VaultChestConfirmTest | 31/0 | **31/0** |
| run-tests.sh, bedrock-abilities BridgeTestMain (Run A / Run B) | 71/0, 71/0 | **same** |
| run-tests.sh, BridgeStatusTestMain (Run A / Run B) | 24 checks, 1 failure (each) | same |
| run-tests.sh, BridgeEmMappingTestMain | 26/0 | **same** |
| run-tests-guildgate.sh | 10 of 12 classes pass; RecoveryAdapterTest and RecoveryEngineTest fail with AssertionError | identical |
| run-tests-shareddungeonloot.sh | CoreTestMain 39/39; PluginYmlTestMain 1/2; then stops | identical |
| run-tests-expansions.sh | Watcher 57/0, Release 41/0, MirrorProof 7/0, Ladder 23/0, AutoRelease 15/0; FixedBandAutoReleaseTest 20/8; then stops | identical |
| run-tests-rewardguard.sh | cannot run | cannot run (same) |
| run-tests-sealalerts.sh | cannot compile | cannot compile (same) |
| run-tests-seallog.sh | cannot compile | cannot compile (same) |

The `run-tests.sh` script stops at TestMain's failures under `set -e`. I ran
it a second time with my runner's no-stop mode so the six gear-set suites and
the bedrock-abilities runs after TestMain actually execute. The gear-set +
Vault regression is 260/260 on v87.

I compared the failing-line sets for every suite between v86 and v87 after
normalising the version string. They are identical, and the PASS-line counts
are identical in every pre-existing suite (e.g. run-tests.sh 2917 = 2917).
Nothing that passed on v86 fails on v87.

### Failures that exist on v86 too (none caused by this build)

- **TestMain, 8 FileNotFound failures:** each is
  `java.io.FileNotFoundException: deploy\<file>.yml (The system cannot find
  the path specified)`, for quest-destinations.yml, drops-index.yml,
  tracker-catalog.yml (×3) and clarity-menus.yml. The tests read a `deploy/`
  folder that is not in this tree.
- **Stale version pins:**
  - TestMain / TimedEventGuideTest: `FAIL plugin.yml: version v79`
  - BridgeStatusTestMain: `FAIL plugin.yml version v79 (pack)`
  - shared-dungeon-loot PluginYmlTestMain: expects `v85`. It fails with
    `FAIL plugin.yml missing required fields: {...version=v87...}`. On v86 the
    same failure showed `version=v86`. Because the script runs under `set -e`,
    its "Run B: seam bind" step never runs (on v86 either).

  I did not change these pins; see "Deliberately not done".
- **guild-gate:**
  - `RecoveryAdapterTest`:
    `java.lang.AssertionError: real adapter raid recovery`
  - `RecoveryEngineTest`: `java.lang.AssertionError: confirm grant`
- **expansions:** `FixedBandAutoReleaseTest` 20 pass / 8 fail (M-29/M-24
  auto-release cases). The script then stops, so ReconcileTest and
  MigrationTest never ran here. The suite needs files this machine lacks:
  - `$HOME/workspace/spell-audit/.../sqlite-jdbc-3.49.1.0.jar`
  - `$HOME/workspace/g4-pull-bm326/em_player_data.db`
  - `$HOME/workspace/excelexpansions-fixedband-20261203/live-pull`
- **Suites that cannot run in this environment** (exact errors):
  - `run-tests-rewardguard.sh`: `Provider jar missing:
    /home/hatch/workspace/excelguildgate-0.3.3/build/ExcelGuildGate-0.3.3.jar`.
    ExcelGuildGate 0.3.3 and ExcelBossTrial 0.2.4 jars are not on this
    machine.
  - `run-tests-sealalerts.sh`: `tests-sealalerts\ResponseDiagnosticsTest.java:3:
    error: package org.junit.jupiter.api does not exist` (128 errors). The
    JUnit console standalone 1.11.4 jar is not on this machine.
  - `run-tests-seallog.sh`: same missing-JUnit cause, 14 compile errors
    (`cannot find symbol ... assertEquals`).

### What the new tests cover (brief's minimum, plus more)

- **Registry count/list across providers:**
  - The real pouch store, a real BossTrial-format claims file, and the real
    PendingChoiceStore together give 5 waiting items across 3 providers for
    one player.
  - Counts are per player.
  - BossTrial's own waiting definition: OWED with ≥1 unit. DELIVERED, REVIEW
    and component-credit claims are excluded.
  - Oldest first; source labels and arrival times are carried.
  - Disabled and unavailable providers count 0; a throwing provider is
    fail-soft.
  - A provider can't list another provider's rows.
  - The claims file is fail-closed on a corrupt checksum, a short file or no
    file.
  - The pouch count never deserializes items.
- **Claim routing, exactly once per provider:**
  - claimOne reaches only the owning provider, once; unknown or disabled
    providers are refused.
  - claimAll calls each provider with items exactly once and skips empty
    ones.
  - Pouch, against the real store:
    - a failed hand-over keeps the row;
    - a success hands over once, removes the row, persists the change and
      audits `via=inbox`;
    - a second claim of the same row gets ALREADY_CLAIMED with no second
      hand-over;
    - one player can't claim another player's row;
    - claimAll routes to the v86 path once.
  - Rewards chest:
    - a hand-off opens BossTrial's screen exactly once;
    - the claims file bytes are unchanged (never written);
    - DELIVERED and other players' claims are refused;
    - BossTrial marking a claim DELIVERED is seen on read-back.
  - Weapon picks: the hand-off opens the picker exactly once; unknown keys are
    refused.
- **Login reminder fires only when non-empty:**
  - no line when empty, or for a player with nothing waiting;
  - exactly one line when items wait, counted across all providers;
  - off-switch honoured;
  - singular and plural text.
- **Shared menu definition:**
  - one button per reward, with source and time in the button name (needed
    for Bedrock);
  - Claim everything and Close nav buttons;
  - form intro text;
  - claim ids containing `:` round-trip;
  - empty state; 45-per-page paging; confirm step with Back;
  - time wording.
- **Plain-language scan:** every player string is checked against
  internal-term patterns (plugin names, file names, "provider", "registry",
  "module", "ledger", "payload", "null", …).
- **Mutation check:** I broke the pouch row removal, the reminder's empty
  guard and the registry sum one at a time. 19 checks failed, and I restored
  the files (hashes verified).

## Deliberately not done, and why

- **Other surfaces that live in other plugins or other repos.** The brief's
  same-pass list includes ExcelGuide, ExcelWhatsNew (website and in-game
  changelog), and ExcelMenu/ExcelBedrockMenu menu checks. Rule 5 forbids
  editing other plugins' files, and those sources are not in this tree.
  - Instead, the waiting count is published through PlaceholderAPI, and a
    ready ExcelMenu entry is in `install/excelmenu-entries/rewards_inbox.yml`.
  - The existing ExcelMenu "My Boss Rewards" button runs `[player]
    bossrewards`, which now lands in the inbox without any menu edit (the
    executor wrap covers commands run on a player's behalf).
  - ExcelMenu 3.0's own plugin.yml says ExcelBedrockMenu is no longer used;
    ExcelMenu renders both platforms from one entry.
  - Guide and What's New copy still need writing, by whoever owns those
    surfaces.
  - I did not prove on a server that ExcelMenu expands placeholders inside an
    entry's *label*. Its jar does call `PlaceholderAPI.setPlaceholders` from
    its registry menus. The mirror test should confirm the count shows.
- **The ship path:** mirror test, install packet, install at a verified-empty
  moment, and the Iris live self-test with screenshots. These need the
  servers and are not possible from this build folder. The self-test the
  brief lists (inbox opens on both platforms, a staged pouch item and a
  staged chest grant both show, claim, login line) remains to be done.
- **No edits to the delivery paths' existing messages.**
  `ExcelDropsDelivery.giveToPlayer` still prints "ExcelDrops: you received
  DIAMOND_SWORD x1." when a pouch item is handed over, so a player claiming
  from the inbox sees that line next to the inbox's plain "You got Diamond
  Sword." It is inside the proven no-loss delivery path the brief says not to
  rework. Recommend a follow-up to make that line plain. The same applies to
  the `/exceldrops claim` messages when the inbox is switched off: they are
  v86 behavior and stay as they were.
- **Stale version pins in older tests were left alone.** These are `v79` in
  TimedEventGuideTest and BridgeStatusTestMain, and `v85` in
  shared-dungeon-loot's PluginYmlTestMain. They already failed on v86; they
  are assertions in other modules' suites, not declarations of the current
  version. Updating them to v87 would turn those suites green, and is a
  one-line change each if you want it.
- **`version` in historical comments** ("v86: automatic coverage…") and the
  `deploy-config-v29.yml` file name were not changed. They record history,
  not the current version.
- **No /rewards admin or status subcommand.** The brief asks for /rewards to
  open the inbox only. Registry sources are logged at enable and reload.
- **No pager beyond 45 items per page.** There is Previous/Next paging; no
  search or filter.
- **Bedrock form for BossTrial's own chest:** claiming a rewards chest item
  opens BossTrial's existing chest screen. Bedrock players get it through
  Geyser as before. The inbox itself is full Java/Bedrock parity; BossTrial's
  screen is BossTrial's and was not changed.

## Where the brief was unclear, and what I chose

1. **"Claims route through the existing verified grantclaim path" for the
   rewards chest.** The grantclaim/ClaimRouter route is how items get INTO
   the rewards chest. It cannot take anything out. Only BossTrial can hand a
   claim over and mark it DELIVERED exactly once: it is the file's single
   writer, it holds the lock, and it has no public claim API. So the
   provider:
   - reads team-rewards.dat back the same way ClaimRouter verifies;
   - refuses a claim that is no longer waiting;
   - otherwise opens BossTrial's own rewards chest screen, where the player
     takes the item.

   ClaimRouter is neither called nor changed (it is byte-identical to v86).
   The catch: "claim one" for a chest item opens the chest; it does not drop
   the item straight into the bag.
2. **Quest weapon pending choices.** The brief lists them as rewards chest
   contents, and every in-game notice says they are "saved in /rewardschest".
   But they live in quest-class-rewards' own store, not in team-rewards.dat.
   So that redirecting /rewardschest to the inbox doesn't hide them, I added a
   third provider (`quest-weapon-picks`, label "Rewards chest — quest weapon
   pick"). Claiming opens the existing pick screen, which always starts from
   the oldest pick, as before. It can be switched off on its own.
3. **The label "Rewards chest — Vault pick".** Vault picks, gear-set grants
   and farmable grants all arrive through BossTrial's console grant (plan
   `console-grant-v1`), so the claims file cannot tell them apart. Telling
   them apart would mean adding side records to the gear-set grant callers,
   which are off-limits. So they share one honest label, "Rewards chest — gear
   set piece or Vault pick". Fight rewards are "Rewards chest — boss reward"
   and retro grants are "Rewards chest — returned item".
4. **"When it arrived" for rewards chest items.** BossTrial records a time
   only in console-grant encounter ids (`console-grant:yyyyMMdd-HHmmss-n`, in
   server local time). Boss-fight claims carry none and show "a while ago".
5. **/rewardschest opening the inbox without editing BossTrial.** I wrapped
   the command's executor at runtime rather than listening to chat commands,
   so menu buttons that run the command for a player are covered too.
   - Bare command from a player: opens the inbox.
   - Arguments or console: passed to BossTrial unchanged.
   - The original executor is restored when the module (or
     `open-from-old-commands`) is off.
   - The wrap is installed on the first tick and again whenever BossTrial
     re-enables, because BossTrial loads after this pack.
6. **"Excel menu button for Rewards".** The Excel menu is a separate plugin.
   I delivered the count (PlaceholderAPI) and a drop-in entry rather than
   editing ExcelMenu. The existing "My Boss Rewards" button already lands in
   the inbox. Keeping both buttons or retiring `boss_rewards` is the
   installer's call; I would retire it to avoid two doors to one room.
7. **Reminder delay.** Default 5 s (configurable 0–60). BossTrial's own
   auto-present opens at 3 s, and the pouch's own login hand-over runs at
   join, so the count the reminder reports is what is still waiting after
   both.
8. **Mid-session heads-up scope.** The brief says "when an ExcelDrops
   overflow item lands", so it fires for new OVERFLOW rows only: one line per
   item, to the holder if online. Offline-winner rows go to offline players
   by definition. Shutdown rows are created while the server stops.
9. **Pouch rows saved before real items were stored.** These are pre-leg-7
   rows with no stored stack. "Claim one" on such a row runs the whole v86
   claim path, the only path that ever cleared them.
10. **"Claim everything" when more than one source needs its own screen.**
    Items that can be handed over directly are delivered first. Then the first
    source screen (rewards chest, or weapon picks) opens. Anything else stays
    in the inbox with a line saying so; only one screen can be open at a time.
11. **"Version 87 everywhere the current version is declared".** I changed:
    - both plugin.yml files;
    - the `ExcelEMFixes.VERSION` constant (still `v85` in the v86 tree);
    - the build output name and header in build.sh.

    The PlaceholderAPI expansion reports `ExcelEMFixes.VERSION`.

Side note found while testing: Paper's YAML parser already cuts plugin.yml's
long `description` at the unquoted ` #241` near its start. This was true on
v86 too, so the description text is documentation only. It does not affect
loading, and I did not change it.
