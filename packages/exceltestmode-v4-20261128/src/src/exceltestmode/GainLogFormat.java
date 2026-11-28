package exceltestmode;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Pure formatting for the v2 suppression log. No Bukkit
 * types, so the whole class is unit-testable on a plain
 * JVM (same discipline as TestModeMath).
 *
 * THE LOG IS THE MEASUREMENT ORACLE (the v2 design
 * point): burn-down proofs measure exact award amounts
 * (a kill-pair mcMMO award, the Jobs payment behind a
 * dig, the EliteMobs skill XP behind a kill). In v1 a
 * proof read those numbers off the player's real
 * progression before and after — and every read was
 * also a WRITE: the gains landed, and the session lane
 * then had to restore XP, levels and balance from
 * baselines (one store, the Jobs database, cannot be
 * file-restored at all, so its drift was permanent).
 * v2 blocks the gain at the source plugin's own
 * cancellable event and writes the would-have-landed
 * amount here instead: the proof reads the number from
 * the log, and the player's progression never moves.
 *
 * FORMAT: one line per suppressed gain, plain text,
 * space-separated key=value pairs, grep-friendly:
 *
 *   2026-11-28T04:30:00.123Z player=MikeExcel
 *   uuid=7401bc22-... source=MCMMO kind=XP
 *   detail=SWORDS amount=485 reason=PVE
 *
 * (shown wrapped; a real line is a single line).
 * Every line carries the same first seven fields in
 * the same order — timestamp, player, uuid, source,
 * kind, detail, amount — plus optional trailing
 * key=value pairs. Values are single tokens: any
 * character outside [A-Za-z0-9._-] becomes '_' (elite
 * display names carry spaces and colour codes; the
 * log must stay one-line and field-splittable).
 * Amounts print plainly (485, 1.88, 0.28) — no
 * grouping, no exponent — so a proof can lift the
 * number straight out of the line. The one non-number
 * amount is EXCLUDED, used by the EliteMobs
 * kill-rewards line: there the gain is prevented by
 * exclusion before any reward is rolled, so no
 * would-have-landed number exists, and the log says
 * so instead of inventing one.
 */
public final class GainLogFormat {

    private GainLogFormat() {}

    /** The amount token for a gain prevented by exclusion (no roll ever happened). */
    public static final String EXCLUDED = "EXCLUDED";

    /** One log token: [A-Za-z0-9._-] kept, everything else '_'; null/blank -> "-". */
    public static String token(String raw) {
        if (raw == null || raw.isBlank()) return "-";
        StringBuilder out = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            boolean keep = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9') || c == '.' || c == '_' || c == '-';
            out.append(keep ? c : '_');
        }
        return out.toString();
    }

    /** A plain decimal: 485, 1.88, 0.28, 13.5. Non-finite -> "0". */
    public static String amount(double value) {
        if (!Double.isFinite(value)) return "0";
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    /** A plain integer amount (EliteMobs skill XP is a long). */
    public static String amount(long value) {
        return Long.toString(value);
    }

    /**
     * A compact item summary for the vanilla-drops line:
     * entries joined with '+' (DIAMOND_SWORDx1+EMERALDx3);
     * an empty list -> "none". Entries are tokenized.
     */
    public static String itemSummary(List<String> entries) {
        if (entries == null || entries.isEmpty()) return "none";
        StringBuilder out = new StringBuilder();
        for (String entry : entries) {
            if (out.length() > 0) out.append('+');
            out.append(token(entry));
        }
        return out.toString();
    }

    /**
     * The one line. {@code extra} is an already-formatted
     * run of trailing key=value pairs (may be null/empty).
     */
    public static String line(Instant at, String player, String uuid, String source,
                              String kind, String detail, String amount, String extra) {
        StringBuilder out = new StringBuilder(160);
        out.append(at.toString());
        out.append(" player=").append(token(player));
        out.append(" uuid=").append(token(uuid));
        out.append(" source=").append(token(source));
        out.append(" kind=").append(token(kind));
        out.append(" detail=").append(token(detail));
        out.append(" amount=").append(token(amount));
        if (extra != null && !extra.isBlank()) {
            out.append(' ').append(extra.trim());
        }
        return out.toString();
    }
}
