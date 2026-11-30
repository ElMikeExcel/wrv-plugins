# ExcelProtect 0.1.15 — SURFACES (same-pass check)

Player-facing behavior change: none to learn, nothing to do. If staff
ever restore a player's items, the player now gets back the same exact
items (this release is the Protect half: standing snapshots now carry
the byte-exact payloads a vanishing-loss restore needs). The
plain-language Q&A ships in the install packet's README
(protect-exact-restore-build-20261129/packet/README.md).

- Guide knowledge / intents: NO CHANGE (Protect is a staff-side
  records plugin; nothing player-taught references snapshot internals).
- Website pair (index.html + ai-knowledge.json): NO content change
  from this package. (The plugin-row version display is the parent
  chain's same-pass surface, not a records-package file.)
- What's New (website + in-game changelog): NO ENTRY from this
  package — no player-facing text, menu, price, or command changed.
- Broadcaster tips: NO CHANGE (checked — no tip mentions Protect
  internals or restores).
- In-game menus: NO CHANGE (no menu renders Protect data; the restore
  menu that changed belongs to ExcelDeathRecord 0.3.1 and is covered
  in its own record).
- Records owed at install: THIS package (wrv-plugins OPEN DRAFT record
  PR, G2 duplicate check before push) + the post-install self-test
  lane's verdicts in the build folder.
