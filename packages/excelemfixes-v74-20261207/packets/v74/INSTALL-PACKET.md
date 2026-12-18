# INSTALL PACKET - ExcelEMFixes v74 - quest-class-rewards module

- Item: P-JESTER-MAGE-QUEST-LOOT-INSTALL-20261206 (leg 3 of 3;
  desk P-JESTER-MAGE-QUEST-LOOT-20261205 Done, build
  P-JESTER-MAGE-QUEST-LOOT-BUILD-20261206 Done, mirror-proven).
- Authority: Jester (family-server player, Spellcaster) reported
  Dec 5, 2026 that quest rewards are melee-only; census CONFIRMED
  the skew. Priority-1 player help, pre-authorized.

## PENDING - ExcelEMFixes v74 (quest-class-rewards module) - Dec 6, 2026
- **Packet:** ~/workspace/jester-mage-install-20261206/packet-v74/INSTALL-PACKET.md
- **Live-premise receipts:** RECEIPTS.md in this folder: fresh
  bridge pulls Dec 6, 2026 ~11:54 PM CT - live jar v71 exact,
  live config has NO quest-class-rewards section (module defaults
  ON when absent, source-verified), live changelog/knowledge
  baselines stamped, v74 text absent from both.
- **Candidate:** ~/workspace/jester-mage-install-20261206/packet-v74/ExcelEMFixes-v74.jar
  = 1,385,296 B / SHA-256 5e423cba4fdb876468369bad5b395b778f07aa3d7e0ae8dd9343bad4a9507abb;
  tests 2935/2935 (build lane); mirror proof bot-qcr13: swap +
  exactly-once proven on Paper 26.3 / EliteMobs 10.9.20.
- **Live-jar gate (STOP on mismatch):** live
  plugins/ExcelEMFixes-v71.jar = 1,369,989 B /
  586941d3342e2ba39707ed1eb6741b0c3a41569e2c3fd0ec6bab94a011c424a8;
  the install gate re-pulls and re-hashes fresh.
- **Scope:** jar swap ONLY (v71 -> v74). Jar diff vs v71 = the 7
  new questclassrewards classes + the bundled config.yml section
  text; nothing removed. NO live config change (the live config
  lacks the section and the module defaults ON; the first boot
  must log the module enabled - if it does not, STOP and report).
  NO data/state change; the module creates its own
  quest-class-rewards/swap-ledger.txt on first swap. QCRDriver
  is a mirror-only rig plugin - NEVER shipped to live.
- **Gates:** BACKUP FIRST + cap-at-6 (name prunees; never the
  Daily newest or the two newest manuals); marker discipline
  with re-checks before Shut Down and before Start; emptiness
  `list` = 0/10 twice.
- **Boot verify:** "ExcelEMFixes v74 ready" + "Quest Class
  Rewards ready - 0 past swap(s) on record." + "module enabled:
  Quest Class Rewards (quest-class-rewards)"; guild OPEN 5 of 5;
  SEVERE 0 attributable. Marker:
  ~/workspace/jester-mage-install-20261206/packet-v74/INSTALLED.txt.
- **Same-pass surfaces (all sequenced AFTER boot verify, same
  window):** (1) TEXT WhatsNew entry
  surfaces/whatsnew-entry-v74.yml at top of changelog.yml +
  whatsnew reload; (2) TEXT Guide note surfaces/guide-note-v74.md
  appended at the end of the all-plugins-29 chunk + guide reload;
  (3) menus checked at filing (ExcelMenu 136 files, ExcelBedrockMenu
  1 file - no quest/class-reward text, no change); (4) rotation
  tips checked at filing (no tip added - swap is automatic, tips
  are Mike-approved fixed text); (5) website What's New leg +
  GitHub publication = close-out follow-ons fired by the install
  lane per D228 (website leg is a desk follow-on; publication
  claim recorded in the close-out record, Homebase git lane).
  README: the v74 pack README (packet-v74/README-v74.md) carries
  the quest-class-rewards Q&A section already (build lane).
- **Retro grant + player message (post-install follow-on, fired
  by the install lane at close as a D228 drop; session class):**
  Jester_Turtle (uuid e739fb4d-7cec-48f4-8a2b-7c25e27d8b9e,
  Spellcaster) receives ONE class-loot-generated caster weapon
  per entry in packet-v74/retro-grant-list.json (10 entries,
  levels 2,2,3,4,8,8,8,11,14,14) via the proven
  `bosstrial grantclaim Jester_Turtle emloot <STAVES class-loot
  template> <level>` -> /rewardschest route, exactly once each,
  verified against the claims ledger; computation receipts in
  RECEIPTS.md (live player_data.db + quest-xp grants.log +
  Nov 30 audit cross). Then message Jester in the Minecraft
  testing group DM (opener dancer emoji, no sign-off; P1
  player-help carve-out) saying the fix is live, what was
  exchanged retroactively, and that new quest completions swap
  automatically from now on.
- **Proof owed after install:** first natural live swap line in
  the log ("Quest-class-rewards SWAP ...") or Jester's own
  report after his next quest completion; retro grant verified
  by the rewardschest claim record, not by prose.
