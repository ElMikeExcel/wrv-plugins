# ExcelProtect 0.1.17 - Log Store cleanup, on the current live version

## What is ExcelProtect?
ExcelProtect is the server's record keeper. It writes down what happens
in the game (blocks placed and broken, chests opened, items dropped,
fights, deaths, and more) into one log file per kind of record per day,
so staff can look things up later, roll back damage, and restore lost
items.

## What does this update change?
Two things ride in this one update, and the first one is not new:

1. It keeps the fix that is already live. The version on the server
   right now (0.1.16) retired ExcelProtect's old /deathrecord command
   so the plain /deathrecord name belongs to ExcelDeathRecord, the
   plugin that restores items from a death. An earlier draft of the
   log cleanup was built on the version before that fix and would
   have brought the old command clash back. This update is built on
   top of the live version, so the fix stays.

2. It adds the log-store cleanup. For every past day, ExcelProtect is
   supposed to keep one compressed copy of the day's log (a .jsonl.gz
   file) and remove the plain copy (.jsonl). Since the server moved
   to the home PC on November 21, 2026, the plain copies were never
   actually removed, so most days were stored twice. By November 30
   the log store had grown to about 175 MB, with about 105 MB of that
   being plain duplicate copies. No records were lost or damaged.

   At its daily cleanup, ExcelProtect now removes a past day's plain
   copy only after the compressed copy has been checked end to end
   and proven to hold exactly the same records. If the compressed
   copy is damaged or does not match, the plain copy is kept. If a
   plain file holds records the compressed copy does not have, those
   records are added into the compressed copy first, never thrown
   away. The first cleanup after this update installs should remove
   roughly 105 MB of plain duplicates (measured exactly at install).

## What happens to my existing log files?
- Past days that exist in both forms end up as one compressed file
  per day, with the same records in it.
- Today's log file is never touched. It is still being written.
- A damaged compressed file never causes a deletion.
- Files older than the existing 30-day retention setting are handled
  exactly as before. This update does not change retention.
- Nothing about what gets recorded changes.

## I used Protect's old /deathrecord lookup. Where did it go?
That changed in the already-live 0.1.16 and stays changed here. Use
/excelprotect deaths <player> for Protect's own death snapshots (with
times, death messages, and restore), or /deathrecord for
ExcelDeathRecord's lookup and restore.

## How do I turn the cleanup off?
In plugins/ExcelProtect/config.yml, set:

```yaml
log-store:
  drop-plain-after-verified-gzip: false
```

Then restart the server. With it off, the daily cleanup does not
compress or remove any plain day file. Both formats accumulate again
and the store grows faster, but nothing is deleted by the cleanup.
The /deathrecord fix has no off switch; it is a command-name fix.

## What does it cost or require?
Nothing extra. No new plugins, no database, no player action. The
cleanup runs as part of the housekeeping ExcelProtect already did
every day and at startup.

## What stays unchanged?
- What ExcelProtect records, and how staff query it (/excelprotect
  export, inspect, audit, timelines, rollback, restores, Lost & Found).
- The 30-day retention setting and the aggregates kept after it.
- Player data, inventories, and the world. This update only touches
  how ExcelProtect's own past-day log files are stored, plus keeping
  the already-live command fix.
