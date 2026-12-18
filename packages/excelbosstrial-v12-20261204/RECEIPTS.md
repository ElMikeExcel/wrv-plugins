# RECEIPTS - dependency-legs build/prep lane, Dec 4, 2026

## G1 live-premise pulls (bridge router, Dec 4, 2026, 07:41 UTC,
## chisel transport, no fallback used)
- plugins/ExcelEMFixes-v55.jar - live-pull/ExcelEMFixes-v55-live.jar,
  1,039,824 B, SHA-256 fcc0b9ca2c1feca48a50f5bf9414c01fa82073cb53387422d616ceb991f19b29.
  Byte-identical to the v55 packet candidate of record.
- plugins/ExcelBossTrial-0.5.11.jar - live-pull/ExcelBossTrial-0.5.11-live.jar,
  511,925 B, SHA-256 44da4b9cd122c90429b9810c9391fd66e875838b0e5dcfbce327440bda403f96.
  Byte-identical to the 0.5.11 packet jar in
  wrv-install-queue/packets/2026-12-03-bosstrial-0511-grantclaim-fmm/.
- plugins/ExcelProtect-0.1.17.jar - live-pull/ExcelProtect-0.1.17-live.jar,
  310,803 B, SHA-256 d217c84b2d9141eb09afa47d95fd90ebc07ff2d2706a9556d516feb67d27cd65.
  Byte-identical to the protect-0.1.17 build candidate of record
  (protect-logstore-build-20261130).

## Live plugin.yml lines (from the pulled jars, unzip -p)
- ExcelEMFixes v55: softdepend [EliteMobs, Geyser-Spigot, floodgate, Jobs,
  ExcelItems, Vault, mcMMO] - sibling seams NOT declared live. Premise holds.
- ExcelBossTrial 0.5.11: softdepend [ExcelGuildGate, Magic, GriefPrevention,
  EliteMobs, ExcelProtect, ExcelTrainingWheels, FreeMinecraftModels] -
  floodgate/mcMMO/Vault NOT declared live. Premise holds.
- ExcelProtect 0.1.17: softdepend [GriefPrevention, Vault, mcMMO, Magic,
  EliteMobs, WorldEdit, ExcelSummons] - Jobs NOT declared live. Premise holds.

## Bridge probe
- bridge status Dec 4, 2026 ~07:40 UTC: all 5 transports up
  (chisel/tailscale-ssh/panel-http/panel-cf/store-forward), 0 fallbacks.
