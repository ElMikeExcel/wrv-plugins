/* Excel WRV maintenance; existing authorship retained. */ package com.winkreyes.excelbosstrial.fmm;

import org.bukkit.Bukkit;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

/**
 * The FreeMinecraftModels gateway for the grantclaim fmm form
 * (ExcelBossTrial 0.5.11) - the same reflective-seam shape as
 * the 0.5.8 EmLootGateway: this class touches FMM only through
 * FMM's own classloader, BossTrial compiles and runs with FMM
 * absent, and every failure degrades to a refusal status,
 * never a throw into the command handler.
 *
 * Construction is FMM's own give path, bytecode-verified
 * against the shipped FreeMinecraftModels 2.19.0 jar:
 * {@code /fmm giveitem} lowercases the item id, resolves it
 * through the static
 * {@code ItemScriptManager.getItemDefinitions()} map (null =
 * no such item), and builds the stack with the static
 * {@code ModelItemFactory.createCustomItem(id, config)}.
 * This gateway makes exactly those two calls.
 *
 * The built stack is a genuine FMM item - the same object
 * FMM would hand the player directly, with its authored
 * name, vanilla enchantments and FMM scripted enchantment -
 * and the caller stores it through TeamClaims.grantClaim,
 * so the claims ledger stays single-writer and the credit
 * presents and delivers like any earned batch.
 */
public final class FmmGateway {

    /** How a build attempt ended (the adapter words the refusal). */
    public enum Status { OK, FMM_UNAVAILABLE, UNKNOWN_ITEM, BUILD_FAILED }

    /** Build outcome: the stack is non-null only on OK. */
    public record Build(Status status, ItemStack stack) {
    }

    private static final Build UNAVAILABLE = new Build(Status.FMM_UNAVAILABLE, null);
    private static final Build UNKNOWN = new Build(Status.UNKNOWN_ITEM, null);
    private static final Build FAILED = new Build(Status.BUILD_FAILED, null);

    private final Logger log;
    private boolean seamDead;
    private boolean seamLogged;

    private Method getItemDefinitionsMethod;
    private Method createCustomItemMethod;
    private Class<?> propConfigClass;

    public FmmGateway(Logger log) {
        this.log = log;
    }

    public boolean seamDead() {
        return seamDead;
    }

    /**
     * Build one genuine stack of the named FMM item. Never
     * throws; a non-OK status means nothing was built and
     * the caller must store nothing.
     */
    public Build build(String itemId) {
        if (seamDead) {
            return FAILED;
        }
        Plugin fmm = Bukkit.getPluginManager().getPlugin("FreeMinecraftModels");
        if (fmm == null || !fmm.isEnabled()) {
            return UNAVAILABLE;
        }
        try {
            if (!resolve(fmm)) {
                return FAILED;
            }
            String key = itemId.strip().toLowerCase(Locale.ROOT);
            Object defs = getItemDefinitionsMethod.invoke(null);
            if (!(defs instanceof Map<?, ?> map)) {
                markDead("FreeMinecraftModels item definitions unavailable");
                return FAILED;
            }
            Object config = map.get(key);
            if (config == null) {
                return UNKNOWN;
            }
            Object built = createCustomItemMethod.invoke(null, key, config);
            if (!(built instanceof ItemStack stack) || stack.getAmount() < 1
                    || stack.getType().isAir()) {
                markDead("FreeMinecraftModels built no usable stack for " + key);
                return FAILED;
            }
            return new Build(Status.OK, stack);
        } catch (Throwable t) {
            markDead("FreeMinecraftModels item build failed for " + itemId + ": " + t);
            return FAILED;
        }
    }

    /** Resolve FMM's construction surface once, through FMM's
     *  own classloader. False (with the seam marked dead) when
     *  the surface is not where the shipped FMM puts it. */
    private boolean resolve(Plugin fmm) {
        if (getItemDefinitionsMethod != null && createCustomItemMethod != null) {
            return true;
        }
        try {
            ClassLoader cl = fmm.getClass().getClassLoader();
            Class<?> itemScriptManager = Class.forName(
                    "com.magmaguy.freeminecraftmodels.scripting.ItemScriptManager", true, cl);
            propConfigClass = Class.forName(
                    "com.magmaguy.freeminecraftmodels.config.props.PropScriptConfigFields", true, cl);
            Class<?> modelItemFactory = Class.forName(
                    "com.magmaguy.freeminecraftmodels.utils.ModelItemFactory", true, cl);
            getItemDefinitionsMethod = itemScriptManager.getMethod("getItemDefinitions");
            createCustomItemMethod = modelItemFactory.getMethod(
                    "createCustomItem", String.class, propConfigClass);
            return true;
        } catch (Throwable t) {
            markDead("FreeMinecraftModels item surface unresolved: " + t);
            return false;
        }
    }

    private void markDead(String why) {
        seamDead = true;
        if (!seamLogged) {
            seamLogged = true;
            log.warning("FmmGateway seam dead for this boot - " + why
                    + " (grantclaim fmm will refuse; every other form is unaffected).");
        }
    }
}
