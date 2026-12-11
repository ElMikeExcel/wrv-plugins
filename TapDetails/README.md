# TapDetails v2

**What is it?**
A tiny standalone Paper plugin that gives Bedrock players a details step before they commit to a choice. Bedrock players have no hover, so tapping an entry can't show what it is first. TapDetails fixes that, on two surfaces:

- **Form menus:** tap an entry once and you get a detail screen (the entry's name + its full detail text) with **Select** and **Back** buttons. Only the second tap — Select — actually chooses the entry. Back returns to the list, and closing any screen chooses nothing.
- **Chest GUIs (new in v2):** in a chest-style menu, a Bedrock player's first tap on an item only inspects it (nothing is taken); a second tap on the same item takes it. This makes chest layouts viable for Bedrock players, who otherwise can't preview an item before grabbing it.

v2 replaces v1 (the form-only build, originally labelled 1.0.0). The old chest build labelled 1.1.0 was superseded before it ever shipped — do not use it. Versions are plain sequential from now on (v1, v2, …).

**Who is it for?**
Any server owner running Geyser/Floodgate whose menus are used by Bedrock (console/phone) players. Other plugins call TapDetails; it is a library-plugin, not a menu by itself.

**How do I use it?**
1. Drop `TapDetails-v2.jar` in `plugins/` alongside Geyser-Spigot (and/or Floodgate) and restart. If `TapDetails-1.0.0.jar` is still in `plugins/`, remove it — v2 carries both the v1 form surface and the v2 chest surface, and the two jars must not run side by side.
2. Try the built-in demo: a Bedrock player runs `/tapdemo` — tap an entry, read its details, tap Select or Back.
3. From your own plugin, depend on it softly and call:
   `TapDetailsAPI.show(player, "Title", List.of(new TapEntry("id1", "Short label", "Full detail text")), id -> { /* player selected id1 */ });`
   If it returns `false` (Java player, no Geyser/Floodgate, form failed), show your normal direct-selection menu instead — that fallback is the caller's job and TapDetails never blocks it.

**What does it require / cost?**
Paper 1.21+, Java 21+. Geyser-Spigot and/or Floodgate for the actual forms (soft dependencies — without them the plugin loads fine and simply reports "not available"). Free; no accounts, no network calls of its own.

**What happens to players' items or data?**
On the chest surface, a first (inspect) tap never moves an item — the click is cancelled; only the confirming second tap lets the normal take happen. TapDetails holds no items of its own, no inventory, and no player data beyond the screen/interaction that is currently open. It stores nothing on disk except its small config.

**How do I change the settings?**
Edit `plugins/TapDetails/config.yml` and restart: `words.select` / `words.back` are the form button words, and `chest.enabled` / `chest.arm-timeout-seconds` (default 30) control the chest inspect-then-take behaviour. Entry names and detail text all come from the calling plugin.

**How do I turn it off?**
Remove the jar (or stop depending on it). Callers that soft-depend fall back to direct selection automatically; nothing breaks and no data is left behind except the optional config folder, which you can delete.

**What stays unchanged?**
Java players never see TapDetails — they keep hover tooltips and one-click menus/chests. Your menus, items, and rewards behave exactly as before for everyone; TapDetails only adds the extra detail/inspect step for Bedrock users when a caller chooses to use it.
