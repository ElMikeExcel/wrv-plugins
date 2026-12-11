package excelemfixes.bedrockabilities;

/**
 * The class-skills guide text table (ExcelEMFixes v39,
 * bedrock-abilities guide-text leg): which of EliteMobs'
 * tutorial lines describe an INPUT (and so must change with
 * the player's input style), and what each style says
 * instead.
 *
 * THE STOCK TEXT (verified against the live EliteMobs
 * 10.9.17 jar, RESEARCH.md in the v39 build record):
 * ClassSkillTutorial hardcodes every line; each is sent with
 * the prefix "&6[Class Skills] &r". Only four line shapes
 * describe inputs:
 *
 *  - the prompt line ("Press and release your swap-hands
 *    key (default F), then quickly use the second input."),
 *  - the three remaining-skills lines ("F, then F -
 *    Mobility", "F, then left-click - Signature",
 *    "F, then right-click - Utility").
 *
 * Everything else the tutorial prints is input-neutral -
 * the waiting line, the "<Slot> practiced!" line, the
 * "A successful cast checks off a skill..." line and the
 * completion line - and is NEVER rewritten in any style:
 * this class's matcher simply has no entry for them.
 *
 * Matching is on the packet's PLAIN text (colors stripped
 * by the component itself), whole-line, exact. A chat line
 * that is not byte-for-byte one of the four stock bodies
 * does not match, ever.
 *
 * Replacement lines keep EM's own shape: the same prefix,
 * the same colors (&e prompt, &f input + &8 em-dash + &b
 * slot for the remaining lines). The em dash inside the
 * remaining lines is EM's own separator, kept so the lines
 * read as the same tutorial. The HOLD prose lines use a
 * plain hyphen where a dash is needed.
 *
 * Pure text - no Bukkit, no EliteMobs, no packets. The
 * packet seam lives in GuideTextBridge.
 */
public final class GuideText {

    private GuideText() {}

    /** The lines that describe an input and can be restyled. */
    public enum Line {
        PROMPT,
        REMAINING_SIGNATURE,
        REMAINING_UTILITY,
        REMAINING_MOBILITY
    }

    // ------------------------------------------------- stock bodies
    // Plain text exactly as the component reports it: the
    // "[Class Skills] " prefix (from "&6[Class Skills] &r")
    // plus the line body with colors stripped.

    public static final String STOCK_PROMPT_PLAIN =
            "[Class Skills] Try all three class skills! Press and release "
            + "your swap-hands key (default F), then quickly use the second input.";

    public static final String STOCK_SIGNATURE_PLAIN =
            "[Class Skills] F, then left-click \u2014 Signature";

    public static final String STOCK_UTILITY_PLAIN =
            "[Class Skills] F, then right-click \u2014 Utility";

    public static final String STOCK_MOBILITY_PLAIN =
            "[Class Skills] F, then F \u2014 Mobility";

    /**
     * Which restylable line a packet's plain text is, or
     * null when it is not one of the four stock bodies
     * (including every input-neutral tutorial line and all
     * other chat).
     */
    public static Line match(String plainText) {
        if (plainText == null) {
            return null;
        }
        return switch (plainText) {
            case STOCK_PROMPT_PLAIN -> Line.PROMPT;
            case STOCK_SIGNATURE_PLAIN -> Line.REMAINING_SIGNATURE;
            case STOCK_UTILITY_PLAIN -> Line.REMAINING_UTILITY;
            case STOCK_MOBILITY_PLAIN -> Line.REMAINING_MOBILITY;
            default -> null;
        };
    }

    // ------------------------------------------------- styled text

    private static final String PREFIX = "&6[Class Skills] &r";

    /**
     * The full legacy-coded replacement line for a matched
     * line in the given style, or null when the style keeps
     * the stock text (STOCK, or a null style). The chord
     * lines follow the server's thirdTapUtility mapping,
     * exactly like GestureCue; the hold lines' Mobility
     * wording depends on whether the player's sigil leg is
     * enabled (sigilEnabled).
     */
    public static String styled(Line line, GuideStyle style,
                                  boolean thirdTapUtility,
                                  boolean sigilEnabled) {
        if (line == null || style == null || style == GuideStyle.STOCK) {
            return null;
        }
        return switch (line) {
            case PROMPT -> PREFIX + "&eTry all three class skills! &7"
                    + promptRest(style, sigilEnabled);
            case REMAINING_SIGNATURE -> remaining(style,
                    signatureInput(style, thirdTapUtility), "Signature");
            case REMAINING_UTILITY -> remaining(style,
                    utilityInput(style, thirdTapUtility), "Utility");
            case REMAINING_MOBILITY -> remaining(style,
                    mobilityInput(style, thirdTapUtility, sigilEnabled),
                    "Mobility");
        };
    }

    private static String remaining(GuideStyle style, String input,
                                    String slotName) {
        return PREFIX + "&f" + input + " &8\u2014 &b" + slotName;
    }

    private static String promptRest(GuideStyle style, boolean sigilEnabled) {
        return switch (style) {
            case CHORD -> "Double-tap sneak, then quickly attack, use, "
                    + "or tap sneak again.";
            case HOLD -> sigilEnabled
                    ? "Hold sneak, then attack or use. Mobility is not on "
                      + "sneak-hold - use your Class Sigil or the "
                      + "/abilities menu for it."
                    : "Hold sneak, then attack or use. Mobility is not on "
                      + "sneak-hold - use the /abilities menu for it.";
            case SIGIL -> "Hold your Class Sigil, then left-click, "
                    + "right-click, or sneak + left-click.";
            case SWAP -> "While swap is on, your abilities sit in hotbar "
                    + "slots 1-3 - click one to cast it.";
            case MENU -> "Open /abilities and tap the skill you want "
                    + "to cast.";
            case STOCK -> null;
        };
    }

    private static String signatureInput(GuideStyle style,
                                         boolean thirdTapUtility) {
        return switch (style) {
            case CHORD -> "Double-tap sneak, then attack";
            case HOLD -> "Hold sneak, then attack";
            case SIGIL -> "Hold the Class Sigil, left-click";
            case SWAP -> "Click hotbar slot 1 while swap is on";
            case MENU -> "Open /abilities and tap it";
            case STOCK -> null;
        };
    }

    private static String utilityInput(GuideStyle style,
                                       boolean thirdTapUtility) {
        return switch (style) {
            // With thirdTapUtility the use-click and the third
            // tap trade slots (GestureMachine): use fires
            // Mobility, the third tap fires Utility.
            case CHORD -> thirdTapUtility
                    ? "Double-tap sneak, then tap sneak again"
                    : "Double-tap sneak, then use";
            case HOLD -> "Hold sneak, then use";
            case SIGIL -> "Hold the Class Sigil, right-click";
            case SWAP -> "Click hotbar slot 2 while swap is on";
            case MENU -> "Open /abilities and tap it";
            case STOCK -> null;
        };
    }

    private static String mobilityInput(GuideStyle style,
                                        boolean thirdTapUtility,
                                        boolean sigilEnabled) {
        return switch (style) {
            case CHORD -> thirdTapUtility
                    ? "Double-tap sneak, then use"
                    : "Double-tap sneak, then tap sneak again";
            // Mobility is deliberately unbound on sneak-hold
            // (GestureMachine): the line says so and names the
            // routes that do reach it.
            case HOLD -> sigilEnabled
                    ? "Not on sneak-hold - Class Sigil sneak + "
                      + "left-click, or /abilities"
                    : "Not on sneak-hold - open /abilities";
            case SIGIL -> "Hold the Class Sigil, sneak + left-click";
            case SWAP -> "Click hotbar slot 3 while swap is on";
            case MENU -> "Open /abilities and tap it";
            case STOCK -> null;
        };
    }
}
