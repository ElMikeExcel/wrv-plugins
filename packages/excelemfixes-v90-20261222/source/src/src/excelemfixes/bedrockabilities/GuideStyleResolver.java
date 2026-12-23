package excelemfixes.bedrockabilities;

/**
 * Which input style the guide text speaks in for one player
 * at one moment (ExcelEMFixes v39, guide-text leg). Pure
 * rule over plain inputs; the module gathers the inputs
 * from its live state (fire stamps, the prefs store, the
 * swap manager, the Floodgate gate, the effective gesture
 * settings) and this class decides. First match wins:
 *
 *  1. THE INPUT THAT FIRED THIS CAST. The tutorial lines
 *     arrive synchronously inside EliteMobs' useAbility
 *     call; every fire path we own stamps its style just
 *     before calling the gateway, so a fresh stamp is the
 *     input the player literally just used, and the
 *     remaining-skills lines should speak in it.
 *  2. THE PLAYER'S LAST-USED INPUT (persisted), when that
 *     input is still enabled for them. The style they
 *     actually play, across sessions.
 *  3. SWAP CURRENTLY ON: their hotbar IS the abilities
 *     right now.
 *  4. BEDROCK PLAYER: the first enabled of chord, hold,
 *     sigil; when none of our inputs is enabled, MENU -
 *     the /abilities form is always available and is then
 *     their only input.
 *  5. STOCK: a Java player on EliteMobs' own layer. Their
 *     text is never rewritten.
 */
public final class GuideStyleResolver {

    private GuideStyleResolver() {}

    /**
     * The resolver's inputs. lastFire is the style stamped
     * by the fire path for the cast in flight (null when
     * none); lastFireFresh says whether that stamp is
     * inside its TTL. lastInput is the persisted last-used
     * style (null when never recorded); lastInputEnabled
     * says whether that input is still live for the player
     * (the caller computes it per style: a gesture leg needs
     * its effective toggle on, MENU is always available,
     * SWAP counts only while engaged - rule 3's case).
     * chord/hold/sigilEnabled are the player's EFFECTIVE
     * gesture toggles (server AND player, GesturePrefs).
     */
    public record Inputs(GuideStyle lastFire, boolean lastFireFresh,
                         GuideStyle lastInput, boolean lastInputEnabled,
                         boolean swapOn, boolean bedrock,
                         boolean chordEnabled, boolean holdEnabled,
                         boolean sigilEnabled) {}

    public static GuideStyle resolve(Inputs in) {
        if (in == null) {
            return GuideStyle.STOCK;
        }
        // 1. The cast in flight.
        if (in.lastFireFresh() && in.lastFire() != null
                && in.lastFire() != GuideStyle.STOCK) {
            return in.lastFire();
        }
        // 2. The style they actually play.
        if (in.lastInput() != null && in.lastInput() != GuideStyle.STOCK
                && in.lastInputEnabled()) {
            return in.lastInput();
        }
        // 3. Swap engaged right now.
        if (in.swapOn()) {
            return GuideStyle.SWAP;
        }
        // 4. Bedrock: first enabled input, else the form.
        if (in.bedrock()) {
            if (in.chordEnabled()) {
                return GuideStyle.CHORD;
            }
            if (in.holdEnabled()) {
                return GuideStyle.HOLD;
            }
            if (in.sigilEnabled()) {
                return GuideStyle.SIGIL;
            }
            return GuideStyle.MENU;
        }
        // 5. Java on EliteMobs' own layer.
        return GuideStyle.STOCK;
    }
}
