# IrisWitness — mirror-only probe witness plugin

What it is: a tiny Paper plugin that watches real server events and writes one
line per event to `plugins/IrisWitness/witness.log`:
`tick=<server tick> event=<NAME> player=<name> <details>`.
The G7 probe runner (`../runner/run_probe.py`) judges each IrisBody capability
probe ONLY from these lines, between the run's MARK START / MARK END lines —
never from the client's own account of itself.

Requirements/costs: Paper server (mirror only — never install on the live
server), Java 21, no dependencies, no cost. Build: compile the two classes in
`src/main/java/com/excelmc/iriswitness/` against the Paper API with
`src/main/resources/plugin.yml` at the jar root (the session follow-on carries
the exact build recipe used on the mirror).

How to use it: drop the jar in the mirror's `plugins/`, restart, then the
harness (console/RCON, op) may issue `/witness mark START <probe> run <n>` /
`/witness mark END ...` around a body run and `/witness snap <KIND> <player>`
for server-side read-back snapshots. Snapshots only READ state; they never
move, give, teleport, or perform any probe step.

Player items: the plugin is observe-only (MONITOR priority, never cancels or
modifies an event, gives/takes nothing). A player's items and world are
untouched by it.

How to turn it off: remove the jar from `plugins/` and restart; the only
leftover is `plugins/IrisWitness/witness.log`, which can be deleted.

What stays unchanged: everything else on the server — no gameplay, economy,
or permission behaviour changes. Commands default to op-only and exist for
the test harness, not for players.

## Update — version 1.1.0 (Dec 11, 2026, FO-DROP-1797028168654)
Two witness gaps closed (see ../BLOCK-CHANGE-PROJECTILE-FIX-RECORD.md):
- BLOCK_CHANGE now also fires for in-place block transforms (hoe tilling, shovel
  pathing, axe stripping): the listener compares the clicked block's type before
  the use and 1 tick later and emits `BLOCK_CHANGE ... via=transform` only when
  the type actually changed. This is what the US3 probe judges.
- DAMAGE now also fires for player-shot projectiles: a ranged hit is attributed
  to the shooting player and emitted with `via=projectile projectile=<type>`.
- The Dec 11 JUMP handler (PlayerJumpEvent, for MV4) is included; nothing else
  changed. Current jar: build/IrisWitness-1.1.0.jar, sha256
  01af694e9588874d0693adc91ef4fc5e30866115ac19219f7ea2e9fc27de2e06.
  The 1.0.0 jar remains in build/ as the historical deposit.
