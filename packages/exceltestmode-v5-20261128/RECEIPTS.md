# RECEIPTS — ExcelTestMode v5 (G1 live-premise pulls)

Pulled read-only via the bridge router (all transports
up at pull time), Sat Nov 28, 2026, ~8:16 PM CT.
Copies in pull-g1/.

- Live jar plugins/ExcelTestMode-v4.jar =
  26,940 B / SHA-256 859f6f3884ead7243b91f7da5cfb3db9
  e67fc26bee411862f9b7cc77df091774 — byte-identical to
  the v4 candidate as installed Nov 28, 2026.
- Live config plugins/ExcelTestMode/config.yml =
  9,269 B / SHA-256 3acd656fec442796416b840075055951b
  47fb7b51515f331f7faf34d81225cf9 — byte-identical to
  the v4 deploy config; enabled: true, floor-hp: 2.0,
  block-downed: true, players: [] (empty at pull time;
  the Nov 28 session's listing was toggled OFF at
  18:23 CT close-out, per the live log).
- Death evidence (diagnosis sources, same route):
  live log logs/2026-11-28-9.log.gz (TEST-MODE ON
  17:59:30, death 18:03:22, TEST-MODE OFF 18:23:22)
  and ExcelProtect players/_MikeExcel-2026-11-28.jsonl
  (17:58 damage incidents to health_min 0.24; health 1
  location samples 18:00:53-18:02:53; player_death
  18:03:22 with NO 18:03 damage incident). Full
  analysis in ../RECORD.md.
