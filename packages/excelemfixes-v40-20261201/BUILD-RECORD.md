# GEAR SETS v1 — BUILD RECORD (Leg 1 verdict + Leg 2 partial build)

Wink Reyes Valley · Dec 1, 2026 · Worker lane for Board Supervisor run 1287
(D228 drop-1796103400000; v1 un-held by Mike Nov 30, 2026, 11:36 PM CT)

## LEG 1 — Post-cast stamina/mana GRANT path: verdict NO (not supported)

**Question:** does a SUPPORTED path exist to GRANT class resource
(stamina/mana) to a player after a cast — granting, not modifying
cost or recovery — in EliteMobs 10.9.17 ACS?

**Verdict: NO.** The write method exists but is unreachable through
any supported surface. Resource-gain therefore CANNOT be a v1 proc
flavor; v1 falls back to the proven flavors (below), exactly as the
task brief directed. This extends, and does not contradict, the
Nov 30 cooldown spike: the spike proved no write path to cost or
recovery; this leg proves the same for grants.

### Structured evidence

Artifact: `~/workspace/class-guide-text-styles-20261129/live/EliteMobs-LIVE.jar`
SHA-256 `594c74bb9655281b7d027efb1a5751b20728cf07c5794ab6433e6391f2df5b58`
(the live 10.9.17 test build; matches BRIEF + SPIKE). Classes read
from the SHA-verified extraction at
`~/workspace/class-guide-text-styles-20261129/jarx/…/advancedcombat/**`
with a purpose-built class-file parser (fields + methods, access
flags), plus the prior javap map `AdvancedCombatModule.javap.txt`.
Fleet read surface re-read in full:
`…/emfixes-v39/src/src/excelemfixes/bedrockabilities/EmAcsGateway.java`
(reads only: `resourceSnapshot`, `abilityResourceSnapshot`,
`useAbility`, `hasActiveClass`, lineage/profile snapshots).

Class/method map:

| Surface | Finding |
|---|---|
| `resources.ClassResourceController` (public class) | Public writes exist: `grant(Player, double)`, `trySpend(Player, double)`, `open/close/discard/suspend`, `onDamageDealt/Received`, `onEffectiveHealing`, `onDamagePrevented`, `onTaunt` — all access `0x1` (public) |
| `AdvancedCombatModule` fields | The ONLY controller instance is `private final ClassResourceController resources` (access `0x12` = private final). Module has NO public fields at all |
| `AdvancedCombatModule` public methods (47 enumerated) | Reads + cast + XP only: `resourceSnapshot(UUID) → Optional<Snapshot>`, `abilityResourceSnapshot(Player, AbilitySlot)`, `useAbility(Player, AbilitySlot)`, `awardClassXp(Player, long)` (XP, not resource). No grant, no add-resource, no controller accessor |
| Whole-jar sweep (all ~6,091 entries) | ZERO methods anywhere return `ClassResourceController`; ZERO public fields of that type; the only classes referencing it are `AdvancedCombatModule`, the controller's own inner classes, and `presentation/actionbar/CombatHud` (display) |
| `abilities.EliteMobsAbilitySemantics$ResourceSink` | Public interface with `grant(Player, double)` — but NO class returns a `ResourceSink` or an `EliteMobsAbilitySemantics`; the sink is a lambda built inside `AdvancedCombatModule` capturing its private controller (javap line 198: `InvokeDynamic grant:(…ClassResourceController;)…ResourceSink`) and handed only to EM's internal semantics. Unreachable from outside |
| Addon API `api.classability.EliteClassAbilityService` | `registerAbility / bind / unbind / unregisterAbility / unregisterOwner / boundAbility / formIds` — registers a plugin's OWN abilities; nothing about built-in abilities' resources |
| Addon API `api.classability.ClassAbilityCast` (context handed to custom handlers) | Complete method list: `caster, active, abilityKey, formId, slot, classLevel, canTarget, aimedEnemy, enemiesNear, aimedLocation, damage, areaDamage, authorizeEffect, runLater, runTimer, onCancel` — NO resource read or grant method. Even a custom ability handler cannot grant resource |
| Internal use (javap) | `ClassResourceController.grant` is invoked exactly once in the tree: inside `AdvancedCombatModule`'s own ability-commit path, fed by `AbilityCommitEffects.resourceGrant()` (line 1064) — EM's built-in abilities granting themselves, not an external channel |

**Conclusion:** reaching `grant` requires reflection into
`AdvancedCombatModule`'s private field — expressly against the
fleet's gateway doctrine (EmAcsGateway: "No reflection, no
package-private state") and not a supported hook. **Gap reported
plainly: a "casting refunds resource" set bonus cannot be built
on EM 10.9.17.** Re-sweep on EM updates (standing line already
recommended by the spike).

## LEG 2 — Gear-sets module: PARTIAL build (bonus engine done, grant service owed)

Built on the v39 tree, copied to
`~/workspace/gear-sets-build-20261201/emfixes-v40-gearsets/`
(v39 sources untouched). Bonus types 1–2 ONLY (BRIEF §6.2);
fallback flavors used per the task brief: Speed II burst
(SPEED_BURST, amplifier 1), heal echo (HEAL_ECHO), damage mark
(DAMAGE_MARK). The banned wording appears nowhere in set lore,
theme lines, or config comments (checked: lore says what the
bonus actually does).

### Files changed (vs v39)

- NEW `src/src/excelemfixes/gearsets/GearSetDef.java` — a set as
  data (id, 4 piece names, dealt/taken fractions, proc kind +
  params, theme line). No pacing/cost field exists in the type.
- NEW `src/src/excelemfixes/gearsets/GearSetMath.java` — pure
  logic: name normalization, slot matching, 4-of-4 threshold
  (§6.1), damage maths, proc cooldown gate, and the §7 margin
  law enforced in code (all fractions clamped to ≤ 0.05).
- NEW `src/src/excelemfixes/gearsets/GearSetDefaults.java` —
  shipped registry: 9 sets. Piece display names read from the
  actual pack item files (Nov 30 inventory) for Eternity, all
  five Oasis sets, and Pontis Mille. Eternity TRIMMED TO THE
  MARGIN (§9 Q5): +5% dealt, the same cap as every set.
  Kingdom Miner's names are BRIEF-derived (pending file
  verification). Trickster's ships DISABLED (slot mapping not
  file-verified). Quest-line sets only (§9 Q1).
- NEW `src/src/excelemfixes/gearsets/GearSetsModule.java` —
  FixModule + Listener: equip cache (inventory-close / join /
  5 s refresh, EM ItemSetRefresher shape), damage-dealt boost
  and damage-taken reduction at HIGH on the event's own damage
  (meleemitigation shape), on-hit procs with per-player
  cooldowns, mark tracking with glow + expiry.
- `src/src/excelemfixes/ModuleRegistry.java` — one line added.
- `src/config.yml` — `modules.gear-sets` block appended with all
  9 sets as config data (config overrides defaults by set id).
- NEW test `src/tests/com/winkreyes/excelemfixes/GearSetsTest.java`.
- `build.sh` — output renamed to ExcelEMFixes-v40.jar.

### Test / build results (structured)

- Full build: `bash build.sh` → SUCCESS.
  `ExcelEMFixes-v40.jar`, 829,928 bytes,
  SHA-256 `e6ce75283525a2254feba0d450b8b52ce2872e997f0bf2be3e2a4f7fea7a0f61`.
- GearSetsTest (plain JVM): **18 passed, 0 failed** — covers
  9-set registry, all-five-Oasis, well-formedness, 5% margin cap,
  Eternity trim, 4-of-4 activation, 3-of-4 denial, colour-code
  name matching, dealt/taken/mark maths, proc gate, disabled
  set never activating.
- Config: `src/config.yml` parses as YAML; `modules.gear-sets`
  present, enabled, 9 set blocks, 5 Oasis.
- NOT run: the full v39 test-suite bundle (run-tests.sh) and any
  mirror/lab server load — owed, see PUSH-NOTES.

### What remains (banked in PUSH-NOTES.md, same folder as the build)

1. §6.3 grant-on-completion + retroactive sweep + /bossrewards
   routing — NOT built. This is the other half of v1.
2. Mirror/lab load proof of the v40 jar.
3. Kingdom Miner's + Trickster's piece names verified from pack
   files; Trickster's enabled only after that.
4. Same-pass surfaces (Guide / website / What's New ×2 / tips /
   menus), records package, Marvin follow-up — follow-on drops
   written (D228).

**No install, no filing** — the build is incomplete (grant
service owed), per the task's filing condition.

---

## ADDENDUM — v1 COMPLETED (Dec 1, 2026, Supervisor run 1288)

The grant service (§6.3) is built, the full regression bundle is
green, and the mirror load proof passed. Full record:
GRANT-SERVICE-RECORD.md (same folder). New jar: 847,573 bytes,
SHA-256 4d74e36a53bdebf730c1f8dd7f458ddba21fba86541c925c7844f32213d0ca8b
(supersedes the bonus-engine-only jar in PR #339; the records
follow-on updates that PR). Kingdom Miner's verified unchanged;
Trickster's names verified + fixed, set stays disabled pending
its release pass. Still owed before install: a BossTrial-equipped
rig proof of a real grant dispatch.
