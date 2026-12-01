# PENDING - ExcelEMFixes v45 (gear-sets milestone grants on live v44) - Dec 1, 2026
Lint: 3972 B / max line 83 / non-ASCII 0
- **Packet:** `~/workspace/gear-sets-build-20261201/packet-v45/INSTALL-PACKET.md`
- **Live-premise receipts:** see RECEIPTS.md in this folder
  (path + hash there): live jar v44 895,973 B / d1c553d0...;
  live config 130,487 B / 64a969c4..., gear-sets count 2,
  grant block enabled. Receipts pulled fresh Dec 1, 2026,
  18:51 UTC via bridge router (all transports up, chisel
  served; no fallback used). Absence premise (grants
  ledger file absent live) rests on the positive folder
  listing quoted in RECEIPTS.md.
- **Candidate:** `packet-v45/ExcelEMFixes-v45.jar` -
  898,461 B / SHA-256
  77c5b8b402a25e9e70d2bcbe44bab1324de42810a47bd5d9e172e841b28369aa;
  plugin.yml version v45; tests 3,156 checks / 0 failures
  (run-tests-v45.log; GearSetGrantTest 74 incl. milestone
  spacing / grant / sweep-backfill cases). Source verified
  read-only in V45-MILESTONE-VERIFY-20261201.md.
- **Live-jar gate (STOP on mismatch):** live file
  `plugins/ExcelEMFixes-v44.jar` = 895,973 B /
  `d1c553d0b696086c0ac1ea9a7ad55cce06dae7e3e0a242ed7d3add2b8a9c2d38`.
- **Config candidate:** `packet-v45/config-v45-candidate.yml`
  - 130,487 B / 64a969c457dff7f44108fb9239d27221faf8763dc9fe037ed48fbd6e41d283dd
  = the live config, byte-identical: v45 changes NO
  config (the gear-sets section is code-identical to
  live; comment text only differs in the shipped
  config). Do NOT replace the live config. Config gate:
  live config hash above; STOP on mismatch. Backup the
  live config beside itself first, as standing practice.
- **Scope:** jar swap v44 -> v45 only. v45 changes how
  gear-set pieces are earned: milestone grants (spacing
  = line quest count / pieces; Primis 8/16/24/31) via
  GearSetQuestListener -> GearSetGrantService, routed
  through bosstrial grantclaim into /bossrewards, plus
  the completion-record backfill sweep (join sweep +
  /gearsets sweep); the v42-v44 completion lump grant is
  retained only as the sweep's end-state catch-up.
  Per-piece exactly-once ledger (gear-set-grants.yml,
  created on first grant) unchanged in shape. All v44
  behavior otherwise preserved (gear-sets bonus engine,
  arena checkpoints, fall return, 31 modules). NO config
  change, NO player data change, NO EliteMobs files
  touched, NO expansion state flip (beacon-sync N/A).
- **Gates:** marker discipline with re-checks before
  Shut Down and before Start; BACKUP FIRST + cap-at-6
  (name prunees; never the Daily newest or the two
  newest manuals); emptiness `list` = 0 twice. Outgoing
  jar renamed to ExcelEMFixes-v44.jar.bak-<date>-prev45,
  never copied-and-left; jar census exactly 1 EMFixes
  jar after placement.
- **Boot verify:** script: grep the boot log for the
  lines below; expected: "Gear Sets ready - 8 quest-line
  sets active"; "Gear Sets grant service ready";
  "ExcelEMFixes v45 ready" (31 modules incl. gear-sets +
  arena-checkpoints + fall-return); version line
  "Loading server plugin ExcelEMFixes vv45"; guild state
  unchanged; SEVERE 0 attributable.
  Marker: `~/workspace/gear-sets-build-20261201/INSTALLED-V45.txt`.
- **Same-pass surfaces:** staged in the build folder
  (SURFACES-V45-STAGED.md): README v45 milestone section,
  What's New drafts (website + in-game), Guide knowledge
  draft, tips + menus checks (both no-change verdicts).
  Publication is owed in the install pass; the in-game
  What's New entry files as its own TEXT entry then.
- **Proof owed after install:** post-install self-test
  in an EM world (Iris in game, screenshots to Mike):
  stage quest progress past a Primis milestone, verify
  exactly one piece lands in /bossrewards, verify the
  join sweep backfills a completed-line record, revert
  staging byte-identical. Marvin closure DM owed after
  that proof (follow-on drop filed at filing time).
- **Marker on install:** `~/workspace/gear-sets-build-20261201/INSTALLED-V45.txt`
