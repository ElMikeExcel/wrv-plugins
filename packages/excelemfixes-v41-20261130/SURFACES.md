# ExcelEMFixes v41 — surfaces record (Nov 30, 2026)

Install gate verified first: INSTALLED.txt (failsafe run
20261130-2004) places plugins/ExcelEMFixes-v41.jar at 834,389 B /
SHA-256 96aa657b6e65941facf3f22c0e5955ff58b4e3bfb7b3563fa2fcc7776954b4ee
= this package's candidate jar exactly. Boot clean, SEVERE 0,
fall-return module enabled.

- GitHub release: `excelemfixes-v41` in ElMikeExcel/wrv-plugins —
  https://github.com/ElMikeExcel/wrv-plugins/releases/tag/excelemfixes-v41
  Assets: ExcelEMFixes-v41.jar (834,389 B, digest
  sha256:96aa657b6e65941facf3f22c0e5955ff58b4e3bfb7b3563fa2fcc7776954b4ee)
  + README-fall-return.md. G2 duplicate guard run before creation:
  no release existed for the tag; pr-exists.sh found no open/draft PR
  matching excelemfixes-v41 or fall-return in either repo.
- Website What's New: winkreyesvalley PR #365 (MERGED, merge commit
  ec0415d) — Nov 30, 2026 change-log entry
  cl-emfixes-v41-fall-return ("Bosses can't get stuck below their
  arena"), ExcelEMFixes plugin row v39 -> v41 with the Fall Return
  module listed, ai-knowledge.json plugin chunk mirrored. Merged main
  byte-verified: index.html e4d06e0f0383f3806a3ee5c62cd4cff267795e78
  ebb8d4038a41ae3bcbb3fa12, ai-knowledge.json
  aa21a1855fe3a6cc869fef6981faa39e5d650c6fb82cc9a750fcceb9de2e7043.
  G3 Pages deploy check: run 46562037283 completed / success.
  Registry whatsnew.yml gained the matching record
  (2026-11-30-emfixes-v41-fall-return, game + site blocks); the
  generated changelog candidate for the in-game entry is staged with
  the surfaces lane's result. NOTE: the live site had drifted from
  the registry (a live-only ExcelProtect entry plus two registry-only
  items), so the website files were spliced surgically onto live main
  instead of publishing raw generator output, which would have
  dropped live content.
- In-game ExcelWhatsNew entry: NOT placed by this lane — TEXT
  PENDING in the install queue MANIFEST
  (2026-11-30-emfixes-v41-fall-return), failsafe-owned; its condition
  (v41 INSTALLED) is now met.
- Guide knowledge: CHECKED. No new command, so no intents change.
  The Fall Return fact rides the ExcelEMFixes plugin chunk of the
  website ai-knowledge.json (updated in PR #365); a make-guide-
  knowledge.py regen from that file was run as proof and contains
  the Fall Return text (240 chunks, source sha aa21a185…). The
  in-game Guide knowledge.yml live sync rides the TEXT lane.
- Rotation tips: CHECKED — no tip added. Fall Return is automatic
  and invisible in normal play; there is no player action to teach.
- Menus: CHECKED — no menu change. The module adds no command and
  no UI; ExcelMenu + ExcelBedrockMenu coverage is unchanged on both
  platforms.
- README: the build tree README.md (this package) carries the
  fall-return section with the plain-language Q&A.
