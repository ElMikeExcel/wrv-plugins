package excelemfixes.bedrockabilities;

import excelemfixes.shared.Views;

import java.util.ArrayList;
import java.util.List;

/**
 * The per-player ability-input settings screen
 * (ExcelEMFixes v36, bedrock-abilities): one shared Views
 * definition rendered by the pack's MenuRenderer as a Java
 * chest GUI or a Bedrock form - the two platforms can never
 * drift apart. Opened by /abilities settings (alias
 * /abilities toggles); the Bedrock /abilities form carries
 * the same three toggles as rows of its own as well.
 *
 * Rows: one per gesture leg (Sneak chord, Sneak hold,
 * Class Sigil), then the v35 hotbar-swap toggle, then
 * Close. A row shows the player's OWN choice; a leg the
 * server has off says so on the row, and flipping it still
 * saves the player's choice for if the server turns it
 * back on (the merge rule - server AND player - lives in
 * GesturePrefs). The /abilities menu itself is NOT a row:
 * it is the permanent fallback and can never be toggled
 * off (Mike's Nov 29, 2026 ruling: every way stays).
 *
 * Pure composition - no Bukkit, no EliteMobs; the module
 * gathers the live facts and routes the actions.
 */
public final class AbilityInputsView {

    /** The renderer action prefix this module owns. */
    public static final String PREFIX = "bedrockabilities";

    public static final String ACTION_CHORD = PREFIX + ":chord";
    public static final String ACTION_HOLD = PREFIX + ":hold";
    public static final String ACTION_SIGIL = PREFIX + ":sigil";
    public static final String ACTION_SWAP = PREFIX + ":swap";
    public static final String ACTION_RAISE_CONFIRM = PREFIX + ":raiseconfirm";

    public static final String TITLE = "Ability Inputs";

    private AbilityInputsView() {}

    /** Maps a renderer action to its gesture leg; null for non-leg actions. */
    public static GesturePrefs.Leg legForAction(String action) {
        if (ACTION_CHORD.equals(action)) {
            return GesturePrefs.Leg.CHORD;
        }
        if (ACTION_HOLD.equals(action)) {
            return GesturePrefs.Leg.HOLD;
        }
        if (ACTION_SIGIL.equals(action)) {
            return GesturePrefs.Leg.SIGIL;
        }
        return null;
    }

    /**
     * Builds the screen from the player's choices, the
     * server's settings, whether the sigil leg is live on
     * this server (config on AND registered with
     * ExcelItems), and the player's swap state.
     */
    /** The pre-v47 shape, kept for its tests: no Raise Ally row. */
    public static Views.View view(GesturePrefs prefs, GestureSettings server,
                                  boolean sigilLive, boolean swapOn,
                                  boolean swapLive) {
        return build(prefs, server, sigilLive, swapOn, swapLive, null, false, false);
    }

    /**
     * The v47 shape: adds the Raise Ally confirm row. The row's
     * state comes from ExcelDowned through RaiseConfirmBridge
     * (raiseConfirmOn = the player's effective state);
     * raiseConfirmLive false (ExcelDowned absent or pre-1.0.7)
     * renders the row as unavailable instead of inventing a
     * state - there is no local copy of the preference.
     */
    public static Views.View view(GesturePrefs prefs, GestureSettings server,
                                  boolean sigilLive, boolean swapOn,
                                  boolean swapLive, Boolean raiseConfirmOn,
                                  boolean raiseConfirmLive) {
        return build(prefs, server, sigilLive, swapOn, swapLive,
                raiseConfirmOn, raiseConfirmLive, true);
    }

    private static Views.View build(GesturePrefs prefs, GestureSettings server,
                                    boolean sigilLive, boolean swapOn,
                                    boolean swapLive, Boolean raiseConfirmOn,
                                    boolean raiseConfirmLive,
                                    boolean includeRaiseRow) {
        List<Views.Button> buttons = new ArrayList<>();
        buttons.add(legButton(GesturePrefs.Leg.CHORD, ACTION_CHORD,
                prefs.chord(), server.chordEnabled(),
                "Double-tap sneak, then click to cast."));
        buttons.add(legButton(GesturePrefs.Leg.HOLD, ACTION_HOLD,
                prefs.hold(), server.holdEnabled(),
                "Hold sneak and click to cast."));
        buttons.add(legButton(GesturePrefs.Leg.SIGIL, ACTION_SIGIL,
                prefs.sigil(), server.sigilEnabled() && sigilLive,
                "Hold the Class Sigil item and click to cast."));
        if (swapLive) {
            buttons.add(Views.Button.content(ACTION_SWAP,
                    "Hotbar swap: " + onOff(swapOn), "CHEST",
                    List.of("Slots 1-3 become your abilities.",
                            "Your real items come back when you turn it off.")));
        } else {
            buttons.add(Views.Button.content(ACTION_SWAP,
                    "Hotbar swap: off on this server", "CHEST",
                    List.of("The server has the hotbar swap turned off.")));
        }
        if (includeRaiseRow && raiseConfirmLive && raiseConfirmOn != null) {
            buttons.add(Views.Button.content(ACTION_RAISE_CONFIRM,
                    "Raise Ally confirm: " + onOff(raiseConfirmOn),
                    "TOTEM_OF_UNDYING",
                    List.of("Ask before you cast Raise Ally.",
                            "Off = Raise Ally casts at once on the ally you aim at.",
                            "Same choice as /raiseally confirm on|off.")));
        } else if (includeRaiseRow) {
            buttons.add(Views.Button.content(ACTION_RAISE_CONFIRM,
                    "Raise Ally confirm: unavailable", "TOTEM_OF_UNDYING",
                    List.of("ExcelDowned is not answering right now.",
                            "Use /raiseally confirm on|off instead.")));
        }
        buttons.add(Views.Button.nav("core:close", "Close", "BARRIER"));
        return new Views.View(TITLE, buttons,
                "Turn each ability input on or off - for you only. "
                        + "The abilities menu always works, whatever you pick here.");
    }

    private static Views.Button legButton(GesturePrefs.Leg leg, String action,
                                          boolean playerOn, boolean serverOn,
                                          String what) {
        String icon = switch (leg) {
            case CHORD -> "NOTE_BLOCK";
            case HOLD -> "OAK_PRESSURE_PLATE";
            case SIGIL -> "AMETHYST_SHARD";
        };
        List<String> lore = new ArrayList<>();
        lore.add(what);
        if (!serverOn) {
            lore.add("Off on this server right now - your choice is");
            lore.add("saved for if it comes back.");
        }
        return Views.Button.content(action,
                leg.label() + ": " + onOff(playerOn), icon, lore);
    }

    private static String onOff(boolean on) {
        return on ? "On" : "Off";
    }
}
