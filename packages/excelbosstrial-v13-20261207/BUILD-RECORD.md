# Build record — ExcelBossTrial v13

- Build folder: ~/workspace/retro-grant-route-20261207/ (src-v12 = live
  v12 source, src-v13 = patched source, patch.py/patch2.py/patch3.py =
  the exact patch steps, rig/ = mirror proof).
- Tests: house suite run-tests.sh over src-v13, Dec 7, 2026:
  108 harnesses passed, 0 failed, including the new
  GrantClaimEmLootLevelPlanTest.
- Mirror proof (Paper 26.1.2 rig, EliteMobs 10.9.14, live GK staves
  template): v13 booted clean (build rg13, SEVERE 0 attributable);
  emlootlevel grants at levels 3 and 14 landed in the claims ledger
  (verify_ledger.py: custom_item_id GK_loot_BO_staves.yml, elitelevel
  3 and 14, 2 once-scopes); a repeat grant logged ALREADY RECORDED;
  refusals proven for LEVEL (level 0), KEY (key containing '/'),
  UNKNOWN_LOOT (unknown file); legacy emloot grant still succeeded.
- Install: failsafe run 20261207-1022, Dec 7, 2026 — snapshot
  snapshot-12072026.1026, swap v12 -> v13, boot verify Done (56.986s),
  "ExcelBossTrial v13 awake: ENABLED", SEVERE 0, pull-back jar
  byte-identical to candidate. Full record:
  ~/workspace/wrv-install-queue/runs/20261207-1022-failsafe/RUN-RECORD.md
- Same-pass surfaces: in-game ExcelWhatsNew entry
  2026-12-07-bosstrial-v13-emlootlevel + ExcelGuide knowledge note
  (all-plugins-5) installed by failsafe run 20261207-1122; website
  What's New entry cl-bosstrial-v13-emlootlevel published with this
  deposit's companion website PR. README.md ships in the packet folder.
- Rollback: restore ExcelBossTrial-v12.jar (pre-install backup retained
  on Homebase); claims already stored by v13 stay valid (storage format
  unchanged).
