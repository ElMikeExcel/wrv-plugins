# Binder of Worlds re-level patch — records deposit

Item: P-BINDER-RELEVEL-20261205
Date: 2026-12-05

## What this is
Records deposit for the Binder of Worlds re-level patch: B1 contentLevel
50 -> 140 per Mike's Dec 5, 2026 re-level ruling (03:28 CT) and the
Supervisor's decide-now follow-up (03:38 CT). Dragon multipliers and
zappers are unchanged in this patch, as recorded in PATCH-MANIFEST.yml.

## Contents
- `PATCH-MANIFEST.yml` — the patch manifest: 53 entries keyed on the
  live pre-patch bytes, with per-entry upstream/patched SHA-256 + sizes.
- `apply_patch.py` — applies the manifest's anchored level edits.
- `verify_patch.py` — verifies a patched tree against the manifest.
- `BINDER-RELEVEL-DESIGN.md` — the design record (SS2 scaling rule,
  SS5 patch design) this patch implements.

## How to use it
Run `apply_patch.py` against a fresh pull of the live EliteMobs pack
files (see the install packet for the gated procedure), then
`verify_patch.py` to confirm every entry matches its patched hash.

## Status
Records only. The install itself is owned by the wrv-install-failsafe
via the PENDING MANIFEST packet; this PR is a draft records PR and is
never merged.
