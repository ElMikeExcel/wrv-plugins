# Records refresh — CB3 crit / sprint-knockback primitives paperwork (Dec 11, 2026)

Task: FO-DROP-1797024807031-CB3PAPER (paperwork follow-on of FO-DROP-1797017219363-FO-DROP-1797013505247-2).

What was refreshed in this package:
- README.md — replaced with canonical body/README.md carrying the CB3 section: crit_attack gate params (min_fall 0.15 / min_charge 0.9 / swing_dist 3.4), cb3_sequence tool, ungated note, honest-failure note, build of record jar 2f461bba, and the mirror re-proof PASS result (FO-DROP-1797024807030-CB3PROOF, detail_rule PASS 3/3). Tool surface lists crit_attack + cb3_sequence.
- proof-cb3/ — NEW: full evidence write-up EVIDENCE-CB3-PRIMITIVES.md plus CB3-verdict.json, BUILD-minimal-evidence.md, CB3PROOF-minimal-evidence.md, evidence-record.md, driver_cb3b.py, witness-seg-round3.log.
- IrisBody-0.1.0.jar — already the CB3 build sha256 2f461bba0b5b51bd6124f08b483640f1a139cff37b54b3f3cb42bf158694a7d9 (verified identical to canonical build/ and client/mods/ copies); source/src BodyCore.java and source/sidecar iris_body_mcp.py verified byte-identical to canonical.
- SHA256SUMS and FILE-LIST.txt regenerated for the refreshed package.

GitHub re-deposit of the refreshed package is NOT done by this refresh — filed as a follow-on drop for the Homebase native-git deposit lane.
