package excelemfixes.rewardsinbox;

/**
 * How one player sees the Rewards Inbox (v88): the CHEST view is
 * the Java chest menu (one click claims, hover shows the details);
 * the LIST view is a plain list where a tap first shows the
 * reward's details and only a second, separate Select claims it
 * (the TapDetails shape, for players who have no hover).
 *
 * Default when a player has never chosen: Java players get the
 * chest, Bedrock players get the list. The choice is remembered
 * per player (see ViewChoiceStore).
 */
public enum ViewMode {
    CHEST, LIST;

    public static ViewMode defaultFor(boolean bedrock) {
        return bedrock ? LIST : CHEST;
    }

    public ViewMode other() {
        return this == CHEST ? LIST : CHEST;
    }

    /** "chest" / "list", case-insensitive; null when unrecognised. */
    public static ViewMode parse(String s) {
        if (s == null) return null;
        String t = s.trim().toUpperCase(java.util.Locale.ROOT);
        for (ViewMode m : values()) if (m.name().equals(t)) return m;
        return null;
    }

    /** Player-facing word: "Chest view" / "List view". */
    public String label() {
        return this == CHEST ? "Chest view" : "List view";
    }
}
