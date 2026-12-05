#!/usr/bin/env python3
"""Binder of Worlds re-level patch applier (P-BINDER-RELEVEL-20261205).

Idempotent, hash-keyed applier for PATCH-MANIFEST.yml (design SS5b).
Manifest carries 56 entries: the original 53 re-level entries plus
the 3-entry zapper-summon addendum (run 1589, section
addendum-zapper-fix in PATCH-MANIFEST.yml).

Usage:
    python3 apply_patch.py <target-tree> [--patch-dir <dir>]

<target-tree> is a tree whose layout mirrors the EliteMobs plugin
folder: custombosses/..., customitems/..., content_packages/...

Per manifest entry:
  - target hash == patched_sha256  -> already applied, no-op
  - target hash == upstream_sha256 -> apply the entry's anchored
    line replacements, re-hash, assert the patched hash matches
  - target hash == neither         -> HALT: write nothing to the
    target tree, write DIVERGENCE.md in the patch dir, exit 3
  - target file missing            -> HALT, exit 4

All entries are validated and all patched contents are computed in
memory BEFORE any file is written, so a halt leaves the target tree
untouched (no partial writes).
"""
import argparse
import hashlib
import sys
from pathlib import Path

import yaml


def sha256(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def apply_changes(data: bytes, changes) -> bytes:
    """Apply anchored line replacements. Each change names the full
    line content (without line ending) to find and its replacement.
    A change replaces exactly `occurrences` matching lines (default
    1); any other hit count is a HALT. The zapper addendum entries
    use occurrences: 4 - the same broken sValue line appears once
    per ray tower in each power file."""
    text = data.decode("utf-8")
    lines = text.splitlines(keepends=True)
    for change in changes:
        anchor_from = change["anchor_from"]
        anchor_to = change["anchor_to"]
        expected = int(change.get("occurrences", 1))
        hits = []
        for i, line in enumerate(lines):
            ending = ""
            body = line
            if body.endswith("\r\n"):
                body, ending = body[:-2], "\r\n"
            elif body.endswith("\n"):
                body, ending = body[:-1], "\n"
            if body == anchor_from:
                hits.append((i, ending))
        if len(hits) != expected:
            raise ValueError(
                f"anchor {anchor_from!r} matched {len(hits)} lines, "
                f"expected {expected}"
            )
        for i, ending in hits:
            lines[i] = anchor_to + ending
    return "".join(lines).encode("utf-8")


def write_divergence(patch_dir: Path, rows) -> Path:
    flag = patch_dir / "DIVERGENCE.md"
    lines = ["# Binder re-level patch DIVERGENCE", ""]
    for path, expected_up, expected_patched, found in rows:
        lines.append(f"- file: {path}")
        lines.append(f"  expected upstream sha256: {expected_up}")
        lines.append(f"  expected patched sha256: {expected_patched}")
        lines.append(f"  found sha256: {found}")
    flag.write_text("\n".join(lines) + "\n", encoding="utf-8")
    return flag


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("target_tree")
    ap.add_argument("--patch-dir", default=str(Path(__file__).resolve().parent))
    args = ap.parse_args()

    patch_dir = Path(args.patch_dir)
    target = Path(args.target_tree)
    manifest = yaml.safe_load((patch_dir / "PATCH-MANIFEST.yml").read_text(encoding="utf-8"))
    entries = manifest["entries"]

    planned = []  # (path, new_bytes)
    diverged = []
    missing = []
    already = 0
    for entry in entries:
        rel = entry["path"]
        fpath = target / rel
        if not fpath.is_file():
            missing.append(rel)
            continue
        data = fpath.read_bytes()
        digest = sha256(data)
        if digest == entry["patched_sha256"]:
            already += 1
            continue
        if digest != entry["upstream_sha256"]:
            diverged.append((rel, entry["upstream_sha256"], entry["patched_sha256"], digest))
            continue
        try:
            new_data = apply_changes(data, entry["changes"])
        except ValueError as exc:
            print(f"HALT anchor failure in {rel}: {exc}")
            return 5
        if sha256(new_data) != entry["patched_sha256"]:
            print(f"HALT patched-hash mismatch for {rel}")
            return 5
        planned.append((fpath, new_data))

    if missing:
        for rel in missing:
            print(f"MISSING {rel}")
        print(f"HALT: {len(missing)} manifest file(s) missing; nothing written")
        return 4
    if diverged:
        flag = write_divergence(patch_dir, diverged)
        for rel, up, patched, found in diverged:
            print(f"DIVERGED {rel} found={found}")
        print(f"HALT: {len(diverged)} diverged file(s); nothing written; flag at {flag}")
        return 3

    for fpath, new_data in planned:
        fpath.write_bytes(new_data)
    print(f"APPLIED {len(planned)} file(s); ALREADY-PATCHED {already}; TOTAL {len(entries)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
