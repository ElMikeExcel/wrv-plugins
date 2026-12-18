## PENDING — ExcelEMFixes v88 (Rewards Inbox view choice) — Dec 10, 2026

**Candidate:** ExcelEMFixes v88

# INSTALL PACKET — ExcelEMFixes v88 (Rewards Inbox view choice)

Filed Dec 10, 2026 by fleet worker
NX-P-REWARDS-INBOX-V88-VIEWCHOICE-20261210-DESK-INSTALL-PACKET-MANIFEST-FOR-EXCELEMFIXES-V88-JAR
(attempt 1). NOT installed by the filer.

## GATE — DO NOT INSTALL UNTIL THE MIRROR TEST PASSES

The mirror test of this exact jar is still owed and is filed as a
follow-on session task (both views x both platforms, with and
without TapDetails present). This packet may only be installed
after a mirror-test evidence file for jar SHA-256
7ee126863ceb2388... records: the inbox opens in chest view and
list view on Java AND Bedrock, the View button switches views and
the choice persists per player, list view with TapDetails shows
details on first tap and claims only on Select, and list view
without TapDetails claims directly as in v87. Until then this
entry stays PENDING-HELD on that evidence.

## Why

v87 gave every player one Rewards Inbox (/rewards), but the view
was fixed by platform: a chest screen on Java, a list form on
Bedrock. v88 lets each player pick: a **View** button inside the
inbox switches between chest view and list view, and the choice
is remembered per player (Java players start on chest view,
Bedrock players on list view). In list view, when the TapDetails
plugin is installed (live since Dec 10, 2026), the first tap on a
reward shows its details and only the separate **Select** button
claims it; without TapDetails a list tap claims directly, exactly
as in v87. Chest view is unchanged. Display only: storage and
each source's existing claim path are unchanged (the v86
protected delivery files are byte-identical, asserted by the
wiring test).

## Source of record

Reviewed tree: ~/workspace/rewards-inbox-v88-20261210/claude-v88-tree/
Substance evidence: ~/workspace/rewards-inbox-v88-20261210/EVIDENCE-MINIMAL.md
(parent task P-REWARDS-INBOX-V88-VIEWCHOICE-20261210, attempt 12)

- ExcelEMFixes-v88.jar — SHA-256
  7ee126863ceb23881eb686c50b69ad1a1a7400b15d18e68bf46b7943e4eb3506
  (1,542,021 bytes; copy in this packet folder, hash verified at
  filing time; canonical VM build, deterministic — two
  consecutive builds byte-identical)
- Verification (canonical VM library set, per EVIDENCE-MINIMAL.md):
  run-tests-rewardsinbox.sh — RewardsInboxHarness 83/83 PASS,
  RewardsInboxWiringTest 36/36 PASS (includes v86-byte-identical
  protected delivery paths: ExcelDropsModule/StateStore/Delivery,
  gearsets ClaimRouter/ClaimVerification/GearSetGrantService/
  VaultService/FarmableGrantService).

## What changes at install

- Jar swap: live ExcelEMFixes v87 jar -> v88 jar in this packet
  folder. Predecessor held aside as .bak.
- CONFIG PLACEMENT (keys only — NO wholesale replacement): in
  live plugins/ExcelEMFixes/config.yml, under the existing
  `modules.rewards-inbox` section, add `view-toggle: true` if
  absent (the only new key vs v87; it sits after the existing
  rewards-inbox keys, per the reviewed tree's src/config.yml).
  Leave every other line untouched.
- NO ExcelMenu change: the rewards_inbox.yml drop-in installed
  with v87 is byte-identical to the v88 tree's copy (verified at
  filing time). Do not re-place it.
- NO TapDetails change: TapDetails 1.0.0 is already live; v88
  only soft-depends on it (plugin.yml softdepend, reflection
  bridge — the module works with or without it).

## Install notes for the window

- Standard gated jar swap: window backup first (cap-at-6),
  emptiness 0/10 twice + immediately before the swap, pull-back
  hash EXACT vs this packet's jar SHA-256 above.
- Boot-verify (hard): boot Done line, SEVERE 0 attributable,
  "Enabling ExcelEMFixes v88", /rewards command registered,
  rewards-inbox module present, PlaceholderAPI expansion
  excelrewards registered, guild state unchanged.
- Self-test after install (our code — live player-style proof
  with screenshots, filed as its own follow-on,
  FO-DROP-1796964680168): /rewards opens on Java and Bedrock in
  both views, View toggle switches and persists, staged rewards
  show and claim, login line fires, ExcelMenu shows the waiting
  count.
- Rollback: restore the held-aside v87 jar + remove the added
  `view-toggle` config key, restart.
- Surfaces after install (filed as follow-ons, NOT in this
  packet): Guide knowledge + What's New copy (website AND
  in-game ExcelWhatsNew) for the v88 view choice. README already
  ships in the reviewed tree (v88 Q&A section).
