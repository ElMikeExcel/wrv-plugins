package excelemfixes.rewardsinbox;

import java.util.UUID;
import java.util.function.Consumer;

/**
 * The login reminder's decision, kept pure so "fires only when the
 * inbox is non-empty" is proven on a plain JVM: the total comes from
 * the registry (every enabled provider), and exactly one line is sent
 * when it is above zero — nothing at all when the inbox is empty or
 * the reminder is switched off. The module calls this a few seconds
 * after join (reminder-delay-seconds) so the line is not buried in
 * join messages, and after the pouch's own login hand-over has run.
 */
public final class LoginReminder {

    private LoginReminder() {}

    /** Sends the reminder line when due. Returns true when it fired. */
    public static boolean fire(boolean enabled, RewardRegistry registry, UUID player,
                               Consumer<String> send) {
        if (!enabled || registry == null || player == null) return false;
        String line = InboxMenuModel.reminderLine(registry.totalWaiting(player));
        if (line == null) return false;
        send.accept(line);
        return true;
    }
}
