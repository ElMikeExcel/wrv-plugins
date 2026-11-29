# ExcelLoginGrace — CHANGELOG

## 1.0.0 — Nov 19, 2026 (D132)

- New plugin. On login/reconnect a player gets 10 seconds of
  no-damage protection in ALL worlds (D132, Mike Nov 19, 2026;
  widened from the fleet's EliteMobs-only recommendation).
- Grace ends early on the player's first move (changing blocks)
  or first attack (landing a hit, or firing a bow). The
  triggering attack lands; from then on the player can take
  damage again (Nether precedent, D132 addendum).
- While graced, all damage causes are blocked (mob, player,
  fall, fire, lava, void, drowning). One join chat line;
  no countdown, no sounds, no particles.
- Config: `grace-seconds` (10, clamped 1–120),
  `message-on-join`, `join-message`, `debug`.
  Admin: `/logingrace status [player]` and `/logingrace reload`
  (`excelgrace.admin`, default op).
- Teleports do not end grace; respawns do not grant it
  (login-only). State is in-memory only, no files.
