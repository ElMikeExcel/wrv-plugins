# PUSH-NOTES — gear-sets v1 partial build (Dec 1, 2026)

State: bonus engine BUILT + unit-tested; v1 NOT complete.
Do NOT file or install from this folder until items 1–2 land.

REMAINING, in order:
1. Grant service (BRIEF §6.3): grant-on-completion + one-time
   retroactive sweep (Primis first), pieces via /bossrewards
   (never direct give), idempotent grant ledger, completion
   verified from live EM quest data (questxp module's
   BackpayLedger is the working precedent). New package
   excelemfixes.gearsets.grant or a GearSetsModule sub-service.
2. Mirror/lab load proof: load ExcelEMFixes-v40.jar on the
   mirror, boot clean, wear a full Oasis Desert set in an EM
   world, verify boost + proc server-side, screenshots.
3. Verify Kingdom Miner's 4 piece display names + slots and
   Yggdrasil Trickster's 4 piece names + slots from the pack
   files; enable tricksters only after verification.
4. Run the full existing test bundle (run-tests.sh) against
   the v40 tree to prove no regression in other modules.
5. Then: records staging + MANIFEST pointer filing (packet
   lint per PACKET-TEMPLATE), surfaces bundle, Marvin
   follow-up (drops already written for these).

GitHub: no push attempted from this seat. When a Homebase-
capable lane picks this up, the push plan is: copy this tree
into the wrv-plugins working clone as the ExcelEMFixes v40
build folder (same layout as the v39 build record), commit on
a records branch, open a DRAFT PR (never merged), title
"ExcelEMFixes v40 — gear sets module (partial: bonus engine)".
