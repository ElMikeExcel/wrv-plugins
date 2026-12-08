# Binder v14 C1 — Phase Carry (ExcelBossTrial)

## What is this?
A fix in ExcelBossTrial (the Binder of Worlds boss-trial plugin) so that an
EliteMobs phase transformation no longer resets the trial. When the dragon
transforms (level 150 → 160 → 170 → 180), EliteMobs replaces the dragon
entity with a successor entity. Before this fix, the trial treated that
successor as a brand-new battle: it finished the old battle and registered
a fresh Phase 1 fight, wiping the trial's progress at every transformation.

With C1, the trial recognises the successor as the **same trial** and
carries its state across: current phase, waves already fired, and death
state all survive the swap.

- Change: commit `d4b13ff` in this tree (`src-v14`), parent baseline `b0336db`
- File changed: `src/com/winkreyes/excelbosstrial/dragon/DragonChapter.java` (+20 lines)
- Test added: `tests/com/winkreyes/excelbosstrial/dragon/PhaseCarrySwapTest.java` (19 checks)

## How does it work?
In `DragonChapter.reconcile()`, before the old finish-then-fresh path, a
carry branch now runs when all three conditions hold:

1. A battle is live (`hasBattle`)
2. The successor dragon is not already tracked
3. The old dragon's death was never seen (`deathSeen` is false)

The gate is `ElitePhaseCarry.shouldCarry(...)`. On carry, the code calls
`TrialStateMachine.transferTo(successorUuid)`, saves state, logs the carry,
and falls through to the normal tracked-dragon repair.

## What does NOT happen on a carry?
- No `finishBattle` — `completedBattles` does **not** advance
- No fresh Phase 1 `startBattle` registration
- No phase-beat reset
- No anchor re-registration
- No "open" voice line (the trial does not re-announce itself)

## What stays unchanged?
- Seen-death path: if the old dragon's death was seen, there is no carry —
  behaviour is byte-identical to before.
- No-battle path: no live battle means no carry.
- Already-tracked successor: no carry.
- Out of scope and untouched by C1: the pool clamp (row B), the "gone"
  close (row C2), the EliteMobs exemption (row D), and packaging.

## How do I use it?
Nothing to configure and nothing for a player to do. The carry is automatic
whenever a Binder trial dragon undergoes an EliteMobs phase transformation
mid-battle. Server operators install it like any other ExcelBossTrial build
update (via the normal install queue); there are no new config keys.

## Requirements / costs
- Requires the existing ExcelBossTrial v14 canon tree and EliteMobs phase
  transformations (150→160→170→180). No new dependencies, no cost, no
  permissions changes.

## What happens to players' items / progress?
Nothing is taken or reset. In fact the opposite: a trial in progress keeps
its phase and wave progress across a transformation instead of restarting
at Phase 1. A carried trial's eventual lethal blow is handled as the one
real death (`ALLOW_DEATH`), not a phase flip.

## How do I turn it off?
Revert commit `d4b13ff` (or remove the carry branch in
`DragonChapter.reconcile()`). The pre-C1 behaviour — finish the old battle
and register a fresh Phase 1 trial on the successor — returns exactly.

## How was it verified?
- Baseline gate before editing: 111 sources compile, 108/108 test harnesses pass.
- Gate after editing: 111 sources compile, **109/109 test harnesses pass**.
- `PhaseCarrySwapTest`: **19 passed, 0 failed** — a simulated swap keeps one
  trial identity into Phase 2 (waves mask `0b011`, death state intact),
  chained 150→160→170→180 swaps stay one trial, and the gate stays shut on
  seen death, no battle, and already-tracked successors.

Full evidence: see the fleet evidence write-up for
`BINDER-V14-C1-CARRY-20261208` / follow-on task `FO-DROP-1796713991259`.
