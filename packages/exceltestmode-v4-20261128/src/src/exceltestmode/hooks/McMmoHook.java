package exceltestmode.hooks;

import com.gmail.nossr50.events.experience.McMMOPlayerXpGainEvent;
import exceltestmode.GainGate;
import exceltestmode.GainLogFormat;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/**
 * mcMMO gain suppression. Loaded and registered ONLY
 * when the mcMMO plugin is present and enabled (the
 * main class checks first); this class is never
 * touched on a server without mcMMO.
 *
 * HOOK POINT: McMMOPlayerXpGainEvent (mcMMO 2.3 API,
 * package com.gmail.nossr50.events.experience). It is
 * Cancellable — its base class McMMOPlayerExperienceEvent
 * implements Cancellable, and mcMMO's own integrations
 * (its WorldGuard check) cancel it the same way. It
 * fires BEFORE the XP is applied, carrying the exact
 * raw amount (getRawXpGained) and the skill
 * (getSkill). Cancelling stops the gain outright; the
 * raw amount is also zeroed as a belt-and-braces for
 * any mcMMO path that reads the amount without
 * honoring the cancel. The original amount goes to
 * the suppression log first — the log line, not the
 * player's profile, is where a proof reads the award.
 *
 * Priority HIGH with ignoreCancelled: run after stock
 * NORMAL handlers have settled the amount, skip gains
 * another plugin already cancelled (nothing lands, so
 * nothing is suppressed by us and nothing is logged).
 */
public final class McMmoHook implements Listener {

    private final GainGate gate;

    private McMmoHook(GainGate gate) {
        this.gate = gate;
    }

    /** Registers the hook; returns the listener so the plugin can unregister it. */
    public static Listener register(Plugin plugin, GainGate gate) {
        McMmoHook hook = new McMmoHook(gate);
        plugin.getServer().getPluginManager().registerEvents(hook, plugin);
        return hook;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onXpGain(McMMOPlayerXpGainEvent event) {
        try {
            if (!gate.masterOn() || !gate.mcMmoXpOn()) return;
            if (!gate.isTestPlayer(event.getPlayer().getUniqueId())) return;
            float amount = event.getRawXpGained();
            if (!(amount > 0.0f)) return;
            event.setCancelled(true);
            event.setRawXpGained(0.0f);
            gate.record(event.getPlayer().getName(),
                    event.getPlayer().getUniqueId(),
                    "MCMMO", "XP",
                    event.getSkill() == null ? null : event.getSkill().name(),
                    GainLogFormat.amount(amount),
                    "reason=" + GainLogFormat.token(
                            String.valueOf(event.getXpGainReason())));
        } catch (Throwable failure) {
            // A hook failure must never break the source
            // plugin's event flow; the gain landing is the
            // visible symptom and the record discloses it.
        }
    }
}
