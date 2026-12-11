package excelemfixes.sigilregistry;

import excelemfixes.FixModule;
import excelemfixes.ModuleContext;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

/**
 * Class Sigil Registry module (ExcelEMFixes v63, Dec 4, 2026 -
 * P-CENSUS-SIGIL-ID8-20261202): registers the Class Sigil with
 * ExcelItems as registry id 8 at enable, unconditionally.
 *
 * <p>The gap: the sigil's registration lived inside the
 * bedrock-abilities module's gesture layer (SigilItems, called
 * only from BedrockAbilitiesModule.enableGestureLayer), so it
 * ran only when that module was enabled AND a gesture method
 * was on AND the sigil leg was on - and it logged nothing on
 * success. Live, bedrock-abilities has been enabled:false
 * since Dec 1, 2026, so in every live boot id 8 was never
 * registered: a 40-boot census (Dec 2 + Dec 3 logs) shows
 * registrations for ids 5, 6, 7, 9 and 10 and ZERO for id 8,
 * while ExcelShops' live config correctly names class_sigil
 * excelitems_id: 8 and warns "unknown ExcelItems registry
 * id 8" when its mobile-description path validates it.
 *
 * <p>This module is the Field Medic pattern applied to the
 * sigil: a dedicated, default-on module whose only job is the
 * registration (the core enables modules whose config section
 * is absent by default, so this runs even under a live config
 * that predates it - including one with bedrock-abilities
 * off). The definition itself is unchanged and still owned by
 * the bedrock-abilities package (SigilItem / SigilItems, id 8,
 * key class_sigil); this module only moves WHEN it registers
 * and adds the explicit success log line the Field Medic
 * registrations have always had. The bedrock-abilities
 * gesture/claim legs keep working: their later registration
 * attempt now resolves to ALREADY_OURS.
 *
 * <p>ExcelItems is a SOFT dependency of the pack and a HARD
 * requirement of this module: without it the module stands
 * down with one warning and registers nothing. This class
 * imports no ExcelItems type - the API lives behind
 * {@link SigilRegistryBridge}, loaded only after the presence
 * check passes - so a server without ExcelItems loads the
 * pack exactly as before (the field-medic pattern).
 */
public final class SigilRegistryModule implements FixModule {

    private ModuleContext ctx;
    private boolean registered;

    @Override
    public String id() {
        return "class-sigil";
    }

    @Override
    public String displayName() {
        return "Class Sigil Registry";
    }

    @Override
    public void onEnable(ModuleContext ctx) {
        this.ctx = ctx;
        register(ctx);
    }

    @Override
    public void onDisable() {
        registered = false;
        ctx = null;
    }

    @Override
    public void reload() {
        if (ctx != null) {
            register(ctx);
        }
    }

    /** True once id 8 holds our definition in this enable cycle. */
    public boolean registered() {
        return registered;
    }

    private void register(ModuleContext ctx) {
        Plugin excelItems = Bukkit.getPluginManager().getPlugin("ExcelItems");
        if (excelItems == null || !excelItems.isEnabled()) {
            ctx.logger().warning("Class Sigil Registry module OFF: ExcelItems is not "
                    + "available - the Class Sigil (registry id 8) registers through "
                    + "ExcelItems, so nothing was registered. ExcelShops' class_sigil "
                    + "listing (excelitems_id: 8) will keep warning until ExcelItems "
                    + "is installed and enabled.");
            registered = false;
            return;
        }
        try {
            switch (SigilRegistryBridge.register()) {
                case REGISTERED -> {
                    registered = true;
                    ctx.logger().info("Class Sigil registered with ExcelItems as id 8 "
                            + "(class_sigil).");
                }
                case ALREADY_OURS -> {
                    registered = true;
                    ctx.logger().info("Class Sigil already registered as ExcelItems "
                            + "id 8 (class_sigil).");
                }
                case CLASH -> {
                    registered = false;
                    ctx.logger().warning("Class Sigil Registry module OFF: ExcelItems "
                            + "registry id 8 (or key 'class_sigil') is claimed by "
                            + "another item - the Class Sigil keeps its permanent id "
                            + "and will not re-point it. Nothing was registered.");
                }
            }
        } catch (Throwable t) {
            registered = false;
            ctx.logger().warning("Class Sigil Registry module OFF: ExcelItems is "
                    + "present but unusable (" + t + ") - nothing was registered.");
        }
    }
}
