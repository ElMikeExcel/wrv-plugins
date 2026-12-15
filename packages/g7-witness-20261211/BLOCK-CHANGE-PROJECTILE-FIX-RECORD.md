# IrisWitness 1.1.0 — BLOCK_CHANGE transform + projectile DAMAGE fix (Dec 11, 2026)

Task chain: audit FO-DROP-1797021398858 -> fix FO-DROP-1797028168654 -> this deposit FO-DROP-1797034980670.

## Problem
1. US3 (block transform): hoe-tilling and similar in-place block transforms never fire
   BlockPlaceEvent, and Bukkit has no generic block-transform event, so the witness
   emitted no line for them. The US3 probe expectation could never be judged Full.
2. Ranged DAMAGE: EntityDamageByEntityEvent's damager for a player-shot projectile is
   the projectile, not the player, so the witness's player-only DAMAGE branch missed
   every ranged hit.

## Fix (WitnessListener.java, +64 lines vs the JUMP-handler canonical)
- BLOCK_CHANGE on transform use: onTransformUse (PlayerInteractEvent, MONITOR,
  RIGHT_CLICK_BLOCK) checks isTransformUse(tool, block) — hoes on dirt/grass/coarse/
  rooted dirt/dirt-path, shovels on grass/dirt/coarse/rooted/gravel/sand, axes on
  logs/wood/stems/hyphae/bamboo — captures the pre-use block type, re-reads the same
  block 1 tick later, and emits `BLOCK_CHANGE ... from=<before> via=transform
  item=<tool>` ONLY when the type actually changed (no false lines for denied uses).
  The existing BlockPlaceEvent BLOCK_CHANGE emit is unchanged.
- DAMAGE via=projectile: when the damager is a Projectile whose shooter is a Player,
  emits `DAMAGE target=<type> amount=<final> via=projectile projectile=<type>
  cause=<cause>` attributed to the shooter.
- No regression: the Dec 11 PlayerJumpEvent JUMP handler (MV4) is carried in this
  source; IrisWitness.java is byte-identical to the 1.0.0 deposit.

## Build + verification (FO-DROP-1797028168654, attempt 5 verified 2026-12-11)
- Compiled against Paper API 1.21.4, javac --release 21, JDK 25.
- build/IrisWitness-1.1.0.jar: 12,382 B, sha256 01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06.
- Class strings verified in the compiled jar: BLOCK_CHANGE, via=transform,
  via=projectile, isTransformUse, onTransformUse, JUMP, DIRT_PATH.
- WitnessListener.java sha256 37906b7b8ec85f5dd49e497c528edbc5db2c3c4d45181330bcfe56b2314c4eca.
- plugin.yml version is now 1.1.0 (witness-plugin/plugin.yml and
  witness-plugin/src/main/resources/plugin.yml).
- The 1.0.0 jar (d51e672a) is retained in build/ as the historical deposit; 1.1.0
  supersedes it for mirror use. Mirror install of 1.1.0 is a separate filed follow-on
  (install packet + MANIFEST), not part of this deposit.

## What stays unchanged
Observe-only (MONITOR priority, never cancels/modifies), mirror only — never the
live server. No gameplay, economy, or permission behaviour changes.
