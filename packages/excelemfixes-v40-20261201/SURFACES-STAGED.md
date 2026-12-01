# GEAR SETS — SURFACES BUNDLE (STAGED ONLY — DO NOT PUBLISH)

Wink Reyes Valley · Staged Dec 1, 2026 · Follow-on relay (D228) desk-legs lane for P-GEAR-SETS-20261130

## ⚠️ STAGING GATE — READ FIRST

**Nothing in this file is published, placed, pushed, or sent.** The gear-sets v1 build is PARTIAL as of Dec 1, 2026:

- Bonus engine built + unit-tested (GearSetsTest 18/18 passed) — per `BUILD-RECORD.md`.
- §6.3 grant-on-completion + retroactive sweep + /bossrewards routing — **NOT built**.
- **No install, no filing.** There is no INSTALLED marker for the completed build.

Every draft below is ready to publish **in one pass** once (a) the build is COMPLETE (grant service built) AND (b) the completed build is INSTALLED. See the Publish Checklist at the end.

Sources used (only): `BUILD-RECORD.md`, `README-gear-sets-draft.md`, `emfixes-v40-gearsets/PUSH-NOTES.md`, the module config block `modules.gear-sets` in `emfixes-v40-gearsets/src/config.yml`, and `GearSetDefaults.java` / `GearSetsModule.java` in the v40 tree.

**Banned wording rule applied throughout:** no draft below promises, hints at, or names the ability-pacing / class-resource bonus flavour that was proven unsupported in EliteMobs 10.9.17 (BUILD-RECORD Leg 1 + the Nov 30 spike). That flavour appears nowhere in set lore, theme lines, or config comments in the build, and nowhere in these drafts.

**Set registry (shipped, 9 sets — config + GearSetDefaults agree):**

| Set id | Display name | Enabled | Dealt | Taken reduction | Proc |
|---|---|---|---|---|---|
| eternity | of Eternity | yes | +5% | 0% | HEAL_ECHO |
| oasis-sand | Sand (The Oasis) | yes | +3% | 3% | SPEED_BURST |
| oasis-desert | Desert (The Oasis) | yes | +4% | 4% | SPEED_BURST |
| oasis-guard | Guard (The Oasis) | yes | +3% | 5% | HEAL_ECHO |
| oasis-military | Military (The Oasis) | yes | +5% | 3% | DAMAGE_MARK |
| oasis-zanerun | Zanerun (The Oasis) | yes | +4% | 4% | SPEED_BURST |
| pontis-mille | Pontis Mille (Primis) | yes | +3% | 3% | HEAL_ECHO |
| kingdom-miners | Kingdom Miner's (Goblin Kingdom) | yes | +3% | 3% | DAMAGE_MARK |
| tricksters | Trickster's (Yggdrasil) | **NO — disabled** | — | — | — |

- Piece display names are **file-verified** (read from the actual pack item files, Nov 30 inventory) for: Eternity, all five Oasis sets, and Pontis Mille — 7 sets.
- **Kingdom Miner's piece names are BRIEF-derived and NOT yet file-verified** (BUILD-RECORD Leg 2 + PUSH-NOTES item 3). Player-facing drafts below therefore either omit Kingdom Miner's or carry an explicit pending-verification flag where it is named. Confirm its 4 piece names + slots from the pack files before publishing any draft that names it.
- **Trickster's ships DISABLED** (slot mapping not file-verified). It is named in **no** player-facing draft below.

---

## 1. GUIDE KNOWLEDGE + INTENTS DRAFT (staged — do not place)

### 1a. Knowledge text (exact text the ExcelGuide should answer from)

> **Gear sets**
>
> A gear set is a matching set of 4 armour pieces — helmet, chest, legs, and boots — that all come from the same quest line. Quest-line sets only: gear that drops from dungeons and events does not count as a set.
>
> **The 4-of-4 rule:** the bonus only works while you wear all 4 pieces of the same set at the same time. Wear 3 pieces and there is no bonus. There is nothing to turn on and no command — just wear the full set. A chat message tells you when a set completes.
>
> **What the bonus does:** each set's bonus is small on purpose — never more than 5%. A set can make your hits land a little harder (a damage-dealt bonus of up to 5%), make hits on you land a little softer (a damage-taken reduction of up to 5%), or both. Not every set has both — for example, the of Eternity set boosts damage dealt by 5% and has no damage-taken part.
>
> **Set effects:** striking an enemy can also trigger the set's special effect. There are three kinds:
> - **Speed burst** — a short burst of speed (Speed II) as you strike.
> - **Heal echo** — your strikes echo with a small heal for you.
> - **Damage mark** — your strikes mark the target, and a marked target takes extra damage from your follow-up hits while the mark lasts.
> Each effect has its own short wait between triggers, so it does not fire on every single hit.
>
> **The sets in the game:** the five Oasis sets — Sand, Desert, Guard, Military, and Zanerun (The Oasis); the of Eternity set (Story Mode); and Pontis Mille (Primis).
>
> **Cost:** nothing. No items, no currency.
>
> **Your items:** the bonus only reads the names of the armour you are wearing. It never takes, changes, enchants, or renames any item, and it does not change how you earn the pieces — quests grant them exactly as before.
>
> **Turning it off:** just swap or remove any one piece of the set. The moment you are no longer wearing all 4 pieces, the bonus stops.
>
> **What a set does not do:** a set bonus never changes your class abilities themselves. Sets are a small reward for finishing a quest line — a bonus, never a requirement.

*Staging notes (not part of the knowledge text):*
- *Kingdom Miner's (Goblin Kingdom) is an enabled set in the shipped registry (+3% dealt / 3% taken reduction / damage mark), but its piece names are brief-derived and pending file verification, so it is deliberately **omitted** from the knowledge text above. Add it to the set list at publish time only if PUSH-NOTES item 3 verification has landed; if it has not, publish as-is.*
- *Trickster's (Yggdrasil) is disabled in the registry and is not named.*
- *Per-set numbers above are taken from `modules.gear-sets` in the v40 `config.yml` / `GearSetDefaults.java`; the ≤5% cap is enforced in code (`GearSetMath` clamps all fractions to ≤ 0.05, BUILD-RECORD §7 margin law). Eternity was trimmed to the same +5% cap as every other set.*

### 1b. Intent phrasings (draft — the questions this knowledge should answer)

- "What is a gear set?" / "What are gear sets?"
- "How do gear sets work?"
- "How do I get a set bonus?" / "How do I activate a gear set?"
- "Do I need all 4 pieces?" / "What happens if I only wear 3 pieces of a set?"
- "Which sets are there?" / "What gear sets exist?"
- "What does the [Sand / Desert / Guard / Military / Zanerun / of Eternity / Pontis Mille] set do?"
- "What is a speed burst / heal echo / damage mark?"
- "How much is the set bonus?" / "How strong are gear sets?"
- "Does a gear set cost anything?"
- "Will a gear set change / enchant / take my armour?"
- "How do I turn a gear set off?" / "How do I stop the set bonus?"
- "Do dungeon drops count as a set?" / "Do event drops get set bonuses?" (Answer: no — quest-line sets only.)
- "Is there a command for gear sets?" (Answer: no — there is no command; just wear the full set.)

---

## 2. WEBSITE WHAT'S NEW DRAFT (staged — do not push)

*Mirrors the in-game ExcelWhatsNew entry already filed TEXT PENDING in the MANIFEST — id `2026-12-01-gear-sets`, title "Gear sets are here", body: "Wear all 4 armour pieces of a quest-line set for a small bonus: your hits land a little harder, hits on you land a little softer, and striking an enemy can trigger the set's effect — a burst of speed, a small heal, or a damage mark." This website entry carries the same facts in the short-attention format; publish both in the same pass. Trickster's is not named (ships disabled). Kingdom Miner's is not named (piece names pending file verification — see §1 staging note; add only if verified by publish time).*

### Entry (exact draft)

**Gear sets are here**

Wear all 4 armour pieces of a quest-line set — helmet, chest, legs, boots — and the set gives you a bonus.

Your hits land a little harder. Hits on you land a little softer. Never more than 5% — a reward, not a requirement.

Striking an enemy can trigger your set's effect: a burst of speed, a small heal, or a mark that makes your follow-up hits hurt more.

The sets: the five Oasis sets (Sand, Desert, Guard, Military, Zanerun), the of Eternity set, and Pontis Mille.

Nothing to turn on. No command. No cost.

Don't want it? Swap any one piece and the bonus stops.

Your armour is never changed — the bonus only reads what you're wearing.

---

## 3. ROTATION TIPS CHECK (staged — do not place)

**Verdict: YES — one rotation / AutoBroadcaster tip line is warranted.**

Reasoning: gear sets are passive and invisible until a set completes (the only in-game signal is the completion chat message). A player wearing 3 of 4 pieces gets nothing and has no way to learn the 4-of-4 rule except the Guide/website. A single tip line teaches the rule at the moment it is most useful. One line only — the bonus is small and self-explanatory once the rule is known; more lines would over-promote a ≤5% bonus.

**Staged tip line (exact draft — do NOT place until publish):**

> Tip: Wearing all 4 armour pieces of a quest-line set gives a small bonus — harder hits, softer hits on you, and a special effect when you strike. Swap any piece to turn it off.

---

## 4. EXCELMENU + EXCELBEDROKMENU CHECK (no edits made)

**Question:** does gear sets need any menu change — a toggle, a button, a listing — in either menu plugin?

**Evidence (checked against the build record + v40 config/code):**
- `config.yml` module header, verbatim: "MODULE: gear-sets (no commands — a background bonus module)".
- BUILD-RECORD Leg 2 file list: the module is `GearSetsModule.java` (FixModule + Listener) plus data/math/defaults classes; no command class, no menu file, nothing in the changed-files list touches ExcelMenu or ExcelBedrockMenu.
- `GearSetsModule.java`: registers no command; the only player-facing output is the set-completion chat message (`[Gear Set] <name> complete! <theme line>`). Activation is automatic on wearing 4-of-4; turning it off in game is swapping a piece — there is no per-player setting to expose.
- The module's on/off switches are server-side config only (`modules.gear-sets.enabled` and per-set `enabled`) — operator controls, not player menu items.

**Verdict — ExcelMenu (Java): NO menu change needed.** There is no command to add, no toggle to surface, and no setting a player controls. Adding a menu entry would advertise a control that does not exist.

**Verdict — ExcelBedrockMenu (Bedrock): NO menu change needed.** Same reasoning, for parity: the module exposes no player-facing control on either platform, so neither menu changes and Java/Bedrock stay in parity by both staying unchanged.

No menu edits were made or are staged. If a future version adds a per-player toggle, both menus must gain it in the same pass — that is a new surfaces item, not part of this bundle.

---

## 5. README Q&A — CORRECTED FINAL VERSION (staged)

### 5a. Corrections made to `README-gear-sets-draft.md`

1. **Set list reconciled to the shipped registry.** The draft's list was substantively right (5 Oasis + Eternity + Pontis Mille + Kingdom Miner's = the 8 enabled sets) and is now stated explicitly as the 8 enabled sets of the 9-set registry. The one disabled registry set is **not named** in the final README text (nor in §1/§2), matching the rule that player-facing drafts name only enabled sets.
2. **Kingdom Miner's flagged.** The draft named it with no caveat. Its piece names are brief-derived and pending file verification (BUILD-RECORD + PUSH-NOTES item 3) — now flagged inline, with a publish-time instruction to confirm or drop it.
3. **Eternity trimmed to +5% stated plainly.** The draft did not mention numbers per set. The final version states the cap is a hard 5% (enforced in code) and that Eternity — the Story Mode capstone set — was deliberately trimmed to that same +5% rather than getting a bigger number.
4. **"Never more than about 5%" tightened to "never more than 5%".** The margin is a code-enforced clamp (≤ 0.05), not an approximation.
5. **Bonus wording split correctly.** The draft blurred the two parts ("your hits land a little harder and/or hits on you land a little softer"). The final version states each set carries its own mix — some sets have both parts, Eternity has the dealt part only — and names the three proc kinds by their config names' plain meanings (speed burst / heal echo / damage mark).
6. **Banned-flavour sentence reworded.** The draft's honest-limit sentence named the unsupported flavour directly. It now says plainly that no set changes class abilities, without using the banned wording anywhere in the document.
7. **"The of Eternity set" grammar** from the draft's set list is kept as the set's actual display name ("of Eternity" is the registered display name in config/defaults) but phrased so it reads correctly ("the 'of Eternity' set").

### 5b. Final README Q&A (exact staged text)

> # Gear Sets — README Q&A
>
> **What is it?** A part of ExcelEMFixes. When you wear all 4 armour pieces of a quest-line set (helmet, chest, legs, boots from the same quest line), the set gives you a small bonus. Only quest-line sets count — gear that drops from dungeons and events gets no set bonus.
>
> **How do I use it?** Just wear the full set. There is nothing to turn on and no command. A chat message tells you when a set completes.
>
> **Which sets are in v1?** Eight enabled sets: the five Oasis sets (Sand, Desert, Guard, Military, Zanerun), the "of Eternity" set (Story Mode), Pontis Mille (Primis), and the Kingdom Miner's set (Goblin Kingdom). *[Publish-time check: Kingdom Miner's piece names were brief-derived at build time — confirm them against the pack files before this README ships, or remove that set from this list.]* (The shipped registry holds one further set that is switched off; it is not part of v1 and is not named here.)
>
> **What does the bonus do?** Two parts, and each set has its own mix of them: your hits land a little harder (up to +5% damage dealt) and/or hits on you land a little softer (up to 5% less damage taken). The cap is a hard 5% for every set — even the "of Eternity" capstone set was trimmed to the same +5% — because a set is a reward, never a requirement. On top of that, striking an enemy can trigger the set's effect: a burst of speed, a small heal (heal echo), or a damage mark that makes your follow-up hits on that target hurt more. Each effect waits a short while between triggers.
>
> **What does it cost?** Nothing. No items, no currency.
>
> **What happens to my items?** Nothing. The module only reads the names of the armour you are wearing. It never takes, changes, enchants, or renames any item.
>
> **Can I turn it off?** In game, just wear a different piece — the bonus needs all 4 pieces, so it stops the moment one piece changes. Server-side, the whole module has an on/off switch in the config, and each set can be switched off on its own.
>
> **What stays unchanged?** How you earn the pieces (quests grant them exactly as before), every other module, and your class abilities — no set changes how your class abilities work.

---

## 6. PUBLISH CHECKLIST (run in one pass, in this order)

Preconditions — **all** must be true before step 1; if any is false, stop and leave everything staged:

- [ ] The gear-sets v1 build is COMPLETE: §6.3 grant service built (grant-on-completion + retroactive sweep + /bossrewards routing), per PUSH-NOTES item 1.
- [ ] Mirror/lab load proof passed for the completed jar (PUSH-NOTES item 2), and the full existing test bundle passes with no regressions (PUSH-NOTES item 4).
- [ ] The completed build is INSTALLED and its INSTALLED marker exists. (This is also the gate on the TEXT PENDING in-game What's New entry `2026-12-01-gear-sets` in the MANIFEST.)
- [ ] Kingdom Miner's piece names verified from pack files (PUSH-NOTES item 3) — or the publish proceeds with Kingdom Miner's omitted from §1/§2/§5 exactly as staged. Trickster's stays unnamed regardless unless it has been verified **and** enabled in the installed build.

Publish sequence (same pass, no staging gaps between steps):

1. **In-game What's New:** place the TEXT PENDING MANIFEST entry `2026-12-01-gear-sets` ("Gear sets are here") into the in-game ExcelWhatsNew changelog; verify by pulling the live file / entry inventory.
2. **Website What's New:** publish the §2 entry on the website in the same pass as step 1 (What's New is two surfaces, not one).
3. **Guide:** place the §1 knowledge text + intent phrasings into ExcelGuide knowledge/intents; spot-check by asking the Guide one phrasing from each intent group.
4. **Rotation tips:** place the §3 tip line into the rotation / AutoBroadcaster config; verify it appears in the live tip list.
5. **Menus:** no action — §4 verdict is no change for ExcelMenu and ExcelBedrockMenu; record the verdict in the install record so the check is not re-run as "missing".
6. **README:** ship the §5b README Q&A with the completed build's records package (and wherever the module README lives at publish time), after resolving the Kingdom Miner's publish-time check inside it.
7. **GitHub:** push the completed build's records per the PUSH-NOTES GitHub plan (records branch, DRAFT PR, never merged) with a proper detailed changelog.
8. **Close-out:** mark P-GEAR-SETS-20261130 surfaces complete in the board/records, naming each surface's verified state (Guide placed, website live, in-game What's New verified from the live file, tip placed, menus = no-change verdict, README shipped). Player closure / Marvin follow-up is a separate follow-on — not part of this desk bundle and not sent by this lane.

---

*End of staged bundle. Status: STAGED ONLY — nothing in this file has been published, placed, pushed, filed, installed, or sent.*
