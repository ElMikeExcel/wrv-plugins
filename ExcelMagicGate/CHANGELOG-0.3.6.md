# ExcelMagicGate 0.3.6 — changelog (Nov 30, 2026)

Build: EXC-MAGICGATE-0.3.6-WRV-20261130-01-loggate
Item: P-AUDIT-LOG-VOLUME-20261130 (server audit log-volume fix,
MagicGate leg). Evidence:
~/workspace/server-audit-20261130/LOG-VOLUME-KNOB-CHECK.md §2.

## The one change
- The watch-sweep reconcile summary (`Rank reconcile (watch
  sweep: ...)`, logged at INFO on every 60-second sweep,
  ~416 times in one day's log, including at 0 players online)
  is now logged only when the sweep changed something:
  stepped up > 0, demoted > 0, or demotions pending > 0.
- New config key `floor-reconcile.log-sweep-summary`
  (default `false`): set it `true` to restore the pre-0.3.6
  every-sweep INFO line.
- `lastSummary` still updates on every sweep, unconditionally,
  so `/magicgate status` ("Last reconcile:") and
  `/magicgate reconcile` are unchanged.

## Provenance
Built directly on the actual 0.3.5 source tree
(~/workspace/wand-hardening-20261124/work/build-0.3.5-mg/):
a pristine rebuild of that tree is byte-identical to the live
0.3.5 jar (255,175 B / SHA-256 1e26c13e...), so the 0.3.5
wand-loss safety net (WandLossNet + the
`wand-owner-repair.restore-missing-bound` config block) is
carried in full — verified present in the 0.3.6 jar.

## Tests
330 passed / 0 failed (325 carried from 0.3.5 + 5 new checks
pinning the log-gate decision: silent on no-change with the
flag off; logs on step-up, demotion, pending demotions, or
flag on). Deterministic build: two builds byte-identical.
