# README Q&A supplement — ExcelEMFixes v64 / v65 / v70 / v71
Staged by the v64-v71 surfaces audit (Dec 6, 2026) for fold-in
by the v70/v71 records-deposit follow-on. The cumulative v71
source README documents none of these four versions' changes
(grep verified Dec 6, 2026: no fall-classification API section,
no quest auto-register section, no endgame-band or Goblin-band
assertion section; the farmable registry Q&A is mislabelled
"(v65)" in the v71 tree — that content is v66).

## v64 — fall classification + MakersMark 0.1.8
**What changed?** The main class carries the fall
classification API (isFallSoftened / farmFallDamagePercent,
delegating to the reward-guard module), restoring the
hand-off the v59 RewardGuard fold removed; the skill-nudge
tie break is deterministic (alphabetically first skill on an
exact tie). ExcelMakersMark 0.1.8 binds ExcelEMFixes first
for milestone fall credit.
**How do I know it is working?** Boot line: "Milestone credit
uses ExcelEMFixes fall threshold 50%". If it ever reads
UNAVAILABLE, milestone fall credit is unclassified — a bug.
**Player impact / cost / off switch?** None in play;
milestones, kills and rewards unchanged. No toggle.

## v65 — quest XP generic quest discovery
**What changed?** The quest-xp module scans the live
customquests folder at every enable and auto-registers any
quest file not already in its table (disabled quests and dev
artifacts skipped, logged). First live boot: 240 discovered,
241 in table.
**Why?** A new pack's quests pay quest XP from day one
without a hand-maintained registration list.
**Player impact / cost / off switch?** Amounts, targets and
/questxp unchanged. No player toggle; module switch only.

## v70 — final endgame bands asserted
**What changed?** The bundled expansions-releases data
asserts M-27 Diamond League Arena 100-200 (floor 100), M-28
Vampire Manor 120-140, M-29 Binder of Worlds 140-180. The
bands tile; completing a pack yields entry gear for the next.
**Player impact?** None today — release order and timing
unchanged; the bands were already the published Roadmap /
Progression / Guide values, now asserted in the data the
releaser reads. Boot proof: RECONCILE rows 57, drift 0.

## v71 — Goblin Kingdom band asserted
**What changed?** M-11 Goblin Kingdom's band is asserted in
the same bundled data as levels 1-10 (floor 1), closing the
last UNKNOWN in the teleporter/band census (9 of 9).
**Player impact?** None — data-only; the realm and its quest
chain work exactly as before.
