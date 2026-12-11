# G7 Mirror Witness — records package (Dec 11, 2026)

What this is: the DUET finishing leg for FO-DROP-1796998384872 (G7 mirror witness + 3/3 probes for the 44 Partial capabilities, 47 probes in the dry-run, 48 probe files on disk at deposit time including CB3).

Contents:
- runner/run_probe.py (349 lines, sha256 278765dd2440f44faa1e91ff406b6abe37f9d33c5af662f75da527093da84094) — judges probe files against a witness log per probe schema/pass_rule.
- runner/dry-run-output.txt — simulated-witness dry-run: 47/47 PASS (3/3 runs -> Full).
- runner/self-test-output.txt — self-test: 47 probes x scenarios, failures=0.
- build/IrisWitness-1.0.0.jar (11199 B, sha256 d51e672afd2b3b8258f129e22c4e0978cbe44ad0b2f44c883745ec2821d2a891) — compiled witness plugin; zip contains IrisWitness.class, WitnessListener.class, plugin.yml.
- witness-plugin/ — witness source + README + plugin.yml (Stages 1, not reworked per Duet verdict).
- probes/ — probe JSON files. verdicts/ — verdict JSON files from the dry-run.
- FINISHING-LEG-EVIDENCE.md, DUET-VERDICT.md — provenance.

How to use: install the witness jar on the MIRROR only (session leg, separate follow-on), run body probes 3/3, judge with runner/run_probe.py against the witness log; a probe converts Partial->Full only per its own pass_rule.
Requirements/costs: Paper 1.21 mirror/staging only; observe-only plugin; no live-server install, no cost.
What happens to items / how to turn off: observe-only logging, no item changes; remove the jar from the mirror plugins folder to disable.
What stays unchanged: live server untouched by this package; Stages 1-2 artifacts are accepted as-is.
