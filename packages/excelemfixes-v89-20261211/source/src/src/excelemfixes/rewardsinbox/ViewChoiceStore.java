package excelemfixes.rewardsinbox;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Per-player Rewards Inbox view choices (v88), remembered across
 * visits and restarts in one small text file in the module's data
 * folder: one "uuid=CHEST" or "uuid=LIST" line per player who has
 * ever switched. A player with no line gets the platform default
 * (ViewMode.defaultFor). The parse/serialize half is pure so the
 * round-trip is harness-tested on a plain JVM; the file half is a
 * thin wrapper that fails soft (a lost file only loses choices,
 * never rewards — storage of rewards is untouched, as in v87).
 */
public final class ViewChoiceStore {

    private final Map<UUID, ViewMode> choices = new LinkedHashMap<>();
    private final Path file;

    public ViewChoiceStore(Path file) {
        this.file = file;
    }

    /** The player's remembered choice, or the platform default. */
    public synchronized ViewMode modeFor(UUID player, boolean bedrock) {
        ViewMode m = choices.get(player);
        return m != null ? m : ViewMode.defaultFor(bedrock);
    }

    public synchronized boolean hasChoice(UUID player) {
        return choices.containsKey(player);
    }

    public synchronized void set(UUID player, ViewMode mode) {
        if (player == null || mode == null) return;
        choices.put(player, mode);
    }

    public synchronized int size() {
        return choices.size();
    }

    public synchronized Map<UUID, ViewMode> snapshot() {
        return new LinkedHashMap<>(choices);
    }

    // ------------------------------------------------------------ pure

    /** Serializes choices as sorted "uuid=MODE" lines. */
    public static String serialize(Map<UUID, ViewMode> map) {
        StringBuilder out = new StringBuilder();
        for (Map.Entry<UUID, ViewMode> e : new TreeMap<>(map).entrySet()) {
            out.append(e.getKey()).append('=').append(e.getValue().name()).append('\n');
        }
        return out.toString();
    }

    /** Parses "uuid=MODE" lines; bad lines are skipped, never fatal. */
    public static Map<UUID, ViewMode> parse(String text) {
        Map<UUID, ViewMode> out = new LinkedHashMap<>();
        if (text == null) return out;
        for (String line : text.split("\n")) {
            String t = line.trim();
            if (t.isEmpty() || t.startsWith("#")) continue;
            int eq = t.indexOf('=');
            if (eq <= 0) continue;
            try {
                UUID id = UUID.fromString(t.substring(0, eq).trim());
                ViewMode m = ViewMode.parse(t.substring(eq + 1));
                if (m != null) out.put(id, m);
            } catch (IllegalArgumentException ignored) {
                // One bad line must not lose everyone else's choice.
            }
        }
        return out;
    }

    // ------------------------------------------------------------ file

    public synchronized void load() {
        choices.clear();
        if (file == null) return;
        try {
            if (Files.isRegularFile(file)) {
                choices.putAll(parse(Files.readString(file, StandardCharsets.UTF_8)));
            }
        } catch (IOException ignored) {
            // Fail soft: defaults apply until the next save.
        }
    }

    public synchronized void save() throws IOException {
        if (file == null) return;
        Path parent = file.getParent();
        if (parent != null) Files.createDirectories(parent);
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(tmp, serialize(choices), StandardCharsets.UTF_8);
        try {
            Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                    java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException e) {
            Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
