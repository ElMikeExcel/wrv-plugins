# README Q&A supplement — ExcelEMFixes v66–v69

Staged by the v66-v69 surfaces lane (Dec 6, 2026) for fold-in
to the ExcelEMFixes source README at the next records deposit.
Coverage check that produced this file: the cumulative v69
build tree README
(~/workspace/board-r1541-wave/build-emfixes-v69-rebased/README.md)
already documents the v66 farmable-grants registry
(farmable-grants.enabled / .retired / .defs, bundled
farmable-grants.yml), but has NO section for the v67
drop-guide / tracker auto-regeneration, the v68 expansions
reconcile, or the v69 tracker dungeon derivation (grep
"auto-regenerate" = 0, "known-unregistered" = 0,
"discovered-packs" = 0 in that README). The three sections
below close that gap, in the house Q&A shape.

## Drop Guide + Progress Tracker auto-regeneration (v67)

- What is it? At every enable and reload, the drop-guide and
  tracker modules scan the live EliteMobs data folder
  (customquests, custombosses, customitems) and merge in any
  enabled boss or quest missing from the drops index or the
  tracker catalog, so new content appears in /drops and
  /progress without a manual index rebuild.
- How do I use it? Nothing to use: it runs by itself at
  start/reload. Hand-written (explicit) index and catalog
  entries always win and are never overwritten; every
  generated entry is logged by name.
- Requirements / costs? None for players. No items, no fees.
- What happens to players' data? The generated entries are
  added to the same drops-index / tracker-catalog data the
  modules already load. If a scan fails, the existing data is
  left standing (nothing is cleared).
- How do I turn it off? Per module, with its auto-regenerate
  setting (absent = on).
- What stays unchanged? /drops and /progress themselves:
  same commands, same pages, same hand-written entries.

## Expansions reconcile (v68)

- What is it? An operator-visibility check inside the
  expansions module. On enable and at the head of every
  proposer tick it compares the bundled release rows, the
  live release-state overlay, and the actual EliteMobs
  content_packages folder, and registers any content package
  no bundled row references into
  plugins/ExcelEMFixes/expansions/discovered-packs.txt
  (first-seen preserved), logging a RECONCILE summary plus
  one warning per unknown pack or drift finding.
- How do I use it? Console/admin only:
  /excelexpansions reconcile re-runs the check; the status
  line reports the last summary. Packages known to be
  support/sub-piece files are classified ahead of time in
  modules.expansions.reconcile.known-unregistered (the 15
  evidence-backed names ship in the config).
- Requirements / costs? None. Read-only against live data
  apart from its own discovered-packs register.
- What happens to players' items/progress? Nothing.
  Unknown packs are REGISTERED ONLY: never auto-released,
  never given an invented id, band, phase or floor. A
  bundled data update (a human step) is what makes a new
  pack evaluable for release.
- How do I turn it off? It is part of the expansions
  module; disabling that module disables reconcile with it.
- What stays unchanged? Release gating, the release ladder,
  auto-release rules, and every already-released pack.

## Tracker dungeon derivation (v69)

- What is it? The tracker half of the v67 pattern, completed
  for dungeons: at every tracker load, enabled INSTANCED_
  DUNGEON / DYNAMIC_DUNGEON content packages are read from
  the live EliteMobs content_packages data and any dungeon
  missing from the tracker catalog is derived (name, world,
  objectives) and registered.
- How do I use it? Automatic, like v67. Hand-written catalog
  entries always win; every derived dungeon is logged by
  name (34 generated on the first live boot).
- Requirements / costs? None for players.
- What happens to players' data? Missing dungeons are added
  to the tracker catalog data; existing entries and player
  progress are untouched, and a failed derivation leaves the
  catalog standing.
- How do I turn it off? The tracker's existing
  auto-regenerate setting (absent = on) covers it.
- What stays unchanged? /progress: same pages, same
  buttons, same quest and boss entries.
