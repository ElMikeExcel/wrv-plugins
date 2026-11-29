import exceltestmode.GainLogFormat;
import exceltestmode.SuppressionLog;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Plain-JVM suite for the v2 pure classes: GainLogFormat
 * (tokenizing, amount printing, the one-line shape,
 * item summaries) and SuppressionLog (the append-only
 * file write a proof session greps).
 *
 * The contract under test is the oracle's: every line
 * is ONE line, carries the same first seven fields in
 * the same order (timestamp, player, uuid, source,
 * kind, detail, amount), keeps values single-token so
 * fields split cleanly, and prints amounts plainly so
 * a proof can lift the exact number out of the line.
 */
public final class GainSuppressionTest {

    private static final UUID MIKE = UUID.fromString(
            "7401bc22-d42a-4492-a451-374bd12d9e2c");
    private static final Instant AT = Instant.parse("2026-11-28T04:30:00.123Z");

    public static void run() throws Exception {
        System.out.println("GainSuppressionTest:");

        // ---- token: single-token discipline
        Check.eq("MikeExcel", GainLogFormat.token("MikeExcel"), "token: plain name kept");
        Check.eq("Charred_Construct", GainLogFormat.token("Charred Construct"), "token: space -> _");
        Check.eq("_aBoss__", GainLogFormat.token("§aBoss! "), "token: colour code and punctuation -> _");
        Check.eq("7401bc22-d42a-4492-a451-374bd12d9e2c",
                GainLogFormat.token("7401bc22-d42a-4492-a451-374bd12d9e2c"), "token: uuid kept whole");
        Check.eq("-", GainLogFormat.token(null), "token: null -> -");
        Check.eq("-", GainLogFormat.token("   "), "token: blank -> -");
        Check.eq("Digger_2.0", GainLogFormat.token("Digger 2.0"), "token: dots kept");

        // ---- amount: plain numbers a proof can lift out
        Check.eq("485", GainLogFormat.amount(485.0), "amount: whole double prints as integer");
        Check.eq("1.88", GainLogFormat.amount(1.88), "amount: Jobs dig payment keeps cents");
        Check.eq("0.28", GainLogFormat.amount(0.28), "amount: balance-shaped value");
        Check.eq("13.5", GainLogFormat.amount(13.5), "amount: half value");
        Check.eq("1000000", GainLogFormat.amount(1_000_000.0), "amount: no grouping, no exponent");
        Check.eq("0", GainLogFormat.amount(0.0), "amount: zero");
        Check.eq("0", GainLogFormat.amount(Double.NaN), "amount: NaN -> 0");
        Check.eq("0", GainLogFormat.amount(Double.POSITIVE_INFINITY), "amount: +inf -> 0");
        Check.eq("1234", GainLogFormat.amount(1234L), "amount: long (EliteMobs skill XP)");
        Check.eq("EXCLUDED", GainLogFormat.EXCLUDED, "amount: the exclusion marker is EXCLUDED");

        // ---- the line: exact shape, field order, single line
        String line = GainLogFormat.line(AT, "MikeExcel", MIKE.toString(),
                "MCMMO", "XP", "SWORDS", GainLogFormat.amount(485.0), "reason=PVE");
        Check.eq("2026-11-28T04:30:00.123Z player=MikeExcel "
                        + "uuid=7401bc22-d42a-4492-a451-374bd12d9e2c "
                        + "source=MCMMO kind=XP detail=SWORDS amount=485 reason=PVE",
                line, "line: mcMMO XP line exact");
        Check.ok(!line.contains("\n") && !line.contains("\r"), "line: single line");

        String excluded = GainLogFormat.line(AT, "MikeExcel", MIKE.toString(),
                "ELITEMOBS", "KILL_REWARDS", "Charred Construct",
                GainLogFormat.EXCLUDED, "eliteLevel=50 damage=123.5 rewards=loot+currency");
        Check.eq("2026-11-28T04:30:00.123Z player=MikeExcel "
                        + "uuid=7401bc22-d42a-4492-a451-374bd12d9e2c "
                        + "source=ELITEMOBS kind=KILL_REWARDS detail=Charred_Construct "
                        + "amount=EXCLUDED eliteLevel=50 damage=123.5 rewards=loot+currency",
                excluded, "line: kill-rewards exclusion line exact (elite name tokenized)");

        String bare = GainLogFormat.line(AT, "MikeExcel", MIKE.toString(),
                "JOBS", "MONEY", "Digger", GainLogFormat.amount(1.88), "");
        Check.ok(bare.endsWith("amount=1.88"), "line: empty extra leaves no trailing space");
        String nullExtra = GainLogFormat.line(AT, "MikeExcel", MIKE.toString(),
                "JOBS", "XP", "Digger", "10", null);
        Check.ok(nullExtra.endsWith("amount=10"), "line: null extra tolerated");

        // ---- item summary: the vanilla-drops line's payload
        Check.eq("DIAMOND_SWORDx1+EMERALDx3",
                GainLogFormat.itemSummary(List.of("DIAMOND_SWORDx1", "EMERALDx3")),
                "items: joined with +");
        Check.eq("none", GainLogFormat.itemSummary(List.of()), "items: empty -> none");
        Check.eq("none", GainLogFormat.itemSummary(null), "items: null -> none");

        // ---- the file: append-only, parent created, lines land whole
        Path dir = Files.createTempDirectory("etm-v2-test");
        Path file = dir.resolve("nested").resolve("suppressed-gains.log");
        SuppressionLog log = new SuppressionLog(file);
        String first = log.log(AT, "MikeExcel", MIKE, "MCMMO", "XP", "SWORDS",
                GainLogFormat.amount(485.0), "reason=PVE");
        String second = log.log(AT, "MikeExcel", MIKE, "JOBS", "MONEY", "Digger",
                GainLogFormat.amount(1.88), "");
        List<String> written = Files.readAllLines(file);
        Check.eq(2, written.size(), "file: two gains -> two lines");
        Check.eq(first, written.get(0), "file: first line is the returned line");
        Check.eq(second, written.get(1), "file: second line appended after the first");
        Check.eq(file, log.file(), "file: path round-trips");
        String third = log.log(AT, "MikeExcel", MIKE, "ELITEMOBS", "SKILL_XP",
                "SWORDS", GainLogFormat.amount(900L), "reason=COMBAT eliteLevel=50");
        Check.eq(3, Files.readAllLines(file).size(), "file: appends never truncate");
        Check.ok(third.contains("kind=SKILL_XP") && third.contains("amount=900"),
                "file: EliteMobs skill XP line carries the exact long amount");
        Files.deleteIfExists(file);
        Files.deleteIfExists(file.getParent());
        Files.deleteIfExists(dir);
    }
}
