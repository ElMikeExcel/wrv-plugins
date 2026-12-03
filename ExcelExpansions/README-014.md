# ExcelExpansions 0.1.4 — plain-language Q&A

**What is it?** The family server's expansion watcher. It tracks which
story packs are unlocked and, as players level up, opens new packs.

**What changed in 0.1.4?** Two things. (1) AUTO-RELEASE: when a ladder
pack's turn comes — the active players' levels pass that pack's own gate
(M-03 The Catacombs at 35, then +5 per pack up to Vampire Manor at 120)
and a strict majority of active players are at/above the gate — the pack
now opens BY ITSELF at the next watcher check (every 6 hours), one pack
per check, in storyline order. Mike ordered this on Dec 3, 2026; no tap
is needed anymore for ladder packs. (2) The /excelexpansions status
header now correctly says 0.1.4 (it used to say a stale "0.1.2").

**How do I use it?** Nothing to do. Ladder packs open automatically.
Other packs (fixed-band, seasonal) still work the old way: the plugin
shows Mike a card and he taps it.

**Requirements / costs?** None. No cost, no new permissions.

**What happens to players' items / progress?** Nothing is taken or
changed. A release only flips the new pack's content on (each file is
backed up first by the plugin). Already-released packs stay released;
seasonal packs (North Pole, Hallowed Haunt, etc.) stay on the calendar.

**How do I turn auto-release off?** Set `release.auto-release: false`
in plugins/ExcelExpansions/config.yml and restart — every pack goes
back to tap-only.

**What stays unchanged?** The ladder gates, the active-player rules
(played in the last 14 days AND more than 6 hours in that window; Mike
and Rylie never count), the 6-hour check cadence, and every other pack.

**Interim note:** until 0.1.4 is installed, a pack that is DUE under
these rules (including M-03 at its Dec 4 re-check, gate 35) is released
by the fleet manually, without asking Mike — same ruling, Dec 3, 2026.
