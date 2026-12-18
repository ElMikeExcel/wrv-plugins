# BUILD RECORD — P-FARMABLE-SETS-BUILD-20261203 (farmable gear sets, the Vault, /rewardschest rename)

- **Lane:** worker lane under Board Supervisor run 1420 (Dec 3, 2026, ~2:38 AM CT dispatch).
- **Claim handle:** drop-1796285859319.json, CLAIMED by followon-relay, run event-hook:0e4efd04-8faa-4bad-8213-5a2ce625eb90 (verified at lane start via dispatch_claim.py check; this lane worked under that relay claim and never claimed the item itself).
- **Approval:** Mike, Dec 3, 2026, ~2:17 AM CT ("Build it"), on the spec at ~/workspace/farmable-sets-spec-20261203/SPEC.md (sha256 8f843fad4491a508…) + DECISIONS.md (six decisions).
- **Finish line:** FILED — two install packets + MANIFEST stubs (below). No installs performed by this lane (failsafe owns installs). No sends, no posts, no purchases. MagmaGuy pack files untouched (read-only census).

## Deliverables

| Artifact | Bytes | SHA-256 |
|---|---|---|
| ExcelEMFixes-v50.jar | 965,734 | 0ee4937848e775fc1998f44777a8a45ecfeaabe69aa9add13d0b909090efcc1d |
| ExcelBossTrial-0.5.10.jar | 502,767 | 98485b39338345fa11a27c6c61b8b51a72abb8b93a5780a8bc41e6dae9875a12 |
| Packet config (live + v50 gear-sets section) | 134,710 | 63f6bd9da3ba169a07d1b88fd4daae31272729723fb4eba82829190c7ea0698b1 |

Both jars deterministic (two consecutive builds byte-identical). BossTrial build stamp EXC-BOSSTRIAL-0.5.10-WRV-20261203-01-rn510, minted fresh.

## Filed

- MANIFEST `## PENDING-20261203-EMFIXES-V50` (line 945) → packet ~/workspace/wrv-install-queue/packets/2026-12-03-emfixes-v50-farmable-sets/ (INSTALL-PACKET.md P3 lint: bytes 5,453 / max line 721 / non-ASCII lines 7; RECEIPTS.md with same-day live pulls).
- MANIFEST `## PENDING-20261203-BOSSTRIAL-0510` (line 957) → packet ~/workspace/wrv-install-queue/packets/2026-12-03-bosstrial-0510-rewardschest/ (P3 lint: bytes 2,540 / max line 560 / non-ASCII lines 5; RECEIPTS.md).
- The file-and-fire hook owns triggering from here.

## Scope built (ExcelEMFixes v50, gear-sets module + two new packages)

1. **21 farmable set definitions** (generated FarmableGearSetDefaults from the program-verified census — FARMABLE-CENSUS.md + farmable-census.json in this folder: 19 census entries, 188 item files, every filename verified present in its pack, every display name re-read from raw YAML with 0 mismatches). All farmable-flagged, bound to their packs, INACTIVE until release at the ladder gates (Sewers 40, Invasion 45, Steamworks 50, Knight's Castle 55, Hallosseum 60, Bone Monastery 65, Dark Cathedral 70, Beasts Sanctuary 75, Under Grove 85, Frost Palace 95, Dark Spire 100, Pirate Ship 105, Airship 110, Craftenmine's Lab 115, Vampire Manor 120; no 80/90 sets exist — Ruins is a quest pack and Colosseum is excluded by design). Bonuses: damage/survival types only, every value at or under the 5 percent cap.
2. **Unwired-slot grants** (gearsets/farmable): when a player owns every wired piece of a farmable set, each never-dropping piece routes through the verified rewards-chest claims path, exactly once per player+set+piece. Partitions — Bone Monastery Gift and Wrath: grant helmet+boots; Frost Palace Frost: grant helmet+chestplate, Blizzard: grant helmet; Lab tank and DPS: grant helmet+leggings+boots; Steamworks: grant helmet (census correction, below). Config gear-sets.farmable-grants (enabled, retired: []).
3. **The Vault** (gearsets/vault): per-player per-boss kill ledger (EliteMobDeathEvent, killing player only, persisted TSV, never expires). /vault opens a Java chest GUI or a Bedrock Cumulus form (floodgate detection mirrors the abilities module; reflection-isolated so no hard floodgate dependency). Wednesday/Sunday gate in America/Chicago. A pick costs 30 banked kills of that boss and spends ONLY after the piece's delivery is verified in the BossTrial claims file (count read-back + poll, the Dec 1 exactly-once pattern, shared ClaimRouter in gearsets/grant). Also /gearsets vaultstatus and a Vault button spec for the Excel menu (surfaces/).
4. **Rename, ExcelEMFixes side:** all player-facing strings say /rewardschest. The internal config key bossrewards-command-template deliberately keeps its name (live-config compatibility) — flagged here so nobody "fixes" it later.
5. **ExcelBossTrial 0.5.10** (the command's owner): plugin.yml command renamed to rewardschest with aliases: [bossrewards]; executor registration follows; 17 source strings + config line updated. No behaviour change.

## Spike verdict — PASS (desk + mirror)

- Desk (SPIKE-DESK.md in this folder): EliteMobs' ClassLootItemConstructor stamps every class-loot item with PDC elitemobs:custom_item_id = the template filename; EM ships the read-back (com.magmaguy.elitemobs.items.ItemTagger.getCustomItemId, verified present in the EliteMobs jar). Name-only matching is unreliable (quality colorizer rewraps names), so PDC is the identity.
- Mirror (live proof, below): `gearsets spiketest` stamped a stack through EliteMobs' OWN ItemTagger and read it back — em-tagger read-back 'cl_hallosseum_dullahan_tank_helmets_3d7979d5.yml' match=true; module PDC read identical match=true; slot-match hallosseum-dullahan-tank HEAD=true; **SPIKE-TEST VERDICT: PASS**. Hallosseum and Beasts Sanctuary therefore register (they did — INACTIVE, pending release).

## Tests

- ExcelEMFixes full suite (run-tests.sh): GREEN, exit 0, on the shipped source — run-tests-v50.log (TestMain 2863/2863) and run-tests-v50b.log (after the VERSION-constant bump; exit 0). New FarmableSetsTest: **57/57** (census integrity, bonus cap, ladder bindings, tag stripping incl. Frost Palace prefix tags, template matching, Vault policy incl. Wed/Sun gate and spend-after-delivery, unwired partitions, merged registry of 30 sets).
- ExcelBossTrial house suite (build-test.sh inside package.sh): GREEN, exit 0, 0 FAIL lines (build-bosstrial-0510/build1.log), including the updated PluginYmlParseTest (0.5.10 version, rename sentence, alias + usage checks).
- Known pre-existing flake, NOT introduced here: SkillNudgeMathTest "Jester-shaped: armor named first on the tie" flips across JVM launches (salted Map.of iteration in the test itself); reproduced pass/fail/pass on identical compiled classes during this build, and already on record in the v46 build record (Dec 1, 2026).

## Mirror proof (venue: MIRROR; snapshot named)

- Mirror refreshed from **snapshot-12032026.0230** (Dec 3, 2026, 02:30 CT) per the mirror-boot procedure (robocopy /MIR, exit 3 = success band); candidate jars + merged config placed; ExcelRestartCountdown-1.2.0.jar held as .held during boots and restored after (0 .held remain, 0 mirror java processes at close; DungeonRig.jar was absent from the snapshot — nothing to hold). Ports re-pointed 25566 / RCON 25511. Logs: mirror-boot.log (first boot), mirror-boot2.log + mirror-latest.log (clean boot + spike).
- Clean boot evidence: "ExcelEMFixes v50 ready", "Vault ready - 0 boss kills banked", "Farmable unwired-slot grants ready", **30 Gear Sets auto-register lines — all 21 farmable sets inactive (packs unreleased), the 9 live sets ACTIVE exactly as on live**, "Enabling ExcelBossTrial v0.5.10", Done (49.877s), **SEVERE 0**.
- Two catches the mirror paid for itself on: (1) the first boot printed "v49 ready" — a hardcoded VERSION constant in ExcelEMFixes.java that the v49 lane's process bumps per release; fixed to "v50" and rebuilt (final jar above). (2) The snapshot/live BossTrial jar file is NAMED ExcelBossTrial-0.4.1.jar while containing 0.5.9 — leaving it beside 0.5.10 logs an ambiguous-plugin ERROR; the BossTrial packet makes removing/renaming it a required step, and its live-premise gate pins the file by hash.

## Live-premise receipts (same-day, Dec 3, 2026, ~3:18 AM CT)

- Live ExcelEMFixes-v49.jar: 915,630 B, sha256 4b6c9dee4b2bb076ff440aad9d143f988fcfa256f81155322d95a5e7387e3b47.
- Live ExcelBossTrial jar (file named 0.4.1): 502,634 B, sha256 dae545f1a4770b3d2172d85aa81c89fd5c471eca28c6fffa135ed48b1be18a4f — equals the 0.5.9 candidate hash exactly.
- Live ExcelEMFixes config: 132,399 B, sha256 3f81e558be29694d40b3556e8880699c7aa63d79fd3758be969fe4a1b009c9b1. The packet config is this file with ONLY the gear-sets section advanced (diff-verified, 84 diff lines, all v50 comments/blocks).
- Live tips: exactly one /bossrewards mention (line 236) — replacement staged in surfaces/tips-replacement.md.

## Discrepancies and census corrections (flagged per brief)

1. **Survey-pack bonuses:** the SPEC deferred bonus design for the survey packs to their release passes; the brief ships definitions now, so bonuses were assigned from the SPEC's own patterns (same two-stat shapes, same cap) and are config-overridable per set. If Mike wants different numbers at a release pass, they change in config without a rebuild.
2. **Steamworks helmet:** the SPEC said "some normal variants unwired" for Steamworks; the census proved the ENTIRE helmet slot (all three difficulties) is referenced by zero boss files, so the grant covers the helmet. Head and chestplate share the display name "Reinforced Netherite Plate" — matching is positional by slot, so this is safe.
3. **Invasion boots:** no "Quality Tinfoil Shoes" item exists; the Quality boots file internally carries the authored name "Low Grade Tinfoil Shoes" (pack copy-paste error, verified in the raw file). The definition matches the real authored name.
4. **Sewer Spelunker's set** is miniboss-sourced (12 minibosses) and has no single Vault boss; the Vault simply does not apply to it (its pieces all drop, so nothing is unfinishable).
5. **Hallosseum tank leggings** true authored name is "Pallbearer Guards" (one census JSON string carries a redacted placeholder from the worker's tooling; the raw bytes were verified by decoding, and class-loot matching is by PDC filename regardless).
6. Frost Palace display names carry difficulty prefix tags ([Normal], 『Mythic』 forms); the matcher strips leading and trailing tags — covered by unit tests.

## Surfaces (same-pass state)

- README Q&A: appended to the v50 build tree README.md (farmable sets + Vault + rename block: what it is, cost (nothing), item safety, how to turn it off, what stays unchanged).
- Staged in ~/workspace/farmable-sets-build-20261203/surfaces/: guide-knowledge.md (Guide entry), whatsnew-ingame-entry.yml (in-game What's New — rides the v50 packet as a text placement), website-texts.md (website What's New + both plugin pages), excelmenu-entry.md (Vault button — rides the packet), tips-replacement.md (rides the packet).
- Publication of the website texts, the Guide knowledge deploy, and the records PRs are the post-install surfaces pass — filed as a D228 follow-on drop (below), sequenced after the installs land, per the v46/v49 pattern.

## Follow-on drops filed (D228)

1. Post-install LIVE self-test (standing exception 1): /vault on the Java GUI and the Bedrock form path, a staged Vault pick delivering into /rewardschest and spending exactly 30 only on verified delivery, an unwired-slot grant spot check, /rewardschest primary + /bossrewards alias in game, screenshots to Mike in the Minecraft chat. Sequenced AFTER both packets install.
2. Post-install surfaces publication: website What's New + plugin pages from surfaces/website-texts.md, Guide knowledge deploy from surfaces/guide-knowledge.md, records PRs for both repos (wrv-plugins ExcelEMFixes v50 + ExcelBossTrial 0.5.10; wrv-site pages), via Homebase native git.

## PC quiet mode

active: false at dispatch and re-checked before the mirror legs (mirror boots are session-less bridge work regardless; no session lane was used).
