package excelemfixes.rewardsinbox;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Read-only reader for ExcelBossTrial's claims storage
 * (plugins/ExcelBossTrial/team-rewards.dat) — the same file the
 * gear-sets ClaimRouter reads back to verify a grant landed.
 *
 * Read-back only, exactly like ClaimRouter: the bytes are read
 * fresh from disk, never written, never locked (BossTrial is the
 * file's single writer and owns its lock). Where ClaimRouter only
 * COUNTS a player's claim records, the inbox needs to know which
 * claims are still WAITING, so this reader decodes the file's
 * documented layout (BossTrial's wrv.rewards.TeamRewardLedger,
 * format "TRW1" version 2: encounters, then claims, then scopes,
 * then a SHA-256 of everything before it).
 *
 * "Waiting" is exactly BossTrial's own definition (its
 * LedgerClaimGateway.pending): state OWED with at least one reward
 * unit. PENDING / REVIEW / DELIVERED claims are not waiting.
 *
 * Fail-closed throughout, the ClaimVerification posture: an
 * absent, truncated, checksum-failing or unknown-version file
 * reads as NO claims, so the inbox can never show (or count)
 * something BossTrial would not hand over.
 */
public final class RewardsChestFile {

    private static final int MAGIC = 0x54525731; // "TRW1"
    private static final int VERSION = 2;
    private static final int LIMIT = 100000;

    private RewardsChestFile() {}

    /** One claim in the file. {@code payloads} are the units' item payloads. */
    public record Claim(String id, String encounterId, String planId, UUID player,
                        String state, List<String> payloads) {
        public Claim {
            payloads = List.copyOf(payloads);
        }

        public boolean waiting() {
            return "OWED".equals(state) && !payloads.isEmpty();
        }
    }

    /** Claims still waiting for this player, in file order. */
    public static List<Claim> waitingFor(byte[] fileBytes, UUID player) {
        List<Claim> out = new ArrayList<>();
        if (player == null) return out;
        for (Claim c : readClaims(fileBytes)) {
            if (player.equals(c.player()) && c.waiting()) out.add(c);
        }
        return out;
    }

    /** Every claim in the file, or an empty list when it cannot be read safely. */
    public static List<Claim> readClaims(byte[] bytes) {
        if (bytes == null || bytes.length < 40) return List.of();
        try {
            byte[] body = Arrays.copyOf(bytes, bytes.length - 32);
            byte[] sum = Arrays.copyOfRange(bytes, bytes.length - 32, bytes.length);
            if (!MessageDigest.isEqual(MessageDigest.getInstance("SHA-256").digest(body), sum)) {
                return List.of();
            }
            try (DataInputStream d = new DataInputStream(new ByteArrayInputStream(body))) {
                if (d.readInt() != MAGIC || d.readInt() != VERSION) return List.of();
                int encounters = count(d);
                for (int i = 0; i < encounters; i++) {
                    d.readUTF(); // id
                    d.readUTF(); // outcome
                    d.readUTF(); // plan
                    int roster = count(d);
                    for (int j = 0; j < roster; j++) d.readUTF();
                }
                int n = count(d);
                List<Claim> claims = new ArrayList<>(n);
                for (int i = 0; i < n; i++) {
                    String id = d.readUTF();
                    String encounter = d.readUTF();
                    String plan = d.readUTF();
                    UUID owner = UUID.fromString(d.readUTF());
                    String state = d.readUTF();
                    d.readUTF(); // attempt
                    int units = count(d);
                    List<String> payloads = new ArrayList<>(units);
                    for (int j = 0; j < units; j++) {
                        d.readUTF(); // unit id
                        payloads.add(d.readUTF());
                    }
                    claims.add(new Claim(id, encounter, plan, owner, state, payloads));
                }
                return claims;
            }
        } catch (IOException | RuntimeException | java.security.NoSuchAlgorithmException e) {
            return List.of();
        }
    }

    private static int count(DataInputStream d) throws IOException {
        int n = d.readInt();
        if (n < 0 || n > LIMIT) throw new IOException("invalid count");
        return n;
    }

    // --------------------------------------------------------- labels

    public static final String LABEL_BOSS = "Rewards chest — boss reward";
    public static final String LABEL_GRANT = "Rewards chest — gear set piece or Vault pick";
    public static final String LABEL_RETURN = "Rewards chest — returned item";

    /**
     * Plain source label from the claim's plan. Gear-set grants,
     * farmable grants and Vault picks all arrive through BossTrial's
     * console grant (plan "console-grant-v1") and are stored the
     * same way, so the file cannot tell them apart — they share one
     * honest label. Retro grants ("retro-grant-v1") are returned
     * items; everything else is a boss fight's reward.
     */
    public static String sourceLabel(Claim c) {
        String plan = c.planId() == null ? "" : c.planId();
        if (plan.equals("console-grant-v1")) return LABEL_GRANT;
        if (plan.equals("retro-grant-v1")) return LABEL_RETURN;
        return LABEL_BOSS;
    }

    private static final DateTimeFormatter GRANT_STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    /**
     * When the claim arrived, where the file records it: BossTrial's
     * console grants are named "console-grant:yyyyMMdd-HHmmss-n" in
     * server local time. Other claims carry no time (0 = unknown).
     */
    public static long arrivedMillis(Claim c, ZoneId zone) {
        String e = c.encounterId() == null ? "" : c.encounterId();
        if (!e.startsWith("console-grant:")) return 0L;
        String rest = e.substring("console-grant:".length());
        if (rest.length() < 15) return 0L;
        try {
            return LocalDateTime.parse(rest.substring(0, 15), GRANT_STAMP)
                    .atZone(zone).toInstant().toEpochMilli();
        } catch (RuntimeException ex) {
            return 0L;
        }
    }
}
