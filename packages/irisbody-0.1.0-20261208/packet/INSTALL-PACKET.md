# INSTALL PACKET — IrisBody 0.1.0 (Combat Mode pairing build)

- Item: FO-DROP-1796794401104 (Atom B paperwork follow-on of
  FO-DROP-1796793226026)
- Filed: Dec 8, 2026 (America/Chicago)
- Type: CLIENT mod jar only (VM body client). NOT a server plugin:
  nothing is placed in the live server's plugins/ folder. The
  "install" is placing the jar in the body client's mods/ folder on
  the VM (staging/live body client per the embodiment plan); the
  live game server is untouched by this packet.
- Version-scheme: IrisBody is not an Excel* fleet plugin; the
  0.1.0 initial-release name is as built and as fabric.mod.json
  declares it. Check script output recorded in RECEIPTS.md.

## PENDING — IrisBody 0.1.0 (Dec 8, 2026)
- **Packet:** ~/workspace/irisbody-packet-20261208/INSTALL-PACKET.md
- **Candidate:** ~/workspace/irisbody-packet-20261208/IrisBody-0.1.0.jar
  — 37,026 B / SHA-256
  `e07d7e276900d79e87abc99bcdb3d03e40d2eae103441e61f31c0eaaad27f0c5`.
  PROOF BUILD: the staging proof (7/7 PASS, below) ran on jar
  sha256 `7b1201ee9e9bbdd8945fe0f890970509aa52a014bc6463e057308340752d1a4b`.
  Jar entry timestamps make the whole-jar hash rebuild-specific
  (Atom B record); the candidate is a same-source rebuild whose
  class bytes are verified identical to the fixed source build —
  BodyCore.class sha256
  `4ff8777e58bf20c8c4a1ecea37a695aa279a0aa3152829163e93d9e2b127c26a`
  in both the candidate jar and build/classes (RECEIPTS.md).
- **Live-jar gate (STOP on mismatch):** the body client mods/
  folder currently holds IrisBody-0.1.0.jar at the candidate hash
  above (same-day local listing + hash, RECEIPTS.md). At the
  window, re-hash the placed copy; if it differs from the
  candidate, STOP and diff the class bytes before proceeding.
  There is NO live-server jar gate — no server file changes.
- **Scope:** replace ONE client jar,
  body/client/mods/IrisBody-0.1.0.jar, with the candidate. No
  server plugin, config, or player data changes. The change vs
  the previous body build: Combat Mode pairing with
  ExcelTestMode v6 plus the scanChatForCombatMarker newest-marker
  fix in BodyCore.java (the accuracy dial now follows the newest
  server marker instead of the oldest).
- **Gates:** client-side only — no server shutdown, no emptiness
  gate, no backup-first snapshot. Backup = keep the outgoing jar
  copy in this packet folder's receipts step (hash recorded)
  before replacing; rollback is restoring it.
- **Install procedure:** stop the body client if running; back up
  the outgoing mods/ jar; place the candidate; re-hash the placed
  copy (must equal the candidate hash); relaunch only under a
  supervised body session.
- **Boot verify:** client log shows IrisBody loading with no
  attributable SEVERE; sidecar tools/list includes attack_entity,
  combat_start, combat_status, combat_cancel.
- **Same-pass surfaces:** NONE player-facing owed — internal body
  tooling, deliberately not player-announced (no website, Guide,
  What's New, or menu surfaces). README Q&A ships in this packet
  folder (README.md, Combat Mode section included).
- **Proof owed after install:** none beyond boot verify — the
  Combat Mode staging proof is already banked (7/7 on the proof
  build, fleet evidence-FO-DROP-1796793226026-attempt2.md; full
  write-up evidence-FO-DROP-1796794401104-full.md). Live use as
  MikeExcel remains gated on Mike's one-time Microsoft sign-in,
  a separate future step NOT part of this packet.
- **Receipts:** ~/workspace/irisbody-packet-20261208/RECEIPTS.md
Marker on install: /home/hatch/workspace/irisbody-packet-20261208/INSTALLED.txt
