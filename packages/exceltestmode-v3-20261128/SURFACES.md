# SURFACES — ExcelTestMode v3

ExcelTestMode is an operator-only fleet testing tool. It has
NO player-facing surfaces:

- No website row or What's New entry (website or in-game).
- No Guide knowledge/intents, no rotation tips, no menus.
- Nothing a player can see changes: with an empty players
  list the plugin is indistinguishable from absent, exactly
  as v1/v2 were in their shipped state.

Owed WITH the install (same pass, per standing practice):

1. GitHub release "ExcelTestMode v3" on the wrv-plugins repo
   with ExcelTestMode-v3.jar attached (SHA-256
   aa21352cd50acca12eb85dc5a9c4e6245e10915733fb7efa9d42ae6016b6187d)
   and a detailed changelog stating, in plain language:
   - v2's gain suppression (and floor) never engaged when the
     server booted with the shipped config (enabled: false):
     onEnable returned before registering anything, while
     /testmode kept accepting toggles through Bukkit's
     default command executor and reported ON — proven live
     Nov 28, 2026 (Lane 26: digs paid in full, no suppression
     log) and reproduced in the rig.
   - The v3 fix: settings always load, the executor is
     registered explicitly, the plugin ships armed at boot
     (enabled: true) with an empty list, enabled: false +
     restart is a dormant hard off whose command refuses
     toggles with the reason, the floor and the hooks read
     one isTestPlayer predicate, and /testmode status can no
     longer crash.
   - Unchanged from v2: the floor, the three gain hooks and
     their event points, the damager-exclusion for EliteMobs
     kill rewards, and the suppression log format.
2. The wrv-plugins records package updated with this lane's
   RECORD.md (~/workspace/testmode-v3-20261128/RECORD.md).

To be fired as a D228 follow-on drop by the installing lane /
parent seat when the install lands.
