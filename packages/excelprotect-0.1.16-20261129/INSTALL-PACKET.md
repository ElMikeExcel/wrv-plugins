# Install packet — ExcelProtect 0.1.16 (DeathRecord label fix)

Backlog: P-DEATHRECORD-COMMAND-LABEL-20261129 (Finding F2, LOW, from
the ExcelDeathRecord 0.3.1 self-test —
`~/workspace/protect-exact-restore-build-20261129/SELF-TEST-AND-RECORDS.md`).
Full build record: `~/workspace/protect-deathrecord-label-fix-20261129/RECORD.md`.
Plain-language README: `packet/README.md` (same file ships in the
source tree).

## What this closes

ExcelProtect's legacy `deathrecord` command owned the plain
/deathrecord label for players: an in-game `/deathrecord restore
<player>` reached Protect's summary lookup, which treated the word
"restore" as a player name. ExcelDeathRecord's restore was reachable
in game only via the namespaced `/exceldeathrecord:deathrecord …`
label (console reached DeathRecord directly).

0.1.16 RETIRES Protect's legacy command — its plugin.yml registration,
its onCommand case, and its executor are all removed. The lookup loses
nothing: it only counted Protect's own death snapshots and destroyed
items and pointed at export, and `/excelprotect deaths <player>`
already does that job with more detail (timestamps, death messages,
and restore). That replacement is named in the README and in the
plugin.yml comment. With the registration gone, the plain label
belongs to ExcelDeathRecord alone. ExcelDeathRecord itself is NOT
changed by this packet. The `/excelprotect import deathrecord
<folder>` subcommand is part of /excelprotect, not a label, and is
unchanged.

## Lineage

Built on the verified live lineage: a clean copy of
`~/workspace/protect-exact-restore-build-20261129/lineage/protect-0.1.15/`
(the tree PR #330 recorded). Before any change, that tree was rebuilt
on this lane with its own local-build.sh and produced a jar
BYTE-IDENTICAL to the installed 0.1.15 packet jar (306,025 B, sha256
fb644613dc83ec961a0086ba38adf5f87a990edb4f218d5f92cf4eba4dc22200;
JUnit 135/135). Source tree for this release:
`~/workspace/protect-deathrecord-label-fix-20261129/tree/`.

## Candidate

- ExcelProtect-0.1.16.jar — 305,806 B — sha256
  `d59057e3a6276e949017ced634d5d90a5c5d79d4cff657e8a1b417510150182a`
  (deterministic: two builds byte-identical; JUnit 136/136 including
  the new pluginYmlDoesNotRegisterDeathrecord check; fingerprint gate
  PASS, build marker EXC-PROTECT-0.1.16-WRV-20261129-01-e14116)

## Live-baseline check (at the window, before Shut Down)

Pull the live ExcelProtect jar and hash it. It must still equal the
installed 0.1.15 jar: 306,025 B, sha256
`fb644613dc83ec961a0086ba38adf5f87a990edb4f218d5f92cf4eba4dc22200`.
If it differs, STOP: the live lineage moved — re-run the lineage check
before swapping anything.

## Scope

One jar swap in D:/muse-servers/wrv/plugins, nothing else:

- ExcelProtect-0.1.15.jar -> ExcelProtect-0.1.16.jar

NO config change, NO data change. Standard backup-first: keep the
0.1.15 jar as the rollback artifact. Independent of the pending
ExcelDeathRecord 0.3.2 entry — either order works; 0.3.2's baseline
gate is on the DeathRecord jar only.

## Rollback

Swap ExcelProtect-0.1.15.jar back in and restart. 0.1.16 writes
nothing new to disk; records and streams are format-identical.
(Rolling back restores the label clash — that is the known cost.)

## Verification (boot + self-test)

- Boot log: "[ExcelProtect] READY version=0.1.16", no SEVERE.
- Post-install self-test (part of the install, per the standing rule):
  from console, `deathrecord restore <any name>` must be answered by
  ExcelDeathRecord (its menu / "no death records on file" line) and
  must NOT produce Protect's old "[DeathRecord] <name>: N death
  snapshot(s), N destroyed item(s)" summary; `excelprotect status`
  must answer version=0.1.16; `excelprotect deaths <any name>` must
  still answer (the replacement lookup). This exact trio passed on
  this lane's scratch Paper 26.2 rig with Protect 0.1.16 +
  DeathRecord 0.3.1 loaded together (RECORD.md has the log lines).
