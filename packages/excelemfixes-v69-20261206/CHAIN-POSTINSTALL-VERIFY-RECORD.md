# CHAIN POST-INSTALL VERIFY RECORD — ExcelEMFixes rebased chain v66→v67→v68→v69

- Lane: WRV worker, Board Supervisor run 1541 (post-install verification)
- Venue: LIVE — exception (1): post-install verification of the builds that just installed
  (failsafe window wrv-install-failsafe-20261204-1528, Fri Dec 4, 2026 15:29–15:38 CT;
  all four packet INSTALLED.txt markers present in board-r1540-wave/packet-v66-gap2,
  packet-v67, GAP3/packet, packet-v69).
- Session-LESS: live log + live config reads via bridge router only; no client session,
  no staging, no live-state changes. No mutating bridge command was used.
- Reads: 2026-12-04T21:58:24Z–21:59Z (3:58 PM CT) via bridge router
  (`bridge copy`, transports all UP at 21:57Z probe, served with no fallback used).
- PC quiet check (bridge `run`, read-only process list, ~21:59Z): java pid 8740
  (the live server) + ApplicationFrameHost only — no Minecraft client process;
  session-less reads not blocked in any case.
- Evidence files (this lane, fresh pulls):
  - evidence/postinstall-live/config-live.yml — 162,867 B /
    SHA-256 2100537c5f36c9ea56da5029da1bec9f83f499ced697f8d4789abb2c34a7c4ee
  - evidence/postinstall-live/latest-live.log — 672,309 B /
    SHA-256 a0eb69075d59d3d34d7d0a058d0c059728183b355439f7e7687ca8bcfc43626d
    (4,306 lines; boot at 15:34:07 CT Dec 4, 2026 — the install window's final boot)

## Claim handles — all verified CLAIMED by board-supervisor before starting

- drop-1796421391111.json — CLAIMED, claimer board-supervisor, run 1541,
  claimed_at 2026-12-04T21:56:49Z
- drop-1796415465997.json — CLAIMED, claimer board-supervisor, run 1540,
  claimed_at 2026-12-04T20:18:34Z
- drop-1796412569260.json — CLAIMED, claimer board-supervisor, run 1540,
  claimed_at 2026-12-04T19:30:12Z
- drop-1796413141353.json — CLAIMED, claimer board-supervisor, run 1540,
  claimed_at 2026-12-04T19:39:38Z

## Leg 1 — v68 config-merge confirm (drop-1796421391111): FAIL — block NOT present live

- Live `plugins/ExcelEMFixes/config.yml` (fresh pull above):
  - occurrences of `known-unregistered`: **0**
  - occurrences of `modules.expansions.reconcile.known-unregistered`: **0**
    (the dotted path never appears literally in YAML; the block key itself is the test)
  - occurrences of the word `reconcile`: 3 — all unrelated prose comments
    (lines 442, 490, 2438: hit/cast reconciliation, `/gearsets reconcile`)
  - each of the 15 bundled names, count in live config: **0 for every name**
    (default_items.yml, premium_goblins_event_pack.yml, primis_air_temple.yml,
    primis_counselor_quarters.yml, primis_elementals_arena.yml,
    primis_gladius_statue.yml, primis_ice_elemental.yml,
    primis_lighthouse_keeper.yml, primis_rat_cellar.yml,
    primis_sea_monster_lair.yml, primis_sewers.yml, primis_storm_temple.yml,
    primis_terravilla_maze.yml, primis_trial_of_ice.yml, primis_wolf_den.yml)
  - Bundled v68 source config (build-emfixes-v68-rebased/src/config.yml, line 2725)
    carries the block with exactly those 15 names — the block exists in the jar's
    bundled config only, exactly as the mirror-boot record predicted.
  - Live config hash/size are byte-identical to the pre-install REPAIRED config
    (162,867 B / 2100537C… — the same bytes the mirror snapshot carried), proving
    no config merge of any kind landed in the install window: the failsafe window
    swapped jars only (its RUN-RECORD lists jar swaps, no config step).
- Verdict: **FAIL** — the v68 packet's config scope
  (`modules.expansions.reconcile.known-unregistered`, 15 names) is NOT merged
  into the live data-folder config post-install. Impact is classification-only
  (see Leg 2). Follow-on filed (below).

## Leg 2 — GAP3 classification re-run (drop-1796415465997): PASS (reading verified; split = unknown 15 / known-unregistered 0)

- Live RECONCILE summary, latest.log line 3204 (15:35:00 CT, scheduled run):
  `RECONCILE rows 57, files 92, drift 0, unknown packs 15, known-unregistered 0, findings 15 - register holds 15 unknown pack(s)`
- Same summary repeated at line 3340 (15:35:56 CT) — two live readings, identical.
- 15 `RECONCILE UNKNOWN-PACK <name>` WARN lines follow each summary (lines
  3205–3219 and 3341+), one per name, each ending `registered, never auto-released`
  — the names are exactly the 15 bundled known-unregistered names from Leg 1.
- Against the proven rows: rows **57 ✓** / files **92 ✓** / drift **0 ✓** /
  findings **15 ✓** — all match. The split is **unknown 15 / known-unregistered 0**,
  NOT the packet-hoped unknown 0 / known-unregistered 15.
- Cause, closed by Leg 1's evidence: without the merged block in the live
  data-folder config, the module cannot recognise the 15 names as known —
  the exact confound named in REBASE-MIRROR-BOOT-RECORD.md. Classification only:
  rows, files, drift, findings and the register are correct, and no unknown
  pack is auto-released.
- No RCON reconcile was run: the live log already carries two post-boot
  summaries; this lane is reads-only and the log reading is the live reading.
- Verdict: **PASS** — leg closes on the reading live actually shows
  (unknown 15 / known-unregistered 0), with Leg 1's config evidence attached
  as the explanation.

## Leg 3 — v67 post-install verification (drop-1796412569260): PASS via newest-boot fallback (named)

- Boot verified: the chain's **final boot (v69)** in latest-live.log
  (boot 15:34:07 CT, `Done (49.007s)` at line 3104, 15:34:55 CT).
  There was no separate v67 boot to read: the failsafe swapped
  v66→v67→v68→v69 inside ONE shutdown/start window, so the live log's
  only chain boot is v69. Accordingly `ExcelEMFixes v67 ready` count in
  the live log = **0** (also v66 ready = 0, v68 ready = 0) — not a failure
  of v67; the intermediate versions never booted individually live.
- v67 lines present verbatim in that boot:
  - Line 411 (15:34:29 CT): `Drop Guide auto-regenerate: 542 mob(s) generated,
    60 place(s) created, 406 already in index, 14 disabled skipped,
    725 no-drop skipped.` — byte-equal to the mirror-boot v67 line.
  - Line 958 (15:34:33 CT): `Progress Tracker auto-regenerate: 129 quest(s)
    generated, 0 chain file(s) added, 1521 boss(es) generated, 34 dungeon(s)
    generated, 59 place(s) created, 38 disabled skipped, 2 dev artifacts
    skipped.` — the v67 tracker line in its v69 superset form (v69 adds the
    34-dungeon derivation; the v67 counts 129 / 0 / 1521 / 59 / 14→38 disabled
    are carried — disabled count differs because the v69 derivation reclassifies
    dungeon places: mirror v67 read 14 disabled, live v69 reads 38).
- Verdict: **PASS** — per the brief's fallback rule, verified against the
  newest (final v69) boot; the v67 `ready` line itself is NOT-VERIFIABLE
  live because no v67-only boot ever occurred, and that is stated, not hidden.

## Leg 4 — v69 post-install verification (drop-1796413141353): PASS

All in the same final boot (latest-live.log, boot 15:34:07 CT Dec 4, 2026):

- Line 2789 (15:34:33 CT): `ExcelEMFixes v69 ready — modules: [quest-destinations,
  arcane-bolt, drop-guide, progress-tracker, …, expansions, elite-ladder,
  shared-dungeon-loot, reward-guard, seal-log, seal-alerts, guild-gate]`
  (39 modules, full list in the log line)
- Tracker derivation: line 958 Progress Tracker auto-regenerate with
  `34 dungeon(s) generated`; **34** `Progress Tracker auto-registered dungeon:`
  lines (count == 34; first at line 1088, enchantment_challenge_10_sanctum et al.,
  each `generated from EliteMobs data`)
- v66 farmable registry (same boot): line 2702 `Farmable grant registry ready -
  7 grant defs, 18 fully-wired sets, 25 of 25 farmable sets covered.`;
  line 2703 `Farmable unwired-slot grants ready - 7 grant defs live
  (registry + config), 0 pieces granted so far.`
- v68 RECONCILE (same boot): lines 3204 / 3340 summaries (see Leg 2)
- v67 Drop Guide (same boot): line 411 (see Leg 3)
- Expansions: line 2754 `57 manifest rows loaded` (full ExcelExpansions
  module line, dynamic floor 25, per-pack ladder intact)
- Guild: line 2781 `ExcelGuildGate enabled: 5 of 5 seals broken, guild OPEN`
- `Cannot load` count: **0** (the repaired config parses)
- **SEVERE count in the whole boot log: 0** (grep `SEVERE` = 0 hits)
- Boot completion: line 3104 `Done (49.007s)` — matches the failsafe
  RUN-RECORD's boot verify (49.007s, SEVERE 0, pid 8740)
- Plugin load lines: line 90 `Loading server plugin ExcelEMFixes vv69`,
  line 403 `Enabling ExcelEMFixes vv69`
- Verdict: **PASS** — the full cumulative chain (v66 farmable + v67 regen +
  v68 reconcile + v69 dungeon derivation) is live at once in one boot.

## Summary

- Leg 1 (v68 config merge): **FAIL** — block absent live (0 occurrences,
  live config byte-identical to pre-install repaired config)
- Leg 2 (GAP3 classification): **PASS** — live split unknown 15 /
  known-unregistered 0; rows 57 / files 92 / drift 0 / findings 15 all proven;
  split explained by Leg 1
- Leg 3 (v67): **PASS** via the brief's newest-boot fallback (final v69 boot
  named); v67 ready line itself not verifiable — no v67-only boot existed
- Leg 4 (v69 + cumulative chain): **PASS** — all lines present, SEVERE 0

## Follow-on filed (D228)

- One drop filed for the still-owed v68 config merge: insert the bundled
  `modules.expansions.reconcile.known-unregistered` block (15 names) into the
  live data-folder config as a raw-byte merge (v62 seal-log precedent —
  never a PowerShell text re-encode), gated/backed-up through the failsafe,
  after which the RECONCILE split should read unknown 0 / known-unregistered 15.
  No other follow-on is owed by this lane.
