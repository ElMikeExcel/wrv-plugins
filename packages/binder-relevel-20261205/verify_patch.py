#!/usr/bin/env python3
"""Binder of Worlds re-level patch drift checker (P-BINDER-RELEVEL-20261205).

Read-only against the target tree (design SS5c). Prints one line per
manifest entry - PATCHED / UPSTREAM / DIVERGED / MISSING - plus any
UNPATCHED-NEW level-bearing files found under the Binder boss/item
folders that the manifest does not know, and a summary count.

Usage:
    python3 verify_patch.py <target-tree> [--patch-dir <dir>]
                            [--expect-patched]

Exit 0 only when all entries are PATCHED and no UNPATCHED-NEW exist.
With --expect-patched, a DIVERGED or UPSTREAM result also writes
DIVERGENCE.md in the patch dir (the after-install drift flag).
"""
import argparse
import hashlib
import sys
from pathlib import Path

import yaml

SCAN_DIRS = [
    "custombosses/the_binder_of_worlds",
    "customitems/the_binder_of_worlds/normal",
    "customitems/the_binder_of_worlds/hard",
    "customitems/the_binder_of_worlds/mythic",
]


def sha256(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("target_tree")
    ap.add_argument("--patch-dir", default=str(Path(__file__).resolve().parent))
    ap.add_argument("--expect-patched", action="store_true")
    args = ap.parse_args()

    patch_dir = Path(args.patch_dir)
    target = Path(args.target_tree)
    manifest = yaml.safe_load((patch_dir / "PATCH-MANIFEST.yml").read_text(encoding="utf-8"))
    entries = manifest["entries"]

    counts = {"PATCHED": 0, "UPSTREAM": 0, "DIVERGED": 0, "MISSING": 0}
    problems = []
    known = set()
    for entry in entries:
        rel = entry["path"]
        known.add(rel)
        fpath = target / rel
        if not fpath.is_file():
            state = "MISSING"
        else:
            digest = sha256(fpath.read_bytes())
            if digest == entry["patched_sha256"]:
                state = "PATCHED"
            elif digest == entry["upstream_sha256"]:
                state = "UPSTREAM"
            else:
                state = "DIVERGED"
        counts[state] += 1
        print(f"{state} {rel}")
        if state in ("DIVERGED", "UPSTREAM"):
            problems.append(rel)

    new_files = []
    for scan in SCAN_DIRS:
        folder = target / scan
        if not folder.is_dir():
            continue
        for fpath in sorted(folder.glob("*.yml")):
            rel = f"{scan}/{fpath.name}"
            if rel not in known:
                new_files.append(rel)
                print(f"UNPATCHED-NEW {rel}")

    print(
        "SUMMARY patched={PATCHED} upstream={UPSTREAM} diverged={DIVERGED} "
        "missing={MISSING} unpatched_new={new} total={total}".format(
            new=len(new_files), total=len(entries), **counts
        )
    )

    if args.expect_patched and (counts["DIVERGED"] or counts["UPSTREAM"]):
        flag = patch_dir / "DIVERGENCE.md"
        lines = ["# Binder re-level patch DIVERGENCE (verify --expect-patched)", ""]
        lines += [f"- {state_file}" for state_file in problems]
        flag.write_text("\n".join(lines) + "\n", encoding="utf-8")
        print(f"DIVERGENCE flag written: {flag}")

    ok = counts["PATCHED"] == len(entries) and not new_files
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
