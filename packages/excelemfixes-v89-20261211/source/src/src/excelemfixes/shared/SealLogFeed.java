/* Excel WRV maintained source; original attribution and license preserved. */ // Excel — WRV custom plugin source; original identity and credits preserved.
package excelemfixes.shared;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/**
 * In-pack feed for the seal-log module's console lines (fold
 * programme wave 4b, v62). The standalone ExcelSealLog was a
 * PLUGIN whose logger the seal-alerts module tapped by name
 * ("ExcelEMSealLog"); folded into this pack there is no such
 * plugin logger to tap, so - exactly as wave 5 gave seal-alerts
 * an in-pack route to guild-gate's state (its state poll reads
 * the module folder first) - the seal-log module publishes
 * every line it logs here, RAW (the exact EVENT string, no
 * "[SealLog] " console prefix), and seal-alerts subscribes
 * under the same tap name "ExcelEMSealLog". The SealParser
 * therefore receives byte-identical input to the standalone
 * tap and its behaviour is unchanged.
 */
public final class SealLogFeed {

    private SealLogFeed() {}

    private static final List<BiConsumer<String, Long>> SUBSCRIBERS = new CopyOnWriteArrayList<>();
    private static volatile boolean publisherActive;

    /** Called by the seal-log module on enable / disable. */
    public static void publisherActive(boolean active) {
        publisherActive = active;
    }

    /** True while the seal-log module is enabled in this pack. */
    public static boolean publisherActive() {
        return publisherActive;
    }

    /** Subscribe to raw seal-log lines (message, epochMillis). */
    public static void subscribe(BiConsumer<String, Long> sub) {
        SUBSCRIBERS.add(sub);
    }

    public static void unsubscribe(BiConsumer<String, Long> sub) {
        SUBSCRIBERS.remove(sub);
    }

    /** Called by the seal-log module for every line it logs. */
    public static void publish(String message) {
        long now = System.currentTimeMillis();
        for (BiConsumer<String, Long> sub : SUBSCRIBERS) {
            try {
                sub.accept(message, now);
            } catch (Throwable ignored) {
                // a subscriber must never disturb the publisher
            }
        }
    }
}
