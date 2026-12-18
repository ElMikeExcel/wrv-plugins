package exceltestmode.hooks;

import com.gamingmesh.jobs.api.JobsExpGainEvent;
import com.gamingmesh.jobs.api.JobsPaymentEvent;
import com.gamingmesh.jobs.api.JobsPrePaymentEvent;
import com.gamingmesh.jobs.container.Job;
import exceltestmode.GainGate;
import exceltestmode.GainLogFormat;
import org.bukkit.OfflinePlayer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.util.UUID;

/**
 * Jobs (Jobs Reborn 5.2) gain suppression. Loaded and
 * registered ONLY when the Jobs plugin is present and
 * enabled (the main class checks first).
 *
 * HOOK POINTS — three cancellable events, because the
 * Jobs 5.2.6.3 action flow (read from the shipped
 * jar's Jobs.action bytecode) pays in stages:
 *
 *  1. JobsPrePaymentEvent — fires per action BEFORE
 *     payment, carrying the job, the money amount and
 *     the points amount. Cancelling zeroes the money
 *     and points for that action (Jobs' own code sets
 *     both to 0 and skips the accrual) but does NOT
 *     stop the XP — the exp event below fires later
 *     in the same flow regardless. So this hook logs
 *     MONEY and POINTS from here, never XP (no double
 *     counting, no missed counting).
 *  2. JobsExpGainEvent — fires per action with the
 *     exact exp amount and the job. Cancelling stops
 *     the Jobs XP gain. The amount is logged from
 *     here, where it is exact.
 *  3. JobsPaymentEvent — the batched payout backstop.
 *     Jobs accumulates per-action amounts and deposits
 *     them in a later payout; an amount buffered just
 *     before test mode was switched on would otherwise
 *     still land mid-session. Cancelling blocks the
 *     deposit. The event is an aggregate (no single
 *     job), so its log lines carry detail=payout.
 *
 * All three events are Cancellable in the Jobs API
 * and carry the player as an OfflinePlayer.
 */
public final class JobsHook implements Listener {

    private final GainGate gate;

    private JobsHook(GainGate gate) {
        this.gate = gate;
    }

    /** Registers the hook; returns the listener so the plugin can unregister it. */
    public static Listener register(Plugin plugin, GainGate gate) {
        JobsHook hook = new JobsHook(gate);
        plugin.getServer().getPluginManager().registerEvents(hook, plugin);
        return hook;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPrePayment(JobsPrePaymentEvent event) {
        try {
            if (!gate.masterOn() || !gate.jobsMoneyOn()) return;
            OfflinePlayer player = event.getPlayer();
            if (player == null || !gate.isTestPlayer(player.getUniqueId())) return;
            double money = event.getAmount();
            double points = event.getPoints();
            if (money == 0.0 && points == 0.0) return;
            event.setCancelled(true);
            String job = jobName(event.getJob());
            if (money != 0.0) {
                gate.record(name(player), player.getUniqueId(), "JOBS", "MONEY",
                        job, GainLogFormat.amount(money), "");
            }
            if (points != 0.0) {
                gate.record(name(player), player.getUniqueId(), "JOBS", "POINTS",
                        job, GainLogFormat.amount(points), "");
            }
        } catch (Throwable failure) {
            // Never break the source plugin's event flow.
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExpGain(JobsExpGainEvent event) {
        try {
            if (!gate.masterOn() || !gate.jobsXpOn()) return;
            OfflinePlayer player = event.getPlayer();
            if (player == null || !gate.isTestPlayer(player.getUniqueId())) return;
            double exp = event.getExp();
            if (!(exp > 0.0)) return;
            event.setCancelled(true);
            gate.record(name(player), player.getUniqueId(), "JOBS", "XP",
                    jobName(event.getJob()), GainLogFormat.amount(exp), "");
        } catch (Throwable failure) {
            // Never break the source plugin's event flow.
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPayment(JobsPaymentEvent event) {
        try {
            if (!gate.masterOn() || !gate.jobsMoneyOn()) return;
            OfflinePlayer player = event.getPlayer();
            if (player == null || !gate.isTestPlayer(player.getUniqueId())) return;
            Double moneyBoxed = event.getAmount();
            double money = moneyBoxed == null ? 0.0 : moneyBoxed;
            double points = event.getPoints();
            if (money == 0.0 && points == 0.0) return;
            event.setCancelled(true);
            UUID uuid = player.getUniqueId();
            if (money != 0.0) {
                gate.record(name(player), uuid, "JOBS", "MONEY",
                        "payout", GainLogFormat.amount(money), "");
            }
            if (points != 0.0) {
                gate.record(name(player), uuid, "JOBS", "POINTS",
                        "payout", GainLogFormat.amount(points), "");
            }
        } catch (Throwable failure) {
            // Never break the source plugin's event flow.
        }
    }

    private static String jobName(Job job) {
        return job == null ? null : job.getName();
    }

    private static String name(OfflinePlayer player) {
        String name = player.getName();
        return name != null ? name : player.getUniqueId().toString();
    }
}
