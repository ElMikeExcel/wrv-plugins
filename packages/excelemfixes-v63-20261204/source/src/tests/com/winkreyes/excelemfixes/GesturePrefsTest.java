import excelemfixes.bedrockabilities.AbilityInputsView;
import excelemfixes.bedrockabilities.GesturePrefs;
import excelemfixes.bedrockabilities.GestureSettings;
import excelemfixes.bedrockabilities.StatusCommand;
import excelemfixes.shared.Views;

import java.util.List;

/**
 * Per-player gesture toggles + the v36 permission shape
 * (ExcelEMFixes v36, bedrock-abilities): the merge rule
 * (server AND player per leg, server stays master), the
 * leg key parsing, the settings screen's composition, and
 * the player's own status lines (the surface a non-admin
 * player now gets from /abilities status).
 */
public final class GesturePrefsTest {

    public static void run() {
        System.out.println("== GesturePrefsTest ==");
        defaultsAndKeys();
        mergeRule();
        settingsView();
        raiseConfirmView();
        playerStatus();
        permissionShape();
    }

    private static void defaultsAndKeys() {
        Check.ok(GesturePrefs.DEFAULTS.chord()
                && GesturePrefs.DEFAULTS.hold()
                && GesturePrefs.DEFAULTS.sigil(),
                "defaults: every input on (v34/v35 behavior)");
        Check.eq(GesturePrefs.Leg.CHORD, GesturePrefs.Leg.fromKey("chord"),
                "fromKey: chord");
        Check.eq(GesturePrefs.Leg.HOLD, GesturePrefs.Leg.fromKey("HOLD"),
                "fromKey: case-insensitive");
        Check.eq(GesturePrefs.Leg.SIGIL, GesturePrefs.Leg.fromKey(" sigil "),
                "fromKey: trims");
        Check.eq(null, GesturePrefs.Leg.fromKey("jump"),
                "fromKey: unknown leg is null (nothing binds to jump)");
        Check.eq(null, GesturePrefs.Leg.fromKey(null), "fromKey: null is null");
        GesturePrefs flipped = GesturePrefs.DEFAULTS.with(GesturePrefs.Leg.HOLD, false);
        Check.ok(flipped.chord() && !flipped.hold() && flipped.sigil(),
                "with: flips only the named leg");
        Check.ok(GesturePrefs.DEFAULTS.hold(), "with: the original is untouched");
    }

    private static void mergeRule() {
        GestureSettings server = GestureSettings.of(
                true, true, true, true, 700L, 1500L, 250L);
        GestureSettings eff = GesturePrefs.DEFAULTS.applyTo(server);
        Check.ok(eff.chordEnabled() && eff.holdEnabled() && eff.sigilEnabled(),
                "merge: defaults over an all-on server change nothing");
        Check.ok(eff.thirdTapUtility(), "merge: third-tap mapping is the server's");
        Check.eq(700L, eff.doubleTapWindowMs(), "merge: double-tap timing is the server's");
        Check.eq(1500L, eff.openWindowMs(), "merge: open-window timing is the server's");
        Check.eq(250L, eff.reopenCooldownMs(), "merge: reopen timing is the server's");

        GesturePrefs picky = new GesturePrefs(false, true, false);
        GestureSettings eff2 = picky.applyTo(server);
        Check.ok(!eff2.chordEnabled() && eff2.holdEnabled() && !eff2.sigilEnabled(),
                "merge: the player's offs win leg by leg");

        GestureSettings serverHoldOff = GestureSettings.of(
                true, false, true, false, 600L, 1000L, 500L);
        GestureSettings eff3 = GesturePrefs.DEFAULTS.applyTo(serverHoldOff);
        Check.ok(!eff3.holdEnabled(),
                "merge: a server-off leg stays off (master switch)");
        Check.ok(eff3.chordEnabled() && eff3.sigilEnabled(),
                "merge: the other legs are untouched by one master off");

        Check.eq(GestureSettings.ALL_OFF, GesturePrefs.DEFAULTS.applyTo(null),
                "merge: a null server reads as all-off, never throws");
    }

    private static void settingsView() {
        Views.View v = AbilityInputsView.view(GesturePrefs.DEFAULTS,
                GestureSettings.DEFAULTS, true, false, true);
        Check.eq("Ability Inputs", v.title(), "view: title");
        Check.eq(5, v.buttons().size(), "view: 3 legs + swap + close");
        Check.eq("Sneak chord: On", v.buttons().get(0).name(), "view: chord row on");
        Check.eq("Class Sigil: On", v.buttons().get(2).name(), "view: sigil row on");
        Check.eq("Hotbar swap: Off", v.buttons().get(3).name(), "view: swap row state");
        Check.ok(v.buttons().get(4).nav(), "view: close is a nav button (Back/Close law)");

        GesturePrefs off = new GesturePrefs(true, false, true);
        Views.View v2 = AbilityInputsView.view(off,
                GestureSettings.DEFAULTS, true, true, true);
        Check.eq("Sneak hold: Off", v2.buttons().get(1).name(),
                "view: the player's off shows on their row");
        Check.eq("Hotbar swap: On", v2.buttons().get(3).name(), "view: swap on shows");

        GestureSettings serverChordOff = GestureSettings.of(
                false, true, true, false, 600L, 1000L, 500L);
        Views.View v3 = AbilityInputsView.view(GesturePrefs.DEFAULTS,
                serverChordOff, false, false, false);
        Check.ok(v3.buttons().get(0).lore().toString().contains("Off on this server"),
                "view: a server-off leg says so in its lore");
        Check.eq("Hotbar swap: off on this server", v3.buttons().get(3).name(),
                "view: swap row names the server-off state");

        Check.eq(GesturePrefs.Leg.CHORD,
                AbilityInputsView.legForAction(AbilityInputsView.ACTION_CHORD),
                "actions: chord maps to its leg");
        Check.eq(GesturePrefs.Leg.SIGIL,
                AbilityInputsView.legForAction(AbilityInputsView.ACTION_SIGIL),
                "actions: sigil maps to its leg");
        Check.eq(null, AbilityInputsView.legForAction(AbilityInputsView.ACTION_SWAP),
                "actions: swap is not a gesture leg");
        Check.eq(null, AbilityInputsView.legForAction("core:close"),
                "actions: renderer chrome is not a leg");
    }

    private static void raiseConfirmView() {
        Views.View on = AbilityInputsView.view(GesturePrefs.DEFAULTS,
                GestureSettings.DEFAULTS, true, false, true, Boolean.TRUE, true);
        Check.eq(6, on.buttons().size(), "raise view: 3 legs + swap + raise + close");
        Check.eq("Raise Ally confirm: On", on.buttons().get(4).name(),
                "raise view: on shows on the row");
        Check.ok(on.buttons().get(5).nav(), "raise view: close stays the nav chrome");

        Views.View off = AbilityInputsView.view(GesturePrefs.DEFAULTS,
                GestureSettings.DEFAULTS, true, false, true, Boolean.FALSE, true);
        Check.eq("Raise Ally confirm: Off", off.buttons().get(4).name(),
                "raise view: off shows on the row");

        Views.View down = AbilityInputsView.view(GesturePrefs.DEFAULTS,
                GestureSettings.DEFAULTS, true, false, true, null, false);
        Check.eq("Raise Ally confirm: unavailable", down.buttons().get(4).name(),
                "raise view: a silent bridge reads unavailable, never a guessed state");
        Check.eq(null, AbilityInputsView.legForAction(
                        AbilityInputsView.ACTION_RAISE_CONFIRM),
                "raise view: the raise action is not a gesture leg");
    }

    private static void playerStatus() {
        List<String> lines = StatusCommand.playerStatusLines(
                "off", GesturePrefs.DEFAULTS, GestureSettings.DEFAULTS);
        Check.eq("Your ability setup:", lines.get(0), "player status: header");
        Check.eq("Hotbar swap (yours): off.", lines.get(1), "player status: swap line");
        Check.eq("Sneak chord (yours): on.", lines.get(2), "player status: chord on");
        Check.ok(lines.get(lines.size() - 1).contains("/abilities settings"),
                "player status: points at the settings door");

        List<String> noSwap = StatusCommand.playerStatusLines(
                null, GesturePrefs.DEFAULTS, GestureSettings.DEFAULTS);
        Check.eq("Hotbar swap: off on this server.", noSwap.get(1),
                "player status: swap leg off server-wide reads plainly");

        GesturePrefs holdOff = new GesturePrefs(true, false, true);
        List<String> mine = StatusCommand.playerStatusLines(
                "on", holdOff, GestureSettings.DEFAULTS);
        Check.ok(mine.get(3).contains("off - your setting"),
                "player status: a player's own off is named as theirs");

        GestureSettings serverSigilOff = GestureSettings.of(
                true, true, false, false, 600L, 1000L, 500L);
        List<String> servers = StatusCommand.playerStatusLines(
                "on", GesturePrefs.DEFAULTS, serverSigilOff);
        Check.ok(servers.get(4).contains("off - off on this server"),
                "player status: a server off is named as the server's");
    }

    private static void permissionShape() {
        Check.eq("exceleitemobsabilitybedrockbridge.use",
                StatusCommand.USE_PERMISSION, "use node: exact string");
        Check.eq("exceleitemobsabilitybedrockbridge.admin",
                StatusCommand.PERMISSION, "admin node: unchanged from the standalone");
        Check.ok(StatusCommand.isAdmin(true, false), "admin gate: console still passes");
        Check.ok(!StatusCommand.isAdmin(false, false),
                "admin gate: a plain player still fails the GLOBAL status gate");
        Check.ok(StatusCommand.USE_DENIED.contains("turned off"),
                "use denial: plain words, no node named at the player");
    }
}
