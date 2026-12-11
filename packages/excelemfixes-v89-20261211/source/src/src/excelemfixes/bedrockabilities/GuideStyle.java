package excelemfixes.bedrockabilities;

/**
 * The ability input styles the class-skills guide text can
 * speak in (ExcelEMFixes v39, bedrock-abilities guide-text
 * leg). One style per way a player can fire EliteMobs class
 * abilities on this pack:
 *
 *  - STOCK: EliteMobs' own Java layer (press and release the
 *    swap-hands key, default F, then click). EM's tutorial
 *    text is written for this style and is never rewritten.
 *  - CHORD: the v34 sneak-chord (double-tap sneak opens the
 *    window; attack / use / third tap fire).
 *  - HOLD: the v34 sneak-hold (hold sneak, then attack / use;
 *    Mobility deliberately unbound on this leg).
 *  - SIGIL: the Class Sigil item (hold it; left-click /
 *    right-click / sneak + left-click).
 *  - SWAP: the v35 hotbar swap (abilities in hotbar slots
 *    1-3 while the swap is on; click to cast).
 *  - MENU: the /abilities form (Bedrock) or chest menu
 *    (Java) - the permanent fallback every player has.
 *
 * Pure data - no Bukkit, no EliteMobs. The persisted shape
 * is the key string, stored next to the gesture prefs.
 */
public enum GuideStyle {
    STOCK("stock"),
    CHORD("chord"),
    HOLD("hold"),
    SIGIL("sigil"),
    SWAP("swap"),
    MENU("menu");

    private final String key;

    GuideStyle(String key) {
        this.key = key;
    }

    /** The persistence key ("chord", "swap", ...). */
    public String key() {
        return key;
    }

    /** Parses a key case-insensitively; null when it names no style. */
    public static GuideStyle fromKey(String key) {
        if (key == null) {
            return null;
        }
        for (GuideStyle style : values()) {
            if (style.key.equalsIgnoreCase(key.trim())) {
                return style;
            }
        }
        return null;
    }
}
