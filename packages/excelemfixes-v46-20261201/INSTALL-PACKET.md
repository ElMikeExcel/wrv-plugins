# PENDING - ExcelEMFixes v46 (gear-sets auto-register + sweep-reply fix) - Dec 1, 2026
Lint: 3906 B / max line 86 / non-ASCII 0
- **Packet:** `~/workspace/gear-sets-build-20261201/packet-v46/INSTALL-PACKET.md`
- **Live-premise receipts:** see RECEIPTS.md in this folder
  (path + hash there): live jar v45 898,461 B / 77c5b8b4...;
  live config 131,396 B / b1c3a9e8...; release-state.txt
  709 B / a8908f66...; five descriptor flags pulled.
  Receipts pulled fresh Dec 1, 2026, 23:40 UTC via bridge
  router (all transports up, chisel served; no fallback).
- **Candidate:** `packet-v46/ExcelEMFixes-v46.jar` -
  910,300 B / SHA-256
  201b1742322cdf0af83f948a3d3ae680df561d927d1fdef56c7d5a38087f20e0;
  plugin.yml version v46; deterministic build (two builds
  byte-identical); tests 3,063 checks / 0 failures
  (run-tests-v46.log; GearSetAutoRegisterTest 39 NEW;
  GearSetsTest 20 with updated Trickster's pins;
  GearSetGrantTest 79). Mirror proof PASS (RECEIPTS.md).
- **Live-jar gate (STOP on mismatch):** live file
  `plugins/ExcelEMFixes-v45.jar` = 898,461 B /
  `77c5b8b402a25e9e70d2bcbe44bab1324de42810a47bd5d9e172e841b28369aa`.
- **Config candidate:** `packet-v46/config-v46-candidate.yml`
  - 132,399 B / 3f81e558be29694d40b3556e8880699c7aa63d79fd3758be969fe4a1b009c9b1.
  Built on the same-day live pull; the ONLY changes vs
  live are in modules.gear-sets: a new auto-register
  block (enabled: true, recheck-seconds: 60) and the
  tricksters set enabled false -> true (ships enabled;
  auto-register holds it inactive until Yggdrasil is
  live). Config gate: live config hash above; STOP on
  mismatch. Backup the live config beside itself first.
- **Scope:** jar swap v45 -> v46 + the config change
  above. v46 wires gear-set registration to pack state:
  every shipped set is ACTIVE only while its pack is
  live (ExcelExpansions released OR its EliteMobs
  descriptor isEnabled), rechecked every 60 s; grant
  milestone spacing uses the pack's LOADED quest count.
  Folded in: the sweep-reply fix (SweepOutcome - the
  /gearsets sweep reply counts deferred-verification
  pieces; deferred landings notify "You earned"). All
  v45 behavior otherwise preserved (31 modules). NO
  player data change, NO EliteMobs files touched, NO
  expansion state flip (beacon-sync N/A: this packet
  flips no pack; it only READS pack state).
- **Gates:** marker discipline with re-checks before
  Shut Down and before Start; BACKUP FIRST + cap-at-6
  (name prunees; never the Daily newest or the two
  newest manuals); emptiness `list` = 0 twice. Outgoing
  jar renamed to ExcelEMFixes-v45.jar.bak-<date>-prev46,
  never copied-and-left; jar census exactly 1 EMFixes
  jar after placement.
- **Boot verify:** script: grep the boot log for the
  lines below; expected: "Gear Sets auto-register:
  set=tricksters ... -> inactive" plus 8 "-> ACTIVE"
  lines; "Gear Sets ready - 8 quest-line sets active";
  "Gear Sets grant service ready"; "ExcelEMFixes v46
  ready" (31 modules); version line "Loading server
  plugin ExcelEMFixes vv46"; guild state unchanged;
  SEVERE 0 attributable.
  Marker: `~/workspace/gear-sets-build-20261201/INSTALLED-V46.txt`.
- **Same-pass surfaces:** staged in packet-v46/surfaces/
  (SURFACES-V46-STAGED.md): README v46 addendum, What's
  New drafts (website + in-game), Guide note, tips +
  menus checks (both no-change verdicts). Publication
  executes post-install under the already-filed
  follow-on drop-1796167822198; the in-game What's New
  entry files as its own TEXT entry then.
- **Proof owed after install:** post-install self-test
  in an EM world (Iris in game, screenshots to Mike):
  verify the boot auto-register table on live, confirm
  Trickster's stays inactive, confirm a live set's bonus
  still applies at 4 of 4, and run /gearsets sweep to
  see the corrected reply text.
- **Marker on install:** `~/workspace/gear-sets-build-20261201/INSTALLED-V46.txt`
