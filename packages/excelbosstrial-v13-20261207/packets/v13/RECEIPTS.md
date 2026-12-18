# RECEIPTS — ExcelBossTrial v13 (emlootlevel grantclaim form)

## Live-premise receipt (same-day, Dec 7, 2026)
- Claim: live jar is plugins/ExcelBossTrial-v12.jar, 513,124 B,
  SHA-256 5fce11b99ed5e0712fc2768ea19ad30cfe727b6eaca323023ab9bad031caebc0.
- Receipt: bridge router `bridge run` PowerShell Get-FileHash on
  DESKTOP-IL05DQR, run by the build lane Dec 7, 2026 ~10:12 CST:
  output line "ExcelBossTrial-v12.jar 513124
  5fce11b99ed5e0712fc2768ea19ad30cfe727b6eaca323023ab9bad031caebc0".
- Corroboration: origin evidence
  ~/workspace/jester-retro-grant-20261207/EVIDENCE-FO-DROP-1796623180880.md
  (Dec 7, 2026) probed live the same day: ExcelBossTrial v12 enabled,
  RCON list 0/10, guild OPEN 5 of 5, SEVERE 0.

## Candidate receipt
- ExcelBossTrial-v13.jar in this packet folder: 518,824 B,
  SHA-256 a37a2f2627a210a766f0fba815913de2bc0af7ca8e73db34af06b8fe0fb18fc9.
- Deterministic build: two independent packagings (pkg1, pkg2 in the
  build folder) are byte-identical, same SHA-256 above.
- Build folder: ~/workspace/retro-grant-route-20261207/
  (src-v12 = live v12 source, src-v13 = patched source,
  patch.py/patch2.py/patch3.py = the exact patch steps).

## Mirror-proof receipts (build folder rig/, Dec 7, 2026)
- rig/boot3.log: v13 enabled, build EXC-BOSSTRIAL-v13-WRV-20261207-01-rg13;
  grantclaim emlootlevel grants at level 3 and level 14 logged.
- rig/verify_ledger.py output on rig team-rewards.dat: checksum OK;
  2 claims, units carry elitelevel=3 and elitelevel=14, custom_item_id
  GK_loot_BO_staves.yml; 2 once-scopes recorded.
- rig/boot1.log: refusals LEVEL (level 0), KEY (key containing '/'),
  UNKNOWN_LOOT (unknown file); legacy emloot grant still succeeded.
- Unit harnesses: run-tests.sh over src-v13, Dec 7, 2026:
  "HARNESSES: 108 passed, 0 failed".
