# RECEIPTS — ExcelBossTrial 0.5.10 live-premise receipts (same-day, Dec 3, 2026)

Pulled Dec 3, 2026, ~3:18 AM CT from the LIVE server tree
`D:\muse-servers\wrv` via the bridge router (copy). Local copy kept in
`~/workspace/farmable-sets-build-20261203/receipts-live/`.

| Live file | Bytes | SHA-256 |
|---|---|---|
| plugins/ExcelBossTrial-0.4.1.jar (the live file NAME; its contents are 0.5.9) | 502,634 | dae545f1a4770b3d2172d85aa81c89fd5c471eca28c6fffa135ed48b1be18a4f |

The live hash equals the 0.5.9 candidate hash in the Nov 24, 2026 build
record byte for byte, so the live premise is ExcelBossTrial 0.5.9 running
from a jar file named ExcelBossTrial-0.4.1.jar. The mirror boot confirmed
the same layout in the Dec 3, 2026 02:30 snapshot: leaving the 0.4.1-named
jar in place next to the 0.5.10 jar makes Paper log an ambiguous-plugin
ERROR, so the install MUST remove or rename the 0.4.1-named jar (the
packet's steps do exactly that, keeping it as the rollback backup).
