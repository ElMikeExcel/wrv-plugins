# Binder of Worlds re-level patch — records deposit

Item: P-BINDER-RELEVEL-20261205
Date: 2026-12-05
Update: zapper addendum, Board Supervisor run 1589 (Dec 5, 2026)

## What this is
Records deposit for the Binder of Worlds re-level patch: B1 contentLevel
50 -> 140 per Mike's Dec 5, 2026 re-level ruling (03:28 CT) and the
Supervisor's decide-now follow-up (03:38 CT).

Addendum (run 1589): zapper-summon fix — 3 ray-tower power files added
as PATCH-MANIFEST entries 54-56 (section: addendum-zapper-fix). The 12
SUMMON_REINFORCEMENT sValues in those files gain the em_id_ prefix
(upstream pack defect; zappers never spawned). Manifest is now
56 entries (53 re-level + 3 zapper-addendum powers).

## Contents
- `PATCH-MANIFEST.yml` — the patch manifest: 56 entries keyed on the
  live pre-patch bytes, with per-entry upstream/patched SHA-256 + sizes.
- `apply_patch.py` — applies the manifest's anchored edits; honors a
  per-change `occurrences` count (addendum entries use 4).
- `verify_patch.py` — verifies a patched tree against the manifest
  (unchanged by the addendum; entries-driven).
- `BINDER-RELEVEL-DESIGN.md` — the design record (SS2 scaling rule,
  SS5 patch design) this patch implements.
- `INSTALL-PACKET.md` — the install packet (updated for the addendum:
  56-file live gate, apply/verify counts 56, zapper-spawn proof owed).
- `PATCH-RECORD.md` — patch record with the addendum pointer.
- `ZAPPER-ADDENDUM-RECORD.md` — the addendum record: defect, evidence,
  file hashes, and the staging verify cycle (56/56 PATCHED).

## How to use it
Run `apply_patch.py` against a fresh pull of the live EliteMobs pack
files (see the install packet for the gated procedure), then
`verify_patch.py` to confirm every entry matches its patched hash.

## Status
Records only. The install itself is owned by the wrv-install-failsafe
via the PENDING MANIFEST packet; this PR is a draft records PR and is
never merged.
