package com.winkreyes.exceldeathrecord.core;

import java.util.List;
import java.util.UUID;

/**
 * Which deaths folder a typed player name means (0.3.2).
 *
 * A Java account and its Floodgate Bedrock twin share a name modulo
 * the leading dot (MikeExcel / .MikeExcel) but keep SEPARATE ledgers.
 * The pre-0.3.2 lookup returned the first folder whose stored name
 * matched with dots ignored, so whichever folder enumerated first
 * won — on the live server that was the Bedrock folder, and every
 * lookup for the Java name silently opened the Bedrock ledger.
 *
 * Resolution order (first hit wins):
 *   1. EXACT stored-name match, dot-sensitive (case-insensitive
 *      only). "MikeExcel" means the Java folder even when the
 *      ".MikeExcel" folder enumerates first; ".MikeExcel" means
 *      the Bedrock folder.
 *   2. The ONLINE player with that exact name, when they have a
 *      deaths folder (their stored name may predate a rename).
 *   3. The dot-insensitive scan, as a fallback only (an op who
 *      types the name without the dot for a Bedrock-only player
 *      still finds that ledger).
 *
 * Pure JVM: the caller supplies the folder census (UUID + the
 * stored player name from each folder's records; a null stored
 * name means the folder exists but holds no readable record).
 */
public final class NameResolution {

    public static final class Candidate {
        public final UUID uuid;
        public final String storedName;

        public Candidate(UUID uuid, String storedName) {
            this.uuid = uuid;
            this.storedName = storedName;
        }
    }

    private NameResolution() { }

    /** The UUID the typed name resolves to, or null when no
     *  candidate matches at any step. */
    public static UUID resolve(String typedName, List<Candidate> candidates, UUID onlineUuid) {
        if (typedName == null || candidates == null) return null;
        String typed = typedName.trim();
        if (typed.isEmpty()) return null;

        // 1. Exact, dot-sensitive.
        for (Candidate c : candidates) {
            if (c.storedName != null && c.storedName.equalsIgnoreCase(typed)) {
                return c.uuid;
            }
        }
        // 2. Online player's UUID (folder must exist).
        if (onlineUuid != null) {
            for (Candidate c : candidates) {
                if (onlineUuid.equals(c.uuid)) return c.uuid;
            }
        }
        // 3. Dot-insensitive fallback (pre-0.3.2 behaviour).
        String typedLower = typed.toLowerCase();
        for (Candidate c : candidates) {
            if (c.storedName != null && matchesDots(c.storedName, typedLower)) {
                return c.uuid;
            }
        }
        return null;
    }

    /** Dot-insensitive name comparison: equal once a single leading
     *  Floodgate dot on either side is accounted for. typedLower
     *  must already be lower-case. */
    static boolean matchesDots(String stored, String typedLower) {
        String s = stored.toLowerCase();
        return s.equals("." + typedLower) || ("." + s).equals(typedLower) || s.replaceFirst("^\\.", "").equals(typedLower);
    }
}
