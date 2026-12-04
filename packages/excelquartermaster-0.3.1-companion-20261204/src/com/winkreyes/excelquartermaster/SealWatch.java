package com.winkreyes.excelquartermaster;

import java.lang.reflect.Method;
import java.util.logging.Logger;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

/**
 * The broken-seal read (0.3.0): how many seals ExcelGuildGate
 * currently counts as broken, via its public API, reflectively -
 * the exact pattern ExcelMagicGate established, so this plugin keeps
 * no compile-time or load-time dependency on GuildGate.
 *
 * Returns null when the count is UNAVAILABLE (GuildGate missing,
 * disabled, API not yet bound, or a read error): the caller treats
 * null as "no seal knowledge", which the gate reads as tales only,
 * never as a guessed zero and never as a guessed one. The cached
 * reflective method clears itself on failure so a GuildGate reload
 * re-resolves cleanly.
 *
 * Fold wave 5 companion (route: GuildGateAPI reflection, NOT the
 * state file): GuildGate is ExcelEMFixes' guild-gate module now -
 * no standalone plugin exists. When no ExcelGuildGate plugin is
 * present, the same API class is read through the ExcelEMFixes
 * plugin's classloader, but only while the module is actually
 * bound (sealsTotalCount() > 0 proves its state is loaded), so a
 * disabled guild-gate module still reads as unavailable. The
 * standalone route above stays first and unchanged.
 */
final class SealWatch {

    private SealWatch() {}

    private static Method cachedCountMethod;
    private static Method cachedEmfCountMethod;
    private static Method cachedEmfTotalMethod;

    /** The broken-seal count, or null when it cannot be known right now. */
    static Integer sealsBroken(Logger log) {
        try {
            Plugin guildGate = Bukkit.getPluginManager().getPlugin("ExcelGuildGate");
            if (guildGate == null) {
                return sealsBrokenViaEmFixes(log);
            }
            if (!guildGate.isEnabled()) {
                return null;
            }
            Method method = cachedCountMethod;
            if (method == null) {
                Class<?> api = Class.forName("com.winkreyes.guildgate.api.GuildGateAPI",
                        true, guildGate.getClass().getClassLoader());
                method = api.getMethod("sealsBrokenCount");
                cachedCountMethod = method;
            }
            Object result = method.invoke(null);
            return result instanceof Integer count ? count : null;
        } catch (Exception e) {
            cachedCountMethod = null;
            log.warning("SealWatch: seal count unavailable ("
                    + e.getClass().getSimpleName() + ": " + e.getMessage()
                    + "); the Quartermaster tells pre-seal tales until it answers.");
            return null;
        }
    }

    /**
     * Fallback route: GuildGateAPI as carried by the ExcelEMFixes
     * guild-gate module. Returns null when ExcelEMFixes is absent
     * or disabled, when the module is not bound
     * (sealsTotalCount() <= 0), or on any read error.
     */
    private static Integer sealsBrokenViaEmFixes(Logger log) {
        try {
            Plugin emf = Bukkit.getPluginManager().getPlugin("ExcelEMFixes");
            if (emf == null || !emf.isEnabled()) {
                return null;
            }
            Method totalMethod = cachedEmfTotalMethod;
            Method countMethod = cachedEmfCountMethod;
            if (totalMethod == null || countMethod == null) {
                Class<?> api = Class.forName("com.winkreyes.guildgate.api.GuildGateAPI",
                        true, emf.getClass().getClassLoader());
                totalMethod = api.getMethod("sealsTotalCount");
                countMethod = api.getMethod("sealsBrokenCount");
                cachedEmfTotalMethod = totalMethod;
                cachedEmfCountMethod = countMethod;
            }
            Object total = totalMethod.invoke(null);
            if (!(total instanceof Integer totalCount) || totalCount <= 0) {
                return null;
            }
            Object result = countMethod.invoke(null);
            return result instanceof Integer count ? count : null;
        } catch (Exception e) {
            cachedEmfTotalMethod = null;
            cachedEmfCountMethod = null;
            log.warning("SealWatch: seal count unavailable via ExcelEMFixes guild-gate module ("
                    + e.getClass().getSimpleName() + ": " + e.getMessage()
                    + "); the Quartermaster tells pre-seal tales until it answers.");
            return null;
        }
    }
}
