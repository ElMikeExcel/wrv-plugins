package excelemfixes.bedrockabilities;

import excelemfixes.ExcelEMFixes;
import excelemfixes.FixModule;
import excelemfixes.ModuleContext;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;

/**
 * The bedrock-abilities module (module id bedrock-abilities):
 * lets Bedrock players fire EliteMobs class abilities - the fold
 * of the standalone ExcelEMAbilityBedrockBridge 0.2.0 (live name
 * ExcelEliteMobsAbilityBedrockBridge) into this pack
 * (consolidation programme Wave 4, ruling D245, Nov 25, 2026).
 * Behavior is 0.2.0's, ported class for class; the /abilities
 * command name, its /classabilities alias, its status shape and
 * its exceleitemobsabilitybedrockbridge.admin permission node
 * are exactly the standalone's (frozen per programme gate 8).
 *
 * WHY THIS MODULE EXISTS (the REASON): an EliteMobs platform
 * gap - EM's only ACS ability input route is the Java F-key
 * gesture layer and fLayerSupported hard-returns false for
 * Bedrock players, so Bedrock players could not fire class
 * abilities at all. For a Bedrock player, /abilities opens a
 * Cumulus form whose buttons call the same
 * AdvancedCombatModule.useAbility entry point EM's own F-key
 * router ends at. EliteMobs still enforces class, controls,
 * cost, targeting and threat; this module adds no costs,
 * cooldowns or targeting of its own. Java players are
 * untouched: /abilities prints one line pointing at the F key
 * and EM's native flow is never intercepted. Built Oct 19,
 * 2026 as the standalone bridge.
 *
 * THE EM COMPILE-PIN DECISION (programme Wave 4, recorded
 * here as the build record requires): the standalone REFUSED
 * to build against an EliteMobs jar whose MD5 was not pinned
 * (0.2.0 pinned EM 10.9.14). The module REPLACES that
 * compile-time pin with this pack's house posture - guarded
 * seams plus a boot-time ACS probe - because a compile pin
 * inside a multi-module pack would block every other module's
 * build on any EliteMobs bump. Concretely: the module compiles
 * against the pack's existing compile-time-only EliteMobs jar
 * (10.9.10; the ACS surface it uses is identical in 10.9.8,
 * 10.9.10 and 10.9.14 - the standalone's own surface diff and
 * cross-version rig fires proved 10.9.8<->10.9.10, and 0.2.0
 * was built and rig-proven against 10.9.14); at runtime every
 * EliteMobs type lives behind the AcsGateway seam, only
 * EmAcsGateway and the isolated AcsProbe name EliteMobs types,
 * every gateway call is wrapped in try/catch(Throwable), the
 * failure-reason mapping is BY NAME (an EliteMobs that adds a
 * reason degrades it to a plain UNKNOWN line, never a broken
 * switch), and the boot-time probe below disables this module
 * leg cleanly - one console line, the rest of the pack
 * untouched - if EM's surface has moved. Live runs EM 10.9.16
 * at fold time; the module's first live boot under 10.9.16 is
 * itself part of the install window's verification, and the
 * post-install live Bedrock cast (G1 harness) is the proof
 * that closes the wave.
 *
 * FAIL-SOFT, three shapes (the standalone's, re-homed): EM
 * initializes ACS in its POST-initialization phase, after
 * every plugin's onEnable, so "not initialized yet" is the
 * NORMAL state at enable time on a healthy server.
 *  - EM absent: one console line; the module leg stays inert
 *    (no command), the pack boots clean.
 *  - EM present, ACS classes unreachable (an EM update moved
 *    them): the boot probe reports UNAVAILABLE; one console
 *    line; the module leg stays inert, the pack boots clean.
 *  - EM present, ACS still starting: gateway + command enable
 *    in standby; a watcher polls every 5 s and logs the
 *    bridge coming online once ACS is up; a tap during
 *    standby gets a plain "unavailable right now" line.
 * Unlike the standalone (which disabled its whole plugin in
 * shapes 1-2), the module never disables the pack - only its
 * own leg stands down, which is exactly the programme's
 * boot-probe leg: module disables cleanly, pack unaffected.
 *
 * OWNER-USABILITY (D246): toggleable
 * (modules.bedrock-abilities.enabled) and config-driven
 * (debug-log-fires). No server-specific names, paths or
 * content IDs appear in code or shipped defaults; the shipped
 * default for debug-log-fires is false, which is also WRV's
 * live standalone value.
 *
 * DEPENDENCY (programme gate 7 - self-contained pack): no new
 * hard depend. EliteMobs is reached through the pack's
 * existing softdepend. The Bedrock leg adds NO hard depend on
 * Geyser or Floodgate: plugin.yml gains floodgate as a
 * softdepend only (Geyser-Spigot was already there), and all
 * Cumulus/Floodgate/Geyser access is reflection through the
 * plugins' own classloaders (BridgeForms), presence-guarded -
 * if Geyser/Floodgate is absent, the form leg stays inert
 * (the /abilities chat fallback still lists the player's
 * abilities) and the pack boots and runs clean. EliteMobs
 * remains the pack's only required companion plugin.
 *
 * STATE: the form leg writes no files and holds no per-player
 * state; EliteMobs keeps all class/progression data. The v2
 * gesture layer holds one ephemeral in-memory state machine
 * per Bedrock player (sneak edges + a sub-second window),
 * dropped on quit, reload and disable; it writes no files
 * either. With the module off, /abilities does not exist.
 *
 * V2 GESTURE INPUT LAYER (ExcelEMFixes v34, Nov 28, 2026 -
 * Mike's ruling the same evening: "Do all 3. We'll make stuff
 * optional with toggles"): three menu-free inputs beside the
 * form, each independently toggleable in the gesture-input
 * config section, all firing through this module's existing
 * gateway - the same useAbility entry the form's buttons call.
 *  - Sneak-chord window: double-tap sneak opens a ~1 s window;
 *    attack fires Signature, use fires Utility, a third sneak
 *    tap fires Mobility. (The design mirrored EliteMobs' own
 *    grammar with jump for Mobility; the Nov 28, 2026 input
 *    probe could not produce a jump from a Bedrock client, so
 *    Mobility rides the third tap and NOTHING binds to jump.)
 *  - Sneak-hold modifier: while sneaking, attack/use fire
 *    Signature/Utility. Mobility is deliberately unbound on
 *    this leg (see GestureMachine) - it stays with the chord,
 *    the sigil or the form.
 *  - Class Sigil item (ExcelItems registry ID 8): while held,
 *    left-click fires Signature, right-click Utility, sneak +
 *    left-click Mobility. Registered through ExcelItems like
 *    the pack's other custom items; without ExcelItems only
 *    this leg stands down.
 * The /abilities form stays as the fallback in every
 * configuration, and with all three toggles off the module
 * behaves exactly as v25. Java players are never touched by
 * the gesture layer. The false-fire guards are the layer's
 * release gate and are documented on GestureMachine.
 *
 * V35 HOTBAR SWAP (Nov 28, 2026 - Mike's ruling the same
 * night: any weapon works once the player has a class, and
 * gating follows EliteMobs' own ability decisions exactly):
 * a fourth input into this module, and the first one that
 * is platform-neutral (Java and Bedrock alike). A player
 * with a class turns it on (/abilities swap, or the form's
 * toggle row); hotbar slots 1-3 then show their live class
 * abilities - slot 1 Signature, slot 2 Utility, slot 3
 * Mobility, read from EliteMobs through the same gateway
 * ClassView the form builds from - and a click on an
 * ability slot fires it through this module's fireAbility.
 * No item and no enchant gates it; the module adds no
 * gating rule of its own (RESEARCH-VERIFICATION in the v35
 * build record: EM's eligibility, control-mode and cost
 * decisions all live inside useAbility and are inherited
 * unchanged). While the swap is on, the player's real
 * slot 1-3 items live in a persisted server-side vault
 * (SwapVault + SwapStore, write-ahead on engage) and are
 * restored exactly on toggle-off, death (as drops),
 * logout, reload, disable, gamemode change and every
 * error path; the icon stacks are PDC-marked display
 * objects that can never drop, save or fire anything by
 * themselves. Precedence among the module's inputs is
 * swap (its own slots) > sigil > chord > hold, with one
 * FireArbiter allowing a single accepted fire per player
 * per tick across all legs. Per-player swap preferences
 * and vault records persist in bedrock-abilities-swap.yml
 * in the plugin data folder; the gesture layer still
 * writes no files.
 *
 * V36 (Nov 29, 2026 - Mike's direction the same day, after
 * the v35 self-test): three changes.
 *  - PER-PLAYER GESTURE TOGGLES: each player can turn each
 *    gesture input (sneak-chord, sneak-hold, Class Sigil)
 *    on or off FOR THEMSELVES - in the /abilities settings
 *    screen (one shared view: Java chest GUI / Bedrock
 *    form) and as rows on the Bedrock /abilities form.
 *    Choices persist in bedrock-abilities-gesture-prefs.yml
 *    (GesturePrefsStore), default all-on, and merge over
 *    the server's config toggles by AND (GesturePrefs):
 *    the config toggles stay the master switches. The
 *    /abilities menu itself is never toggleable - it is
 *    the permanent fallback (every way stays).
 *  - THE /abilities PERMISSION SHAPE, fixed at the layer
 *    the v36 reproduction proved: on the v35 jar a
 *    de-opped player inside em_primis was denied ONLY
 *    /abilities status (the admin surface) - the bare
 *    command and swap were never gated, the self-test's
 *    wider claim did not reproduce. But the player's OWN
 *    status line was trapped behind that admin gate, so
 *    v36 splits the surface: the player surface is keyed
 *    to exceleitemobsabilitybedrockbridge.use (plugin.yml,
 *    default TRUE - every player holds it with no grant,
 *    the excelquestxp.target precedent), the global status
 *    stays admin-only with its lines byte-frozen, and a
 *    non-admin player running /abilities status now gets
 *    their own state lines instead of the denial.
 *  - The compass menu gains an Abilities door (an
 *    ExcelMenu registry entry, shipped in this release's
 *    install packet - config, not code).
 *
 * V38 CLASS SIGIL CLAIM (Nov 29, 2026 - Mike's ruling the
 * same day: the sigil is FREE for anyone who has a class, in
 * both shops): until now the sigil had no player-obtainable
 * source at all. The claim lives here because its gate IS
 * this module's class determination: /classsigil claim arms
 * a 30-second review (the ExcelShops EliteMobs tab's delivery
 * command and the guild vendor NPC both end at it), and
 * /classsigil confirm re-checks the gate - class held via
 * the gateway's ClassView, no sigil possessed (inventory +
 * armor + offhand + ender chest) - and delivers a fresh
 * registry stack. A lost sigil is re-claimable; duplicates
 * are refused. Free means free: no economy is touched
 * anywhere in the flow. Toggle: sigil-claim.enabled.
 */
public final class BedrockAbilitiesModule implements FixModule {

    private ModuleContext ctx;
    private AcsGateway gateway;
    private boolean debugLogFires;
    private BukkitTask watcher;
    private GestureSettings gestureSettings = GestureSettings.ALL_OFF;
    private GestureListener gestureListener;
    private boolean sigilReady;
    private GesturePrefsStore gesturePrefsStore;
    private SwapSettings swapSettings = SwapSettings.OFF;
    private SwapManager swapManager;
    private SwapListener swapListener;
    private boolean sigilClaimEnabled = true;
    private boolean guideTextEnabled = true;
    private GuideTextRuntime guideText;
    private GuideTextListener guideTextListener;
    private final SigilClaimMachine claimMachine = new SigilClaimMachine();
    private final FireArbiter fireArbiter = new FireArbiter();

    @Override
    public String id() {
        return "bedrock-abilities";
    }

    @Override
    public String displayName() {
        return "Bedrock Abilities";
    }

    @Override
    public void onEnable(ModuleContext ctx) {
        this.ctx = ctx;
        ConfigurationSection sec = ctx.moduleConfig();
        debugLogFires = sec != null && sec.getBoolean("debug-log-fires", false);

        Plugin eliteMobs = Bukkit.getPluginManager().getPlugin("EliteMobs");
        if (eliteMobs == null || !eliteMobs.isEnabled()) {
            ctx.logger().info("EliteMobs not found or not enabled - "
                    + "Bedrock ability bridge standing down (bedrock-abilities inert).");
            return;
        }

        AcsProbe.Result probe = AcsProbe.probe();
        if (probe == AcsProbe.Result.UNAVAILABLE) {
            ctx.logger().info("EliteMobs class system (ACS) could not be reached "
                    + "(an EliteMobs update may have moved it) - "
                    + "Bedrock ability bridge standing down (bedrock-abilities inert).");
            return;
        }

        gateway = new EmAcsGateway(ctx.logger());
        ctx.registerCommand("abilities", List.of("classabilities"),
                "/abilities or /abilities status", new AbilitiesCommand(this));
        // The v38 Class Sigil claim (see the class javadoc):
        // registered with the gateway because its gate IS the
        // gateway's class determination. The toggle is read
        // here and on reload; the command itself stays
        // registered and answers DISABLED while off.
        sigilClaimEnabled = readSigilClaimEnabled(sec);
        ctx.registerCommand("classsigil", List.of(),
                "/classsigil claim", new SigilClaimCommand(this));
        // The v36 per-player gesture prefs + the settings
        // screen's renderer handler. The store is file-backed
        // and stateless, so reload needs no rebuild; the
        // handler is unregistered on disable.
        gesturePrefsStore = new GesturePrefsStore(
                new java.io.File(ctx.plugin().getDataFolder(),
                        "bedrock-abilities-gesture-prefs.yml"),
                ctx.logger());
        ctx.renderer().registerHandler(AbilityInputsView.PREFIX,
                this::handleSettingsAction);
        enableGestureLayer(sec);
        enableSwapLayer(sec);
        enableGuideText(sec);
        if (probe == AcsProbe.Result.READY) {
            ctx.logger().info("Bedrock ability bridge ready: /abilities "
                    + "(EliteMobs class abilities for Bedrock players).");
        } else {
            // Normal on a healthy server: EliteMobs initializes
            // ACS in its post-initialization phase, after all
            // plugins enable. Stand by; watch for the transition.
            ctx.logger().info("EliteMobs class system (ACS) is still starting - "
                    + "Bedrock ability bridge standing by; it comes online "
                    + "automatically when ACS is up.");
            watchForAcs();
        }
    }

    @Override
    public void onDisable() {
        if (ctx != null) {
            ctx.renderer().unregisterHandler(AbilityInputsView.PREFIX);
        }
        gesturePrefsStore = null;
        if (watcher != null) {
            watcher.cancel();
            watcher = null;
        }
        teardownGuideText();
        teardownSwapLayer();
        if (gestureListener != null) {
            org.bukkit.event.HandlerList.unregisterAll(gestureListener);
            gestureListener.clearState();
            gestureListener = null;
        }
        sigilReady = false;
        claimMachine.clearAll();
        fireArbiter.clearAll();
        gateway = null;
    }

    @Override
    public void reload() {
        ConfigurationSection sec = ctx.moduleConfig();
        debugLogFires = sec != null && sec.getBoolean("debug-log-fires", false);
        // The claim toggle follows the same rebuild discipline;
        // armed claim reviews do not survive a reload.
        sigilClaimEnabled = readSigilClaimEnabled(sec);
        claimMachine.clearAll();
        // Rebuild the gesture layer from the fresh config: this
        // re-reads every toggle (including a sigil leg flipped
        // on or off) and drops all per-player machine state.
        if (gestureListener != null) {
            org.bukkit.event.HandlerList.unregisterAll(gestureListener);
            gestureListener.clearState();
            gestureListener = null;
        }
        sigilReady = false;
        gestureSettings = readGestureSettings(sec);
        if (gestureSettings.anyMethod() && gateway != null) {
            enableGestureLayer(sec);
        }
        // The swap layer follows the same discipline, plus
        // its own obligation: reload restores every swapped
        // player first (R6) - a swap never survives a rebuild
        // of the layer that defines what its icons mean.
        teardownSwapLayer();
        if (gateway != null) {
            enableSwapLayer(sec);
        }
        // The guide-text leg follows the same rebuild
        // discipline: handlers come off, the runtime state
        // is dropped, and the leg stands back up from the
        // fresh config (its toggle rides the same pass).
        teardownGuideText();
        enableGuideText(sec);
    }

    /**
     * Stands the v2 gesture layer up: registers the Class Sigil
     * with ExcelItems when that leg is on (only that leg stands
     * down without ExcelItems, or on a registry clash), then
     * registers the gesture listener when any input method is
     * on. Called at enable and again from reload when the layer
     * was off and the config turned it on.
     */
    private void enableGestureLayer(ConfigurationSection sec) {
        gestureSettings = readGestureSettings(sec);
        GestureSettings settings = gestureSettings;
        if (!settings.anyMethod()) {
            return;
        }
        java.util.function.Predicate<org.bukkit.inventory.ItemStack> sigilCheck =
                stack -> false;
        if (settings.sigilEnabled()) {
            Plugin excelItems = Bukkit.getPluginManager().getPlugin("ExcelItems");
            if (excelItems == null || !excelItems.isEnabled()) {
                ctx.logger().info("ExcelItems not found or not enabled - "
                        + "the Class Sigil leg of bedrock-abilities is standing "
                        + "down (gestures and the /abilities form are unaffected).");
            } else {
                try {
                    SigilItems.Registration registration = SigilRegistration.register();
                    switch (registration) {
                        case REGISTERED -> {
                            sigilReady = true;
                            sigilCheck = SigilRegistration.sigilPredicate();
                            ctx.logger().info("Class Sigil registered with "
                                    + "ExcelItems as id " + SigilItem.REGISTRY_ID
                                    + " (" + SigilItem.KEY + ").");
                        }
                        case ALREADY_OURS -> {
                            sigilReady = true;
                            sigilCheck = SigilRegistration.sigilPredicate();
                            ctx.logger().info("Class Sigil already registered as "
                                    + "ExcelItems id " + SigilItem.REGISTRY_ID
                                    + " (" + SigilItem.KEY + ").");
                        }
                        case CLASH -> ctx.logger().warning("ExcelItems registry ID "
                                + SigilItem.REGISTRY_ID + " (or key '" + SigilItem.KEY
                                + "') is claimed by another item - the Class Sigil "
                                + "leg of bedrock-abilities is standing down "
                                + "(gestures and the /abilities form are unaffected).");
                    }
                } catch (Throwable t) {
                    ctx.logger().warning("ExcelItems could not register the Class "
                            + "Sigil (" + t + ") - the sigil leg of bedrock-abilities "
                            + "is standing down (gestures and the form are unaffected).");
                }
            }
        }
        gestureListener = new GestureListener(this, settings, sigilCheck,
                this::effectiveGestureSettings);
        Bukkit.getPluginManager().registerEvents(gestureListener, ctx.plugin());
        ctx.logger().info("Bedrock gesture input on: chord "
                + onOff(settings.chordEnabled()) + ", hold "
                + onOff(settings.holdEnabled()) + ", sigil "
                + onOff(settings.sigilEnabled() && sigilReady)
                + (settings.sigilEnabled() && !sigilReady ? " (unavailable)" : "")
                + ", third-tap-utility " + onOff(settings.thirdTapUtility())
                + " - double-tap " + settings.doubleTapWindowMs()
                + " ms, window " + settings.openWindowMs() + " ms.");
    }

    private static String onOff(boolean on) {
        return on ? "on" : "off";
    }

    /**
     * Reads the gesture-input config section into GestureSettings.
     * A config with no gesture-input section at all (an older
     * config under a newer jar) gets the shipped defaults - the
     * layer ships ON by design (Mike's Nov 28, 2026 ruling) and
     * the toggles are how an owner turns a leg off.
     */
    private GestureSettings readGestureSettings(ConfigurationSection sec) {
        if (sec == null) {
            return GestureSettings.ALL_OFF;
        }
        ConfigurationSection g = sec.getConfigurationSection("gesture-input");
        if (g == null) {
            return GestureSettings.DEFAULTS;
        }
        return GestureSettings.of(
                g.getBoolean("chord-enabled", true),
                g.getBoolean("hold-enabled", true),
                g.getBoolean("sigil-enabled", true),
                g.getBoolean("third-tap-utility", false),
                g.getLong("double-tap-window-ms",
                        GestureSettings.DEFAULT_DOUBLE_TAP_WINDOW_MS),
                g.getLong("open-window-ticks", 20L) * 50L,
                g.getLong("reopen-cooldown-ticks", 10L) * 50L);
    }

    /** The live gesture settings (status/debug surfaces). */
    GestureSettings gestureSettings() {
        return gestureSettings;
    }

    // ------------------------------------------------- v36 player prefs

    /** A player's own gesture choices (defaults when nothing is stored). */
    GesturePrefs gesturePrefs(Player player) {
        GesturePrefsStore store = gesturePrefsStore;
        return store == null ? GesturePrefs.DEFAULTS
                : store.prefs(player.getUniqueId());
    }

    /**
     * The settings one player's inputs actually run under:
     * their choices merged over the server's (GesturePrefs).
     * The gesture listener consults this per event, so a
     * toggle takes effect on the player's next input.
     */
    GestureSettings effectiveGestureSettings(java.util.UUID playerId) {
        GesturePrefsStore store = gesturePrefsStore;
        GesturePrefs prefs = store == null ? GesturePrefs.DEFAULTS
                : store.prefs(playerId);
        return prefs.applyTo(gestureSettings);
    }

    /**
     * True when a gesture leg is live for players at all:
     * chord/hold need the listener up and the server toggle
     * on; the sigil needs its ExcelItems registration.
     */
    boolean gestureLegLive(GesturePrefs.Leg leg) {
        return switch (leg) {
            case CHORD -> gestureListener != null && gestureSettings.chordEnabled();
            case HOLD -> gestureListener != null && gestureSettings.holdEnabled();
            case SIGIL -> sigilReady;
        };
    }

    /**
     * Flips one of a player's gesture choices, persists it
     * and confirms in chat (the Bedrock form's toggle rows
     * and the settings screen both end here). The player's
     * gesture machine state is dropped, so an input already
     * mid-gesture can never fire a leg the player just
     * turned off. A failed save is said plainly and the
     * choice is left unchanged.
     */
    void toggleGesturePref(Player player, GesturePrefs.Leg leg) {
        GesturePrefsStore store = gesturePrefsStore;
        if (store == null) {
            player.sendMessage("That setting is unavailable right now.");
            return;
        }
        boolean now = !gesturePrefs(player).on(leg);
        if (!store.set(player.getUniqueId(), leg, now)) {
            player.sendMessage("That setting could not be saved - nothing changed.");
            return;
        }
        if (gestureListener != null) {
            gestureListener.dropState(player.getUniqueId());
        }
        if (guideText != null) {
            guideText.refresh(player);
        }
        player.sendMessage(leg.label() + " is now " + (now ? "on" : "off")
                + " for you.");
    }

    /** Opens the /abilities settings screen (shared Java GUI / Bedrock form). */
    void openSettings(Player player) {
        ctx.renderer().openRoot(player, settingsView(player));
    }

    /** The settings screen's renderer actions: flip a leg or the swap, then re-render. */
    private void handleSettingsAction(Player player, String action) {
        GesturePrefs.Leg leg = AbilityInputsView.legForAction(action);
        if (leg != null) {
            toggleGesturePref(player, leg);
            ctx.renderer().openReplace(player, settingsView(player));
            return;
        }
        if (AbilityInputsView.ACTION_SWAP.equals(action)) {
            toggleSwap(player);
            ctx.renderer().openReplace(player, settingsView(player));
            return;
        }
        if (AbilityInputsView.ACTION_RAISE_CONFIRM.equals(action)) {
            toggleRaiseConfirm(player);
            ctx.renderer().openReplace(player, settingsView(player));
        }
    }

    /**
     * Flips the player's Raise Ally confirm choice through
     * ExcelDowned's own store (RaiseConfirmBridge - the API
     * is the only door; this module keeps no copy). A failed
     * or unavailable bridge is said plainly and nothing
     * changes.
     */
    void toggleRaiseConfirm(Player player) {
        Boolean current = RaiseConfirmBridge.confirmEnabled(player.getUniqueId());
        if (current == null) {
            player.sendMessage("Raise Ally settings are unavailable right now - "
                    + "use /raiseally confirm on|off instead.");
            return;
        }
        boolean now = !current;
        if (!RaiseConfirmBridge.setConfirm(player.getUniqueId(), now)) {
            player.sendMessage("That setting could not be saved - nothing changed.");
            return;
        }
        player.sendMessage("Raise Ally confirm is now " + (now ? "on" : "off")
                + " for you.");
    }

    private excelemfixes.shared.Views.View settingsView(Player player) {
        boolean swapOn = swapManager != null
                && (swapManager.isSwapped(player) || swapManager.preferenceOn(player));
        return AbilityInputsView.view(gesturePrefs(player), gestureSettings,
                sigilReady, swapOn, swapReady(),
                RaiseConfirmBridge.confirmEnabled(player.getUniqueId()),
                RaiseConfirmBridge.available());
    }

    /**
     * Stands the v35 hotbar-swap layer up: builds the
     * manager (vault + store), registers its listener and
     * starts the validation sweep. Called at enable and
     * again from reload after a teardown. When the leg is
     * off in config, nothing is built and /abilities swap
     * answers through the module's swap accessors below.
     */
    private void enableSwapLayer(ConfigurationSection sec) {
        swapSettings = readSwapSettings(sec);
        if (!swapSettings.enabled()) {
            return;
        }
        swapManager = new SwapManager(this, swapSettings);
        swapListener = new SwapListener(this, swapManager);
        Bukkit.getPluginManager().registerEvents(swapListener, ctx.plugin());
        swapManager.startSweep();
        ctx.logger().info("Hotbar swap on: use-click "
                + onOff(swapSettings.fireOnUseClick()) + ", refresh "
                + swapSettings.refreshTicks() + "t - slots 1-3 become class "
                + "abilities while a player has it on; real items are held in "
                + "a persisted store and restored on every exit path.");
    }

    /** Restores every swapped player, then unbuilds the swap layer. */
    private void teardownSwapLayer() {
        if (swapManager != null) {
            swapManager.stopSweep();
            swapManager.restoreAll(null);
            swapManager = null;
        }
        if (swapListener != null) {
            org.bukkit.event.HandlerList.unregisterAll(swapListener);
            swapListener = null;
        }
        swapSettings = SwapSettings.OFF;
    }

    /**
     * Reads the hotbar-swap config section into SwapSettings.
     * A config with no hotbar-swap section at all (an older
     * config under a newer jar) gets the shipped defaults -
     * the leg ships ON by design and its toggle is how an
     * owner turns it off.
     */
    private SwapSettings readSwapSettings(ConfigurationSection sec) {
        if (sec == null) {
            return SwapSettings.OFF;
        }
        ConfigurationSection s = sec.getConfigurationSection("hotbar-swap");
        if (s == null) {
            return SwapSettings.DEFAULTS;
        }
        return SwapSettings.of(
                s.getBoolean("enabled", true),
                s.getBoolean("fire-on-use-click", true),
                s.getInt("refresh-ticks", SwapSettings.DEFAULT_REFRESH_TICKS));
    }

    /** The live swap settings (command/status surfaces). */
    SwapSettings swapSettings() {
        return swapSettings;
    }

    /** True when the hotbar-swap leg is built and running. */
    boolean swapReady() {
        return swapManager != null;
    }

    /** The swap manager, or null when the leg is off. */
    SwapManager swapManager() {
        return swapManager;
    }

    /**
     * The /abilities swap door (command + the form's toggle
     * row end here): toggles the player's swap mode. The
     * gateway readiness answer matches the rest of the
     * command's wording; every other refusal is the swap
     * machine's own line.
     */
    public void toggleSwap(Player player) {
        if (swapManager == null) {
            player.sendMessage("Hotbar swap is off on this server.");
            return;
        }
        AcsGateway gw = gateway;
        if (gw == null || !gw.moduleReady()) {
            player.sendMessage("Class abilities are unavailable right now.");
            return;
        }
        swapManager.toggleSwap(player);
        if (guideText != null) {
            guideText.refresh(player);
        }
    }

    /** The explicit on/off door for /abilities swap on|off. */
    public void setSwap(Player player, boolean on) {
        if (swapManager == null) {
            player.sendMessage("Hotbar swap is off on this server.");
            return;
        }
        AcsGateway gw = gateway;
        if (gw == null || !gw.moduleReady()) {
            player.sendMessage("Class abilities are unavailable right now.");
            return;
        }
        swapManager.setSwap(player, on);
        if (guideText != null) {
            guideText.refresh(player);
        }
    }

    /**
     * The swap's precedence claim over the gesture layer
     * (design section 7): engaging or firing through the
     * swap closes the player's chord window without firing
     * it, and the gesture listener's click handling yields
     * to the swap for ability slots (the swap listener
     * consumes those clicks first, at HIGH priority).
     */
    void yieldGestureToSwap(Player player) {
        if (gestureListener != null) {
            gestureListener.dropState(player.getUniqueId());
        }
    }

    /** Forgets a player's arbiter entry (quit). */
    void clearArbiter(java.util.UUID playerId) {
        fireArbiter.clear(playerId);
    }

    /** True when the Class Sigil leg registered with ExcelItems. */
    boolean sigilReady() {
        return sigilReady;
    }

    // ------------------------------------------------- v38 sigil claim

    /**
     * Reads the sigil-claim config section. Absent section =
     * the shipped default: claims ON (the sigil needs a
     * player-obtainable source; the toggle is how an owner
     * turns the claim off without touching the shops).
     */
    private boolean readSigilClaimEnabled(ConfigurationSection sec) {
        if (sec == null) {
            return true;
        }
        ConfigurationSection c = sec.getConfigurationSection("sigil-claim");
        return c == null || c.getBoolean("enabled", true);
    }

    // ------------------------------------------------- v39 guide text

    /**
     * The v39 guide-text leg: EliteMobs prints its class
     * tutorial with the Java swap-hands inputs ("F, then
     * right-click") to every player, Bedrock included. The
     * leg rewrites those exact lines, per player, into the
     * input style that player actually uses (GuideText /
     * GuideStyleResolver / GuideTextBridge). Toggle:
     * guide-text.enabled. When the leg is off, or its
     * packet bridge cannot resolve on this server build,
     * the module runs exactly as v38 did - stock text,
     * nothing else touched.
     */
    private boolean readGuideTextEnabled(ConfigurationSection sec) {
        if (sec == null) {
            return true;
        }
        ConfigurationSection c = sec.getConfigurationSection("guide-text");
        return c == null || c.getBoolean("enabled", true);
    }

    private void enableGuideText(ConfigurationSection sec) {
        guideTextEnabled = readGuideTextEnabled(sec);
        if (!guideTextEnabled || gesturePrefsStore == null) {
            return;
        }
        if (!GuideTextBridge.available()) {
            ctx.logger().info("Guide-text bridge could not resolve on this "
                    + "server build - the class tutorial keeps its stock "
                    + "text (guide-text leg idle).");
            return;
        }
        guideText = new GuideTextRuntime(guideTextInputs(),
                () -> gestureSettings.thirdTapUtility(), ctx.logger());
        guideTextListener = new GuideTextListener(guideText);
        Bukkit.getPluginManager().registerEvents(guideTextListener,
                ctx.plugin());
        for (Player online : Bukkit.getOnlinePlayers()) {
            guideText.onJoin(online);
        }
    }

    private void teardownGuideText() {
        if (guideTextListener != null) {
            org.bukkit.event.HandlerList.unregisterAll(guideTextListener);
            guideTextListener = null;
        }
        if (guideText != null) {
            guideText.shutdown(Bukkit.getOnlinePlayers());
            guideText = null;
        }
    }

    /** The runtime's view of the module's live state. */
    private GuideTextRuntime.Inputs guideTextInputs() {
        return new GuideTextRuntime.Inputs() {
            @Override
            public boolean bedrock(Player player) {
                return BridgeForms.isBedrockPlayer(player);
            }

            @Override
            public boolean swapOn(Player player) {
                SwapManager sm = swapManager;
                return sm != null && sm.isSwapped(player);
            }

            @Override
            public GestureSettings effective(Player player) {
                return effectiveGestureSettings(player.getUniqueId());
            }

            @Override
            public GuideStyle lastInput(java.util.UUID playerId) {
                GesturePrefsStore store = gesturePrefsStore;
                return store == null ? null : store.lastInput(playerId);
            }

            @Override
            public void persistLastInput(java.util.UUID playerId,
                                         GuideStyle style) {
                GesturePrefsStore store = gesturePrefsStore;
                if (store != null) {
                    store.setLastInput(playerId, style);
                }
            }
        };
    }

    /** The guide-text runtime, or null while the leg is off/idle. */
    GuideTextRuntime guideText() {
        return guideText;
    }

    /** The claim review ledger (SigilClaimCommand). */
    SigilClaimMachine claimMachine() {
        return claimMachine;
    }

    /**
     * The claim gate for one player, evaluated fresh (arm and
     * confirm both call this): toggle, sigil registration,
     * class-system readiness, the gateway's own class
     * determination, and the possession scan. Any bridge
     * problem reads UNAVAILABLE - a claim never proceeds on a
     * gate that could not answer.
     */
    SigilClaimGate.Decision claimGate(Player player) {
        try {
            AcsGateway gw = gateway;
            boolean ready = gw != null && gw.moduleReady();
            boolean hasClass = ready && gw.classView(player).hasClass();
            boolean hasSigil = sigilReady && SigilRegistration.hasSigil(player);
            return SigilClaimGate.decide(sigilClaimEnabled, sigilReady,
                    ready, hasClass, hasSigil);
        } catch (Throwable t) {
            ctx.logger().warning("bedrock-abilities: Class Sigil claim "
                    + "gate could not answer for " + player.getName()
                    + " (" + t + ") - claim refused as unavailable.");
            return SigilClaimGate.Decision.UNAVAILABLE;
        }
    }

    /** A fresh Class Sigil stack, or null when the sigil leg is down. */
    org.bukkit.inventory.ItemStack createSigil() {
        if (!sigilReady) {
            return null;
        }
        try {
            return SigilRegistration.createSigil();
        } catch (Throwable t) {
            ctx.logger().warning("bedrock-abilities: Class Sigil create "
                    + "failed (" + t + ").");
            return null;
        }
    }

    /** Polls until ACS initializes, logs the transition once, then stops. */
    private void watchForAcs() {
        watcher = Bukkit.getScheduler().runTaskTimer(ctx.plugin(), () -> {
            if (AcsProbe.probe() == AcsProbe.Result.READY) {
                ctx.logger().info("EliteMobs class system (ACS) is up - "
                        + "Bedrock ability bridge online: /abilities");
                if (watcher != null) {
                    watcher.cancel();
                    watcher = null;
                }
            }
        }, 100L, 100L);
    }

    AcsGateway gateway() {
        return gateway;
    }

    /** The debug-log-fires config value, for the status surface. */
    boolean debugLogFires() {
        return debugLogFires;
    }

    java.util.logging.Logger logger() {
        return ctx.logger();
    }

    org.bukkit.plugin.Plugin plugin() {
        return ctx.plugin();
    }

    /** The pack version without its leading v, for the status line's "(v..)" shape. */
    String version() {
        String v = ExcelEMFixes.VERSION;
        return v.startsWith("v") ? v.substring(1) : v;
    }

    /**
     * The fire path the form's tap handler ends at - public so
     * the rig driver can exercise this exact code path
     * headlessly (the standalone's rig hook, kept). Always runs
     * the EliteMobs call on the main thread. On a refusal, the
     * player gets the bridge's plain-words line; EliteMobs sends
     * its own specific feedback as well.
     */
    public void fireAbility(Player player, BridgeSlot slot) {
        // The two-argument door is the menu/form path: its
        // casts are MENU-style for the guide-text leg.
        fireAbility(player, slot, GuideStyle.MENU);
    }

    /**
     * The fire path with its input style named (v39): the
     * gesture listener stamps CHORD/HOLD/SIGIL by the leg
     * that fired, the swap stamps SWAP, and the two-argument
     * door above stamps MENU. The stamp lands after the
     * arbiter accepts and before the gateway call, so the
     * guide-text leg has the style in hand when EliteMobs
     * prints the tutorial lines inside the cast; a
     * successful cast also records the style as the
     * player's last-used input.
     */
    public void fireAbility(Player player, BridgeSlot slot, GuideStyle source) {
        if (slot == null || player == null) {
            return;
        }
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(ctx.plugin(),
                    () -> fireAbility(player, slot, source));
            return;
        }
        // One accepted fire per player per tick across every
        // leg (v35's FireArbiter): a single physical click
        // can be reported by two surfaces - an interact
        // event and a damage event, a swap click inside an
        // open chord window - and must cast once.
        if (!fireArbiter.accept(player.getUniqueId(), Bukkit.getCurrentTick())) {
            if (debugLogFires) {
                ctx.logger().info("Bridge fire " + player.getName() + " " + slot
                        + " -> DROPPED (arbiter: already fired this tick)");
            }
            return;
        }
        AcsGateway gw = gateway;
        if (gw == null || !gw.moduleReady()) {
            player.sendMessage("Class abilities are unavailable right now.");
            return;
        }
        GuideTextRuntime gt = guideText;
        if (gt != null) {
            gt.noteFire(player, source);
        }
        FireOutcome outcome = gw.fire(player, slot);
        if (debugLogFires) {
            ctx.logger().info("Bridge fire " + player.getName() + " " + slot
                    + " -> " + (outcome.successful() ? "SUCCESS" : "FAIL " + outcome.failure())
                    + (outcome.abilityId() != null ? " (" + outcome.abilityId() + ")" : ""));
        }
        if (outcome.successful()) {
            if (gt != null) {
                gt.noteCastSuccess(player, source);
            }
        } else {
            player.sendMessage(FailureMessages.line(outcome.failure()));
        }
    }
}
