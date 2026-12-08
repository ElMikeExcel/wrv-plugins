# Changelog - ExcelBossTrial v14 (Dec 8, 2026)

The Binder of Worlds phase fix. Four changes over v13:

- Phase carry (C1): when EliteMobs transforms the Binder
  dragon (level 150 to 160 to 170 to 180), the trial now
  carries across the swap as ONE trial - phase, waves
  already fired and death state survive - instead of
  finishing the old battle and registering a fresh phase-1
  fight at every transformation.
- Pool clamp (B): dragon health-pool math is clamped at
  the 90,000 ceiling, so the observed overflow pool
  (1127428915200.0) cannot recur.
- Carried-close suppression (C2): a carried encounter is
  no longer closed seconds later as "gone from its loaded
  area".
- Tester cap exemption (D): gated TEST INSTRUMENTATION
  only - config testmode.cap-exempt, default off, tester
  list empty by default, and BOTH the in-game tester tag
  and a listed account are required before any per-hit
  cap bypass applies. Real players are never exempt.

Unchanged: every grantclaim form, all other chapters,
all config and data formats. Claims and trial state
stored by v13 stay valid under v14.
Build: EXC-BOSSTRIAL-v14-WRV-20261208-01-bv14.
Tests: 112/112 harnesses pass, 0 failures.
