package com.winkreyes.excelprotect;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * ExcelProtect 0.1.17 (P-AUDIT-PROTECT-LOG-STORE-20261130) — the log-store
 * dual-format cleanup policy, pure and unit-tested off-server.
 *
 * THE DEFECT THIS FIXES (verified in the 0.1.15 source, Ledger.housekeepFile):
 * the old rollover gzip called File.delete() on the plain .jsonl WHILE its
 * FileInputStream was still open and BEFORE the GZIPOutputStream had been
 * closed, and ignored the delete's return value. On a POSIX host the unlink
 * of an open file succeeds, so the plain copy vanished; on the Windows host
 * the server moved to on Nov 21, 2026 the delete of an open file fails —
 * silently — every time. Result on live (Nov 30, 2026 audit + data index):
 * 199 day files present in BOTH .jsonl and .jsonl.gz form, every dual pair
 * dated Nov 21 or later, ~105 MB of plain duplicates in a 174.6 MB store.
 *
 * THE POLICY (decide() is the whole rule, in one place):
 *  - toggle off            -> keep everything; no gzip, no deletion;
 *  - today / future day    -> keep; the file may still be actively written;
 *  - no .gz yet            -> compress to a temp .gz, VERIFY it (full
 *                             decompress + CRC + byte-compare against the
 *                             plain file), replace, only then drop plain;
 *  - .gz exists, corrupt   -> KEEP the plain copy; a .gz that does not
 *                             verify can never justify a deletion, and it
 *                             may hold data the plain file does not;
 *  - .gz verified, content identical to plain -> drop the plain copy;
 *  - .gz verified, content differs (e.g. a writer re-created the plain
 *    file as a tail fragment after an earlier gzip) -> MERGE: the new .gz
 *    is the old .gz content followed by the plain content, verified the
 *    same way, and only then is the plain copy dropped. No line is ever
 *    lost to a cleanup.
 * The plain copy is therefore dropped ONLY after a verified .gz exists
 * that provably contains it. Excel — Wink Reyes Valley
 */
public final class LogStorePolicy {

    public enum Action {
        KEEP_TOGGLE_OFF,
        KEEP_ACTIVE_DAY,
        COMPRESS_THEN_DROP,
        DROP_PLAIN_VERIFIED_DUPLICATE,
        MERGE_THEN_DROP,
        KEEP_PLAIN_GZ_CORRUPT
    }

    private LogStorePolicy() { }

    /** The whole policy as one pure decision. */
    public static Action decide(boolean enabled, LocalDate fileDay, LocalDate today,
                                boolean gzExists, boolean gzVerified, boolean contentEqual) {
        if (!enabled) return Action.KEEP_TOGGLE_OFF;
        if (fileDay == null || today == null || !fileDay.isBefore(today)) return Action.KEEP_ACTIVE_DAY;
        if (!gzExists) return Action.COMPRESS_THEN_DROP;
        if (!gzVerified) return Action.KEEP_PLAIN_GZ_CORRUPT;
        return contentEqual ? Action.DROP_PLAIN_VERIFIED_DUPLICATE : Action.MERGE_THEN_DROP;
    }

    // ------------------------------------------------------------ gzip IO

    /** Read a .gz FULLY to EOF — the GZIPInputStream trailer (CRC + size)
     *  is checked at EOF, so a truncated or corrupt stream throws here. */
    public static byte[] readGzipFully(File gz) throws IOException {
        try (InputStream in = new GZIPInputStream(Files.newInputStream(gz.toPath()));
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            in.transferTo(out);
            return out.toByteArray();
        }
    }

    /** True when the .gz decompresses cleanly end-to-end (CRC included). */
    public static boolean gzipVerifies(File gz) {
        try { readGzipFully(gz); return true; } catch (Exception e) { return false; }
    }

    /** Write {@code content} as a NEW temp gzip file next to {@code dest}
     *  (dest name + ".tmp"), fully closed before it returns. */
    public static File writeGzipTemp(File dest, byte[] content) throws IOException {
        File tmp = new File(dest.getParentFile(), dest.getName() + ".tmp");
        try (GZIPOutputStream out = new GZIPOutputStream(new FileOutputStream(tmp))) {
            out.write(content);
        }
        return tmp;
    }

    /** True when the .gz file's decompressed bytes equal {@code expected}. */
    public static boolean gzipContentEquals(File gz, byte[] expected) {
        try { return Arrays.equals(readGzipFully(gz), expected); }
        catch (Exception e) { return false; }
    }

    /** Replace {@code dest} with the fully-written temp file. */
    public static void moveReplacing(File tmp, File dest) throws IOException {
        try {
            Files.move(tmp.toPath(), dest.toPath(),
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            Files.move(tmp.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Delete with the result CHECKED — the 0.1.15 defect was an ignored
     *  delete result; callers here learn whether the plain copy went. */
    public static boolean deleteChecked(File f) {
        try { Files.delete(f.toPath()); return true; }
        catch (Exception e) { return false; }
    }
}
