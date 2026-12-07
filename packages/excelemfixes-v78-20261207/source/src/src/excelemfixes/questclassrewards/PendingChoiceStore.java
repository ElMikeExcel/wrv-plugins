package excelemfixes.questclassrewards;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Durable pending-choice store (DESIGN 3.1): one line per
 * pending choice in pending-choices.txt:
 * playerUUID|questFile|rewardFile|rewardLevel|rewardSkill|
 * createdEpochMs|state|creationClassSkillsCsv|rewardName
 * state in PENDING | CLAIMED | DEFAULTED.
 * The line is written BEFORE the paid weapon is removed from
 * the inventory (claim-before-touch); the claim path consumes
 * a still-present original, so the crash window between write
 * and removal can never produce a double weapon.
 */
public final class PendingChoiceStore {

    public enum State { PENDING, CLAIMED, DEFAULTED }

    public record Choice(UUID player, String questFile, String rewardFile, int level,
                         String rewardSkill, long createdEpochMs, State state,
                         String creationClassSkillsCsv, String rewardName, String payoutId) {
        /** Per-PAYOUT identity (v75 parity ledger semantics):
         *  each completion payout is a distinct reward, so a
         *  repeat completion gets its own choice. */
        public String key() { return player + "|" + questFile + "|" + rewardFile + "|" + payoutId; }
        String toLine() {
            return player + "|" + questFile + "|" + rewardFile + "|" + level + "|"
                    + (rewardSkill == null ? "" : rewardSkill) + "|" + createdEpochMs + "|"
                    + state.name() + "|"
                    + (creationClassSkillsCsv == null ? "" : creationClassSkillsCsv) + "|"
                    + sanitize(rewardName) + "|" + (payoutId == null ? "" : payoutId);
        }
        static Choice parse(String line) {
            String[] p = line.split("\\|", -1);
            if (p.length < 7) return null;
            try {
                return new Choice(UUID.fromString(p[0].trim()), p[1], p[2],
                        Integer.parseInt(p[3].trim()), p[4].isEmpty() ? null : p[4],
                        Long.parseLong(p[5].trim()), State.valueOf(p[6].trim()),
                        p.length > 7 ? p[7] : "", p.length > 8 ? p[8] : "",
                        p.length > 9 ? p[9] : "");
            } catch (Throwable t) { return null; }
        }
    }

    static String sanitize(String s) {
        return s == null ? "" : s.replace("|", "/").replace("\n", " ").trim();
    }

    private final Path file;
    private final List<Choice> choices = new ArrayList<>();

    public PendingChoiceStore(Path file) throws IOException {
        this.file = file;
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        if (Files.exists(file)) {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String t = line.trim();
                if (t.isEmpty() || t.startsWith("#")) continue;
                Choice c = Choice.parse(t);
                if (c != null) choices.add(c);
            }
        }
    }

    /** Creates a PENDING choice; false when one already exists for the key. */
    public synchronized boolean create(Choice c) {
        for (Choice x : choices) if (x.key().equals(c.key())) return false;
        choices.add(c);
        try {
            Files.writeString(file, c.toLine() + "\n", StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) { /* in-memory record still holds this session */ }
        return true;
    }

    public synchronized List<Choice> pendingFor(UUID player) {
        List<Choice> out = new ArrayList<>();
        for (Choice c : choices) {
            if (c.player().equals(player) && c.state() == State.PENDING) out.add(c);
        }
        return out;
    }

    public synchronized Choice find(UUID player, String questFile, String rewardFile) {
        for (Choice c : choices) {
            if (c.player().equals(player) && c.questFile().equals(questFile)
                    && c.rewardFile().equals(rewardFile)) return c;
        }
        return null;
    }

    public synchronized boolean markClaimed(Choice target) {
        return transition(target, State.CLAIMED);
    }

    public synchronized boolean markDefaulted(Choice target) {
        return transition(target, State.DEFAULTED);
    }

    private boolean transition(Choice target, State to) {
        if (target == null) return false;
        for (int i = 0; i < choices.size(); i++) {
            Choice c = choices.get(i);
            if (c.key().equals(target.key()) && c.state() == State.PENDING) {
                choices.set(i, new Choice(c.player(), c.questFile(), c.rewardFile(), c.level(),
                        c.rewardSkill(), c.createdEpochMs(), to,
                        c.creationClassSkillsCsv(), c.rewardName(), c.payoutId()));
                rewrite();
                return true;
            }
        }
        return false;
    }

    private void rewrite() {
        try {
            StringBuilder sb = new StringBuilder();
            for (Choice c : choices) sb.append(c.toLine()).append('\n');
            Files.writeString(file, sb.toString(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException ignored) { /* next boot re-reads; a stale PENDING only re-offers, claim is ledger-guarded */ }
    }

    public synchronized int pendingCount() {
        int n = 0;
        for (Choice c : choices) if (c.state() == State.PENDING) n++;
        return n;
    }

    public synchronized int size() { return choices.size(); }
}
