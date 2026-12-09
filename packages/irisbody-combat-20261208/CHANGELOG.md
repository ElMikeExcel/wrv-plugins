# IrisBody — Combat Mode changes (Dec 8, 2026)

Deposit of the IrisBody client-mod combat changes that pair with
ExcelTestMode v6 Combat Mode (packages/exceltestmode-v6-20261208).
No AI attribution, per owner rule.

## What changed

### Combat tracker (BodyCore.java, aim.js port)
- Per-tick combat tracker running inside the body at game-tick rate:
  target tracking with bounding-box reach checks, velocity lead on
  moving targets, range and aim gates before every swing, and
  named-target preference when a target name is supplied.
- Target filter: LivingEntity only — non-living entities are never
  swung at.
- Gated direct entity attacks: a swing happens only when the tracker
  confirms the target is in reach and in the aim cone on that tick.
- New control verbs: combat_start, combat_status, combat_cancel.
  Each combat run is tracked by id with a swing/damage record the
  controller can poll (combatHistory).

### Accuracy dial
- combat_start accepts an accuracy percentage; at 100 the tracker
  takes every gated shot, below 100 it deliberately withholds swings
  at the set rate (seeded RNG, combatRng), so measured hit rate
  tracks the dial.

### Combat Mode arming (ExcelTestMode v6 pairing) — the safety core
- The body NEVER arms itself. ExcelTestMode (server side, Test Mode
  listed players only, default OFF, session-scoped) arms/disarms
  combat; the body mirrors that state by scanning the chat tail for
  ExcelTestMode's ARMED / DISARMED markers (scanChatForCombatMarker).
- requireCombatArmed: combat_start is refused unless the newest
  marker says ARMED. A caller-supplied accuracy value is ignored —
  the accuracy the body honors comes only from the ARMED marker.
- Disarm on leave world: leaving the world clears combatArmed and
  the last marker (session-scoped, never persisted), and logs
  "Combat Mode disarmed (left world — session scoped)".
- Dead-man's switch unchanged and still supreme: controller
  heartbeat loss stops combat and all movement.

## Proof (staging, paired with ExcelTestMode v6)
- combat-proof-v6paired: all_pass=true — C1 arm@100, C2 target
  filter, C3 zombie swings=4 dmg=19.82, C4 ender dragon swings=10
  dmg=22 (hp 197.25 -> 175.25), C5 accuracy50 swings=27
  gated_accuracy=23 ratio=0.54, C6 disarm refusal PASS.

## Build
- IrisBody-0.1.0.jar, 26.3 Fabric client, javac --release 21 via
  source/build.sh (no Gradle/Loom; 26.3 client is unobfuscated).
- This jar supersedes the e07d7e27 chase-fix build recorded earlier
  on Dec 8; it is the current build/ output of the deposited source.

— Mike (WRV)
