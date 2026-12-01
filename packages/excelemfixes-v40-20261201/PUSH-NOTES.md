# PUSH-NOTES — ExcelEMFixes v42 gear sets FINAL (Dec 1, 2026)

## UPDATE — v42 REBASE SUPERSEDES ALL v40 JARS (Dec 1, 2026, Board Supervisor run 1288 addendum)

Current candidate jar: ExcelEMFixes-v42.jar, 877,421 B,
SHA-256 fa3503b3172b92b31781cbbb18dda6d79788503e8a568ec5dba3045dce4d13b2.

v42 is the gear-sets delta rebased onto the LIVE v41 tree
(fall-return + ghast-settle preserved). Built twice from clean,
byte-identical. Tests: main suite 2798/0 incl. all v41 behavior,
GearSetsTest 19/19, GearSetGrantTest 54/54, bedrock A/B green;
mirror boot SEVERE 0 with fall-return + gear-sets modules ready
(30 modules). Full record: REBASE-V42-RECORD.md in this folder.

The v40 gear-sets jars must NEVER be installed — they are based
on v39 and would regress v41 fall-return and the mount settle
fix. That covers every v40 jar stamped in the earlier notes
below (851,210 B / df4a353a… hardened; 857,615 B / ff881cfc…
exactly-once record; 857,622 B / fa5c5586… on disk).

The v42 install packet is FILED PENDING in the MANIFEST
(Dec 1, 2026): ~/workspace/gear-sets-build-20261201/packet-v42/
INSTALL-PACKET.md.

Branch-name note: this PR's branch is still named
record/excelemfixes-v40-20261201 (the v40 label is historical —
the v40 commits stay in the branch history). The PR was updated
in place per the duplicate guard; no second PR or branch.

## Earlier notes (history — superseded jars, do not install)

The v40 notes that previously headed this file (exactly-once
fix, hardening fix, v1 build state) are preserved in the git
history of this file and in HARDENING-RECORD.md /
EXACTLY-ONCE-RECORD.md / GRANT-SERVICE-RECORD.md in the build
folder. Their jars are superseded by v42 above.
