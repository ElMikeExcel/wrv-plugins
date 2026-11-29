# ExcelLoginGrace — PLAYER GUIDE

When you log in (or reconnect), you get **10 seconds of login
grace** in every world: nothing can hurt you — mobs, falls, fire,
lava, other players, anything.

The grace ends early the moment you **move** (walk to another
block — just looking around is fine) or **attack** (hit something
or shoot your bow). The hit you land goes through, and after that
you can take damage again — so it protects a reconnect, it is not
a combat trick.

- Logging back in after a crash in a mob-heavy area: stand still
  for a moment and you are safe while the game loads in.
- Teleporting somewhere does not end your grace. Dying and
  respawning does not give you a fresh grace — it is login-only.
- Admins: `/logingrace status [player]` shows who is graced and
  how long is left; `/logingrace reload` reloads the config
  (and clears active graces).
