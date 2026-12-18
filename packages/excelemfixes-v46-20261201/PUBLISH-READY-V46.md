# PUBLISH-READY V46 — ExcelEMFixes v46 gear sets surfaces verification

Check time: 2026-12-01 18:10:30 CST (America/Chicago) / 2026-12-02T00:10:30Z
Lane: WRV desk worker (Board Supervisor) — claimed drop drop-1796167822198
Scope: desk only. Published: NOTHING. Installed: NOTHING. MANIFEST edited: NO.

## 1. Structured evidence — files cited

| File | Bytes | SHA-256 |
|---|---|---|
| BUILD-RECORD-V46.md | 6,688 | dd6f16bf2a36193fd1220d994d79bbe26a6976d74a01fe254d0d4f4486f12d4d |
| SURFACES-V46-STAGED.md (surfaces lane) | 10,079 | 8a0673c58072cd61c6eb6195aa33725ab4013385f3043622fe5a8d873180927e |
| README-gear-sets-v46-STAGED.md | 1,787 | 82e8e61ce727124564bd7e360b57d8cf27d3f03cfe53ed7a75c8879e5f6b27fa |
| packet-v46/ExcelEMFixes-v46.jar (candidate) | 910,300 | 201b1742322cdf0af83f948a3d3ae680df561d927d1fdef56c7d5a38087f20e0 |
| packet-v46/INSTALL-PACKET.md | 3,906 | (lint in packet header: 3,906 B / max line 86 / non-ASCII 0) |
| packet-v46/RECEIPTS.md | 4,941 | b69a0e624be10e9b35859d231c0029a237f0d896c54e59f12c2553b4f4ea172c |
| packet-v46/mirror-boot-v46.log | 144,726 | (size/mtime verified 2026-12-02T00:01:36Z) |
| packet-v46/config-v46-candidate.yml | 132,399 | 3f81e558be29694d40b3556e8880699c7aa63d79fd3758be969fe4a1b009c9b1 (per INSTALL-PACKET.md) |
| run-tests-v46.log | 127,465 (ls) | e24963a0367218ebbf94f41979cc2ce8315b1c8fb5bb3413113bff47552195a2 |
| V46-FOLDIN-RECORD-20261201.md | 4,428 | 3ca1ff7100d922fc52e840f99bce37ddcfea9e572b333211d75403f413caf498 |
| SWEEP-REPLY-FIX-SPEC-20261201.md | 20,225 (ls) | 2ac0bddbbbc266f0be37ed567ae6f3291a8f02720f2f4de126a297419f3a4d3c |
| STATE-CHECK.md | 13,589 (ls) | ebed5aef32c90d9a3cf342c1bea8628201b627558a65155977b22326900168f5 |

Build facts used (BUILD-RECORD-V46.md §1–2, mirror §): runtime wiring live in
GearSetsModule; PackState.activeSets gates ACTIVE = definition ships enabled AND
pack live (PackState.verdict: ExcelExpansions released OR descriptor isEnabled);
reads release-state.txt + descriptors; logs 1 auto-register line/set at enable;
rechecks every 60 s (config auto-register.recheck-seconds), logging only changes;
config overrides via PackBindings.withOverrides; grant service receives pack-gated
set list (inactive sets cannot grant); milestone spacing from LOADED quest count
(PackState.loadedLine, recursive scan of customquests); /gearsets status also prints
per-set pack state. Mirror: exactly 9 auto-register lines — 8 ACTIVE (pontis-mille,
eternity, oasis x5, kingdom-miners), tricksters INACTIVE (ExcelExpansions=unreleased,
descriptor=disabled); "Gear Sets ready — 8 quest-line sets active"; SEVERE 0;
recheck silent at +75 s. Suite: 3,063 checks / 0 failures; GearSetAutoRegisterTest 39/0.

## 2. Publish gate state at check time

| Gate marker | Present? | Evidence |
|---|---|---|
| ~/workspace/gear-sets-build-20261201/INSTALLED-V46.txt | NO | ls error "No such file or directory" at 18:10 CT Dec 1, 2026; folder holds INSTALLED-V42.txt + INSTALLED-V45.txt only |
| SELFTEST-V46 record (any SELFTEST-V46* in same folder) | NO | glob SELFTEST-V46* matched nothing at 18:10 CT Dec 1, 2026; folder holds SELFTEST-V42-20261201.md + SELFTEST-V45-20261201.md only |

Gate verdict: NOT MET (0 of 2). Publish pass must NOT run yet. Failsafe owns install;
post-install EM-world self-test owed after install (per INSTALL-PACKET.md proof-owed).

## 3. Verdict table — every [PENDING-V46-RECORD] auto-register sentence

| # | Source | Sentence (short form) | Verdict | Replacement / note |
|---|---|---|---|---|
| 1 | What's New §1 | "Gear sets are ready the moment their expansion is." | CORRECTED | Build rechecks every 60 s, not instant. Replacement: "Gear sets are ready as soon as their expansion is — the plugin rechecks pack state every minute." |
| 2 | What's New §1 | "When a new expansion releases, its quest-line set bonus starts working on its own — no waiting for a follow-up update." | CORRECTED | True except timing is the 60 s recheck. Replacement: "When a new expansion releases, its quest-line set bonus starts working on its own within a minute — no waiting for a follow-up update." |
| 3 | What's New §1 | "Trickster's, the Yggdrasil set, is already in place: it switches on by itself when Yggdrasil opens." | SUPPORTED | Mirror-proven INACTIVE now (unreleased + descriptor disabled); unit suite proves registration flips when either release signal flips. Keep verbatim. |
| 4 | Guide §2 | "A set's bonus works while its expansion pack is live." | SUPPORTED | PackState.activeSets/verdict OR-logic. Keep verbatim. |
| 5 | Guide §2 | "Sets switch on by themselves when their pack releases — there is nothing to enable and no command." | SUPPORTED | Keep; publish-ready Guide text (§4 below) adds "within a minute" for accuracy. |
| 6 | Guide §2 | "Today the Primis, Story Mode, Oasis (all five sets) and Goblin Kingdom sets are live." | SUPPORTED | = mirror 8 ACTIVE: pontis-mille (Primis), eternity (Story Mode), oasis x5, kingdom-miners (Goblin Kingdom). Keep verbatim. |
| 7 | Guide §2 | "Trickster's belongs to Yggdrasil, which is not released yet, so its bonus starts when Yggdrasil opens." | SUPPORTED | Keep verbatim. |
| 8 | Plugin row §3 | "quest-line sets now activate automatically when their expansion pack goes live (auto-register)" | SUPPORTED | Keep, with the 60 s qualifier added in §4 text. |
| 9 | Plugin row §3 | "milestone grants unchanged" | CORRECTED | FALSE as written: v46 computes milestone spacing from the LOADED quest count (new wiring). Replacement: "milestone grant spacing is now computed from each line's loaded quest count." |
| 10 | README addendum | "Gear sets now switch themselves on when their expansion pack goes live… the plugin checks the pack's live state itself: the moment a pack is released, its set's bonus starts working for anyone wearing all 4 pieces — no extra step, nothing for players to do." | CORRECTED | Replacement: "…the plugin rechecks the pack's live state every minute: once a pack is released, its set's bonus starts working within a minute for anyone wearing all 4 pieces — no extra step, nothing for players to do." |
| 11 | README addendum | "Before, a set for a not-yet-released pack had to be turned on by hand in a release pass." | UNSUPPORTED | BUILD-RECORD-V46.md contains no evidence about the pre-v46 process. CUT. Do not publish a history claim the build record does not support. |
| 12 | README addendum | "A set whose pack is not live gives no bonus." | SUPPORTED | activeSets gate + grant service receives pack-gated list. Keep verbatim. |
| 13 | README addendum | "All nine quest-line sets. Eight are live today (Primis, Story Mode, the five Oasis sets, Goblin Kingdom)." | SUPPORTED | 9 bound sets; mirror 8 ACTIVE + tricksters inactive. Keep verbatim. |
| 14 | README addendum | "The ninth, Trickster's (Yggdrasil), is ready and waiting: it turns itself on when Yggdrasil releases." | SUPPORTED | Ships enabled:true in v46 config (INSTALL-PACKET.md); held inactive by pack gate only. Keep verbatim. |
| 15 | README addendum | "What stays unchanged… milestone earning (v45)" | CORRECTED | Earning/exactly-once preserved, but spacing source changed (see #9). Replacement: "milestone earning (v45) — now spaced from each line's loaded quest count — exactly-once granting, and every other module." |
| 16 | Menus verdict §7 (staged) | "/gearsets status output's pack-state lines are console/op only" | UNSUPPORTED | Build record says only "/gearsets status now also prints the per-set pack state" — no console/op restriction is stated anywhere in the build record. CUT the "console/op only" claim; corrected verdict in §4. |
| 17 | Carrier draft packet-v46/surfaces §4 (extra find) | "Trickster's… its pieces can be collected but the set bonus starts when Yggdrasil opens." | UNSUPPORTED | Contradicted by build: "inactive sets cannot grant." Pieces cannot be granted/collected via milestones while inactive. CUT "its pieces can be collected but". The surfaces-lane Guide text (#7) does not carry this claim and is unaffected. |

Counts: 17 sentences checked — SUPPORTED 9, CORRECTED 5, UNSUPPORTED 3.
Sweep-reply sentences (not [PENDING]-marked, final in staging): SUPPORTED —
INSTALL-PACKET.md confirms SweepOutcome counts deferred-verification pieces and
deferred landings notify "You earned". No change.

## 4. Corrected publish-ready text (also in SURFACES-V46-PUBLISH-READY.md, identical)

### What's New — website (entry id cl-gear-sets-auto-register)
Title: Gear sets now wake up with their expansions (ExcelEMFixes v46)
Body:
"Gear sets are ready as soon as their expansion is. When a new expansion
releases, its quest-line set bonus starts working on its own within a
minute — no waiting for a follow-up update. Trickster's, the Yggdrasil
set, is already in place: it switches on by itself when Yggdrasil opens.
Also fixed: Gear Sets: the /gearsets sweep reply now reports pieces that
are still being verified accurately, instead of leaving them out of the count."

### Guide knowledge addition
"**When does a set start working?** A set's bonus works while its
expansion pack is live. Sets switch on by themselves within a minute of
their pack releasing — there is nothing to enable and no command. Today
the Primis, Story Mode, Oasis (all five sets) and Goblin Kingdom sets are
live. Trickster's belongs to Yggdrasil, which is not released yet, so its
bonus starts when Yggdrasil opens."
Sweep-count chunk and the 5 intent phrasings from staged §2: unchanged (supported).
Placement: FILE as MANIFEST TEXT (LIVE-EDIT EXEMPTION) at publish time; never hand-place.

### Website plugin row
"ExcelEMFixes v45 -> v46. Row note: Gear sets: quest-line sets now activate
automatically when their expansion pack goes live (auto-register, rechecked
every minute); milestone grant spacing is now computed from each line's loaded
quest count. Folded fix: /gearsets sweep reply counts pieces still being verified."

### README-gear-sets v46 addendum (replaces staged addendum wording)
"**What changed in v46?** Gear sets now switch themselves on when their
expansion pack goes live. Every set ships ready, and the plugin rechecks
the pack's live state every minute: once a pack is released, its set's
bonus starts working within a minute for anyone wearing all 4 pieces —
no extra step, nothing for players to do. A set whose pack is not live
gives no bonus.
**Which sets does that affect?** All nine quest-line sets. Eight are live
today (Primis, Story Mode, the five Oasis sets, Goblin Kingdom). The
ninth, Trickster's (Yggdrasil), is ready and waiting: it turns itself on
when Yggdrasil releases.
**Anything else?** The /gearsets sweep reply now counts pieces that are
still being verified instead of leaving them out, so the number it
reports is the real number. A piece that is still being verified arrives
with a "You earned" message once its check finishes.
**What stays unchanged in v46?** The bonuses, the 5% cap, the 4-of-4
wearing rule, milestone earning (v45) — now spaced from each line's
loaded quest count — exactly-once granting, and every other module.
No player items or data change."

### Tips / menus corrected verdicts
Tips: NO new tip — unchanged, supported (no player action exists to teach).
Menus: NO menu change. Corrected basis: v46 adds no player command and no
per-player setting; /gearsets status additionally prints per-set pack state
(no console/op-only restriction is claimed — the build record does not state one).

## 5. Records-package manifest check (staged §5 vs actual packet-v46/ + build record)

Packet-v46/ actual contents at check time (8 entries): ExcelEMFixes-v46.jar
(910,300 B), INSTALL-PACKET.md (3,906 B), RECEIPTS.md (4,941 B),
config-v46-candidate.yml (132,399 B), live-pull/ (8 files: live v45 jar
898,461 B, config-LIVE.yml 131,396 B, release-state-LIVE.txt 709 B, 5 descriptor
files), mirror-boot-v46.log (144,726 B), mirror-boot-v46-attempt2.log (9,120 B),
mirror-boot-grep.txt (0 B), surfaces/SURFACES-V46-STAGED.md (3,843 B).

| Staged §5 entry | Finding |
|---|---|
| Jar "910,100 B / f100726a…" | STALE/WRONG — pre-carrier fold-in jar. Actual candidate: 910,300 B / 201b1742322cdf0af83f948a3d3ae680df561d927d1fdef56c7d5a38087f20e0. Deposit MUST use the installed jar and re-verify against INSTALLED-V46.txt at gate time. |
| src/ tree incl. PackBinding.java, PackBindings.java, PackState.java, grant/SweepOutcome.java, tests/GearSetAutoRegisterTest.java | All 5 named files EXIST (verified by find: src/src/excelemfixes/gearsets/{PackBinding,PackBindings,PackState}.java, src/src/excelemfixes/gearsets/grant/SweepOutcome.java, src/tests/com/winkreyes/excelemfixes/GearSetAutoRegisterTest.java). Path imprecision only: staged text implies gearsets/ directly under src/; actual root is src/src/excelemfixes/gearsets/. No file invented, none of the named files missing. |
| README.md, build.sh, run-tests.sh | Exist in emfixes-v46-gearsets-autoregister/. OK. |
| deploy/ + deploy-config-v29.yml + config candidate | Exist (deploy/ = 6 yml files; deploy-config-v29.yml present). Config candidate present in packet. OK. |
| "v46 carrier build record (owed… deposit blocker if missing)" | NOW EXISTS: BUILD-RECORD-V46.md (6,688 B, hash §1). No longer a blocker; deposit it under that exact name. |
| V46-FOLDIN-RECORD, SWEEP-REPLY-FIX-SPEC, STATE-CHECK | All exist (hashes §1). OK. |
| "packet dir holds only jar, config, live-pull/, surfaces/" | STALE — packet now also holds INSTALL-PACKET.md + RECEIPTS.md (which §5 lists separately, OK) AND mirror-boot-v46.log + mirror-boot-v46-attempt2.log + mirror-boot-grep.txt, which §5 MISSES entirely. ADD mirror-boot-v46.log (the mirror proof cited by BUILD-RECORD-V46.md) to the package; attempt2 log + empty grep file optional, name them if included. |
| INSTALLED-V46.txt / SELFTEST-V46 record | Correctly listed as gate-contingent; neither exists yet (see §2). Not invented — deposit only the real files after the gate. |
| SURFACES-V46-STAGED.md + SURFACES-V46-STAGING-RESULT.md | Exist. ADD this file (PUBLISH-READY-V46.md) + SURFACES-V46-PUBLISH-READY.md to the package list. |
| README-gear-sets.md = staged README byte-identical | Holds only if the §4 corrected addendum replaces the staged addendum at publish; deposit the CORRECTED text, not the staged file verbatim. |
| run-tests-v46.log | Exists at build-folder root (not in packet). OK as listed. |

Net: package list misses 1 required file (mirror-boot-v46.log), carries 1 stale
jar hash/size, 1 stale packet-contents note, and 1 minor src-path imprecision.
No wholly invented files found.

## 6. Publish checklist (updated, gate state at 18:10 CT Dec 1, 2026)

1. [ ] Gate: INSTALLED-V46.txt present — NOT YET. SELFTEST-V46 PASS present — NOT YET. STOP until both hold; verify placed jar hash = 201b1742… (910,300 B) or deposit the differing installed jar.
2. [x] [PENDING-V46-RECORD] re-verification — DONE in §3 of this file; publish only the §4 corrected text.
3. [ ] What's New website + plugin row: one winkreyesvalley PR via Homebase git, pr-exists duplicate guard first, Pages deploy check after merge.
4. [ ] Guide knowledge/intents: build from live files, FILE as MANIFEST TEXT entry for the failsafe.
5. [ ] In-game What's New: confirm the already-filed PENDING (TEXT) v46 MANIFEST entry is placed post-install; verify from live ExcelWhatsNew changelog.
6. [ ] Records package: OPEN DRAFT PR in wrv-plugins, branch record/excelemfixes-v46-20261201, with §5 corrections applied; read back OPEN + isDraft.
7. [ ] README-gear-sets.md (corrected §4 addendum) ships inside the records package.
8. [ ] Record publish in a SURFACES-V46 publish-result file with per-surface verdicts + PR numbers/links.

Follow-on still owed beyond this deliverable: the publish pass itself (steps 3–8),
blocked solely on the §2 gate (failsafe install + EM-world self-test). A D228 drop
for it was written by this lane at finish (see return summary).
