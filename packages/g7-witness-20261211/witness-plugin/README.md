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
