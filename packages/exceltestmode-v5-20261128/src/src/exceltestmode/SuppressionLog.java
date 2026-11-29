package exceltestmode;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.UUID;

/**
 * The suppression log file: append-only, one
 * GainLogFormat line per suppressed gain, plain text.
 * java.io only (no Bukkit), so the write behavior is
 * unit-testable on a plain JVM with a temp directory.
 *
 * The file lives in the plugin's data folder (shipped
 * name suppressed-gains.log, config-driven) and is
 * created lazily on the first suppressed gain, parent
 * folder included. Writes are synchronized: the three
 * source plugins fire their events on the main thread
 * in practice, but the file never has to trust that.
 *
 * A failed write throws UncheckedIOException: the
 * caller (the plugin) catches it and mirrors the line
 * to the server log, so a measurement is never lost
 * silently — the log is the oracle, and an oracle
 * that fails quietly is worse than none.
 */
public final class SuppressionLog {

    private final Path file;

    public SuppressionLog(Path file) {
        this.file = file;
    }

    public Path file() {
        return file;
    }

    /**
     * Formats and appends one line; returns the line as
     * written (the caller may mirror it to the console).
     */
    public synchronized String log(Instant at, String player, UUID uuid, String source,
                                   String kind, String detail, String amount, String extra) {
        String line = GainLogFormat.line(at, player,
                uuid == null ? null : uuid.toString(),
                source, kind, detail, amount, extra);
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) Files.createDirectories(parent);
            Files.writeString(file, line + "\n", StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException failure) {
            throw new UncheckedIOException(
                    "suppression log write failed for " + file, failure);
        }
        return line;
    }
}
