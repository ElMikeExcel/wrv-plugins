# ExcelProtect 0.1.17 — SURFACES (same-pass check)

Player-facing behavior change: NONE. This update changes only how
ExcelProtect's past-day log files are stored. What it records,
player data, and every staff lookup (/excelprotect export, inspect,
audit, timelines, rollback, restores, Lost & Found) are unchanged.
The plain-language Q&A ships in this package's README.md.

Surfaces staging of record:
~/workspace/protect-logstore-surfaces-20261130/SURFACES-STAGED.md.

- In-game What's New (ExcelWhatsNew changelog.yml): LANDED by the
  install window itself (wrv-install-failsafe-20261130-0504) —
  entry 2026-11-30-excelprotect-logstore, 215 entries, reload
  confirmed from the live file.
- Website What's New: PUBLISHED by the records-package follow-on
  lane, Nov 30, 2026 — the staged draft (SURFACES-STAGED.md
  section 1) verbatim in body wording, version corrected to
  0.1.17, install line filled from the run record (installed
  Nov 30, 2026, boot-verified ~05:11 CT, window 05:04–05:24 CT).
- Website plugin table: ExcelProtect row bumped to 0.1.17, no
  description change (the row still displayed 0.1.14 on the live
  site — the 0.1.15/0.1.16 website row bumps had never landed —
  so the pv-when history now also names 0.1.16 installed
  Nov 29, 2026 and 0.1.15 installed Nov 29, 2026).
- Guide knowledge + intents: CHECKED — NO CHANGE
  (SURFACES-STAGED.md section 2).
- Rotation tips (AutoBroadcaster set): CHECKED — NO CHANGE
  (section 3).
- Menus (ExcelMenu + ExcelBedrockMenu): CHECKED — NO CHANGE
  (section 4).
- Records: THIS package (wrv-plugins OPEN DRAFT record PR,
  duplicate check before assembly and again before push) + Google
  Drive jar/source deposit. The post-install self-test is a
  separate follow-on lane (fired as a D228 drop by the install
  window), not part of this package.
