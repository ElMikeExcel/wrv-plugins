package excelemfixes.questclassrewards;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Durable exactly-once ledger for quest reward swaps.
 *
 * v75 (Duet amendment 1): keys are PER-PAYOUT —
 * player|quest|rewardFile|payoutId, where payoutId identifies
 * ONE completion payout instance. The v74 key
 * (player|quest|rewardFile) refused a repeatable quest's second
 * completion forever; per-payout keys keep exactly-once per
 * payout (a double-fired event for the same payout shares its
 * payoutId and is refused) while a genuine repeat completion —
 * a new payoutId — swaps again. Lines written by v74 (3-field
 * keys) are still loaded and still refuse their exact key, so
 * upgrading never re-pays a v74 swap.
 *
 * A swap is claimed BEFORE the inventory is touched and
 * released only when the swap provably did not happen, so a
 * crash or double-fire can never pay a second equivalent for
 * the same payout.
 */
public final class SwapLedger {

    private final Path file;
    private final Set<String> claimed = new HashSet<>();

    public SwapLedger(Path file) throws IOException {
        this.file = file;
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        if (Files.exists(file)) {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String t = line.trim();
                if (!t.isEmpty() && !t.startsWith("#")) claimed.add(t);
            }
        }
    }

    public static String key(UUID player, String questFile, String rewardFile, String payoutId) {
        return player + "|" + questFile + "|" + rewardFile + "|" + (payoutId == null ? "" : payoutId);
    }

    /** Legacy v74 key (kept for the release path of old claims). */
    public static String key(UUID player, String questFile, String rewardFile) {
        return player + "|" + questFile + "|" + rewardFile;
    }

    public synchronized boolean tryClaim(UUID player, String questFile, String rewardFile, String payoutId) {
        String k = key(player, questFile, rewardFile, payoutId);
        if (!claimed.add(k)) return false;
        append(k);
        return true;
    }

    /** Legacy claim against the v74 3-field key. */
    public synchronized boolean tryClaim(UUID player, String questFile, String rewardFile) {
        String k = key(player, questFile, rewardFile);
        if (!claimed.add(k)) return false;
        append(k);
        return true;
    }

    private void append(String k) {
        try {
            Files.writeString(file, k + "\n", StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            // In-memory claim still holds for this session.
        }
    }

    public synchronized void release(UUID player, String questFile, String rewardFile, String payoutId) {
        releaseKey(key(player, questFile, rewardFile, payoutId));
    }

    public synchronized void release(UUID player, String questFile, String rewardFile) {
        releaseKey(key(player, questFile, rewardFile));
    }

    private void releaseKey(String k) {
        if (!claimed.remove(k)) return;
        try {
            StringBuilder sb = new StringBuilder();
            for (String line : claimed) sb.append(line).append('\n');
            Files.writeString(file, sb.toString(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException ignored) {
            // A stale line only ever suppresses a swap.
        }
    }

    public synchronized boolean isClaimed(UUID player, String questFile, String rewardFile, String payoutId) {
        return claimed.contains(key(player, questFile, rewardFile, payoutId));
    }

    public synchronized boolean isClaimed(UUID player, String questFile, String rewardFile) {
        return claimed.contains(key(player, questFile, rewardFile));
    }

    public synchronized int size() {
        return claimed.size();
    }
}
