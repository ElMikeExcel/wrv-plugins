# SURFACES — ExcelTestMode v4

ExcelTestMode is an operator-only fleet testing tool. It has
NO player-facing surfaces:

- No website row or What's New entry (website or in-game).
- No Guide knowledge/intents, no rotation tips, no menus.
- Nothing a player can see changes: with an empty players
  list the plugin is indistinguishable from absent, exactly
  as v1/v2/v3 were in their shipped state. The one new
  player-visible string is in the /testmode ON message a
  listed test player receives ("ExcelDowned cannot down
  you while you are listed") — operator-session surface
  only, not a gameplay surface.

Owed WITH the install (same pass, per standing practice):

1. GitHub release "ExcelTestMode v4" on the wrv-plugins repo
   with ExcelTestMode-v4.jar attached (SHA-256
   859f6f3884ead7243b91f7da5cfb3db9e67fc26bee411862f9b7cc77df091774)
   and a detailed changelog stating, in plain language:
   - Mike's ruling (Nov 28, 2026): while a player is in
     test mode, ExcelDowned must never down them, not even
     in multi-hit maulings at the health floor.
   - Why v3 could not promise that: ExcelDowned downs a
     standing player when the damage event it reads at
     HIGHEST priority has final damage at or above the
     player's current health (verified against the live
     ExcelDowned 1.0.5 jar; the check ignores absorption
     and its enter event is not cancellable, so there is
     no veto to hook). v3's floor handler shared that
     HIGHEST priority, so registration order decided
     whether the clamp or the downing read the number
     first, and a listed player at the floor carrying
     absorption could be clamped to an allowance that
     still met their bare health.
   - The v4 fix: a pre-emption clamp at HIGH (one full
     priority before ExcelDowned's read) applying a
     combined cap — the v3 floor allowance and a
     downed-safe cap just below the player's health take
     the tighter of the two — so the number ExcelDowned
     reads is always strictly below health and its
     lethal test is false. The HIGHEST clamp is kept as
     the final-price pass. New config toggle
     block-downed (shipped true); off restores exact v3
     behavior for sessions deliberately testing
     ExcelDowned itself.
   - Unchanged from v3: the activation model, the floor
     math, the three gain hooks and their event points,
     the damager-exclusion for EliteMobs kill rewards,
     and the suppression log format.
2. The wrv-plugins records package updated with this lane's
   RECORD.md (~/workspace/testmode-v4-20261128/RECORD.md).

To be fired as a D228 follow-on drop by the installing lane /
parent seat when the install lands.
