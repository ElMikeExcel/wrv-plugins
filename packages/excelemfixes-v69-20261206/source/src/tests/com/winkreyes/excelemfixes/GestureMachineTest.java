import excelemfixes.bedrockabilities.BridgeSlot;
import excelemfixes.bedrockabilities.ClassView;
import excelemfixes.bedrockabilities.GestureCue;
import excelemfixes.bedrockabilities.GestureMachine;
import excelemfixes.bedrockabilities.GestureSettings;
import excelemfixes.bedrockabilities.SigilItem;
import excelemfixes.bedrockabilities.SlotView;

import java.util.List;

/**
 * The v2 gesture state machine's truth table (ExcelEMFixes
 * v34, bedrock-abilities): the chord window, the hold
 * modifier, the third-tap-utility swap, the sigil mapping,
 * the action-bar cue, the settings clamps - and the
 * false-fire worst cases, which are this layer's release
 * gate: sneak spam, sneak+mine with hold off, a sneak held
 * through a whole fight with hold off vs on, and a single
 * sneak tap followed by ordinary play.
 *
 * All times are synthetic milliseconds fed to the pure
 * machine; the shipped defaults are double-tap 600 ms,
 * window 1000 ms, reopen cooldown 500 ms.
 */
public final class GestureMachineTest {

    private static final GestureSettings DEF = GestureSettings.DEFAULTS;
    private static final GestureSettings SWAP = GestureSettings.of(
            true, true, true, true, 600, 1000, 500);
    private static final GestureSettings HOLD_OFF = GestureSettings.of(
            true, false, true, false, 600, 1000, 500);
    private static final GestureSettings CHORD_OFF = GestureSettings.of(
            false, true, true, false, 600, 1000, 500);
    private static final GestureSettings ALL_OFF = GestureSettings.ALL_OFF;

    public static void run() {
        System.out.println("== GestureMachineTest ==");
        chordBasics();
        chordThirdTapAndSwap();
        chordTimingEdges();
        falseFirePass();
        holdLeg();
        layeringAndIsolation();
        sigilMapping();
        cueText();
        settingsClamps();
        sigilDefinition();
    }

    /** Opens a window on a fresh machine: presses at t and t+300. */
    private static GestureMachine openWindow(GestureMachine m, long t,
                                             GestureSettings s) {
        m.sneakPress(t, s);
        m.sneakRelease(t + 100);
        GestureMachine.Outcome opened = m.sneakPress(t + 300, s);
        Check.ok(opened.windowOpened(), "double-tap opens the window");
        Check.ok(m.windowOpen(t + 300, s), "window reads open after the opener");
        return m;
    }

    private static void chordBasics() {
        // Double-tap opens; attack fires Signature exactly once.
        GestureMachine m = openWindow(new GestureMachine(), 0, DEF);
        Check.eq(BridgeSlot.SIGNATURE, m.attack(400, DEF).fired(),
                "attack inside the window fires Signature");
        Check.ok(!m.windowOpen(400, DEF), "the fire closes the window");
        m.sneakRelease(420);
        Check.eq(null, m.attack(450, DEF).fired(),
                "one fire per window: a second attack (sneak released) fires nothing");

        // Use inside the window fires Utility.
        GestureMachine m2 = openWindow(new GestureMachine(), 0, DEF);
        Check.eq(BridgeSlot.UTILITY, m2.use(400, DEF).fired(),
                "use inside the window fires Utility");
        m2.sneakRelease(420);
        Check.eq(null, m2.use(450, DEF).fired(),
                "one fire per window: a second use (sneak released) fires nothing");

        // A window left alone expires silently; later inputs are plain play.
        GestureMachine m3 = openWindow(new GestureMachine(), 0, DEF);
        m3.sneakRelease(600);
        Check.ok(!m3.windowOpen(1301, DEF), "window lapses after openWindowMs");
        Check.eq(null, m3.attack(1400, DEF).fired(),
                "attack after expiry is ordinary play");
    }

    private static void chordThirdTapAndSwap() {
        // Third sneak tap inside the window fires Mobility (NOT jump -
        // jump is unproven from Bedrock; the probe's verdict).
        GestureMachine m = openWindow(new GestureMachine(), 0, DEF);
        m.sneakRelease(350);
        Check.eq(BridgeSlot.MOBILITY, m.sneakPress(500, DEF).fired(),
                "third sneak tap inside the window fires Mobility");

        // Swap toggle: third tap fires Utility, use fires Mobility.
        GestureMachine m2 = openWindow(new GestureMachine(), 0, SWAP);
        m2.sneakRelease(350);
        Check.eq(BridgeSlot.UTILITY, m2.sneakPress(500, SWAP).fired(),
                "swap on: third sneak tap fires Utility");
        GestureMachine m3 = openWindow(new GestureMachine(), 0, SWAP);
        Check.eq(BridgeSlot.MOBILITY, m3.use(400, SWAP).fired(),
                "swap on: use inside the window fires Mobility");
        GestureMachine m4 = openWindow(new GestureMachine(), 0, SWAP);
        Check.eq(BridgeSlot.SIGNATURE, m4.attack(400, SWAP).fired(),
                "swap on: attack still fires Signature");
    }

    private static void chordTimingEdges() {
        // Opener too slow: presses 700 ms apart never open the window.
        GestureMachine slow = new GestureMachine();
        slow.sneakPress(0, DEF);
        slow.sneakRelease(100);
        Check.ok(!slow.sneakPress(700, DEF).windowOpened(),
                "presses 700 ms apart do not open the window");
        slow.sneakRelease(720);
        Check.eq(null, slow.attack(750, DEF).fired(),
                "no window and not sneaking: the attack fires nothing");

        // Opener at the exact boundary opens (550 ms pair, as probed).
        GestureMachine edge = new GestureMachine();
        edge.sneakPress(0, DEF);
        edge.sneakRelease(100);
        Check.ok(edge.sneakPress(550, DEF).windowOpened(),
                "presses 550 ms apart open the window (probe pair spacing)");

        // Reopen cooldown after a fire: a fresh double-tap completing
        // inside the cooldown opens nothing; after it, it opens.
        GestureMachine cd = openWindow(new GestureMachine(), 0, DEF);
        cd.attack(400, DEF); // fires; cooldown until 900
        cd.sneakRelease(420);
        cd.sneakPress(500, DEF);
        cd.sneakRelease(550);
        Check.ok(!cd.sneakPress(700, DEF).windowOpened(),
                "double-tap completing inside the reopen cooldown opens nothing");
        cd.sneakRelease(750);
        cd.sneakPress(1000, DEF);
        cd.sneakRelease(1050);
        Check.ok(cd.sneakPress(1200, DEF).windowOpened(),
                "double-tap after the cooldown opens the window again");

        // Reopen cooldown also runs from a silent expiry.
        GestureMachine exp = openWindow(new GestureMachine(), 0, DEF);
        // window lapsed at 1300; cooldown until 1800.
        exp.sneakPress(1400, DEF);
        exp.sneakRelease(1450);
        Check.ok(!exp.sneakPress(1600, DEF).windowOpened(),
                "double-tap inside the post-expiry cooldown opens nothing");
        exp.sneakRelease(1650);
        exp.sneakPress(1900, DEF);
        exp.sneakRelease(1950);
        Check.ok(exp.sneakPress(2100, DEF).windowOpened(),
                "double-tap after the post-expiry cooldown opens the window");
    }

    private static void falseFirePass() {
        // SNEAK SPAM: eight presses, 100 ms apart. Exactly one fire
        // (the third tap) and no window survives the spam.
        GestureMachine spam = new GestureMachine();
        int fires = 0;
        for (int i = 0; i < 8; i++) {
            long t = i * 100L;
            if (spam.sneakPress(t, DEF).fired() != null) {
                fires++;
            }
            spam.sneakRelease(t + 40);
        }
        Check.eq(1, fires, "sneak spam (8 presses) yields exactly one fire");
        Check.ok(!spam.windowOpen(800, DEF), "sneak spam leaves no open window");

        // SINGLE TAP then ordinary play: one sneak press is never a cast.
        GestureMachine single = new GestureMachine();
        single.sneakPress(0, DEF);
        single.sneakRelease(450);
        Check.eq(null, single.attack(600, DEF).fired(),
                "single sneak tap + attack fires nothing (hold off the table)");
        Check.eq(null, single.use(600, DEF).fired(),
                "single sneak tap + use fires nothing");

        // SNEAK + MINE with the hold leg OFF: sneak held through a
        // whole fight - attacks and uses are ordinary play, zero fires.
        GestureMachine mine = new GestureMachine();
        mine.sneakPress(0, HOLD_OFF);
        int mineFires = 0;
        for (int i = 0; i < 10; i++) {
            if (mine.attack(100 + i * 200L, HOLD_OFF).fired() != null) {
                mineFires++;
            }
            if (mine.use(150 + i * 200L, HOLD_OFF).fired() != null) {
                mineFires++;
            }
        }
        Check.eq(0, mineFires,
                "hold OFF: sneak held through a fight fires nothing, ever");
        mine.sneakRelease(3000);
        Check.eq(null, mine.attack(3100, HOLD_OFF).fired(),
                "hold OFF: attack after release fires nothing");

        // The same fight with hold ON fires - that is the leg's
        // documented, intended profile (and why it has a toggle).
        GestureMachine fight = new GestureMachine();
        fight.sneakPress(0, DEF);
        Check.eq(BridgeSlot.SIGNATURE, fight.attack(100, DEF).fired(),
                "hold ON: sneak + attack fires Signature (intended)");
        Check.eq(BridgeSlot.UTILITY, fight.use(200, DEF).fired(),
                "hold ON: sneak + use fires Utility (intended)");
        fight.sneakRelease(300);
        Check.eq(null, fight.attack(400, DEF).fired(),
                "hold ON: attack after sneak release fires nothing");
    }

    private static void holdLeg() {
        // Hold needs no window and no double-tap.
        GestureMachine m = new GestureMachine();
        m.sneakPress(0, DEF);
        Check.ok(!m.windowOpen(50, DEF), "a single press opens no window");
        Check.eq(BridgeSlot.SIGNATURE, m.attack(50, DEF).fired(),
                "hold: attack while sneaking fires Signature");
        Check.eq(BridgeSlot.SIGNATURE, m.attack(100, DEF).fired(),
                "hold: repeats fire again (EliteMobs' cooldown gates them)");
        // Mobility is deliberately unbound on the hold leg: no input
        // sequence while simply holding sneak produces it.
        Check.eq(null, m.sneakPress(150, DEF).fired(),
                "hold: a second press while held is not a Mobility fire");

        // Chord OFF: double-tap opens nothing, hold still works.
        GestureMachine c = new GestureMachine();
        c.sneakPress(0, CHORD_OFF);
        c.sneakRelease(50);
        Check.ok(!c.sneakPress(200, CHORD_OFF).windowOpened(),
                "chord OFF: double-tap opens no window");
        Check.eq(BridgeSlot.SIGNATURE, c.attack(250, CHORD_OFF).fired(),
                "chord OFF: sneak + attack still fires via hold");
    }

    private static void layeringAndIsolation() {
        // Window open wins over hold: the third tap fires Mobility
        // (a hold machine alone would fire nothing on a press).
        GestureMachine m = openWindow(new GestureMachine(), 0, DEF);
        m.sneakRelease(350);
        Check.eq(BridgeSlot.MOBILITY, m.sneakPress(500, DEF).fired(),
                "window open: sneak press is the third tap, not a hold input");

        // After the window fire, the player still sneaking falls back
        // to the hold mapping for the next click.
        GestureMachine m2 = openWindow(new GestureMachine(), 0, DEF);
        Check.eq(BridgeSlot.SIGNATURE, m2.attack(400, DEF).fired(),
                "window fire consumes the window (attack)");
        Check.eq(BridgeSlot.SIGNATURE, m2.attack(450, DEF).fired(),
                "still sneaking after the window: hold mapping takes the next attack");

        // All off: nothing fires from any sequence.
        GestureMachine off = new GestureMachine();
        off.sneakPress(0, ALL_OFF);
        off.sneakRelease(50);
        Check.ok(!off.sneakPress(200, ALL_OFF).windowOpened(),
                "all off: double-tap opens nothing");
        Check.eq(null, off.attack(250, ALL_OFF).fired(),
                "all off: attack fires nothing");
        Check.eq(null, off.use(250, ALL_OFF).fired(),
                "all off: use fires nothing");

        // Per-player isolation: one player's window is not another's.
        GestureMachine a = openWindow(new GestureMachine(), 0, DEF);
        GestureMachine b = new GestureMachine();
        Check.eq(null, b.attack(400, DEF).fired(),
                "isolation: player B's attack is not in player A's window");
        Check.eq(BridgeSlot.SIGNATURE, a.attack(400, DEF).fired(),
                "isolation: player A's own attack fires");

        // Reset drops everything (quit / reload).
        GestureMachine r = openWindow(new GestureMachine(), 0, DEF);
        r.reset();
        Check.ok(!r.windowOpen(400, DEF), "reset closes the window");
        Check.ok(!r.sneaking(), "reset clears the sneak state");
    }

    private static void sigilMapping() {
        Check.eq(BridgeSlot.SIGNATURE, GestureMachine.sigilSlot(true, false),
                "sigil: left-click fires Signature");
        Check.eq(BridgeSlot.MOBILITY, GestureMachine.sigilSlot(true, true),
                "sigil: sneak + left-click fires Mobility");
        Check.eq(BridgeSlot.UTILITY, GestureMachine.sigilSlot(false, false),
                "sigil: right-click fires Utility");
        Check.eq(BridgeSlot.UTILITY, GestureMachine.sigilSlot(false, true),
                "sigil: sneak + right-click still fires Utility");
    }

    private static void cueText() {
        ClassView full = new ClassView(true, "Adventurer", "Mana", 50.0, 50.0,
                List.of(new SlotView(BridgeSlot.MOBILITY, true, "Dodge", 10.0, true, "Mana"),
                        new SlotView(BridgeSlot.SIGNATURE, true, "Haste", 20.0, true, "Mana"),
                        new SlotView(BridgeSlot.UTILITY, true, "Cleanse", 15.0, true, "Mana")));
        String cue = GestureCue.line(full, false);
        Check.ok(cue != null && cue.contains("attack: Haste")
                        && cue.contains("use: Cleanse")
                        && cue.contains("sneak again: Dodge"),
                "cue names all three live abilities on their inputs");
        String swapped = GestureCue.line(full, true);
        Check.ok(swapped != null && swapped.contains("use: Dodge")
                        && swapped.contains("sneak again: Cleanse"),
                "cue follows the third-tap-utility swap");
        Check.eq(null, GestureCue.line(ClassView.noClass(), false),
                "no class: no cue (a window that can fire nothing stays silent)");
        ClassView partial = new ClassView(true, "Adventurer", "Mana", 50.0, 50.0,
                List.of(SlotView.absent(BridgeSlot.MOBILITY),
                        new SlotView(BridgeSlot.SIGNATURE, true, "Haste", 20.0, true, "Mana"),
                        SlotView.absent(BridgeSlot.UTILITY)));
        String p = GestureCue.line(partial, false);
        Check.ok(p != null && p.contains("attack: Haste") && !p.contains("use:"),
                "cue omits absent slots");
    }

    private static void settingsClamps() {
        GestureSettings clamped = GestureSettings.of(
                true, true, true, false, 10, 50, 99999);
        Check.eq(150L, clamped.doubleTapWindowMs(),
                "double-tap window clamps to its 150 ms floor");
        Check.eq(200L, clamped.openWindowMs(),
                "open window clamps to its 200 ms floor");
        Check.eq(5000L, clamped.reopenCooldownMs(),
                "reopen cooldown clamps to its 5000 ms ceiling");
        Check.ok(GestureSettings.DEFAULTS.anyMethod()
                        && !GestureSettings.ALL_OFF.anyMethod(),
                "defaults have methods on; ALL_OFF has none");
        Check.ok(!GestureSettings.ALL_OFF.anyGesture()
                        && GestureSettings.DEFAULTS.anyGesture(),
                "gesture predicate follows the chord/hold toggles");
    }

    private static void sigilDefinition() {
        Check.eq(8, SigilItem.REGISTRY_ID, "sigil registry ID is 8 (next free)");
        Check.eq("class_sigil", SigilItem.KEY, "sigil registry key is class_sigil");
        Check.eq(8, SigilItem.DEFINITION.id(), "sigil definition carries ID 8");
        Check.eq("class_sigil", SigilItem.DEFINITION.key(),
                "sigil definition carries the key");
        Check.eq("AMETHYST_SHARD", SigilItem.DEFINITION.material(),
                "sigil material is an amethyst shard");
    }
}
