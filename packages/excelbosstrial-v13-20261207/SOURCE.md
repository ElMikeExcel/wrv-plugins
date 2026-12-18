# Source — ExcelBossTrial v13 (grantclaim emlootlevel form)

- Plugin: ExcelBossTrial v13, build EXC-BOSSTRIAL-v13-WRV-20261207-01-rg13
- Built: Dec 7, 2026. Installed: Dec 7, 2026, failsafe run 20261207-1022
  (boot-verified: "ExcelBossTrial v13 awake: ENABLED", SEVERE 0).
- Jar: ExcelBossTrial-v13.jar, 518,824 B, SHA-256
  a37a2f2627a210a766f0fba815913de2bc0af7ca8e73db34af06b8fe0fb18fc9
  (deterministic: two independent packagings byte-identical).
- Source tree: src/ in this package is the exact patched v13 source
  (src-v13 from the build folder ~/workspace/retro-grant-route-20261207/),
  produced from the live v12 source by patch.py, patch2.py, patch3.py
  (also included in this package). Source diff vs v12 is exactly 5 files:
  ExcelBossTrial.java, TeamClaims.java, core/BuildInfo.java,
  core/GrantClaimPlan.java, emloot/EmLootGateway.java, plus plugin.yml
  version/description.
- Publication claim: PENDING at deposit time — filled in by the amend
  commit once the record PR number is known.
