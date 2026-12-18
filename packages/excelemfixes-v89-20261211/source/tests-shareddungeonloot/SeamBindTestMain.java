package excelemfixes.shareddungeonloot;

/**
 * Seam-binding harness: proves VoteTableSeam resolves its reflection members
 * against a REAL EliteMobs jar on the classpath (no server needed — class
 * loading + getDeclaredMethod/getDeclaredField only, nothing instantiated).
 *
 * <p>Run via ./run-tests.sh with the pinned live EliteMobs jar on the
 * classpath. Exits 1 unless: the positive bind succeeds AND the negative
 * bind (bogus class name) fails closed. Prints the seam detail line.
 */
public final class SeamBindTestMain {

    public static void main(String[] args) {
        int passed = 0;
        int total = 0;

        total++;
        VoteTableSeam seam = new VoteTableSeam();
        boolean ok = seam.resolve();
        System.out.println("seam detail: " + seam.detail());
        if (ok && seam.isResolved()) {
            passed++;
            System.out.println("  PASS positive bind against EliteMobs jar");
        } else {
            System.out.println("  FAIL positive bind against EliteMobs jar");
        }

        total++;
        if (ok && seam.partyRegistryBound()) {
            passed++;
            System.out.println("  PASS party registry (partyLootTables) bound (v78)");
        } else {
            System.out.println("  FAIL party registry (partyLootTables) must bind (v78)");
        }

        total++;
        boolean noTable = seam.findTable(null, null, null) == null
                && seam.readEliteUuid(null) == null
                && seam.readPartyId(null) == null;
        if (noTable) {
            passed++;
            System.out.println("  PASS findTable/readers on null fail closed");
        } else {
            System.out.println("  FAIL findTable/readers on null must fail closed");
        }

        total++;
        VoteTableSeam negative = new VoteTableSeam();
        boolean bad = negative.resolve("com.example.NoSuchSharedLootTable");
        if (!bad && !negative.isResolved()) {
            passed++;
            System.out.println("  PASS negative bind fails closed (bogus class)");
        } else {
            System.out.println("  FAIL negative bind must fail closed");
        }

        total++;
        VoteTableSeam nullSeam = new VoteTableSeam();
        nullSeam.resolve();
        boolean suppressed = nullSeam.suppress(null, null);
        boolean readersEmpty = nullSeam.readParticipantIds(null).isEmpty();
        if (!suppressed && readersEmpty) {
            passed++;
            System.out.println("  PASS suppress/read on null table fails closed");
        } else {
            System.out.println("  FAIL suppress/read on null table must fail closed");
        }

        System.out.println("SeamBindTestMain: PASS " + passed + "/" + total);
        if (passed != total) {
            System.exit(1);
        }
    }
}
