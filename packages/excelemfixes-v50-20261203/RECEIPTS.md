# RECEIPTS — ExcelEMFixes v50 live-premise receipts (same-day, Dec 3, 2026)

Pulled Dec 3, 2026, ~3:18 AM CT from the LIVE server tree
`D:\muse-servers\wrv` via the bridge router (copy). Local copies kept in
`~/workspace/farmable-sets-build-20261203/receipts-live/`.

| Live file | Bytes | SHA-256 |
|---|---|---|
| plugins/ExcelEMFixes-v49.jar | 915,630 | 4b6c9dee4b2bb076ff440aad9d143f988fcfa256f81155322d95a5e7387e3b47 |
| plugins/ExcelEMFixes/config.yml | 132,399 | 3f81e558be29694d40b3556e8880699c7aa63d79fd3758be969fe4a1b009c9b1 |
| plugins/ExcelWhatsNew/changelog.yml | 165,843 | 154fe407bb6bc6e9fcb9a3e6b542df9e3c4d55457ed92eac406fef8095b963b3 |
| plugins/ExcelTips/tips.yml | (see build record) | c3076319dcb1226ae7d5485e15003ece564b40e27b8d9f8ff02c312c6b051924 |

Config premise: the packet config.yml is the LIVE config (pulled above)
with ONLY the gear-sets section advanced to the v50 candidate (comments
plus the farmable-grants and vault blocks). Verified by diff: the merged
file differs from the live config in exactly those v50 lines and nothing
else, so placing it preserves every live WRV value elsewhere in the file.
