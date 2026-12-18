# ExcelBossTrial v14 — Binder of Worlds phase fix

## What is this?
An update to the server's boss-trial plugin. It fixes the Binder of Worlds
dragon fight, which could never be finished: every time the dragon changed
phase, the fight restarted as a brand-new phase-1 trial with a broken health
pool, and then closed itself as "gone."

## What changes for players?
- The Binder dragon fight now runs as one fight through all four phases,
  the way it was designed. It can actually be cleared.
- The dragon's health pool is capped at 90,000, so the pool number can never
  blow up to the trillion-point value the bug produced.
- Nothing else about the fight changes: the 45 HP-per-hit trial governor is
  the same rule the trial has always had. No player damage rules change.

## What is the "cap-exempt" thing in the config?
Test instrumentation for the server's own staged proofs — it lets a named
tester bypass the per-hit cap so a test fight can be run quickly. It ships
turned OFF with an empty tester list, and it needs three things at once to
do anything (switched on, an in-game tester tag, and a listed account).
Players never interact with it.

## How do I turn the fix off?
Roll back to the v13 jar (kept as a .bak beside the live jar at install)
and remove the small testmode block the install appended to the config.
Everything else about the plugin is untouched.

## What stays unchanged?
Every other chapter (Warden, elders, Wither), all rewards, seals, claims,
and the rest of the trial system behave exactly as v13 did.
