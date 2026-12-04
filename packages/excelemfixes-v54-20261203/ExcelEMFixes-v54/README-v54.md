# ExcelEMFixes v54 - expansions module, plain-language README
What is it? ExcelExpansions - the storyline release watcher - now
lives inside ExcelEMFixes as the "expansions" module instead of
being its own plugin. Same watcher, same ladder, same rules.
What does it do? It watches active players' highest level killed
and releases the next expansion pack when most active players are
in its band. Ladder packs and the three arenas/finale (Iron League,
Diamond League, Binder of Worlds) release automatically; seasonal
packs still open and retire by Mike's tap.
What happened to my progress? Nothing was lost: on the first boot
the module copies the old plugin's release state and level store
word-for-word (it logs the copy with a checksum) and keeps playing
from exactly where the standalone left off.
How do I turn it off? Set modules.expansions.enabled: false in the
ExcelEMFixes config and restart - the watcher stops and its
/excelexpansions command disappears; every other module is
untouched. Set release.auto-release: false inside the module
section to go back to tap-only releases.
What stays unchanged? The gates (floor 25, ladder 35 to 120), who
counts as active, the majority rule, all released packs, and the
old plugin's data folder, which stays on disk as the backup until
the fleet archives it.
