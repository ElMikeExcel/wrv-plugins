import excelemfixes.bedrockabilities.GuideStyle;
import excelemfixes.bedrockabilities.GuideStyleResolver;
import excelemfixes.bedrockabilities.GuideText;

/**
 * Guide-text leg (ExcelEMFixes v39, bedrock-abilities):
 * the stock-line matcher (exactness is the safety
 * property - a near miss must never rewrite), the styled
 * text per input style (both thirdTapUtility mappings,
 * both HOLD sigil variants), STOCK never restyling, and
 * the style resolver's five-rule order.
 */
public final class GuideTextTest {

    public static void run() {
        System.out.println("== GuideTextTest ==");
        matcherExactness();
        styledText();
        resolverOrder();
        styleKeys();
    }

    // ---------------------------------------------------- matcher

    private static void matcherExactness() {
        Check.eq(GuideText.Line.PROMPT,
                GuideText.match(GuideText.STOCK_PROMPT_PLAIN),
                "prompt body matches PROMPT");
        Check.eq(GuideText.Line.REMAINING_SIGNATURE,
                GuideText.match(GuideText.STOCK_SIGNATURE_PLAIN),
                "signature body matches");
        Check.eq(GuideText.Line.REMAINING_UTILITY,
                GuideText.match(GuideText.STOCK_UTILITY_PLAIN),
                "utility body matches");
        Check.eq(GuideText.Line.REMAINING_MOBILITY,
                GuideText.match(GuideText.STOCK_MOBILITY_PLAIN),
                "mobility body matches");

        // The input-neutral tutorial lines never match.
        Check.eq(null, GuideText.match(
                "[Class Skills] Your class resource stays full while "
                + "waiting. Try your skills here!"),
                "waiting line is never rewritten");
        Check.eq(null, GuideText.match(
                "[Class Skills] Signature practiced! Try the remaining skills:"),
                "practiced line is never rewritten");
        Check.eq(null, GuideText.match(
                "[Class Skills] A successful cast checks off a skill. "
                + "Targeted skills may need a suitable target."),
                "checks-off line is never rewritten");
        Check.eq(null, GuideText.match(
                "[Class Skills] You've used all three class skills! "
                + "Tutorial complete; these reminders are now dismissed."),
                "completion line is never rewritten");

        // Near misses must not match: the rewrite is
        // whole-line exact or nothing.
        Check.eq(null, GuideText.match(
                "[Class Skills] F, then right-click - Utility"),
                "hyphen instead of em dash does not match");
        Check.eq(null, GuideText.match(
                "[Class Skills] F, then right-click \u2014 Utility "),
                "trailing space does not match");
        Check.eq(null, GuideText.match(
                "F, then right-click \u2014 Utility"),
                "missing prefix does not match");
        Check.eq(null, GuideText.match(
                "[Class Skills] F, then right-click \u2014 Utility!"),
                "extra punctuation does not match");
        Check.eq(null, GuideText.match("some other chat entirely"),
                "unrelated chat does not match");
        Check.eq(null, GuideText.match(""), "empty does not match");
        Check.eq(null, GuideText.match(null), "null does not match");
    }

    // ---------------------------------------------------- styled text

    private static void styledText() {
        // STOCK (and null) never restyle, for any line.
        for (GuideText.Line line : GuideText.Line.values()) {
            Check.eq(null, GuideText.styled(line, GuideStyle.STOCK,
                    false, true), "STOCK keeps " + line);
            Check.eq(null, GuideText.styled(line, null, false, true),
                    "null style keeps " + line);
        }

        // CHORD, default mapping (thirdTapUtility off):
        // third tap = Mobility, use = Utility.
        Check.eq("&6[Class Skills] &r&eTry all three class skills! "
                        + "&7Double-tap sneak, then quickly attack, use, "
                        + "or tap sneak again.",
                GuideText.styled(GuideText.Line.PROMPT, GuideStyle.CHORD,
                        false, true),
                "chord prompt");
        Check.eq("&6[Class Skills] &r&fDouble-tap sneak, then attack "
                        + "&8\u2014 &bSignature",
                GuideText.styled(GuideText.Line.REMAINING_SIGNATURE,
                        GuideStyle.CHORD, false, true),
                "chord signature");
        Check.eq("&6[Class Skills] &r&fDouble-tap sneak, then use "
                        + "&8\u2014 &bUtility",
                GuideText.styled(GuideText.Line.REMAINING_UTILITY,
                        GuideStyle.CHORD, false, true),
                "chord utility (default mapping)");
        Check.eq("&6[Class Skills] &r&fDouble-tap sneak, then tap sneak "
                        + "again &8\u2014 &bMobility",
                GuideText.styled(GuideText.Line.REMAINING_MOBILITY,
                        GuideStyle.CHORD, false, true),
                "chord mobility (default mapping)");

        // CHORD with thirdTapUtility on: use and third tap
        // trade slots, exactly like GestureMachine.
        Check.eq("&6[Class Skills] &r&fDouble-tap sneak, then tap sneak "
                        + "again &8\u2014 &bUtility",
                GuideText.styled(GuideText.Line.REMAINING_UTILITY,
                        GuideStyle.CHORD, true, true),
                "chord utility (thirdTapUtility)");
        Check.eq("&6[Class Skills] &r&fDouble-tap sneak, then use "
                        + "&8\u2014 &bMobility",
                GuideText.styled(GuideText.Line.REMAINING_MOBILITY,
                        GuideStyle.CHORD, true, true),
                "chord mobility (thirdTapUtility)");

        // HOLD: Mobility is unbound by design - the text
        // says so and names the routes that reach it, in
        // both sigil variants.
        Check.eq("&6[Class Skills] &r&eTry all three class skills! "
                        + "&7Hold sneak, then attack or use. Mobility is "
                        + "not on sneak-hold - use your Class Sigil or the "
                        + "/abilities menu for it.",
                GuideText.styled(GuideText.Line.PROMPT, GuideStyle.HOLD,
                        false, true),
                "hold prompt (sigil on)");
        Check.eq("&6[Class Skills] &r&eTry all three class skills! "
                        + "&7Hold sneak, then attack or use. Mobility is "
                        + "not on sneak-hold - use the /abilities menu "
                        + "for it.",
                GuideText.styled(GuideText.Line.PROMPT, GuideStyle.HOLD,
                        false, false),
                "hold prompt (sigil off)");
        Check.eq("&6[Class Skills] &r&fHold sneak, then attack "
                        + "&8\u2014 &bSignature",
                GuideText.styled(GuideText.Line.REMAINING_SIGNATURE,
                        GuideStyle.HOLD, false, true),
                "hold signature");
        Check.eq("&6[Class Skills] &r&fHold sneak, then use "
                        + "&8\u2014 &bUtility",
                GuideText.styled(GuideText.Line.REMAINING_UTILITY,
                        GuideStyle.HOLD, false, true),
                "hold utility");
        Check.eq("&6[Class Skills] &r&fNot on sneak-hold - Class Sigil "
                        + "sneak + left-click, or /abilities "
                        + "&8\u2014 &bMobility",
                GuideText.styled(GuideText.Line.REMAINING_MOBILITY,
                        GuideStyle.HOLD, false, true),
                "hold mobility (sigil on)");
        Check.eq("&6[Class Skills] &r&fNot on sneak-hold - open "
                        + "/abilities &8\u2014 &bMobility",
                GuideText.styled(GuideText.Line.REMAINING_MOBILITY,
                        GuideStyle.HOLD, false, false),
                "hold mobility (sigil off)");

        // SIGIL.
        Check.eq("&6[Class Skills] &r&fHold the Class Sigil, left-click "
                        + "&8\u2014 &bSignature",
                GuideText.styled(GuideText.Line.REMAINING_SIGNATURE,
                        GuideStyle.SIGIL, false, true),
                "sigil signature");
        Check.eq("&6[Class Skills] &r&fHold the Class Sigil, right-click "
                        + "&8\u2014 &bUtility",
                GuideText.styled(GuideText.Line.REMAINING_UTILITY,
                        GuideStyle.SIGIL, false, true),
                "sigil utility");
        Check.eq("&6[Class Skills] &r&fHold the Class Sigil, sneak + "
                        + "left-click &8\u2014 &bMobility",
                GuideText.styled(GuideText.Line.REMAINING_MOBILITY,
                        GuideStyle.SIGIL, false, true),
                "sigil mobility");

        // SWAP: slot geometry is SwapSlots (1 Signature,
        // 2 Utility, 3 Mobility).
        Check.eq("&6[Class Skills] &r&fClick hotbar slot 1 while swap "
                        + "is on &8\u2014 &bSignature",
                GuideText.styled(GuideText.Line.REMAINING_SIGNATURE,
                        GuideStyle.SWAP, false, true),
                "swap signature is slot 1");
        Check.eq("&6[Class Skills] &r&fClick hotbar slot 2 while swap "
                        + "is on &8\u2014 &bUtility",
                GuideText.styled(GuideText.Line.REMAINING_UTILITY,
                        GuideStyle.SWAP, false, true),
                "swap utility is slot 2");
        Check.eq("&6[Class Skills] &r&fClick hotbar slot 3 while swap "
                        + "is on &8\u2014 &bMobility",
                GuideText.styled(GuideText.Line.REMAINING_MOBILITY,
                        GuideStyle.SWAP, false, true),
                "swap mobility is slot 3");

        // MENU.
        Check.eq("&6[Class Skills] &r&eTry all three class skills! "
                        + "&7Open /abilities and tap the skill you want "
                        + "to cast.",
                GuideText.styled(GuideText.Line.PROMPT, GuideStyle.MENU,
                        false, true),
                "menu prompt");
    }

    // ---------------------------------------------------- resolver

    private static GuideStyleResolver.Inputs in(GuideStyle fire,
            boolean fresh, GuideStyle last, boolean lastOn, boolean swap,
            boolean bedrock, boolean chord, boolean hold, boolean sigil) {
        return new GuideStyleResolver.Inputs(fire, fresh, last, lastOn,
                swap, bedrock, chord, hold, sigil);
    }

    private static void resolverOrder() {
        // Rule 1: a fresh fire stamp beats everything.
        Check.eq(GuideStyle.HOLD, GuideStyleResolver.resolve(in(
                GuideStyle.HOLD, true, GuideStyle.CHORD, true, true,
                true, true, true, true)),
                "fresh stamp wins over last input and swap");
        // A stale stamp does not.
        Check.eq(GuideStyle.CHORD, GuideStyleResolver.resolve(in(
                GuideStyle.HOLD, false, GuideStyle.CHORD, true, false,
                true, true, true, true)),
                "stale stamp falls through to last input");
        // Rule 2: last-used input, still enabled.
        Check.eq(GuideStyle.SIGIL, GuideStyleResolver.resolve(in(
                null, false, GuideStyle.SIGIL, true, false,
                true, true, true, true)),
                "last-used input speaks");
        // ...but not once that input is turned off.
        Check.eq(GuideStyle.SWAP, GuideStyleResolver.resolve(in(
                null, false, GuideStyle.SIGIL, false, true,
                true, true, true, true)),
                "disabled last input falls through to swap");
        // Rule 3: swap on (either platform).
        Check.eq(GuideStyle.SWAP, GuideStyleResolver.resolve(in(
                null, false, null, false, true,
                false, false, false, false)),
                "swap on speaks even for Java");
        // Rule 4: Bedrock defaults - first enabled input.
        Check.eq(GuideStyle.CHORD, GuideStyleResolver.resolve(in(
                null, false, null, false, false,
                true, true, true, true)),
                "bedrock default is chord first");
        Check.eq(GuideStyle.HOLD, GuideStyleResolver.resolve(in(
                null, false, null, false, false,
                true, false, true, true)),
                "bedrock falls to hold when chord off");
        Check.eq(GuideStyle.SIGIL, GuideStyleResolver.resolve(in(
                null, false, null, false, false,
                true, false, false, true)),
                "bedrock falls to sigil when gestures off");
        Check.eq(GuideStyle.MENU, GuideStyleResolver.resolve(in(
                null, false, null, false, false,
                true, false, false, false)),
                "bedrock with no input enabled gets the menu");
        // Rule 5: Java with nothing of ours is stock.
        Check.eq(GuideStyle.STOCK, GuideStyleResolver.resolve(in(
                null, false, null, false, false,
                false, true, true, true)),
                "java on the stock layer stays stock");
        Check.eq(GuideStyle.STOCK, GuideStyleResolver.resolve(null),
                "null inputs resolve stock");
    }

    // ---------------------------------------------------- style keys

    private static void styleKeys() {
        for (GuideStyle style : GuideStyle.values()) {
            Check.eq(style, GuideStyle.fromKey(style.key()),
                    "key round-trips for " + style);
        }
        Check.eq(null, GuideStyle.fromKey(null), "null key is null");
        Check.eq(null, GuideStyle.fromKey("bogus"), "bogus key is null");
        Check.eq(null, GuideStyle.fromKey(""), "empty key is null");
    }
}
