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
 * Per-player pivot opt-in (DESIGN 5): choice-prefs.txt, one
 * line per player who turned "ask me about every weapon
 * reward" ON. Absence = OFF (the shipped default).
 */
public final class ChoicePrefs {

    private final Path file;
    private final Set<UUID> askAll = new HashSet<>();

    public ChoicePrefs(Path file) throws IOException {
        this.file = file;
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        if (Files.exists(file)) {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String t = line.trim();
                if (t.isEmpty() || t.startsWith("#")) continue;
                try { askAll.add(UUID.fromString(t.split("\\|")[0].trim())); }
                catch (Throwable ignored) {}
            }
        }
    }

    public synchronized boolean askAll(UUID player) { return askAll.contains(player); }

    public synchronized boolean toggle(UUID player) {
        boolean now;
        if (askAll.remove(player)) { now = false; } else { askAll.add(player); now = true; }
        try {
            StringBuilder sb = new StringBuilder();
            for (UUID u : askAll) sb.append(u).append("|ask-all\n");
            Files.writeString(file, sb.toString(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException ignored) {}
        return now;
    }
}
