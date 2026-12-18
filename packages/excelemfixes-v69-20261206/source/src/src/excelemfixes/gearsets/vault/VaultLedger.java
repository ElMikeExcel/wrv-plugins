package excelemfixes.gearsets.vault;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * THE VAULT ledger (Mike's design, Dec 3, 2026): banked boss
 * kills, counted per player per boss. Pure logic (no Bukkit) -
 * the service layer persists this map and routes the rewards.
 *
 * Rules (DECISIONS.md #5): a pick costs VaultPolicy.PICK_COST
 * banked kills of that boss; unspent kills NEVER expire; a spend
 * only ever happens alongside a verified claim landing, so the
 * ledger mutation here is paired with the service's claim
 * verification before it is saved.
 *
 * Boss keys are normalized boss display names (GearSetMath
 * normalization), so a boss whose in-game name carries colour
 * codes still banks under one key.
 */
public final class VaultLedger {

    private final Map<UUID, Map<String, Integer>> killsByPlayer = new LinkedHashMap<>();

    /** Bank one kill of bossKey for the player. Returns the new total. */
    public int recordKill(UUID player, String bossKey) {
        if (player == null || bossKey == null || bossKey.isBlank()) return 0;
        Map<String, Integer> byBoss = killsByPlayer.computeIfAbsent(player, k -> new TreeMap<>());
        int next = byBoss.getOrDefault(bossKey, 0) + 1;
        byBoss.put(bossKey, next);
        return next;
    }

    /** Banked kills of one boss for one player (0 when none). */
    public int banked(UUID player, String bossKey) {
        if (player == null || bossKey == null) return 0;
        Map<String, Integer> byBoss = killsByPlayer.get(player);
        return byBoss == null ? 0 : byBoss.getOrDefault(bossKey, 0);
    }

    /**
     * Spend cost kills. Refuses (no change, false) when the bank
     * is short - a pick can never drive a counter negative.
     */
    public boolean spend(UUID player, String bossKey, int cost) {
        if (cost <= 0) return false;
        if (banked(player, bossKey) < cost) return false;
        Map<String, Integer> byBoss = killsByPlayer.get(player);
        int next = byBoss.get(bossKey) - cost;
        if (next == 0) byBoss.remove(bossKey); else byBoss.put(bossKey, next);
        if (byBoss.isEmpty()) killsByPlayer.remove(player);
        return true;
    }

    /** Total banked kills across all players (status surface). */
    public int totalBanked() {
        int total = 0;
        for (Map<String, Integer> byBoss : killsByPlayer.values())
            for (int n : byBoss.values()) total += n;
        return total;
    }

    /** One player's full bank (boss key -> kills), unmodifiable copy. */
    public Map<String, Integer> bankOf(UUID player) {
        Map<String, Integer> byBoss = player == null ? null : killsByPlayer.get(player);
        return byBoss == null ? Map.of() : Map.copyOf(byBoss);
    }

    /**
     * Line format (one bank per line): uuid TAB bossKey TAB kills.
     * Malformed lines are skipped on load, never fatal.
     */
    public String serialize() {
        StringBuilder out = new StringBuilder();
        for (Map.Entry<UUID, Map<String, Integer>> e : killsByPlayer.entrySet()) {
            for (Map.Entry<String, Integer> b : e.getValue().entrySet()) {
                out.append(e.getKey()).append('\t').append(b.getKey())
                        .append('\t').append(b.getValue()).append('\n');
            }
        }
        return out.toString();
    }

    public static VaultLedger parse(String text) {
        VaultLedger ledger = new VaultLedger();
        if (text == null) return ledger;
        for (String line : text.split("\n")) {
            String[] parts = line.trim().split("\t");
            if (parts.length != 3) continue;
            try {
                UUID player = UUID.fromString(parts[0].trim());
                int kills = Integer.parseInt(parts[2].trim());
                if (kills <= 0 || parts[1].isBlank()) continue;
                ledger.killsByPlayer.computeIfAbsent(player, k -> new TreeMap<>())
                        .put(parts[1].trim(), kills);
            } catch (IllegalArgumentException ignored) {
                // skip the malformed line; the rest of the bank stands
            }
        }
        return ledger;
    }
}
