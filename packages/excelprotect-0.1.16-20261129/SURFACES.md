# ExcelProtect 0.1.16 — SURFACES (same-pass check)

Player-facing behavior change: one command label changes owner.
In-game `/deathrecord ...` now reaches ExcelDeathRecord (its real
owner — lookup and restore), instead of Protect's retired staff-only
summary lookup. Protect's own lookup survives with more detail at
`/excelprotect deaths <player>`. The plain-language Q&A ships in this
package's README.md (same file as the install packet's README).

- Guide knowledge / intents: NO CHANGE owed from this package — the
  build lane's references sweep found no Guide, website, or config
  file directing anyone to Protect's legacy /deathrecord lookup.
- Website pair (index.html + ai-knowledge.json): NO content change
  from this package. (Any plugin-row version display update belongs
  to the install chain's same-pass surfaces, not this record package.)
- What's New (website + in-game changelog): NO ENTRY from this
  package — the install chain owns install-time surfaces.
- Broadcaster tips: NO CHANGE (no tip teaches Protect's legacy
  /deathrecord lookup).
- In-game menus: NO CHANGE (no menu changed; DeathRecord's own menus
  are unchanged — it only regains its plain label).
- Records owed: THIS package (wrv-plugins OPEN DRAFT record PR,
  duplicate check before assembly and again before push). The
  post-install self-test is written into INSTALL-PACKET.md as part
  of the install, not a separate follow-on.
