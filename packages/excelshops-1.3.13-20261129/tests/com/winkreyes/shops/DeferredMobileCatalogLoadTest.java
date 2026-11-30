// SPDX-License-Identifier: MIT
package com.winkreyes.shops;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import org.bukkit.event.EventHandler;
import org.bukkit.event.server.ServerLoadEvent;
import org.junit.jupiter.api.Test;

/**
 * 1.3.12 deferred mobile-catalog build (P-EXCELSHOPS-MOBILE-DESC-ID7).
 * The Nov 23, 2026 boot raced: ExcelShops built the mobile catalog inside
 * its own onEnable at 04:18:12 and warned that ExcelItems registry id 7 was
 * unknown; ExcelEMFixes registered id 7 in its onEnable one second later.
 * No dependency edge orders the two plugins, so the first build now waits
 * for ServerLoadEvent STARTUP, which fires after every plugin has enabled.
 * These tests pin the gate arithmetic, the handler wiring, and the source
 * shape (no onEnable build, no registrar softdepend) so the race cannot
 * quietly come back.
 */
class DeferredMobileCatalogLoadTest {

    @Test void gateAttemptsOnlyOnStartupWithNoCatalog() {
        assertTrue(WRVShops.shouldAttemptDeferredMobileLoad(false, ServerLoadEvent.LoadType.STARTUP),
                "STARTUP with no catalog yet: build");
        assertFalse(WRVShops.shouldAttemptDeferredMobileLoad(false, ServerLoadEvent.LoadType.RELOAD),
                "RELOAD never triggers the deferred build");
        assertFalse(WRVShops.shouldAttemptDeferredMobileLoad(true, ServerLoadEvent.LoadType.STARTUP),
                "a catalog an admin reload already built is never overwritten");
        assertFalse(WRVShops.shouldAttemptDeferredMobileLoad(false, null),
                "a null load type never throws and never builds");
    }

    @Test void serverLoadHandlerIsRegistered() throws Exception {
        Method handler = WRVShops.class.getMethod("onServerLoad", ServerLoadEvent.class);
        assertNotNull(handler.getAnnotation(EventHandler.class),
                "the ServerLoadEvent handler carries @EventHandler (WRVShops registers itself as its listener at enable)");
    }

    @Test void onEnableNoLongerBuildsTheMobileCatalog() throws Exception {
        String main = Files.readString(Path.of("src/com/winkreyes/shops/WRVShops.java"));
        String onEnable = main.substring(main.indexOf("public void onEnable()"),
                main.indexOf("public void onServerLoad"));
        assertFalse(onEnable.contains("MobileCatalog.load(this)"),
                "onEnable must not build the mobile catalog: that is the race being fixed");
        String handler = main.substring(main.indexOf("public void onServerLoad"),
                main.indexOf("static boolean shouldAttemptDeferredMobileLoad"));
        assertTrue(handler.contains("MobileCatalog.load(this)"),
                "the deferred build lives in the ServerLoadEvent handler");
        assertTrue(main.contains("Mobile shop descriptions unavailable: "),
                "the fail-closed WARN text is preserved for a deferred build that still fails");
    }

    @Test void noRegistrarSoftdependWasAdded() throws Exception {
        String yml = Files.readString(Path.of("plugin.yml"));
        assertFalse(yml.contains("ExcelEMFixes"),
                "plugin.yml must not softdepend on ExcelEMFixes: the registry lets ANY plugin "
                        + "register at its own enable, so ordering against one registrar leaves the race for the next");
        assertTrue(yml.contains("depend: [ExcelItems]"),
                "the hard depend on ExcelItems (the registry owner) is unchanged");
    }
}
