# Zapper Addendum — Record (P-BINDER-RELEVEL-20261205)

- Lane: WRV desk worker, Board Supervisor run 1589 (direct
  Supervisor dispatch from the gear-staging lane's findings;
  Supervisor decision logged in decision-log.md, run 1589
  zapper entry). DESK ONLY — no session, no panel, no install,
  no post.
- Inputs: GEAR-STAGING-RECORD.md SS7 (zapper defect analysis +
  staged fix), BINDER-RELEVEL-BUILD-RECORD.md +
  packet-binder-relevel/ (Binder re-level patch), BINDER-S6-
  SESSION-RECORD.md (in-fight evidence).

## Deliverable 1 — patch addendum (DONE)

The Binder re-level patch at ~/workspace/binder-relevel-patch-20261205/
now carries the zapper fix as a clearly-marked addendum:

- PATCH-MANIFEST.yml: header now reads entry_count: 56 with
  entry_counts {relevel_original: 53, addendum_zapper_fix: 3}
  and a top-level `addendum:` block (id zapper-summon-fix,
  defect statement, provenance, source records). The 3 new
  entries are appended at the END of the entries list, each
  carrying `section: addendum-zapper-fix` and `kind: power`;
  the original 53 entries are byte-unchanged (verified: 53
  entries carry no `section` field; manifest still parses).
- Each addendum entry: path
  powers/the_binder_of_worlds/<diff>/em_id_the_binder_of_worlds_ray_towers_p3_<diff>.yml,
  ONE change with occurrences: 4 (the same broken sValue line,
  once per ray tower), pristine = upstream-with-defect,
  patched = fixed. Diff per file = exactly the 4 sValue lines
  (re-verified by diff this lane: lines 59/99/139/179, nothing
  else).
- apply_patch.py: apply_changes now honors a per-change
  `occurrences` count (default 1 — the original 53 entries are
  unaffected); a hit count other than the expected count is a
  HALT, same as before. Module docstring notes the 56 entries.
- verify_patch.py: UNCHANGED (entries-driven; totals follow
  the manifest automatically). SCAN_DIRS deliberately NOT
  extended to powers/ — the UNPATCHED-NEW scan covers
  level-bearing boss/item folders; other power files are not
  manifest scope and would false-flag.
- PATCH-RECORD.md: addendum pointer appended.

### File evidence (final bytes)

| File | B | SHA-256 |
|---|---|---|
| PATCH-MANIFEST.yml (was 32,207 B / ed6dd395…) | 36,655 | ae79f5f9440af1b3fc585b738f262dc7afc94f1a27b1f14617e90ef13b1286a8 |
| apply_patch.py (was 4,668 B / fdfdec25…) | 5,118 | 3aae5d31f841455948ba7f316fa4dfbdfc2818d79cd12fbdd0756f815510be56 |
| verify_patch.py (unchanged) | 3,305 | 124268597691bc30b879bb35c4b87acdf33da2643f1fcc4ee5418d61f4d0358f |
| PATCH-RECORD.md | 979 | 4232829e46d3c1fe568588222b6dde0a571a44761b708dd272a20be55058690d |
| INSTALL-PACKET.md (updated, see below) | 5,423 | ad1ead9f6cdf79e138f2fbcea81b751196c0176ce0686a575ee42f19ca1ac332 |

Addendum entries (upstream = live originals pulled by the
gear-staging lane; patched = its staged fixed bytes):

| Diff | Upstream B / SHA-256 | Patched B / SHA-256 | Pack-pull provenance SHA-256 (Nov 30) |
|---|---|---|---|
| normal | 4,158 / 0d2ecf95e11716dd4cdbd3ff4f8c876ceb7268852ecf3589f506153763b27c00 | 4,182 / 2ee8b1162cd3265cabf84666bba7aa033b5f07d9c6a5f13ec957b089bc04229b | ed8c9f46da007998efb37ce58d1c76920392613ad2dcd7c04aebb27ba0822a6c |
| hard | 4,150 / 493084a675489949538c673b99dc13a48f195dbac9477385c9200a80f31e0194 | 4,174 / 05ba18d44bfba7abda0a67ad0ebc0125d4a0a5df32c89573caaa226d1aff9fc7 | 54762465f396de899289e0439a56087ab99266a4255b015a29a497914f6c1799 |
| mythic | 4,158 / d1fb02b969cfb571bc3a9cc182650966cbd8ee30fbb3a7dcbb099644a9ff787b | 4,182 / fdd45b7cda7ed2775b4e046b5ef92d40ec9917688c3bcf46f9b92a096864657f | 5824fb65ec09a28b762ba3ebcac882a6a10c34661d5fc59e8eb326b869827f51 |

(Pack-pull files carry the same 4 unprefixed sValues each,
grep-counted this lane — the defect predates any local edit.)

### Verify cycle (staging tree, this lane)

Tree: /tmp/binder-addendum-test/ — pristine = r1586 live-pull
tree (53 files) + live descriptor + the 3 powers live
originals; patch dir = scratch copy of the updated patch
folder. Full outputs preserved in
~/workspace/board-r1589-wave/zapper-addendum-verify/.

- verify_patch.py on PRISTINE: exit 1 — SUMMARY patched=0
  upstream=56 diverged=0 missing=0 unpatched_new=0 total=56
  (all 3 powers files UPSTREAM). ✔
- apply_patch.py on patched copy: exit 0 — APPLIED 56 file(s);
  ALREADY-PATCHED 0; TOTAL 56. ✔
- verify_patch.py on PATCHED: exit 0 — SUMMARY patched=56
  upstream=0 diverged=0 missing=0 unpatched_new=0 total=56. ✔
- apply_patch.py again on PATCHED: exit 0 — APPLIED 0;
  ALREADY-PATCHED 56 (idempotent no-op). ✔
- Cross-check: the 3 applied addendum files are byte-identical
  to the gear-staging lane's independently staged fixed files
  (hashes in the table above). ✔
- Corruption spot-check (addendum file): one sValue line in
  the hard power file reverted on a scratch copy →
  verify --expect-patched prints DIVERGED for that file,
  SUMMARY patched=55 diverged=1, exit 1, DIVERGENCE.md
  written; apply_patch.py HALTs exit 3, nothing written
  (sibling normal power file hash unchanged across the HALT:
  2ee8b116…). ✔
- YAML parse of all 3 patched addendum files: OK. ✔
- Real patch folder left clean (no DIVERGENCE.md; the cycle
  ran against the scratch copy).

### INSTALL-PACKET.md updates

~/workspace/board-r1586-wave/packet-binder-relevel/INSTALL-PACKET.md
(final lint: 5,423 B / max line 87 / non-ASCII 0):
- Candidate: manifest now stated as 56 entries with the
  addendum named.
- Live-premise gate: re-pull is 56 files incl. the 3 powers
  files.
- Scope: powers carve-out — unchanged EXCEPT the addendum's
  12 sValue lines.
- Gates + Boot verify: apply/verify counts 53 → 56.
- Proof owed (the directed update): the legs 3–5 session
  re-run now ALSO proves the zapper spawns — phase-3 fight
  must show zapper reinforcements spawning with no "not a
  valid reinforcement" WARN, and leg 5 measures zapper kill
  timing against them.

## MANIFEST stub amendment (for the Supervisor to apply)

The live MANIFEST.md was NOT edited by this lane. Replace the
existing stub block (heading "## PENDING - Binder of Worlds
re-level patch v1 (EliteMobs content, M-29) - Dec 5, 2026"
plus its 5 bullets) with exactly:

```
## PENDING - Binder of Worlds re-level patch v1 + zapper addendum (EliteMobs content, M-29) - Dec 5, 2026
- Packet: ~/workspace/board-r1586-wave/packet-binder-relevel/INSTALL-PACKET.md (5,423 B / SHA-256 ad1ead9f6cdf79e138f2fbcea81b751196c0176ce0686a575ee42f19ca1ac332); receipts in the same folder's RECEIPTS.md; addendum record ~/workspace/board-r1589-wave/ZAPPER-ADDENDUM-RECORD.md.
- Candidate: ~/workspace/binder-relevel-patch-20261205/ - PATCH-MANIFEST.yml (56 entries = 53 re-level + 3 zapper-addendum powers, 36,655 B / ae79f5f9440af1b3fc585b738f262dc7afc94f1a27b1f14617e90ef13b1286a8) + apply_patch.py (5,118 B / 3aae5d31f841455948ba7f316fa4dfbdfc2818d79cd12fbdd0756f815510be56) + verify_patch.py (unchanged, 3,305 B / 124268597691bc30b879bb35c4b87acdf33da2643f1fcc4ee5418d61f4d0358f); desk-verified (run 1589): pristine 56 UPSTREAM, patched 56/56 PATCHED, re-apply no-op, diverged addendum file HALTs with no writes.
- Live gate (STOP on mismatch): the 56 live EliteMobs files (53 + powers/the_binder_of_worlds/<diff>/ ray-tower files x3) re-pull at install and must hash to PATCH-MANIFEST upstream_sha256 (fresh Dec 5 pulls in RECEIPTS.md + ZAPPER-ADDENDUM-RECORD.md; descriptor 1,201 B / 226dc99ba59c9f4d23df116141d56b8505f739f9f89a790cf7ba253c27cfffd2).
- Scope: boss levels 140x5/150x4/160x4/170x4/180x1; items normal 160 / hard 170 / mythic 180; descriptor name [lvl 140-180] + contentLevel 50 -> 140; ADDENDUM: 12 SUMMON_REINFORCEMENT sValues in the 3 ray-tower power files gain the em_id_ prefix (upstream pack defect; zappers never spawned). Class-loot templates, multipliers, levelSync unchanged; powers otherwise unchanged.
- Proof owed: mirror legs 1-6 (design SS6) before install; leg-3 numbers to the Supervisor for the B2 multiplier call; the legs 3-5 re-run also proves the zapper spawns (no "not a valid reinforcement" WARN; leg-5 zapper timing). Marker: ~/workspace/binder-relevel-patch-20261205/INSTALLED.txt
```

## Deliverable 2 — upstream draft (DONE, not posted)

~/workspace/board-r1589-wave/ZAPPER-UPSTREAM-DRAFT.md —
4,171 B / SHA-256
264605de4a78bd4313209fbdb99959a78d710f27f54e21bc5ab44cc90de0f828
Mike's voice, evidence-based: the defect (12 sValues missing
em_id_ across the 3 ray-tower power files), the in-fight
evidence (4x WARN "not a valid reinforcement", zapper never
spawns, BINDER-S6-SESSION-RECORD.md), the identical strings
in the Nov 30 pack pull (predates any local edit), our local
fix, and the live-test status stated honestly (fix staged +
desk-verified; in-fight zapper proof still owed in the legs
3–5 re-run). DRAFT ONLY — posting is Mike's per-case go; the
Supervisor surfaces the draft to him. Nothing posted anywhere.

## Follow-ons (D228)

- drop filed: records update — wrv-plugins draft PR #366
  deposit predates the addendum; the updated PATCH-MANIFEST.yml
  + apply_patch.py (+ this record) should be pushed to the
  same branch record/binder-relevel-20261205 via the Homebase
  git route (never merged; G2 duplicate guard: PR #366 already
  exists — update it, do not open a new PR).
- NOT a drop (needs Mike, hard line): posting
  ZAPPER-UPSTREAM-DRAFT.md — Supervisor surfaces it for his
  per-case go.
- No other follow-on owed: the legs 3–5 session re-run drop
  already exists (filed by the gear-staging lane); its brief
  should cite the updated INSTALL-PACKET.md proof-owed line.

## Hard-limit compliance

No install, no panel contact, no session, no purchase, no
send/post. Live MANIFEST.md untouched. All work on staging
trees under /tmp plus the patch/packet folders named above.
