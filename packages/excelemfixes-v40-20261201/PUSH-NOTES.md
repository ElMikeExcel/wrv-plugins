# PUSH-NOTES — gear-sets v1 build (Dec 1, 2026; grant service completed run 1288)

## UPDATE — HARDENING FIX (Dec 1, 2026, ~2:33 AM run 1288 addendum; D228 drop-1796113854854)
The jar below is SUPERSEDED. Current jar: ExcelEMFixes-v40.jar,
851,210 B, SHA-256 df4a353acbf48d4533b394afa12874f0477e082f949e7f8349496ac956003643
(supersedes 847,573 B / 4d74e36a…). The grant service now verifies
claim landing in BossTrial's team-rewards.dat before ledgering and
reconciles phantom ledger entries (see HARDENING-RECORD.md in the
parent folder). Full run-tests.sh exit 0 (GearSetGrantTest 38/38);
mirror boot SEVERE 0; BossTrial 0.5.7 negative rig case re-run:
sweep ledgered NOTHING, all 4 phantoms reconciled away. PR #339's
records update must carry THIS jar + tree, not the superseded one.

State: v1 COMPLETE on the build side (Dec 1, 2026, run 1288) -
bonus engine + grant service built, full regression green,
mirror load proof passed. See GRANT-SERVICE-RECORD.md in the
parent folder. NOT installed, NOT filed - the Supervisor files.

DONE since the partial build:
1. Grant service (BRIEF SS6.3): package excelemfixes.gearsets.grant
   - grant-on-completion (QuestCompleteEvent -> lockout-permission
   check), retroactive sweep on join + /gearsets sweep (Primis
   first), /bossrewards routing via bosstrial grantclaim emloot,
   idempotent persisted ledger (write-through per piece, corrupt
   file = grants refuse). /gearsets status|sweep command.
2. Mirror load proof: local Paper mirror, Done 44.082s / 38.905s,
   0 SEVERE, grant service ready, /gearsets console-verified.
   (In-EM-world worn-set behaviour proof + screenshots remain
   part of the install chain's self-test, not this build.)
3. Kingdom Miner's names+slots VERIFIED from pack files
   (unchanged). Trickster's names VERIFIED + FIXED to the full
   names (Trickster's Hood / Prankster's Garb / Mischief's
   Trousers / Loki's Steps); set stays DISABLED - enabling is
   a release-pass decision with its surfaces.
4. Full run-tests.sh: exit 0 - 2723/0 main, GearSetsTest 19/19,
   GearSetGrantTest 21/21 (new), bedrock suites 0 failures.
   plugin.yml bumped v39 -> v40 (two stale test expectations
   aligned to v40).

REMAINING (follow-on drops written Dec 1, 2026):
- Records: update OPEN DRAFT PR #339 with this tree + the
  HARDENED jar above (851,210 B, sha256 df4a353a…). Do NOT open
  a second PR.
- BossTrial 0.5.8-equipped rig proof of a real grant dispatch
  landing (positive case) + the Kingdom class-loot grantclaim
  question - still owed before install. (The 0.5.7 negative
  case is now PROVEN by the hardening rig re-run.)
- Trickster's enable + surfaces (release-pass decision).
- Then: MANIFEST pointer filing (Supervisor), surfaces bundle,
  Marvin follow-up (drops already written for these).

GitHub: no push attempted from this seat. When a Homebase-
capable lane picks this up, the push plan is: copy this tree
into the wrv-plugins working clone as the ExcelEMFixes v40
build folder (same layout as the v39 build record), commit on
a records branch, open a DRAFT PR (never merged), title
"ExcelEMFixes v40 — gear sets module (partial: bonus engine)".
