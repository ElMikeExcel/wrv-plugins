# ExcelBossTrial 0.2.10 — local source-publication candidate

**Local-only candidate; separate public-source approval is required.** No license supplied in the recovered source; none added here. This is the user’s custom plugin in the existing PR #98 source lineage. Preserve descriptor author **Argus** and original attribution. Existing public visibility does not itself grant recipients an open-source license. A new license grant would be a separate owner decision; its absence alone is not treated as a blocker to preparing this custom-source record. Third-party dependency binaries/source are not redistributed.

Complete production Java source and packaged defaults are preserved from the marker-fix candidate; existing tests plus team-reward tests, world-resolution tests and the real-Bukkit marker proxy regression are included. No JARs or dependencies are distributed. Marker protection inspects physical double-chest sides directly rather than recursively reopening combined inventories. Gameplay choices are unchanged. Marker world allowlists stay empty; these are build defaults, never replacement live configuration.

## Join-armed returns (0.5.9)

`/bosstrial armreturn <player> emloot <loot-file>` arms a return for a player; `/bosstrial disarmreturn <player> [loot-file]` takes an arm back; `/bosstrial listreturns` shows what is waiting. Arming stores data only — a row in `armed-returns.dat` (player, loot file, who armed it, when; SHA-256-checksummed like the claims ledger) — so it can be done while the player is offline, and the loot file is validated against EliteMobs' registry at arm time so a bad arm can never be stored. The moment that player next joins, BossTrial's own join listener builds the item with the player present through the same EliteMobs construction `grantclaim` uses, files it into the player's `/bossrewards` claims, removes the arm, and tells the player in chat and with an on-screen title naming the item. A failed build keeps the arm for the next join and logs an `ARMED-RETURN FAILED` line; before granting, the listener checks the claims ledger for an unclaimed console-grant claim of the same item, so a crash between grant and disarm can never produce a second grant.

WHY THIS EXISTS (Mike, Nov 24, 2026): a return must be credited while the player is online, because EliteMobs applies its Soulbind only when the recipient stands in front of the construction — an offline credit is a genuine but unbound item. The first return after that rule (Jester's Alanus' Dagger) was therefore going to be fired by an outside fleet watcher polling the player list every two minutes to spot the login. Mike's ruling: Paper already broadcasts every player join to every plugin, so a job that can be done by a plugin listening to the server's own events belongs IN the plugin — returns are armed ahead of time and land the moment the player logs in, with no polling, no watchers and no tokens spent watching a screen.

## Build and verification

Run `bash build-test.sh` with JDK 25, target `--release 21`, and `DEPENDENCY_CLASSPATH` containing the dependencies listed in DEPENDENCIES.sha256. The script compiles all production source rather than preserving baseline binary classes. It then compiles and runs every main-method harness. It writes ephemeral local build output only; no installation action is performed. Supply trusted dependency artifacts yourself; hashes identify the tested inputs, not permission to redistribute them.

This is a source record, not a byte-identical installed-JAR claim. Excel signature comments were prefixed on the same Java source line, and design-note comments in default configuration were generalized; the complete original-to-candidate changes are recorded in SANITIZATION.diff. No tested synthetic fixture was replaced. Compiler/debug metadata and different packaging can change output bytes. Existing installed/recovery artifacts remain private and untouched.

Prior isolated Paper startup and actual server installation are historical evidence and were not rerun for this public-copy preparation. Real-player reward acceptance remains separate. Preserve all reward ledgers and consumed signature scopes during any separately authorized rollback; never replay payouts automatically.

## ExcelBossTrial 0.5.11 — grantclaim fmm form (Q&A)

- **What is it?** A new admin form: `bosstrial grantclaim <player> fmm <fmm-item-id> [count]` credits a genuine FreeMinecraftModels (FMM) custom item into a player's rewards chest (/rewardschest), built by FMM's own item construction — the same calls `/fmm giveitem` makes.
- **How do I use it?** From console/RCON or as an admin: `bosstrial grantclaim SomePlayer fmm fmm_christmas_free_hot_cocoa 1`. The player can be offline; the item waits in their claims.
- **Requirements / costs?** FreeMinecraftModels must be installed and enabled (it already is). No cost to players; admin/console only, like every grantclaim form.
- **What happens to the player's items?** Nothing is removed. One new claim batch is added to the player's rewards chest containing the genuine FMM item (authored name, enchantments, scripted power).
- **What if the item id is wrong?** The grant is refused (UNKNOWN_ITEM) and nothing is stored — same for FMM being unavailable or a failed build.
- **How do I turn it off?** The existing `commands.grantclaim-enabled: false` config key disables all grantclaim forms, this one included.
- **What stays unchanged?** Every other grantclaim form (material, signature, emloot), the claims store format, and all fight/reward behaviour are exactly as 0.5.10 shipped them.

## ExcelBossTrial v12 companion build — GuildGate re-point (Q&A)

- **What changed?** Only where BossTrial reads guild seals. The guild-seal credit hook now reads seals from the guild-gate module inside ExcelEMFixes (the standalone route is still tried first); the retired standalone ExcelGuildGate plugin is no longer needed. A deferred re-probe (every 5 seconds, up to 10 minutes) covers the enable-order race found in mirror proof.
- **How do I use it?** Nothing to do — boss trials run as before, and seal credit lands only on GuildGate approval, exactly as before.
- **Requirements / costs?** ExcelEMFixes with its guild-gate module enabled. No cost to players.
- **What happens to the player's items?** Nothing changes: rewards, claims and ledgers are untouched; no config or data files changed.
- **How do I turn it off?** Disable the guild-gate module in ExcelEMFixes and BossTrial falls back to the standalone route; there is no separate switch for the companion route.
- **What stays unchanged?** Every fight, reward, command and permission works exactly as the previous v12 build.
