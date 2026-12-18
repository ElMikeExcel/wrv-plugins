# RECORD — Magic-cluster dependency declaration fixes (#2–#4)

- Lane: WRV worker, dispatched by Board Supervisor run 1482. Claims verified before start (`dispatch_claim.py check` ×3 = CLAIMED, claimer board-supervisor, run 1482): drop-1796344650829.json (MagicGate), drop-1796344650830.json (Attunement), drop-1796344650831.json (Together).
- Evidence base: `~/workspace/plugin-dependency-map-20261203/REPORT.md` §b/§c items 2–4, **every claim re-verified against current source + census jars** (below). Census jars: `~/workspace/plugin-audit/pulls/20261203-040929/plugins/`.
- Venue: **MIRROR** (no live re-run). Snapshot used: **snapshot-12062026.1136** (newest snapshot on Homebase, created 2026-12-06 11:36 PC time). Refresh verification per MIRROR-BOOT-PROCEDURE: mirror's test-relevant jars were byte-identical to that snapshot before the proof (hashes below), so the mirror already reflected the snapshot source for this test's scope; candidates were then swapped in with backups, and the mirror was restored byte-identical afterwards (verified).
- Constraints honoured: no installs, no MANIFEST edits, no sends/posts, no purchases, no GitHub connector use (records push staged as a plan, see `push-plan/PUSH-PLAN.md`).

## Before-state (verified, census jars)

| Plugin | Jar | Size | SHA-256 | plugin.yml declaration (extracted from jar) |
|---|---|---|---|---|
| ExcelMagicGate | ExcelMagicGate-0.2.0.jar (yml 0.3.6) | 255,669 | 31edd59d3b40ee636f67d1c2358be44ca487bcaf09afab3967c618c3af6a3039 | no `depend`; `softdepend: [ExcelGuildGate, Magic, LuckPerms, ExcelPouch]` |
| ExcelAttunement | ExcelAttunement-0.1.8.jar | 70,796 | 971292ede865b0a0ae6fd436ce90d48fa3a96e58cc73d26f8e152b2e4822262a | no `depend`; `softdepend: [Magic, EliteMobs]` |
| ExcelTogether | ExcelTogether-0.6.0.jar | 195,872 | 6e935f161e2b76c9349b71f73183970beeb8a659a306fb0279075b25f6ebc964 | `depend: [Jobs]`; `softdepend: [Geyser-Spigot, floodgate, mcMMO, EliteMobs, Magic]` |

Source trees used (latest builds): MagicGate `~/workspace/magicgate-log-gate-20261130/build-0.3.6/ExcelMagicGate/` · Attunement `~/workspace/excelattunement/fix-0.1.8/work/ExcelAttunement/` · Together `~/workspace/together-060-build-20261115/build-0.6.0/`. Working copies staged under `src/` in this folder; original trees untouched.

## 1. ExcelMagicGate — FIXED → 0.3.7 (hard depend)

**Source verification (corrects the report's framing):** the report called the Magic linkage "direct dotted linkage" (152 name hits). In the actual 0.3.6 source there are **zero direct `com.elmakers` imports**. Every Magic touch is reflection: `Class.forName("com.elmakers.mine.bukkit.api.…", …, magicClassLoader)` (MagicFloorHook.java:378,440,453,455,771; MagicCreditHook.java:101–105 registering PreCast/Cast/PathUpgrade events reflectively) behind `Bukkit.getPluginManager().getPlugin("Magic")` null checks (ExcelMagicGate.java:712, MagicCreditHook.java:93, WandLoreHook.java:283, WandOwnerRepair.java:156). The build script itself records: "ExcelMagicGate has no compile-time dependency on GuildGate, Magic or LuckPerms."
**Why hard depend is still the honest fix:** the plugin's entire function is the Magic bridge (stage config swaps, `/magic reload`, wand rank reconcile). Its own description: without Magic "an apply fails safe, advances nothing, and retries on the next watch tick" — forever. A buyer/server without Magic gets a permanent no-op. Declaration honesty, not class-load safety, is the defect; WRV always runs Magic, so operational behaviour there is unchanged.
**Change (plugin.yml only in effect; no behaviour code):**
- Before: `version: 0.3.6` · no depend · `softdepend: [ExcelGuildGate, Magic, LuckPerms, ExcelPouch]`
- After: `version: 0.3.7` · **`depend: [Magic]`** · `softdepend: [ExcelGuildGate, LuckPerms, ExcelPouch]` · description gains a 0.3.7 note (semicolon-safe, no colon+space — the Nov 30 YAML defect pattern avoided and parse-verified).
- Supporting stamps: `excel-build.txt` + `BuildInfo.java` rolled to 0.3.7 / `EXC-MAGICGATE-0.3.7-WRV-20261203-01-depend`; test fingerprint pin rolled forward in `ExcelMagicGateTest.java`; new `CHANGELOG-0.3.7.md`.
**Build:** `./build.sh` twice → byte-identical. Candidate: `dist/ExcelMagicGate-0.3.7.jar` — **255,745 B — SHA-256 4e093a1095d927f54790dfe436acee98c8d05dd1f72ebfd34d0592b5bfa1bc04**.
**Tests:** unit suite **307 passed, 0 failed**. Built-jar YAML parse: `YAML-PARSE OK … name=ExcelMagicGate version=0.3.7`; parsed depend=['Magic'], softdepend=['ExcelGuildGate','LuckPerms','ExcelPouch'].

## 2. ExcelAttunement — FIXED → 0.1.9 (hard depend chosen over reflection re-architecture)

**Source verification:** 33 direct Magic package refs in the census scan trace to exactly **one class**: `src/com/winkreyes/excelattunement/MagicBridge.java` — 13 direct imports (`com.elmakers.mine.bukkit.api.batch.Batch/SpellBatch`, `event.CastEvent/PreCastEvent/PreLoadEvent/StartCastEvent/WandPreActivateEvent`, `magic.Mage/MagicAPI`, `protection.EntityTargetingManager`, `spell.Spell/SpellResult`, `wand.Wand`). That class is already isolated: it is instantiated **only** behind `if (getServer().getPluginManager().isPluginEnabled("Magic"))` in `ExcelAttunement.onEnable` (line 132–134), and no other class names a Magic type in any signature (`setMagicItemTests` takes plain `Predicate<ItemStack>`). So the linkage cannot class-load-fail the main plugin today — the report's class-load risk is contained by construction.
**Decision — promote to hard depend (the honest, lower-risk option):** without Magic the plugin's core is dead by its own enable log: "Magic NOT found: cast interception OFF. Martial stance will still track, but nothing can set caster stance and no cast can be blocked." Re-architecting MagicBridge's five Magic event listeners behind reflection proxies would be a large change to event registration, spell/batch typing and wand checks — high regression risk to buy graceful degradation for a configuration that has no working core feature. The one-line declaration is honest and zero-code-risk.
**Change:**
- Before: `version: 0.1.8` · no depend · `softdepend: [Magic, EliteMobs]`
- After: `version: 0.1.9` · **`depend: [Magic]`** · `softdepend: [EliteMobs]` · description gains a 0.1.9 note. EliteMobs stays soft (1 dotted ref, the EM-world ward — genuinely fail-soft).
- Supporting: `tests/WardTest.java` declaration assertions updated (0.1.9 + hard-depend Magic + softdepend EliteMobs only); one build.sh comment line; new `CHANGELOG-0.1.9.md`. No code changed.
**Build:** `./build.sh` twice → byte-identical. Candidate: `dist/ExcelAttunement-0.1.9.jar` — **70,849 B — SHA-256 3182fb2f9c0464355125d52fc0d486545c1ff3ceb96acaa31f09680128e37d7f**.
**Tests:** **983 passed, 2 failed** — the 2 failures (`grant universe across stages 0-5 is 105 spells`, `table keys == grant universe`) are **pre-existing**: the pristine 0.1.8 tree scores 982 passed / the same 2 failed. Before the WardTest assertion update this tree scored 980/4 (the 2 extra failures were the test's own pins of the old declaration — the intended change, now updated).

## 3. ExcelTogether — VERIFIED, NO CHANGE

**Question:** do its 26 direct Magic package refs sit behind guarded seams? **Yes — proven in source:**
- All direct `com.elmakers` imports live in exactly two classes: `ExcelPartyRepairAction.java` (4 imports) and `ExcelRepairItemAction.java` (5 imports) — Magic action classes that Magic itself instantiates.
- No other class references them by type. The only loader is `ReflectMagicLink.java`: names both classes **as strings** via `Class.forName(...)`, loads `com.elmakers.mine.bukkit.action.ActionFactory` through Magic's own classloader, and wraps everything in `catch (Throwable)` returning false with a `failure()` string.
- Entry points are guarded: `ExcelTogether.onLoad` returns early when `getPlugin("Magic") == null`; `setupMagicLink()` (onEnable) returns "OFF (Magic not installed)" / "OFF (Magic API differs)" and the plugin runs fully without the repair link (`PartyRepairBridge` unbound ⇒ roster degrades to {self}).
- Jobs is properly hard-declared (`depend: [Jobs]`, 28 direct refs) — unchanged.
**Verdict:** seams are guarded in the house fail-soft pattern; promoting Magic or refactoring would misdeclare a genuinely optional integration (party-repair actions only). **No plugin.yml change, no rebuild.** Together 0.6.0 also rode the mirror proof below unchanged and enabled with "Magic party repair: ON (ExcelPartyRepair + ExcelRepairItem registered)".

## Mirror proof (MIRROR venue — closes the test; no live re-run)

- Pre-boot refresh check vs snapshot-12062026.1136: snapshot and mirror SHA-256 identical for ExcelMagicGate-0.2.0.jar (31edd59d…), ExcelAttunement-0.1.8.jar (971292ed…), ExcelTogether-0.6.0.jar (6e935f16…); Magic jar same name/size both sides (Magic-11.2.5-wrvnpe1.jar, 7,662,464 B).
- Staging: candidates copied via bridge; staged hashes on PC matched local candidates exactly. Mirror swap kept backups (`*.bak-20261203-depfix`); MagicGate candidate placed under the mirror's existing `ExcelMagicGate-0.2.0.jar` filename (as live runs it). Hold-jars per procedure: `ExcelRestartCountdown-1.2.0.jar` → `.held`; `DungeonRig.jar` was **absent** from the mirror (nothing to hold — noted, not an error).
- Boot (headless `boot-mirror.ps1`, WMI pid 30768), final log `proof/mirror-boot-final.log` (144,709 B, SHA-256 5afab5583181f03202623c13e96991dc31d2fbffa07f2149f640ff89ac326180):
  - Plugin list line: `ExcelAttunement (0.1.9)`, `ExcelMagicGate (0.3.7)`, `ExcelTogether (0.6.0)`, `Magic (11.2.5-baa3d91)` — hard depends satisfied, no dependency errors.
  - `[ExcelMagicGate] Enabling ExcelMagicGate v0.3.7` → `ExcelMagicGate enabled: applied stage 5 of 5 … build EXC-MAGICGATE-0.3.7-WRV-20261203-01-depend`
  - `[ExcelAttunement] Enabling ExcelAttunement v0.1.9` → `Magic found: cast interception ON (PreCastEvent block + CastEvent attunement).`
  - `[ExcelTogether] ExcelTogether: party-repair Magic actions registered (ExcelPartyRepair, ExcelRepairItem).` → enable line `Magic party repair: ON … repair confirm ON`
  - `Done (42.168s)!` · **SEVERE count 0** · UnknownDependency/MissingDependency/Could-not-load count **0**.
  - (An earlier boot of the same candidates at 18:55 CT also passed identically; the jar was then rebuilt solely to roll the BuildInfo fingerprint, retested 307/0, and re-proven in the final boot above.)
- Teardown: mirror stopped via its own RCON (127.0.0.1:25511); candidates removed; originals restored and hash-verified (MagicGate 31edd59d…, Attunement 971292ed…); `.held` count 0; leftover `*depfix*` backups in mirror plugins: 0. Live server untouched throughout (separate process; mirror is port 25566).

## Follow-ons filed (D228)
- drop-1796346029240.json — Supervisor: file MANIFEST PENDING packets for MagicGate 0.3.7 + Attunement 0.1.9 (failsafe owns installs; this lane filed nothing in the MANIFEST).
- drop-1796346029241.json — Homebase-capable lane: execute `push-plan/PUSH-PLAN.md` (wrv-plugins records, duplicate guard first, OPEN DRAFT PRs only).
- No other follow-on owed. Same-pass surfaces (Guide/website/What's New/menus) attach to the *install* of these candidates, not to this desk fix; they belong with the Supervisor's filing/install chain named in drop-1796346029240.
