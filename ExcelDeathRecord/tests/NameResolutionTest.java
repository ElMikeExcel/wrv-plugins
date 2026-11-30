import com.winkreyes.exceldeathrecord.core.NameResolution;

import java.util.List;
import java.util.UUID;

/**
 * 0.3.2 name-collision fix (Finding F1 of the 0.3.1 self-test):
 * a Java name and its Floodgate Bedrock twin (MikeExcel /
 * .MikeExcel) keep separate death ledgers. The pre-fix lookup
 * returned the first folder matching with dots ignored, so the
 * Bedrock folder — which enumerates first — swallowed every
 * lookup for the Java name.
 */
public class NameResolutionTest {

    private static final UUID JAVA = UUID.fromString("7401bc22-0000-4000-8000-000000000001");
    private static final UUID BEDROCK = UUID.fromString("00000000-0000-4000-8000-000000000002");

    private static NameResolution.Candidate c(UUID uuid, String stored) {
        return new NameResolution.Candidate(uuid, stored);
    }

    public static void run() {
        System.out.println("NameResolutionTest");

        // The live collision: Bedrock folder enumerates FIRST.
        List<NameResolution.Candidate> both = List.of(
                c(BEDROCK, ".MikeExcel"),
                c(JAVA, "MikeExcel"));

        Check.eq(JAVA, NameResolution.resolve("MikeExcel", both, null),
                "typed 'MikeExcel' resolves to the JAVA folder even when .MikeExcel enumerates first");
        Check.eq(BEDROCK, NameResolution.resolve(".MikeExcel", both, null),
                "typed '.MikeExcel' resolves to the BEDROCK folder");
        Check.eq(JAVA, NameResolution.resolve("mikeexcel", both, null),
                "exact match is case-insensitive: 'mikeexcel' still lands on the Java folder");
        Check.eq(BEDROCK, NameResolution.resolve(".mikeexcel", both, null),
                "exact match is case-insensitive with the dot: '.mikeexcel' lands on the Bedrock folder");

        // Enumeration order must not matter either way round.
        List<NameResolution.Candidate> reversed = List.of(
                c(JAVA, "MikeExcel"),
                c(BEDROCK, ".MikeExcel"));
        Check.eq(JAVA, NameResolution.resolve("MikeExcel", reversed, null),
                "typed 'MikeExcel' resolves to the Java folder when it enumerates first too");
        Check.eq(BEDROCK, NameResolution.resolve(".MikeExcel", reversed, null),
                "typed '.MikeExcel' resolves to the Bedrock folder when Java enumerates first too");

        // Exact beats online: the Bedrock player is the one typed,
        // even while the Java twin is online.
        Check.eq(BEDROCK, NameResolution.resolve(".MikeExcel", both, JAVA),
                "exact match beats the online step: '.MikeExcel' stays Bedrock while Java is online");

        // Online step: the typed name has NO exact stored match
        // (the online player's folder predates a rename, so its
        // stored name differs) — the online player's UUID wins
        // over the dot-insensitive fallback, which would have
        // returned the Bedrock folder.
        List<NameResolution.Candidate> renamed = List.of(
                c(BEDROCK, ".MikeExcel"),
                c(JAVA, "OldJavaName"));
        Check.eq(JAVA, NameResolution.resolve("MikeExcel", renamed, JAVA),
                "online player's UUID beats the dot-insensitive fallback");
        Check.eq(BEDROCK, NameResolution.resolve("MikeExcel", renamed, null),
                "same census offline: dot-insensitive fallback returns the Bedrock folder");

        // Online step needs the folder to exist.
        Check.eq(null, NameResolution.resolve("MikeExcel",
                List.of(c(BEDROCK, "SomeoneElse")), JAVA),
                "online UUID with no deaths folder does not resolve");

        // Dot-insensitive fallback still works when no exact or
        // online match exists (Bedrock-only player, dot not typed).
        Check.eq(BEDROCK, NameResolution.resolve("MikeExcel",
                List.of(c(BEDROCK, ".MikeExcel")), null),
                "fallback: 'MikeExcel' finds a Bedrock-only ledger when no Java folder exists");
        Check.eq(JAVA, NameResolution.resolve(".MikeExcel",
                List.of(c(JAVA, "MikeExcel")), null),
                "fallback: '.MikeExcel' finds a Java-only ledger when no Bedrock folder exists");

        // No match anywhere.
        Check.eq(null, NameResolution.resolve("Nobody", both, null),
                "unknown name resolves to null");
        Check.eq(null, NameResolution.resolve("  ", both, null),
                "blank name resolves to null");
        Check.eq(null, NameResolution.resolve(null, both, null),
                "null name resolves to null");
    }
}
