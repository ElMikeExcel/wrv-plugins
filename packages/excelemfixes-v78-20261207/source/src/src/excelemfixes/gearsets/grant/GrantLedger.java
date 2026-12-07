package excelemfixes.gearsets.grant;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Persisted exactly-once ledger for gear-set grants, on the
 * questxp BackpayLedger pattern: player UUID + set id -> the
 * piece slots already granted, with when and by which trigger
 * (completion event / join sweep / manual sweep). Stored in
 * gear-set-grants.yml in the plugin data folder.
 *
 * The granting lane writes through to disk after EVERY piece
 * (not once at the end of a run), so a crash between two pieces
 * can never double-grant the first. A file that exists but
 * cannot be parsed throws on load - callers must refuse to
 * grant rather than treat a corrupt ledger as "nothing granted
 * yet" (that failure mode would double-grant).
 */
public final class GrantLedger {

    public record Grant(String grantedAt, String source) {}

    private final Map<UUID, Map<String, Map<Integer, Grant>>> granted = new LinkedHashMap<>();

    public synchronized boolean isGranted(UUID uuid, String setId, int piece) {
        Map<String, Map<Integer, Grant>> perPlayer = granted.get(uuid);
        if (perPlayer == null) return false;
        Map<Integer, Grant> perSet = perPlayer.get(setId);
        return perSet != null && perSet.containsKey(piece);
    }

    public synchronized Set<Integer> grantedPieces(UUID uuid, String setId) {
        Map<String, Map<Integer, Grant>> perPlayer = granted.get(uuid);
        if (perPlayer == null) return Set.of();
        Map<Integer, Grant> perSet = perPlayer.get(setId);
        return perSet == null ? Set.of()
                : Collections.unmodifiableSet(new LinkedHashSet<>(perSet.keySet()));
    }

    public synchronized void markGranted(UUID uuid, String setId, int piece,
                                         String grantedAt, String source) {
        granted.computeIfAbsent(uuid, k -> new LinkedHashMap<>())
                .computeIfAbsent(setId, k -> new LinkedHashMap<>())
                .put(piece, new Grant(grantedAt, source));
    }

    /** Removes one entry (reconcile of a phantom grant). Returns true when an entry was removed. */
    public synchronized boolean removeGranted(UUID uuid, String setId, int piece) {
        Map<String, Map<Integer, Grant>> perPlayer = granted.get(uuid);
        if (perPlayer == null) return false;
        Map<Integer, Grant> perSet = perPlayer.get(setId);
        if (perSet == null || perSet.remove(piece) == null) return false;
        if (perSet.isEmpty()) perPlayer.remove(setId);
        if (perPlayer.isEmpty()) granted.remove(uuid);
        return true;
    }

    public synchronized int grantCountForPlayer(UUID uuid) {
        Map<String, Map<Integer, Grant>> perPlayer = granted.get(uuid);
        if (perPlayer == null) return 0;
        int total = 0;
        for (Map<Integer, Grant> perSet : perPlayer.values()) total += perSet.size();
        return total;
    }

    public synchronized java.util.Set<UUID> playerUuids() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(granted.keySet()));
    }

    public synchronized int grantCountTotal() {
        int total = 0;
        for (Map<String, Map<Integer, Grant>> perPlayer : granted.values()) {
            for (Map<Integer, Grant> perSet : perPlayer.values()) total += perSet.size();
        }
        return total;
    }

    @SuppressWarnings("unchecked")
    public static GrantLedger load(File file) throws java.io.IOException {
        GrantLedger ledger = new GrantLedger();
        if (file == null || !file.isFile()) return ledger;
        try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            Map<String, Object> yaml = new Yaml().load(reader);
            if (yaml == null || !(yaml.get("players") instanceof Map<?, ?> players)) return ledger;
            for (Map.Entry<?, ?> e : players.entrySet()) {
                if (!(e.getKey() instanceof String uuidText)
                        || !(e.getValue() instanceof Map<?, ?> setMap)) continue;
                UUID uuid;
                try { uuid = UUID.fromString(uuidText.trim()); }
                catch (IllegalArgumentException bad) { continue; }
                for (Map.Entry<?, ?> s : setMap.entrySet()) {
                    if (!(s.getKey() instanceof String setId)
                            || !(s.getValue() instanceof Map<?, ?> pieceMap)) continue;
                    for (Map.Entry<?, ?> p : pieceMap.entrySet()) {
                        if (!(p.getValue() instanceof Map<?, ?> raw)) continue;
                        int piece;
                        try { piece = Integer.parseInt(String.valueOf(p.getKey()).trim()); }
                        catch (NumberFormatException bad) { continue; }
                        Map<String, Object> g = (Map<String, Object>) raw;
                        String at = g.get("granted") instanceof String v ? v : "";
                        String src = g.get("source") instanceof String v ? v : "";
                        ledger.granted.computeIfAbsent(uuid, k -> new LinkedHashMap<>())
                                .computeIfAbsent(setId, k -> new LinkedHashMap<>())
                                .put(piece, new Grant(at, src));
                    }
                }
            }
        } catch (java.io.IOException e) {
            throw e;
        } catch (Exception e) {
            throw new java.io.IOException("gear-set-grants.yml is corrupt/unparseable: " + e, e);
        }
        return ledger;
    }

    /** Writes the whole ledger to disk (temp file + rename). */
    public synchronized void save(File file) throws java.io.IOException {
        Map<String, Object> root = new LinkedHashMap<>();
        Map<String, Object> players = new LinkedHashMap<>();
        for (Map.Entry<UUID, Map<String, Map<Integer, Grant>>> e : granted.entrySet()) {
            Map<String, Object> sets = new LinkedHashMap<>();
            for (Map.Entry<String, Map<Integer, Grant>> s : e.getValue().entrySet()) {
                Map<String, Object> pieces = new LinkedHashMap<>();
                for (Map.Entry<Integer, Grant> p : s.getValue().entrySet()) {
                    Map<String, Object> g = new LinkedHashMap<>();
                    g.put("granted", p.getValue().grantedAt());
                    g.put("source", p.getValue().source());
                    pieces.put(String.valueOf(p.getKey()), g);
                }
                sets.put(s.getKey(), pieces);
            }
            players.put(e.getKey().toString(), sets);
        }
        root.put("players", players);
        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        String text = new Yaml(options).dump(root);
        if (file.getParentFile() != null) file.getParentFile().mkdirs();
        File tmp = new File(file.getParentFile(), file.getName() + ".tmp");
        try (Writer writer = Files.newBufferedWriter(tmp.toPath(), StandardCharsets.UTF_8)) {
            writer.write(text);
        }
        try {
            Files.move(tmp.toPath(), file.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException notAtomic) {
            Files.move(tmp.toPath(), file.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
