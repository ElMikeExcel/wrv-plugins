package com.excelmc.irisbody;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/**
 * The body: state capture, vision ring buffer, actions, reflex layer,
 * controller lock and dead-man's switch.
 *
 * Threading: socket threads call dispatch(); every game-touching operation
 * is re-posted onto the client main thread via Minecraft.execute() and the
 * socket thread waits on a future. A ticker thread posts tickWork() onto
 * the client thread at ~20 Hz; tickWork applies held keys, runs the
 * active reflex, services the frame ring buffer and checks the
 * dead-man's switch.
 */
public class BodyCore {
    // ---- controller lock ----
    private String lockToken = null;
    private String lockController = null;
    private int generation = 0;
    private volatile long lastHeartbeatMs = 0;

    // ---- held movement keys ----
    private boolean kFwd, kBack, kLeft, kRight, kJump, kSneak, kSprint, kAttack, kUse;
    private long keysExpireAtMs = 0; // 0 = held until changed

    // ---- reflex ----
    private static final class Reflex {
        long id; double tx, tz; double radius; long deadlineMs; boolean sprint;
        String status = "running"; String detail = "";
        double lastDist = Double.MAX_VALUE; long lastProgressMs = 0; double startX, startZ;
    }
    private Reflex reflex = null;
    private long reflexSeq = 0;
    private final Map<Long, Reflex> reflexHistory = new LinkedHashMap<>();

    // ---- combat tracker (aim.js port, Dec 8, 2026) ----
    // Tick-level reflex tracker: re-resolves the target every tick, samples
    // its position into an EMA velocity tracker, aims at the velocity-led
    // point (lead = latency 50 ms + half a tick), and swings ONLY when the
    // bounding-box distance is within reach AND the aim error is inside the
    // gate AND the swing cooldown has elapsed — exactly the aim.js gates.
    private static final class Combat {
        long id; String match = ""; double reach = 3.0; long cooldownMs = 600;
        long deadlineMs; int maxSwings = 0; double accuracyPct = 100.0;
        String status = "running"; String detail = "";
        UUID targetUuid = null; String targetType = ""; String targetName = "";
        // velocity tracker (aim.js Tracker: EMA alpha 0.5, teleport reset)
        double lastX, lastY, lastZ; long lastSampleMs = -1;
        double velX, velY, velZ;
        long lastSwingMs = Long.MIN_VALUE / 2; long lostSinceMs = -1;
        long ticks = 0; int swings = 0;
        long gatedRange = 0, gatedAim = 0, gatedCooldown = 0, gatedAccuracy = 0;
        double startHp = -1, lastHp = -1, minHp = -1, lastBboxDist = -1, lastAimError = -1;
    }
    private Combat combat = null;
    private long combatSeq = 0;
    private final Map<Long, Combat> combatHistory = new LinkedHashMap<>();
    private final java.util.Random combatRng = new java.util.Random();

    // ---- G8 timed sequences (MV3/NPC2 sneak taps, CB3 crit, Dec 11, 2026) ----
    // Tick-level sequences run in tickWork like reflex/combat, because tap
    // timing (<300 ms pairs) and the crit falling-window cannot be timed
    // reliably across MCP/controller turns. sneak_taps drives the real
    // keyShift KeyMapping on/off with recorded on/off timestamps per tap;
    // crit_attack jumps, waits until the player is airborne and FALLING
    // (vy < 0, the vanilla crit condition window), re-aims every tick and
    // swings through gameMode.attack exactly like attack_entity; its
    // sprint mode instead holds sprint+forward and swings while sprinting
    // (sprint-knockback). Crit/sprint sequence swings do NOT require Combat
    // Mode (ungated Dec 11, 2026, FO-DROP-1797017200000 — same treatment as
    // sneak_taps): crit_attack is a single tick-timed proof swing, not
    // sustained combat; the mirror's ExcelTestMode is v5 with no combat
    // subcommand, so the gate made CB3 unprovable there. attack_entity and
    // combat_start remain Combat-Mode gated. The crit swing additionally
    // waits for the vanilla crit window proper: falling (vy<0) AND
    // fallDistance>=0.15 AND attack charge>=0.9 — swinging on the first
    // vy<0 tick lands with fallDistance~0 / low charge and the server
    // records crit=false (the CB3 0/3 detail_rule failure).
    private static final class Seq {
        long id; String kind = ""; String status = "running"; String detail = "";
        long startedMs; long deadlineMs;
        // sneak_taps
        int tapsTotal = 1, tapsDone = 0; long tapMs = 120, gapMs = 150, holdAfterMs = 0;
        int phase = 0; long phaseUntilMs = 0; long curTapOnMs = -1;
        final List<Object> tapEvents = new ArrayList<>();
        // crit_attack
        String match = ""; double maxDist = 8.0; boolean sprintMode = false;
        // CB3 gates (FO-DROP-1797017232977): the vanilla crit window proper —
        // charge >= minCharge AND (crit) falling with fallDistance >= minFall.
        double minFall = 0.15, minCharge = 0.9, swingDist = 3.4;
        boolean leftGround = false, jumped = false;
        // jump-pulse fix (FO-DROP-1797028447241, Dec 11, 2026): tickWork is
        // posted every 50 ms via mc.execute and drains in bursts on the
        // low-FPS body client, so a one-tick kJump pulse is lost before the
        // game ever samples it (proven FO-DROP-1797024807030-CB3PROOF:
        // crit_attack never left the ground in 5 s of fast sampling; a held
        // jump works). The jump is therefore a timed HOLD phase, sneak-tap
        // style: kJump stays down until leftGround is observed or
        // jumpHoldUntilMs (>=150 ms after the jump starts) elapses.
        long jumpHoldUntilMs = 0;
        // cb3_sequence: leg 0 = sprint-knockback, leg 1 = recover/approach, leg 2 = crit
        int leg = 0;
        final List<Object> swings = new ArrayList<>();
        double vyAtSwing = 0, fallDistAtSwing = 0, chargeAtSwing = -1, bboxAtSwing = -1;
        boolean fallingAtSwing = false, sprintingAtSwing = false, onGroundAtSwing = true;
        String targetType = ""; String targetName = ""; double hpBefore = -1;
        long swingAtMs = -1;
    }
    private Seq seq = null;
    private long seqSeq = 0;
    private final Map<Long, Seq> seqHistory = new LinkedHashMap<>();

    // ---- G8 canonical Sequence tool (kit body/INTEGRATION.md, Dec 11, 2026) ----
    // Generic timed step list (Sequence.java) run at START_CLIENT_TICK, before
    // the game reads keys. Coexists with the bespoke Seq kinds above; its ids
    // start at 900001 so sequence_status can tell the two apart.
    private Sequence gseq = null;
    private int nextSequenceId = 900001;
    private final Sequence.Body seqBody = new SeqBody();

    // ---- Combat Mode arming (ExcelTestMode v6, Dec 8, 2026 design) ----
    // Combat Mode is a Test Mode feature: the body NEVER arms itself.
    // ExcelTestMode sends the player a plain chat marker when an operator
    // arms/disarms combat on the server; the ticker scans the chat tail
    // for the newest marker and mirrors it here. combat_start and
    // attack_entity refuse unless armed, and the dial they honor is the
    // ARMED accuracy from the marker, not a caller-supplied value.
    // Leaving the world disarms (session-scoped, like the server state).
    private volatile boolean combatArmed = false;
    private volatile double combatArmedAccuracy = 100.0;
    private String lastCombatMarker = "";
    private long lastChatScanMs = 0;

    // ---- G5 event stream (LF2/VIS7 events, VIS6 sounds, Dec 11, 2026) ----
    // Bounded ring of body-observed events, sampled in tickWork (health,
    // death, screen, effects) plus a SoundEventListener for played sounds.
    // Each event carries the frame-ring age at event time so a caller can
    // fetch the near-event frame with get_frame(age_ms=frame_age_ms).
    private static final class BodyEvent {
        long seq; long atMs; String type; Map<String, Object> detail;
    }
    private static final int EVENT_RING = 120;
    private final java.util.ArrayDeque<BodyEvent> events = new java.util.ArrayDeque<>();
    private long eventSeq = 0;
    private float evPrevHealth = -1; private boolean evPrevDead = false;
    private String evPrevScreen = ""; private java.util.Set<String> evPrevEffects = new java.util.HashSet<>();
    private boolean evWasInWorld = false; private boolean soundListenerRegistered = false;

    private void recordEvent(String type, Map<String, Object> detail) {
        BodyEvent e = new BodyEvent();
        synchronized (events) {
            e.seq = ++eventSeq; e.atMs = System.currentTimeMillis(); e.type = type;
            Map<String, Object> d = new LinkedHashMap<>(detail);
            d.put("frame_age_ms", lastCaptureAtMs > 0 ? e.atMs - lastCaptureAtMs : -1);
            e.detail = d;
            events.addLast(e);
            while (events.size() > EVENT_RING) events.removeFirst();
        }
    }

    private List<Object> eventsJson(long sinceSeq, int limit, boolean clear) {
        List<Object> out = new ArrayList<>();
        synchronized (events) {
            for (BodyEvent e : events) {
                if (e.seq <= sinceSeq) continue;
                out.add(Json.map("seq", e.seq, "at_ms", e.atMs, "type", e.type, "detail", e.detail));
            }
            if (clear) events.clear();
        }
        if (limit > 0 && out.size() > limit) out = out.subList(out.size() - limit, out.size());
        return out;
    }

    // G5 sampling (completed Dec 11, 2026 by the G8 lane — the G5 attempt
    // left the dispatch + tick call wired but these two methods unwritten,
    // which blocked every jar build): health damage/heal deltas, death and
    // respawn transitions, screen changes, and effect-set diffs.
    private void sampleEvents(Minecraft mc, LocalPlayer p) {
        if (p == null) {
            if (evWasInWorld) { evWasInWorld = false; evPrevDead = false; evPrevHealth = -1; evPrevEffects.clear(); }
            return;
        }
        evWasInWorld = true;
        // VIS6 sound events (G5, Dec 11, 2026): register the sound listener
        // once; every played sound lands in the event ring as type "sound".
        if (!soundListenerRegistered) {
            try {
                mc.getSoundManager().addListener((inst, ev, range) -> {
                    try {
                        if (inst.getVolume() <= 0f) return;
                        recordEvent("sound", Json.map(
                                "id", String.valueOf(inst.getIdentifier()),
                                "source", String.valueOf(inst.getSource()),
                                "volume", inst.getVolume(), "pitch", inst.getPitch(),
                                "x", inst.getX(), "y", inst.getY(), "z", inst.getZ(),
                                "looping", inst.isLooping()));
                    } catch (Exception ignored) {}
                });
                soundListenerRegistered = true;
            } catch (Exception ignored) {}
        }
        float hp = p.getHealth();
        if (evPrevHealth >= 0) {
            if (hp < evPrevHealth - 0.01f) recordEvent("damage", Json.map("health_before", evPrevHealth, "health_after", hp, "amount", evPrevHealth - hp));
            else if (hp > evPrevHealth + 0.01f) recordEvent("heal", Json.map("health_before", evPrevHealth, "health_after", hp, "amount", hp - evPrevHealth));
        }
        evPrevHealth = hp;
        boolean dead = p.isDeadOrDying();
        if (dead && !evPrevDead) recordEvent("death", Json.map("health", hp));
        if (!dead && evPrevDead) recordEvent("respawn", Json.map("health", hp));
        evPrevDead = dead;
        String screen = "";
        try { if (mc.gui.screen() != null) screen = mc.gui.screen().getTitle() != null ? mc.gui.screen().getTitle().getString() : mc.gui.screen().getClass().getSimpleName(); } catch (Exception ignored) {}
        if (!screen.equals(evPrevScreen)) {
            recordEvent("screen", Json.map("from", evPrevScreen, "to", screen));
            evPrevScreen = screen;
        }
        java.util.Set<String> eff = new java.util.HashSet<>();
        try {
            for (var inst : p.getActiveEffects()) {
                String id = "?";
                try { id = String.valueOf(net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getKey(inst.getEffect().value())); } catch (Exception ignored) {}
                eff.add(id + ":" + inst.getAmplifier());
            }
        } catch (Exception ignored) {}
        if (!eff.equals(evPrevEffects)) {
            java.util.Set<String> added = new java.util.HashSet<>(eff); added.removeAll(evPrevEffects);
            java.util.Set<String> removed = new java.util.HashSet<>(evPrevEffects); removed.removeAll(eff);
            recordEvent("effects", Json.map("added", new ArrayList<>(added), "removed", new ArrayList<>(removed), "active", new ArrayList<>(eff)));
            evPrevEffects = eff;
        }
    }

    private Map<String, Object> respawnBody() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return Json.map("respawned", false, "reason", "not in world");
        boolean deadScreen = mc.gui.screen() instanceof net.minecraft.client.gui.screens.DeathScreen;
        if (!p.isDeadOrDying() && !deadScreen) return Json.map("respawned", false, "reason", "player is alive", "health", p.getHealth());
        p.respawn();
        recordEvent("respawn_requested", Json.map("was_dead_screen", deadScreen));
        return Json.map("respawned", true, "was_dead_screen", deadScreen);
    }

    // ---- vision ring buffer (raw ABGR pixels) ----
    private static final class Frame {
        int[] pixels; int w, h; long capturedAtMs;
    }
    private static final int RING = 30;
    private final Frame[] ring = new Frame[RING];
    private int ringHead = 0;
    private long tickCount = 0;
    private volatile boolean captureInFlight = false;
    private volatile long lastCaptureAtMs = 0;

    // ================= dispatch =================

    public Map<String, Object> dispatch(Map<String, Object> req) {
        String method = Json.str(req, "method", "");
        Map<String, Object> params = Json.obj(req, "params");
        try {
            switch (method) {
                case "ping": return ok(Json.map("pong", true, "generation", generation, "locked", lockToken != null));
                case "status": return ok(onMain(() -> statusSnapshot()));
                case "take_control": return ok(takeControl(Json.str(params, "controller", "unknown")));
                case "release_control": {
                    requireLock(params);
                    releaseLock();
                    return ok(Json.map("released", true));
                }
                case "heartbeat": {
                    requireLock(params);
                    lastHeartbeatMs = System.currentTimeMillis();
                    return ok(Json.map("heartbeat", true, "generation", generation));
                }
                default: break;
            }
            // everything below needs the lock
            requireLock(params);
            lastHeartbeatMs = System.currentTimeMillis();
            // busy guard (kit INTEGRATION.md §2): while a canonical Sequence
            // runs, driving tools refuse unless preempt is set
            {
                java.util.Set<String> drives = java.util.Set.of("set_keys", "look", "look_at", "attack", "attack_entity",
                        "use", "select_hotbar", "equip", "reflex_start", "combat_start", "run_sequence");
                if (drives.contains(method)) {
                    boolean busy = onMain(() -> gseq != null && gseq.running());
                    if (busy) {
                        if (!Json.bool(params, "preempt", false)) return err("sequence_running");
                        onMain(() -> { if (gseq != null) gseq.cancel(seqBody, "preempted by " + method); return null; });
                    }
                }
            }
            switch (method) {
                case "get_state": return ok(onMain(() -> buildState(params)));
                case "get_frame": return ok(getFrame(params));
                case "close_screen": return ok(onMain(() -> {
                    Minecraft mc = Minecraft.getInstance();
                    boolean was = mc.gui.screen() != null;
                    if (mc.player != null && mc.player.containerMenu != mc.player.inventoryMenu) {
                        // proper close: tells the server, resets containerMenu to the inventory menu
                        mc.player.closeContainer();
                        was = true;
                    } else if (was) {
                        mc.gui.setScreen(null);
                    }
                    return Json.map("closed", was);
                }));
                case "click_slot": return ok(onMain(() -> clickSlot(params)));
                case "press_button": return ok(onMain(() -> {
                    Minecraft mc = Minecraft.getInstance();
                    Screen scr = mc.gui.screen();
                    if (scr == null) return Json.map("pressed", false, "reason", "no screen open");
                    String match = Json.str(params, "match", "").toLowerCase();
                    java.util.List<String> labels = new java.util.ArrayList<>();
                    net.minecraft.client.gui.components.AbstractButton fallback = null;
                    for (var child : scr.children()) {
                        if (child instanceof net.minecraft.client.gui.components.AbstractButton btn) {
                            String label = btn.getMessage().getString();
                            labels.add(label);
                            if (fallback == null && label.toLowerCase().contains(match)) fallback = btn;
                        }
                    }
                    if (fallback == null) return Json.map("pressed", false, "labels", labels);
                    final net.minecraft.client.gui.components.AbstractButton target = fallback;
                    target.onPress(new net.minecraft.client.input.InputWithModifiers() {
                        public int input() { return 0; }
                        public int modifiers() { return 0; }
                    });
                    return Json.map("pressed", true, "label", target.getMessage().getString(), "labels", labels);
                }));
                case "set_keys": return ok(onMain(() -> setKeys(params)));
                case "stop": return ok(onMain(() -> { stopAll("stop"); return Json.map("stopped", true); }));
                case "look": return ok(onMain(() -> look(params)));
                case "look_at": return ok(onMain(() -> lookAt(params)));
                case "attack": return ok(onMain(() -> clickAction(params, true)));
                case "attack_entity": return ok(onMain(() -> attackEntity(params)));
                case "use": return ok(onMain(() -> clickAction(params, false)));
                case "enter_vehicle": return ok(onMain(() -> enterVehicle(params)));
                case "exit_vehicle": return ok(onMain(() -> exitVehicle()));
                case "glide_start": return ok(onMain(() -> glideStart(params)));
                case "glide_stop": return ok(onMain(() -> glideStop()));
                case "rocket_boost": return ok(onMain(() -> rocketBoost(params)));
                case "select_hotbar": return ok(onMain(() -> selectHotbar(params)));
                case "equip": return ok(onMain(() -> equip(params)));
                case "swap_slots": return ok(onMain(() -> swapSlots(params)));
                case "drop_item": return ok(onMain(() -> dropItem(params)));
                case "swap_hands": return ok(onMain(() -> swapHands(params)));
                case "pick_block": return ok(onMain(() -> pickBlock(params)));
                case "place_block": return ok(onMain(() -> placeBlock(params)));
                case "respawn": return ok(onMain(() -> respawnBody()));
                case "get_events": return ok(onMain(() -> Json.map(
                        "events", eventsJson((long) Json.num(params, "since_seq", 0),
                                (int) Json.num(params, "limit", 50), Json.bool(params, "clear", false)),
                        "latest_seq", eventSeq)));
                case "send_command": return ok(onMain(() -> sendText(params, true)));
                case "send_chat": return ok(onMain(() -> sendText(params, false)));
                case "disconnect": return ok(onMain(() -> {
                    stopAll("disconnect");
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.player != null) mc.disconnectFromWorld(Component.literal("Iris body session ended"));
                    return Json.map("disconnected", true);
                }));
                case "reflex_start": return ok(onMain(() -> reflexStart(params)));
                case "reflex_status": {
                    long id = (long) Json.num(params, "id", -1);
                    Reflex r = reflexHistory.get(id);
                    if (r == null) return err("unknown reflex id " + id);
                    return ok(reflexJson(r));
                }
                case "reflex_cancel": return ok(onMain(() -> {
                    if (reflex != null && reflex.status.equals("running")) {
                        reflex.status = "cancelled"; reflex.detail = "cancelled by controller";
                        reflex = null; clearMoveKeys();
                    }
                    return Json.map("cancelled", true);
                }));
                case "combat_start": return ok(onMain(() -> combatStart(params)));
                case "combat_status": {
                    long id = (long) Json.num(params, "id", -1);
                    Combat c = combatHistory.get(id);
                    if (c == null) return err("unknown combat id " + id);
                    return ok(combatJson(c));
                }
                case "combat_cancel": return ok(onMain(() -> {
                    if (combat != null && combat.status.equals("running")) {
                        combat.status = "cancelled"; combat.detail = "cancelled by controller";
                        combat = null; clearMoveKeys();
                    }
                    return Json.map("cancelled", true);
                }));
                case "run_sequence": return ok(onMain(() -> startSequence(params)));
                case "sequence_start": return ok(onMain(() -> sequenceStart(params)));
                case "sequence_status": {
                    long id = (long) Json.num(params, "id", -1);
                    if (id >= 900000) {
                        if (gseq == null || gseq.id != (int) id) return err("unknown sequence id " + id);
                        return ok(onMain(() -> gseq.report()));
                    }
                    Seq q = seqHistory.get(id);
                    if (q == null) return err("unknown sequence id " + id);
                    return ok(seqJson(q));
                }
                case "sequence_cancel": return ok(onMain(() -> {
                    if (gseq != null && gseq.running()) {
                        gseq.cancel(seqBody, "cancelled by controller");
                        return gseq.report();
                    }
                    if (seq != null && seq.status.equals("running")) {
                        seq.status = "cancelled"; seq.detail = "cancelled by controller";
                        seq = null; clearMoveKeys();
                    }
                    return Json.map("cancelled", true);
                }));
                default: return err("unknown method: " + method);
            }
        } catch (LockException e) {
            return err("not_controller: " + e.getMessage());
        } catch (Exception e) {
            IrisBodyMod.LOGGER.warn("[IrisBody] dispatch {} failed", method, e);
            return err(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private static Map<String, Object> ok(Object result) { return Json.map("ok", true, "result", result); }
    private static Map<String, Object> err(String msg) { return Json.map("ok", false, "error", msg); }

    private static final class LockException extends Exception { LockException(String m) { super(m); } }

    private void requireLock(Map<String, Object> params) throws LockException {
        String token = Json.str(params, "token", null);
        long gen = (long) Json.num(params, "gen", -1);
        if (lockToken == null) throw new LockException("no controller holds the lock; call take_control");
        if (!lockToken.equals(token) || gen != generation)
            throw new LockException("stale token or generation (current gen " + generation + ")");
    }

    private Map<String, Object> takeControl(String controller) {
        generation++;
        lockToken = UUID.randomUUID().toString();
        lockController = controller;
        lastHeartbeatMs = System.currentTimeMillis();
        // a new controller never inherits motion from the old one
        try { onMain(() -> { stopAll("takeover"); return null; }); } catch (Exception ignored) {}
        IrisBodyMod.LOGGER.info("[IrisBody] control taken by {} (generation {})", controller, generation);
        return Json.map("token", lockToken, "generation", generation, "controller", controller);
    }

    private void releaseLock() {
        try { onMain(() -> { stopAll("release"); return null; }); } catch (Exception ignored) {}
        lockToken = null;
        lockController = null;
    }

    // ================= main-thread plumbing =================

    private interface MainCall<T> { T run() throws Exception; }

    private <T> T onMain(MainCall<T> call) throws Exception {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) throw new IllegalStateException("client not started");
        if (mc.isSameThread()) return call.run();
        CompletableFuture<T> fut = new CompletableFuture<>();
        mc.execute(() -> {
            try { fut.complete(call.run()); }
            catch (Exception e) { fut.completeExceptionally(e); }
        });
        return fut.get(20, TimeUnit.SECONDS);
    }

    public void startTicker() {
        Thread t = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(50);
                    Minecraft mc = Minecraft.getInstance();
                    if (mc != null) mc.execute(this::tickWorkGuarded);
                } catch (InterruptedException e) {
                    return;
                } catch (Exception ignored) {}
            }
        }, "irisbody-ticker");
        t.setDaemon(true);
        t.start();
    }

    private void tickWorkGuarded() {
        try { tickWork(); } catch (Exception e) { IrisBodyMod.LOGGER.debug("[IrisBody] tick work failed", e); }
    }

    /** Runs on the client main thread at ~20 Hz. */
    private void tickWork() {
        tickCount++;
        Minecraft mc = Minecraft.getInstance();

        // Auto-proceed through the server resource-pack prompt. This client is
        // the body's dedicated client and only ever joins the home server, whose
        // pack is our own; a body that cannot answer a join prompt cannot join.
        try {
            Screen scr = mc.gui.screen();
            if (scr != null && scr.getClass().getSimpleName().equals("PackConfirmScreen")) {
                for (var child : scr.children()) {
                    if (child instanceof net.minecraft.client.gui.components.AbstractButton btn) {
                        String label = btn.getMessage().getString();
                        if (!label.contains("Leave") && !label.contains("Disconnect") && !label.contains("Cancel")) {
                            btn.onPress(new net.minecraft.client.input.InputWithModifiers() {
                                public int input() { return 0; }
                                public int modifiers() { return 0; }
                            });
                            IrisBodyMod.LOGGER.info("[IrisBody] auto-proceeded through server pack prompt ({})", label);
                            break;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}

        LocalPlayer player = mc.player;
        try { sampleEvents(mc, player); } catch (Throwable ignored) {}
        if (player == null && combatArmed) {
            combatArmed = false;
            lastCombatMarker = "";
            IrisBodyMod.LOGGER.info("[IrisBody] Combat Mode disarmed (left world — session scoped)");
        }
        if (player != null && System.currentTimeMillis() - lastChatScanMs > 500) {
            lastChatScanMs = System.currentTimeMillis();
            scanChatForCombatMarker();
        }

        // dead-man's switch: 1 s without a heartbeat while anything moves
        boolean moving = kFwd || kBack || kLeft || kRight || kJump || kSneak || kAttack || kUse
                || (reflex != null && reflex.status.equals("running"))
                || (combat != null && combat.status.equals("running"))
                || (seq != null && seq.status.equals("running"))
                || (gseq != null && gseq.running());
        if (moving && lockToken != null && System.currentTimeMillis() - lastHeartbeatMs > 1000) {
            IrisBodyMod.LOGGER.warn("[IrisBody] dead-man's switch fired — stopping all motion");
            if (reflex != null && reflex.status.equals("running")) {
                reflex.status = "failed"; reflex.detail = "dead-man's switch: controller heartbeat lost";
            }
            reflex = null;
            if (combat != null && combat.status.equals("running")) {
                combat.status = "failed"; combat.detail = "dead-man's switch: controller heartbeat lost";
            }
            combat = null;
            if (seq != null && seq.status.equals("running")) {
                seq.status = "failed"; seq.detail = "dead-man's switch: controller heartbeat lost";
            }
            seq = null;
            if (gseq != null && gseq.running()) gseq.cancel(seqBody, "dead-man's switch: controller heartbeat lost");
            stopAll("deadman");
        }

        if (player == null || mc.level == null) {
            releaseKeys(mc);
            return;
        }

        // timed key holds expire
        if (keysExpireAtMs > 0 && System.currentTimeMillis() > keysExpireAtMs) {
            kFwd = kBack = kLeft = kRight = kJump = kSneak = kSprint = false;
            keysExpireAtMs = 0;
        }

        if (reflex != null && reflex.status.equals("running")) runReflex(mc, player);

        if (combat != null && combat.status.equals("running")) runCombat(mc, player);

        if (seq != null && seq.status.equals("running")) runSeq(mc, player);

        applyKeys(mc);
        maybeCaptureFrame(mc);
    }

    private void applyKeys(Minecraft mc) {
        boolean screenOpen = mc.gui.screen() != null;
        mc.options.keyUp.setDown(!screenOpen && kFwd);
        mc.options.keyDown.setDown(!screenOpen && kBack);
        mc.options.keyLeft.setDown(!screenOpen && kLeft);
        mc.options.keyRight.setDown(!screenOpen && kRight);
        mc.options.keyJump.setDown(!screenOpen && kJump);
        mc.options.keyShift.setDown(!screenOpen && kSneak);
        mc.options.keySprint.setDown(!screenOpen && kSprint);
        mc.options.keyAttack.setDown(!screenOpen && kAttack);
        mc.options.keyUse.setDown(!screenOpen && kUse);
    }

    private void releaseKeys(Minecraft mc) {
        try {
            mc.options.keyUp.setDown(false);
            mc.options.keyDown.setDown(false);
            mc.options.keyLeft.setDown(false);
            mc.options.keyRight.setDown(false);
            mc.options.keyJump.setDown(false);
            mc.options.keyShift.setDown(false);
            mc.options.keySprint.setDown(false);
            mc.options.keyAttack.setDown(false);
            mc.options.keyUse.setDown(false);
        } catch (Exception ignored) {}
    }

    private void clearMoveKeys() {
        kFwd = kBack = kLeft = kRight = kJump = kSneak = kSprint = false;
        keysExpireAtMs = 0;
    }

    private void stopAll(String why) {
        if (gseq != null) gseq.cancel(seqBody, "stopped: " + why);
        clearMoveKeys();
        kAttack = kUse = false;
        if (seq != null && seq.status.equals("running")) {
            seq.status = "cancelled"; seq.detail = "stopped: " + why;
            seq = null;
        }
        if (combat != null && combat.status.equals("running")) {
            combat.status = "cancelled"; combat.detail = "stopped: " + why;
            combat = null;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.isSameThread()) releaseKeys(mc);
    }

    // ================= reflex layer =================

    private Map<String, Object> reflexStart(Map<String, Object> params) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) throw new IllegalStateException("not in world");
        Reflex r = new Reflex();
        r.id = ++reflexSeq;
        r.tx = Json.num(params, "x", mc.player.getX());
        r.tz = Json.num(params, "z", mc.player.getZ());
        r.radius = Json.num(params, "radius", 0.6);
        long timeout = (long) Json.num(params, "timeout_ms", 20000);
        r.deadlineMs = System.currentTimeMillis() + Math.max(500, timeout);
        r.sprint = Json.bool(params, "sprint", false);
        r.startX = mc.player.getX();
        r.startZ = mc.player.getZ();
        r.lastProgressMs = System.currentTimeMillis();
        reflex = r;
        reflexHistory.put(r.id, r);
        if (reflexHistory.size() > 32) reflexHistory.remove(reflexHistory.keySet().iterator().next());
        return reflexJson(r);
    }

    private Map<String, Object> reflexJson(Reflex r) {
        Minecraft mc = Minecraft.getInstance();
        double dist = -1;
        if (mc.player != null) {
            double dx = r.tx - mc.player.getX(), dz = r.tz - mc.player.getZ();
            dist = Math.sqrt(dx * dx + dz * dz);
        }
        return Json.map("id", r.id, "status", r.status, "detail", r.detail,
                "target", Json.map("x", r.tx, "z", r.tz), "radius", r.radius, "distance", dist);
    }

    private void runReflex(Minecraft mc, LocalPlayer player) {
        Reflex r = reflex;
        long now = System.currentTimeMillis();
        double dx = r.tx - player.getX(), dz = r.tz - player.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist <= r.radius) {
            r.status = "done"; r.detail = "reached target within radius " + r.radius;
            reflex = null; clearMoveKeys();
            return;
        }
        if (now > r.deadlineMs) {
            r.status = "failed"; r.detail = "timeout at distance " + String.format("%.2f", dist);
            reflex = null; clearMoveKeys();
            return;
        }
        if (dist < r.lastDist - 0.05) { r.lastDist = dist; r.lastProgressMs = now; }
        // face the target, turn rate capped for a natural look
        double targetYaw = Math.toDegrees(Math.atan2(-dx, dz));
        float yaw = player.getYRot();
        double delta = wrapDegrees(targetYaw - yaw);
        double step = Math.max(-30, Math.min(30, delta));
        player.setYRot((float) (yaw + step));
        player.setXRot(0f);
        kFwd = true; kBack = false; kLeft = false; kRight = false;
        kSprint = r.sprint;
        // hop when running into something, or when stuck with no progress
        kJump = (player.horizontalCollision && player.onGround()) || (now - r.lastProgressMs > 1200 && player.onGround());
    }

    private static double wrapDegrees(double d) {
        d = d % 360.0;
        if (d >= 180.0) d -= 360.0;
        if (d < -180.0) d += 360.0;
        return d;
    }

    /**
     * Mirror ExcelTestMode's combat state from its chat markers. The
     * newest ARMED/DISARMED line in the chat tail wins; an ARMED line
     * also carries the accuracy dial the body must honor.
     */
    private void scanChatForCombatMarker() {
        try {
            String newest = null;
            // chatTail is NEWEST-FIRST (the HUD chat component's allMessages
            // list is reverse-chronological — verified live Dec 9, 2026 in
            // the v6 pairing proof: index 0 carried the newest marker).
            // So the FIRST marker encountered is the newest one; taking the
            // last match (the old code) resurrects the OLDEST marker in the
            // window and the accuracy dial never updates after first arm.
            for (Object lineObj : chatTail(100)) {
                String line = String.valueOf(lineObj);
                if (line.contains("COMBATMODE ARMED") || line.contains("COMBATMODE DISARMED")) { newest = line; break; }
            }
            if (newest == null || newest.equals(lastCombatMarker)) return;
            lastCombatMarker = newest;
            if (newest.contains("COMBATMODE DISARMED")) {
                if (combatArmed) IrisBodyMod.LOGGER.info("[IrisBody] Combat Mode DISARMED by server marker");
                combatArmed = false;
                if (combat != null && combat.status.equals("running")) {
                    combat.status = "cancelled"; combat.detail = "combat mode disarmed by server";
                    combat = null;
                }
            } else {
                double acc = 100.0;
                int i = newest.indexOf("accuracy=");
                if (i >= 0) {
                    String num = newest.substring(i + 9).trim().split(" ")[0];
                    try { acc = Math.max(0, Math.min(100, Double.parseDouble(num))); } catch (Exception ignored) {}
                }
                combatArmed = true;
                combatArmedAccuracy = acc;
                IrisBodyMod.LOGGER.info("[IrisBody] Combat Mode ARMED by server marker, accuracy={}%", acc);
            }
        } catch (Exception ignored) {}
    }

    private void requireCombatArmed() {
        if (!combatArmed) throw new IllegalStateException(
                "combat_mode_not_armed: Combat Mode is a Test Mode feature and is not armed for this session. "
                + "An operator must run /testmode <player> combat on (player must be Test Mode listed) on the server; "
                + "the body reads its orders from the server's Test Mode state and never arms itself.");
    }

    // ================= actions =================

    private Map<String, Object> setKeys(Map<String, Object> params) {
        if (params.containsKey("forward")) kFwd = Json.bool(params, "forward", kFwd);
        if (params.containsKey("back")) kBack = Json.bool(params, "back", kBack);
        if (params.containsKey("left")) kLeft = Json.bool(params, "left", kLeft);
        if (params.containsKey("right")) kRight = Json.bool(params, "right", kRight);
        if (params.containsKey("jump")) kJump = Json.bool(params, "jump", kJump);
        if (params.containsKey("sneak")) kSneak = Json.bool(params, "sneak", kSneak);
        if (params.containsKey("sprint")) kSprint = Json.bool(params, "sprint", kSprint);
        if (params.containsKey("attack")) kAttack = Json.bool(params, "attack", kAttack);
        if (params.containsKey("use")) kUse = Json.bool(params, "use", kUse);
        long dur = (long) Json.num(params, "duration_ms", 0);
        keysExpireAtMs = dur > 0 ? System.currentTimeMillis() + dur : 0;
        return Json.map("keys_set", true);
    }

    private Map<String, Object> look(Map<String, Object> params) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) throw new IllegalStateException("not in world");
        float yaw = (float) Json.num(params, "yaw", mc.player.getYRot());
        float pitch = (float) Json.num(params, "pitch", mc.player.getXRot());
        pitch = Math.max(-90f, Math.min(90f, pitch));
        mc.player.snapTo(mc.player.getX(), mc.player.getY(), mc.player.getZ(), yaw, pitch);
        return Json.map("yaw", mc.player.getYRot(), "pitch", mc.player.getXRot());
    }

    private Map<String, Object> lookAt(Map<String, Object> params) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) throw new IllegalStateException("not in world");
        LocalPlayer p = mc.player;
        Vec3 eye = p.getEyePosition();
        double tx = Json.num(params, "x", eye.x), ty = Json.num(params, "y", eye.y), tz = Json.num(params, "z", eye.z);
        double dx = tx - eye.x, dy = ty - eye.y, dz = tz - eye.z;
        double hdist = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) Math.toDegrees(-Math.atan2(dy, hdist));
        pitch = Math.max(-90f, Math.min(90f, pitch));
        p.snapTo(p.getX(), p.getY(), p.getZ(), yaw, pitch);
        return Json.map("yaw", p.getYRot(), "pitch", p.getXRot(),
                "target", Json.map("x", tx, "y", ty, "z", tz));
    }

    private Map<String, Object> clickAction(Map<String, Object> params, boolean attack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null) throw new IllegalStateException("not in world");
        String mode = Json.str(params, "mode", "once");
        LocalPlayer p = mc.player;
        if (mode.equals("hold")) {
            if (attack) kAttack = true; else kUse = true;
            return Json.map("held", attack ? "attack" : "use");
        }
        if (mode.equals("release")) {
            if (attack) kAttack = false; else kUse = false;
            return Json.map("released", attack ? "attack" : "use");
        }
        // one click, aimed at the current crosshair target
        HitResult hit = mc.hitResult;
        String acted = "miss";
        if (attack) {
            if (hit instanceof EntityHitResult ehr) {
                mc.gameMode.attack(p, ehr.getEntity());
                acted = "entity:" + BuiltInRegistries.ENTITY_TYPE.getKey(ehr.getEntity().getType());
            } else if (hit instanceof BlockHitResult bhr) {
                mc.gameMode.startDestroyBlock(bhr.getBlockPos(), bhr.getDirection());
                mc.gameMode.stopDestroyBlock();
                acted = "block";
            }
            p.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        } else {
            if (hit instanceof BlockHitResult bhr) {
                mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, bhr);
                acted = "block";
            } else if (hit instanceof EntityHitResult ehr) {
                mc.gameMode.interact(p, ehr.getEntity(), ehr, InteractionHand.MAIN_HAND);
                acted = "entity";
            } else {
                mc.gameMode.useItem(p, InteractionHand.MAIN_HAND);
                acted = "item";
            }
            p.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        }
        return Json.map("acted", acted);
    }

    // ================= G8 canonical Sequence tool (kit INTEGRATION.md) =================

    /** Tick entry, called by the START_CLIENT_TICK hook in IrisBodyMod. */
    public void onClientTickStart(Minecraft mc) {
        if (gseq != null && gseq.running()) gseq.tick(seqBody);
    }

    private Map<String, Object> startSequence(Map<String, Object> params) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) throw new IllegalStateException("not in world");
        if ((reflex != null && reflex.status.equals("running"))
                || (combat != null && combat.status.equals("running"))
                || (seq != null && seq.status.equals("running")))
            throw new IllegalStateException("reflex, combat or a bespoke sequence is running; cancel it first");
        Sequence s = Sequence.parse(nextSequenceId++, params);   // throws with the reason
        clearMoveKeys();               // also sets keysExpireAtMs = 0
        kAttack = kUse = false;
        applyKeys(mc);
        gseq = s;
        return s.report();             // status "running"
    }

    private final class SeqBody implements Sequence.Body {
        public boolean inWorld() { Minecraft mc = Minecraft.getInstance(); return mc.player != null && mc.level != null; }
        public boolean screenOpen() { return Minecraft.getInstance().gui.screen() != null; }
        public void setKey(String k, boolean d) {
            switch (k) {
                case "forward": kFwd = d; break;  case "back": kBack = d; break;
                case "left": kLeft = d; break;    case "right": kRight = d; break;
                case "jump": kJump = d; break;    case "sneak": kSneak = d; break;
                case "sprint": kSprint = d; break; case "attack": kAttack = d; break;
                case "use": kUse = d; break;
            }
            applyKeys(Minecraft.getInstance());
        }
        public void releaseAllKeys() { clearMoveKeys(); kAttack = kUse = false; applyKeys(Minecraft.getInstance()); }
        public String attack() { return String.valueOf(clickAction(Json.map("mode", "once"), true)); }
        public String use() { return String.valueOf(clickAction(Json.map("mode", "once"), false)); }
        public void look(float yaw, float pitch) { BodyCore.this.look(Json.map("yaw", yaw, "pitch", pitch)); }
        public void lookAt(double x, double y, double z) { BodyCore.this.lookAt(Json.map("x", x, "y", y, "z", z)); }
        public void hotbar(int slot) { selectHotbar(Json.map("slot", slot)); }
        public boolean onGround() { return Minecraft.getInstance().player.onGround(); }
        public boolean falling() { LocalPlayer p = Minecraft.getInstance().player;
            return !p.onGround() && p.getDeltaMovement().y < 0 && p.fallDistance > 0; }
        public boolean sprinting() { return Minecraft.getInstance().player.isSprinting(); }
        public double charge() { return Minecraft.getInstance().player.getAttackStrengthScale(0.5f); }
        public long gameTime() { return Minecraft.getInstance().level.getGameTime(); }
    }

    // ================= G8 timed sequences (MV3/NPC2/CB3, Dec 11, 2026) =================

    private Map<String, Object> sequenceStart(Map<String, Object> params) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) throw new IllegalStateException("not in world");
        String kind = Json.str(params, "kind", "");
        Seq q = new Seq();
        q.id = ++seqSeq;
        q.kind = kind;
        q.startedMs = System.currentTimeMillis();
        if (kind.equals("sneak_taps")) {
            q.tapsTotal = Math.max(1, Math.min(10, (int) Json.num(params, "taps", 1)));
            // MV3 tap must stay under 300 ms; clamp into the provable band.
            q.tapMs = Math.max(40, Math.min(290, (long) Json.num(params, "tap_ms", 120)));
            q.gapMs = Math.max(40, Math.min(2000, (long) Json.num(params, "gap_ms", 150)));
            q.holdAfterMs = Math.max(0, Math.min(30000, (long) Json.num(params, "hold_after_ms", 0)));
            q.deadlineMs = q.startedMs + q.tapsTotal * (q.tapMs + q.gapMs) + q.holdAfterMs + 5000;
        } else if (kind.equals("crit_attack")) {
            // No Combat Mode gate (FO-DROP-1797017200000): single proof
            // swing, ungated like sneak_taps. See G8 header comment.
            q.match = Json.str(params, "name", "").toLowerCase();
            q.maxDist = Json.num(params, "max_dist", 8.0);
            q.sprintMode = Json.bool(params, "sprint", false);
            q.minFall = Math.max(0.0, Math.min(2.0, Json.num(params, "min_fall", 0.15)));
            q.minCharge = Math.max(0.5, Math.min(1.0, Json.num(params, "min_charge", 0.9)));
            q.swingDist = Math.max(1.0, Math.min(4.5, Json.num(params, "swing_dist", 3.4)));
            long timeout = (long) Json.num(params, "timeout_ms", 6000);
            q.deadlineMs = q.startedMs + Math.max(1000, Math.min(30000, timeout));
        } else if (kind.equals("cb3_sequence")) {
            // CB3 two-leg sequence (FO-DROP-1797017232977): ONE tick-driven
            // sequence producing BOTH CB3 witness DAMAGE lines in order —
            // leg 1 sprint-knockback (SPRINT_ON, then a full-charge swing
            // while sprinting), leg 2 falling crit (charge recovered,
            // re-approach, jump, swing only in the gated falling window).
            // Ungated like crit_attack (single proof sequence, mirror
            // ExcelTestMode v5 has no combat arm — FO-DROP-1797017200000).
            q.match = Json.str(params, "name", "").toLowerCase();
            q.maxDist = Json.num(params, "max_dist", 8.0);
            q.minFall = Math.max(0.0, Math.min(2.0, Json.num(params, "min_fall", 0.15)));
            q.minCharge = Math.max(0.5, Math.min(1.0, Json.num(params, "min_charge", 0.9)));
            q.swingDist = Math.max(1.0, Math.min(4.5, Json.num(params, "swing_dist", 3.4)));
            q.leg = 0;
            long timeout = (long) Json.num(params, "timeout_ms", 25000);
            q.deadlineMs = q.startedMs + Math.max(5000, Math.min(60000, timeout));
        } else {
            return Json.map("started", false, "reason", "unknown sequence kind: " + kind);
        }
        seq = q;
        seqHistory.put(q.id, q);
        if (seqHistory.size() > 32) seqHistory.remove(seqHistory.keySet().iterator().next());
        return seqJson(q);
    }

    private Map<String, Object> seqJson(Seq q) {
        Map<String, Object> out = Json.map("id", q.id, "kind", q.kind, "status", q.status,
                "detail", q.detail, "elapsed_ms", System.currentTimeMillis() - q.startedMs);
        if (q.kind.equals("sneak_taps")) {
            out.put("taps_total", q.tapsTotal);
            out.put("taps_done", q.tapsDone);
            out.put("tap_ms", q.tapMs);
            out.put("gap_ms", q.gapMs);
            out.put("hold_after_ms", q.holdAfterMs);
            out.put("tap_events", new ArrayList<>(q.tapEvents));
        } else if (q.kind.equals("crit_attack")) {
            out.put("mode", q.sprintMode ? "sprint_knockback" : "crit");
            out.put("target_type", q.targetType);
            out.put("target_name", q.targetName);
            out.put("hp_before", q.hpBefore);
            if (q.swingAtMs > 0) {
                out.put("swing_at_ms", q.swingAtMs);
                out.put("vy_at_swing", q.vyAtSwing);
                out.put("fall_distance_at_swing", q.fallDistAtSwing);
                out.put("attack_charge_at_swing", q.chargeAtSwing);
                out.put("bbox_distance_at_swing", q.bboxAtSwing);
                out.put("falling_at_swing", q.fallingAtSwing);
                out.put("sprinting_at_swing", q.sprintingAtSwing);
                out.put("on_ground_at_swing", q.onGroundAtSwing);
            }
        } else if (q.kind.equals("cb3_sequence")) {
            out.put("leg", q.leg);
            out.put("target_type", q.targetType);
            out.put("target_name", q.targetName);
            out.put("swings", new ArrayList<>(q.swings));
        }
        return out;
    }

    private void seqFinish(Seq q, String status, String detail) {
        q.status = status; q.detail = detail;
        if (seq == q) seq = null;
        clearMoveKeys();
    }

    private void runSeq(Minecraft mc, LocalPlayer p) {
        Seq q = seq;
        long now = System.currentTimeMillis();
        if (now > q.deadlineMs) { seqFinish(q, "failed", "sequence deadline exceeded"); return; }
        if (q.kind.equals("sneak_taps")) runSneakTaps(q, now);
        else if (q.kind.equals("crit_attack")) runCrit(mc, p, q, now);
        else if (q.kind.equals("cb3_sequence")) runCb3(mc, p, q, now);
    }

    private void runSneakTaps(Seq q, long now) {
        switch (q.phase) {
            case 0 -> { // tap on
                kSneak = true; q.curTapOnMs = now;
                q.phaseUntilMs = now + q.tapMs; q.phase = 1;
            }
            case 1 -> { // tap off
                if (now >= q.phaseUntilMs) {
                    kSneak = false; q.tapsDone++;
                    q.tapEvents.add(Json.map("tap", q.tapsDone, "on_ms", q.curTapOnMs,
                            "off_ms", now, "duration_ms", now - q.curTapOnMs));
                    if (q.tapsDone >= q.tapsTotal) {
                        if (q.holdAfterMs > 0) { kSneak = true; q.phaseUntilMs = now + q.holdAfterMs; q.phase = 3; }
                        else seqFinish(q, "done", q.tapsDone + " sneak tap(s) at " + q.tapMs + " ms on / " + q.gapMs + " ms gap");
                    } else { q.phaseUntilMs = now + q.gapMs; q.phase = 2; }
                }
            }
            case 2 -> { if (now >= q.phaseUntilMs) q.phase = 0; } // gap -> next tap
            case 3 -> { // final hold (ledge hold for MV3)
                if (now >= q.phaseUntilMs) {
                    kSneak = false;
                    seqFinish(q, "done", q.tapsDone + " sneak tap(s) then hold " + q.holdAfterMs + " ms");
                }
            }
            default -> seqFinish(q, "failed", "bad sneak phase " + q.phase);
        }
    }

    // Jump hold phase (FO-DROP-1797028447241): returns true while the jump
    // key must stay held this tick. First call arms the jump and starts the
    // >=150 ms hold window; the hold ends as soon as the player is observed
    // airborne (leftGround) or the window elapses, whichever comes first.
    // Callers return while this is true and fall through to their airborne
    // gates once it turns false.
    private boolean holdJump(Seq q, LocalPlayer p, long now) {
        if (!q.jumped) {
            kJump = true; q.jumped = true;
            q.jumpHoldUntilMs = now + 150;
            return true;
        }
        if (!p.onGround()) q.leftGround = true;
        if (q.leftGround) { kJump = false; return false; }
        if (now < q.jumpHoldUntilMs) { kJump = true; return true; }
        kJump = false;
        return false;
    }

    // CB3 combined sequence (FO-DROP-1797017219363-FO-DROP-1797013505247-2 /
    // FO-DROP-1797017232977): ONE tick-driven sequence producing BOTH CB3
    // witness DAMAGE lines in order. Leg 0 sprint-knockback: hold sprint+
    // forward, swing only while actually sprinting AND charge>=minCharge
    // AND bbox<=swingDist. Leg 1 recover/approach: sprint off, walk back
    // into reach, wait until attack charge recovers to >=minCharge. Leg 2
    // falling crit: jump, swing only in the gated vanilla crit window
    // (airborne, vy<0, fallDistance>=minFall, charge>=minCharge,
    // bbox<=swingDist). Every swing is recorded in q.swings with its
    // telemetry; landing before the leg-2 window opens fails honestly.
    private void runCb3(Minecraft mc, LocalPlayer p, Seq q, long now) {
        if (mc.gameMode == null || mc.level == null) { seqFinish(q, "failed", "not in world"); return; }
        LivingEntity target = pickTarget(p, q.match, q.maxDist);
        if (target == null) { seqFinish(q, "failed", "no matching LivingEntity within max_dist"); return; }
        q.targetType = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();
        try { q.targetName = target.getDisplayName().getString(); } catch (Exception ignored) {}
        lookAt(Json.map("x", target.getX(), "y", target.getY() + target.getBbHeight() * 0.6, "z", target.getZ()));
        double bbox = bboxDistance(p.getEyePosition(), target.getBoundingBox());
        double charge = -1;
        try { charge = p.getAttackStrengthScale(0.5f); } catch (Exception ignored) {}
        switch (q.leg) {
            case 0 -> { // sprint-knockback
                kSprint = true; kFwd = true;
                if (bbox <= q.swingDist && p.isSprinting() && charge >= q.minCharge) {
                    doCb3Swing(mc, p, q, target, bbox, now, "sprint-knockback");
                    q.leg = 1; kSprint = false; kFwd = false;
                }
            }
            case 1 -> { // recover charge + re-approach (no sprint: a sprint swing here would corrupt leg order)
                kSprint = false; kFwd = bbox > 2.0;
                if (charge >= q.minCharge && bbox <= q.swingDist + 0.6) {
                    kFwd = false; q.leg = 2; q.jumped = false; q.leftGround = false; q.jumpHoldUntilMs = 0;
                }
            }
            case 2 -> { // falling crit, same gates as runCrit crit mode
                if (holdJump(q, p, now)) return;
                if (!p.onGround()) q.leftGround = true;
                if (q.leftGround && p.onGround()) { seqFinish(q, "failed", "cb3 leg2 landed before the falling swing window opened"); return; }
                double vy = p.getDeltaMovement().y;
                double fallDist = 0;
                try { fallDist = p.fallDistance; } catch (Exception ignored) {}
                if (q.leftGround && vy < 0 && fallDist >= q.minFall && charge >= q.minCharge && bbox <= q.swingDist) {
                    doCb3Swing(mc, p, q, target, bbox, now, "crit");
                    seqFinish(q, "done", "cb3_sequence: sprint-knockback then falling crit on " + q.targetType + " swings=" + q.swings.size());
                }
            }
            default -> seqFinish(q, "failed", "bad cb3 leg " + q.leg);
        }
    }

    private void doCb3Swing(Minecraft mc, LocalPlayer p, Seq q, LivingEntity target, double bbox, long now, String mode) {
        q.swingAtMs = now;
        q.vyAtSwing = p.getDeltaMovement().y;
        try { q.fallDistAtSwing = p.fallDistance; } catch (Exception ignored) {}
        try { q.chargeAtSwing = p.getAttackStrengthScale(0.5f); } catch (Exception ignored) {}
        q.bboxAtSwing = bbox;
        q.fallingAtSwing = !p.onGround() && q.vyAtSwing < 0;
        q.sprintingAtSwing = p.isSprinting();
        q.onGroundAtSwing = p.onGround();
        q.hpBefore = target.getHealth();
        mc.gameMode.attack(p, target);
        p.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        q.swings.add(Json.map("mode", mode, "at_ms", now, "vy", q.vyAtSwing,
                "fall_distance", q.fallDistAtSwing, "charge", q.chargeAtSwing,
                "bbox_distance", bbox, "falling", q.fallingAtSwing,
                "sprinting", q.sprintingAtSwing, "on_ground", q.onGroundAtSwing,
                "target_hp_before", q.hpBefore));
    }

    private void runCrit(Minecraft mc, LocalPlayer p, Seq q, long now) {
        if (mc.gameMode == null || mc.level == null) { seqFinish(q, "failed", "not in world"); return; }
        LivingEntity target = pickTarget(p, q.match, q.maxDist);
        if (target == null) { seqFinish(q, "failed", "no matching LivingEntity within max_dist"); return; }
        q.targetType = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();
        try { q.targetName = target.getDisplayName().getString(); } catch (Exception ignored) {}
        // re-aim every tick at the aim.js point (60% height)
        lookAt(Json.map("x", target.getX(), "y", target.getY() + target.getBbHeight() * 0.6, "z", target.getZ()));
        double bbox = bboxDistance(p.getEyePosition(), target.getBoundingBox());
        if (q.sprintMode) {
            kSprint = true; kFwd = true;
            // Sprint-knockback gate (FO-DROP-1797017219363-...-2, Dec 11, 2026):
            // swing only while actually sprinting AND attack charge >= 0.9 —
            // an uncharged spam swing (witness saw attack_cooldown=0.04)
            // lands as a weak non-knockback hit.
            double sprintCharge = -1;
            try { sprintCharge = p.getAttackStrengthScale(0.5f); } catch (Exception ignored) {}
            if (bbox <= q.swingDist && p.isSprinting() && sprintCharge >= q.minCharge) doSeqSwing(mc, p, q, target, bbox, now);
            return;
        }
        // crit mode: one jump (held, not pulsed — see holdJump), then swing
        // only while airborne and falling
        if (holdJump(q, p, now)) return;
        if (!p.onGround()) q.leftGround = true;
        if (q.leftGround && p.onGround()) { seqFinish(q, "failed", "landed before the falling swing window opened"); return; }
        double vy = p.getDeltaMovement().y;
        // Vanilla crit window proper (FO-DROP-1797017219363-...-2): falling
        // (vy<0) AND fallDistance>=0.15 AND attack charge>=0.9. Swinging on
        // the first vy<0 tick lands with fallDistance~0 / low charge and the
        // server records crit=false (the CB3 0/3 detail_rule failure). If the
        // gates never open before landing, the landed-check above fails the
        // sequence honestly instead of producing a false crit claim.
        double critCharge = -1; double fallDist = 0;
        try { critCharge = p.getAttackStrengthScale(0.5f); } catch (Exception ignored) {}
        try { fallDist = p.fallDistance; } catch (Exception ignored) {}
        if (q.leftGround && vy < 0 && fallDist >= q.minFall && critCharge >= q.minCharge && bbox <= q.swingDist) doSeqSwing(mc, p, q, target, bbox, now);
    }

    private void doSeqSwing(Minecraft mc, LocalPlayer p, Seq q, LivingEntity target, double bbox, long now) {
        q.swingAtMs = now;
        q.vyAtSwing = p.getDeltaMovement().y;
        try { q.fallDistAtSwing = p.fallDistance; } catch (Exception ignored) {}
        try { q.chargeAtSwing = p.getAttackStrengthScale(0.5f); } catch (Exception ignored) {}
        q.bboxAtSwing = bbox;
        q.fallingAtSwing = !p.onGround() && q.vyAtSwing < 0;
        q.sprintingAtSwing = p.isSprinting();
        q.onGroundAtSwing = p.onGround();
        q.hpBefore = target.getHealth();
        mc.gameMode.attack(p, target);
        p.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        String mode = q.sprintMode ? "sprint-knockback" : "crit";
        seqFinish(q, "done", mode + " swing on " + q.targetType
                + " falling=" + q.fallingAtSwing + " vy=" + String.format("%.3f", q.vyAtSwing)
                + " fallDist=" + String.format("%.3f", q.fallDistAtSwing)
                + " sprinting=" + q.sprintingAtSwing + " charge=" + String.format("%.2f", q.chargeAtSwing));
    }

    // ================= vehicles & gliding (MV6 / MV7, Dec 11, 2026) =================
    // MV6: vehicle enter/exit. Enter picks the nearest rideable entity
    // (name match preferred, same pool discipline as pickTarget), aims at
    // it and interacts through the game mode exactly like a player's
    // right-click — the server decides mounting. While riding, the normal
    // set_keys/move keys steer (vanilla vehicles read the local player's
    // key input), and get_state surfaces vehicle + is_passenger.
    // MV7: elytra gliding. glide_start equips an elytra from the inventory
    // into the chest slot when needed, then calls Player.tryToStartFallFlying
    // (the same entry the vanilla client uses for the mid-air jump press);
    // it refuses on the ground, where vanilla would refuse too.
    // rocket_boost uses a firework rocket from the inventory while fall
    // flying — vanilla applies the boost to the glider holding it.

    private static boolean isRideableType(String typeId) {
        return typeId.contains("boat") || typeId.contains("minecart")
                || typeId.contains("horse") || typeId.contains("donkey")
                || typeId.contains("mule") || typeId.contains("pig")
                || typeId.contains("strider") || typeId.contains("camel")
                || typeId.contains("llama") || typeId.contains("raft");
    }

    private Map<String, Object> vehicleJson(LocalPlayer p) {
        Entity veh = p.getVehicle();
        if (veh == null) return Json.map("is_passenger", false);
        return Json.map("is_passenger", true,
                "type", BuiltInRegistries.ENTITY_TYPE.getKey(veh.getType()).toString(),
                "name", veh.getName().getString(),
                "uuid", veh.getUUID().toString());
    }

    private Map<String, Object> enterVehicle(Map<String, Object> params) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null || mc.level == null) throw new IllegalStateException("not in world");
        LocalPlayer p = mc.player;
        if (p.isPassenger()) return Json.map("entered", true, "note", "already riding", "vehicle", vehicleJson(p));
        String match = Json.str(params, "name", "").toLowerCase();
        double maxDist = Json.num(params, "max_dist", 6.0);
        AABB box = p.getBoundingBox().inflate(maxDist);
        Vec3 eye = p.getEyePosition();
        Entity bestNamed = null, bestRideable = null;
        double bestNamedD = Double.MAX_VALUE, bestRideableD = Double.MAX_VALUE;
        for (Entity e : mc.level.getEntities(p, box, e -> e != p && e.isAlive())) {
            String type = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString();
            if (!isRideableType(type.toLowerCase())) continue;
            double d = bboxDistance(eye, e.getBoundingBox());
            if (d < bestRideableD) { bestRideableD = d; bestRideable = e; }
            if (nameMatches(e, match) && d < bestNamedD) { bestNamedD = d; bestNamed = e; }
        }
        Entity target = (!match.isEmpty()) ? bestNamed : bestRideable;
        if (target == null) return Json.map("entered", false, "reason",
                "no rideable vehicle within max_dist" + (match.isEmpty() ? "" : " matching '" + match + "'"));
        // aim at the vehicle centre, then interact exactly like a right-click on it
        lookAt(Json.map("x", target.getX(), "y", target.getY() + target.getBbHeight() * 0.5, "z", target.getZ()));
        EntityHitResult ehr = new EntityHitResult(target, eye);
        mc.gameMode.interact(p, target, ehr, InteractionHand.MAIN_HAND);
        p.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        return Json.map("entered", p.isPassenger(),
                "interacted", BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString(),
                "distance", bboxDistance(eye, target.getBoundingBox()),
                "vehicle", vehicleJson(p),
                "note", "mount is server-confirmed; if entered=false, re-check get_state (vehicle.is_passenger) after a tick");
    }

    private Map<String, Object> exitVehicle() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) throw new IllegalStateException("not in world");
        LocalPlayer p = mc.player;
        if (!p.isPassenger()) return Json.map("exited", false, "reason", "not riding anything");
        Map<String, Object> was = vehicleJson(p);
        p.stopRiding();
        return Json.map("exited", !p.isPassenger(), "was", was);
    }

    private Map<String, Object> glideStart(Map<String, Object> params) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) throw new IllegalStateException("not in world");
        LocalPlayer p = mc.player;
        if (p.isFallFlying()) return Json.map("gliding", true, "note", "already fall flying", "fall_fly_ticks", p.getFallFlyingTicks());
        // ensure an elytra is on the chest: scan inventory 0-35 + chest slot 38
        ItemStack chest = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
        boolean chestIsElytra = !chest.isEmpty()
                && BuiltInRegistries.ITEM.getKey(chest.getItem()).toString().equals("minecraft:elytra");
        String equipNote = "elytra already equipped";
        if (!chestIsElytra) {
            var inv = p.getInventory();
            int found = -1;
            for (int i = 0; i < 36; i++) {
                ItemStack st = inv.getItem(i);
                if (!st.isEmpty() && BuiltInRegistries.ITEM.getKey(st.getItem()).toString().equals("minecraft:elytra")) { found = i; break; }
            }
            if (found < 0) return Json.map("gliding", false, "reason", "no elytra equipped or in inventory");
            swapSlots(Json.map("a", found, "b", 38));
            equipNote = "elytra swapped from inventory slot " + found + " into chest slot";
        }
        if (p.onGround()) return Json.map("gliding", false, "reason",
                "on the ground — vanilla only starts a glide mid-air; jump/fall first, then glide_start", "equip", equipNote);
        boolean started = p.tryToStartFallFlying();
        return Json.map("gliding", p.isFallFlying(), "started", started, "equip", equipNote,
                "fall_fly_ticks", p.getFallFlyingTicks());
    }

    private Map<String, Object> glideStop() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) throw new IllegalStateException("not in world");
        LocalPlayer p = mc.player;
        if (!p.isFallFlying()) return Json.map("gliding", false, "note", "was not fall flying");
        p.stopFallFlying();
        return Json.map("gliding", p.isFallFlying(), "note", "stopFallFlying called; landing also ends a glide");
    }

    private Map<String, Object> rocketBoost(Map<String, Object> params) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null) throw new IllegalStateException("not in world");
        LocalPlayer p = mc.player;
        if (!p.isFallFlying()) return Json.map("boosted", false, "reason", "not fall flying — a rocket only boosts a glider (glide_start first)");
        // put a firework rocket in hand (equip scans inventory, swaps if needed)
        Map<String, Object> eq = equip(Json.map("item", "firework_rocket"));
        if (!Boolean.TRUE.equals(eq.get("equipped"))) return Json.map("boosted", false, "reason", "no firework rocket in inventory", "equip", eq);
        Vec3 v0 = p.getDeltaMovement();
        double speedBefore = v0.length();
        Map<String, Object> use = clickAction(Json.map("mode", "once"), false);
        Vec3 v1 = p.getDeltaMovement();
        return Json.map("boosted", true, "use", use,
                "speed_before", speedBefore, "speed_after", v1.length(),
                "note", "boost applies over the following ticks server-side; compare get_state velocity on the next read");
    }

    // Direct entity attack — the aim.js route (rebuilt Dec 8, 2026,
    // FO-DROP-1796790924924). Rules, all from aim.js / the Dec 8 evidence:
    //  - LivingEntity targets ONLY. The naive matcher hit area-effect clouds
    //    and ender-dragon parts (not LivingEntities) for zero damage.
    //  - A named target (the boss) is preferred over everything else; only
    //    when no named match exists do we fall back to the nearest living
    //    entity, and never to a non-living one.
    //  - Reach/selection distance is measured to the target's BOUNDING BOX
    //    (closest point on the box to the eye), not to its origin — dragon
    //    parts read origin-distance 13-15 while the boss box was in reach.
    // The crosshair raycast is never consulted.
    private Map<String, Object> attackEntity(Map<String, Object> params) {
        requireCombatArmed();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null || mc.level == null) throw new IllegalStateException("not in world");
        LocalPlayer p = mc.player;
        String match = Json.str(params, "name", "").toLowerCase();
        double maxDist = Json.num(params, "max_dist", 8.0);
        LivingEntity best = pickTarget(p, match, maxDist);
        if (best == null) return Json.map("acted", "none", "reason", "no matching LivingEntity within max_dist");
        double bboxDist = bboxDistance(p.getEyePosition(), best.getBoundingBox());
        // aim.js aim point: position + 60% of height
        lookAt(Json.map("x", best.getX(), "y", best.getY() + best.getBbHeight() * 0.6, "z", best.getZ()));
        double hpBefore = best.getHealth();
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(best.getType()).toString();
        String name = "";
        try { name = best.getDisplayName().getString(); } catch (Exception ignored) {}
        mc.gameMode.attack(p, best);
        p.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        return Json.map("acted", "entity:" + type, "name", name,
                "distance", bboxDist, "bbox_distance", bboxDist, "hp_before", hpBefore);
    }

    /** Distance from a point to the closest point on an AABB (0 when inside). */
    private static double bboxDistance(Vec3 point, AABB box) {
        double cx = Math.max(box.minX, Math.min(point.x, box.maxX));
        double cy = Math.max(box.minY, Math.min(point.y, box.maxY));
        double cz = Math.max(box.minZ, Math.min(point.z, box.maxZ));
        double dx = point.x - cx, dy = point.y - cy, dz = point.z - cz;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static boolean nameMatches(Entity e, String matchLower) {
        if (matchLower == null || matchLower.isEmpty()) return true;
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString().toLowerCase();
        if (type.contains(matchLower)) return true;
        try { return e.getDisplayName().getString().toLowerCase().contains(matchLower); }
        catch (Exception ignored) { return false; }
    }

    /**
     * Target selection shared by attack_entity and the combat tracker:
     * LivingEntity only; named matches form the preferred pool (boss over
     * parts/clouds/fireballs — those are not LivingEntities anyway); within
     * a pool, nearest by bounding-box distance from the eye.
     */
    private LivingEntity pickTarget(LocalPlayer p, String match, double searchDist) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        AABB box = p.getBoundingBox().inflate(searchDist);
        Vec3 eye = p.getEyePosition();
        LivingEntity bestNamed = null, bestAny = null;
        double bestNamedD = Double.MAX_VALUE, bestAnyD = Double.MAX_VALUE;
        for (Entity e : mc.level.getEntities(p, box, e -> e instanceof LivingEntity)) {
            if (e == p || !(e instanceof LivingEntity le)) continue;
            if (!le.isAlive()) continue;
            double d = bboxDistance(eye, e.getBoundingBox());
            if (d < bestAnyD) { bestAnyD = d; bestAny = le; }
            if (nameMatches(e, match) && d < bestNamedD) { bestNamedD = d; bestNamed = le; }
        }
        if (match != null && !match.isEmpty()) return bestNamed;
        return bestAny;
    }

    // ================= combat tracker (aim.js port) =================

    private Map<String, Object> combatStart(Map<String, Object> params) {
        requireCombatArmed();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) throw new IllegalStateException("not in world");
        Combat c = new Combat();
        c.id = ++combatSeq;
        c.match = Json.str(params, "name", "").toLowerCase();
        c.reach = Json.num(params, "reach", 3.0);
        c.cooldownMs = Math.max(50, (long) Json.num(params, "cooldown_ms", 600));
        long timeout = (long) Json.num(params, "timeout_ms", 60000);
        c.deadlineMs = System.currentTimeMillis() + Math.max(500, timeout);
        c.maxSwings = (int) Json.num(params, "max_swings", 0);
        // The dial comes from the server's Test Mode state (the ARMED
        // marker), never from the caller: a caller-supplied accuracy_pct
        // is ignored so the measured dial is always the operator's.
        c.accuracyPct = combatArmedAccuracy;
        combat = c;
        combatHistory.put(c.id, c);
        if (combatHistory.size() > 32) combatHistory.remove(combatHistory.keySet().iterator().next());
        IrisBodyMod.LOGGER.info("[IrisBody] combat {} started: match='{}' reach={} cooldown={}ms accuracy={}% (from Test Mode state)",
                c.id, c.match, c.reach, c.cooldownMs, c.accuracyPct);
        return combatJson(c);
    }

    private Map<String, Object> combatJson(Combat c) {
        double damage = (c.startHp >= 0 && c.minHp >= 0) ? Math.max(0, c.startHp - c.minHp) : 0;
        return Json.map("id", c.id, "status", c.status, "detail", c.detail,
                "match", c.match, "target_type", c.targetType, "target_name", c.targetName,
                "ticks", c.ticks, "swings", c.swings,
                "gated_range", c.gatedRange, "gated_aim", c.gatedAim,
                "gated_cooldown", c.gatedCooldown, "gated_accuracy", c.gatedAccuracy,
                "target_hp_start", c.startHp, "target_hp_last", c.lastHp,
                "damage_dealt", damage,
                "last_bbox_distance", c.lastBboxDist, "last_aim_error_rad", c.lastAimError,
                "accuracy_pct", c.accuracyPct, "accuracy_source", "testmode");
    }

    /** One tracker tick (~20 Hz), on the client main thread. Mirrors aim.js. */
    private void runCombat(Minecraft mc, LocalPlayer p) {
        Combat c = combat;
        long now = System.currentTimeMillis();
        c.ticks++;
        if (now > c.deadlineMs) {
            c.status = "done"; c.detail = "timeout after " + c.swings + " swings";
            combat = null; clearMoveKeys(); return;
        }
        if (c.maxSwings > 0 && c.swings >= c.maxSwings) {
            c.status = "done"; c.detail = "max_swings reached";
            combat = null; clearMoveKeys(); return;
        }
        // Re-resolve the target every tick (entity objects go stale): keep
        // the tracked UUID while it lives; otherwise re-pick by name.
        LivingEntity target = null;
        if (c.targetUuid != null && mc.level != null) {
            Entity e = mc.level.getEntity(c.targetUuid);
            if (e instanceof LivingEntity le && le.isAlive()) target = le;
        }
        if (target == null) target = pickTarget(p, c.match, 32.0);
        if (target == null) {
            if (c.lostSinceMs < 0) c.lostSinceMs = now;
            if (now - c.lostSinceMs > 3000) {
                c.status = c.swings > 0 ? "done" : "failed";
                c.detail = "target lost (no LivingEntity match for '" + c.match + "')";
                combat = null; clearMoveKeys();
            }
            return;
        }
        c.lostSinceMs = -1;
        if (!target.getUUID().equals(c.targetUuid)) {
            // new target: reset the velocity tracker (aim.js teleport rule)
            c.targetUuid = target.getUUID();
            c.lastSampleMs = -1; c.velX = c.velY = c.velZ = 0;
            c.targetType = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();
            try { c.targetName = target.getDisplayName().getString(); } catch (Exception ignored) { c.targetName = ""; }
            c.startHp = target.getHealth(); c.minHp = c.startHp;
        }
        c.lastHp = target.getHealth();
        if (c.lastHp < c.minHp) c.minHp = c.lastHp;
        if (!target.isAlive() || c.lastHp <= 0) {
            c.status = "done"; c.detail = "target killed";
            combat = null; clearMoveKeys(); return;
        }

        // --- Tracker.sample (EMA alpha 0.5, teleport/speed clamp reset) ---
        double px = target.getX(), py = target.getY(), pz = target.getZ();
        if (c.lastSampleMs > 0) {
            double dt = (now - c.lastSampleMs) / 1000.0;
            if (dt > 0.001 && dt < 2.0) {
                double vx = (px - c.lastX) / dt, vy = (py - c.lastY) / dt, vz = (pz - c.lastZ) / dt;
                double speed = Math.sqrt(vx * vx + vy * vy + vz * vz);
                if (speed > 12.0) { c.velX = c.velY = c.velZ = 0; }
                else {
                    double a = 0.5;
                    c.velX = a * vx + (1 - a) * c.velX;
                    c.velY = a * vy + (1 - a) * c.velY;
                    c.velZ = a * vz + (1 - a) * c.velZ;
                }
            }
        }
        c.lastX = px; c.lastY = py; c.lastZ = pz; c.lastSampleMs = now;

        // --- Lead: latency 50 ms + half a tick (25 ms), aim.js corrected rule ---
        double leadSec = (50.0 + 25.0) / 1000.0;
        double aimX = px + c.velX * leadSec;
        double aimY = py + c.velY * leadSec + target.getBbHeight() * 0.6;
        double aimZ = pz + c.velZ * leadSec;

        // Aim at the led point (direct rotation, same math as lookAt).
        Vec3 eye = p.getEyePosition();
        double dx = aimX - eye.x, dy = aimY - eye.y, dz = aimZ - eye.z;
        double hdist = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) Math.max(-90, Math.min(90, Math.toDegrees(-Math.atan2(dy, hdist))));
        p.setYRot(yaw); p.setXRot(pitch);

        // --- AttackGate.decide: range (bbox) -> aim error -> cooldown ---
        double bboxDist = bboxDistance(eye, target.getBoundingBox());
        c.lastBboxDist = bboxDist;
        if (bboxDist > c.reach) {
            // Proven build (v6paired proof 7/7, jar 7b1201ee): stationary
            // tracker — out-of-range ticks are range-gated, no chase
            // movement. The chase-on-range-gate change (jar e07d7e27) was
            // reverted by the jar provenance guard
            // (FO-DROP-1796794524258, Dec 8, 2026) before ever being
            // proof-run; it is preserved in body/quarantine/ and may only
            // return after its own staging proof.
            c.gatedRange++;
            return;
        }
        kFwd = false; kJump = false;
        // aim error between the just-set look direction and the aim point
        double dirLen = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double lookX = -Math.sin(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch));
        double lookY = -Math.sin(Math.toRadians(pitch));
        double lookZ = Math.cos(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch));
        double dot = dirLen > 0 ? (lookX * dx + lookY * dy + lookZ * dz) / dirLen : 1.0;
        double aimErr = Math.acos(Math.max(-1, Math.min(1, dot)));
        c.lastAimError = aimErr;
        if (aimErr > 0.20) { c.gatedAim++; return; }
        if (now - c.lastSwingMs < c.cooldownMs) { c.gatedCooldown++; return; }
        // accuracy dial (Combat Mode design): withhold a fraction of swings
        if (c.accuracyPct < 100.0 && combatRng.nextDouble() * 100.0 >= c.accuracyPct) {
            c.gatedAccuracy++;
            c.lastSwingMs = now; // a withheld swing still spends the cooldown, like a miss
            return;
        }
        c.lastSwingMs = now;
        c.swings++;
        if (mc.gameMode != null) mc.gameMode.attack(p, target);
        p.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
    }

    private Map<String, Object> selectHotbar(Map<String, Object> params) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) throw new IllegalStateException("not in world");
        int slot = (int) Json.num(params, "slot", -1);
        if (slot < 0 || slot > 8) throw new IllegalArgumentException("slot must be 0-8");
        mc.player.getInventory().setSelectedSlot(slot);
        return Json.map("selected_slot", slot, "item", itemJson(mc.player.getInventory().getSelectedItem(), slot));
    }

    private Map<String, Object> equip(Map<String, Object> params) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) throw new IllegalStateException("not in world");
        String want = Json.str(params, "item", "");
        if (want.isBlank()) throw new IllegalArgumentException("params.item required");
        var inv = mc.player.getInventory();
        int found = -1;
        for (int i = 0; i < 36; i++) {
            ItemStack s = inv.getItem(i);
            if (s.isEmpty()) continue;
            String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
            String name = s.getHoverName().getString();
            if (id.equals(want) || id.endsWith(":" + want) || name.equalsIgnoreCase(want)
                    || id.contains(want) || name.toLowerCase().contains(want.toLowerCase())) { found = i; break; }
        }
        if (found < 0) return Json.map("equipped", false, "reason", "item not in inventory: " + want);
        if (found == inv.getSelectedSlot())
            return Json.map("equipped", true, "slot", found, "note", "already in hand");
        if (found < 9) {
            inv.setSelectedSlot(found);
            return Json.map("equipped", true, "slot", found, "note", "selected hotbar slot");
        }
        // main-inventory slot: swap it into the selected hotbar slot through the inventory menu
        AbstractContainerMenu menu = mc.player.containerMenu;
        if (menu == null || mc.gameMode == null) throw new IllegalStateException("no container menu");
        int selected = inv.getSelectedSlot();
        mc.gameMode.handleContainerInput(menu.containerId, found, selected, ContainerInput.SWAP, mc.player);
        return Json.map("equipped", true, "slot", found, "note", "swapped into hotbar slot " + selected,
                "item", itemJson(inv.getSelectedItem(), selected));
    }

    // ---- G3 inventory manipulation (INV4/INV5) ----
    // Player-inventory index -> InventoryMenu slot index.
    // Inventory: 0-8 hotbar, 9-35 main, 36 feet, 37 legs, 38 chest, 39 head, 40 offhand.
    // InventoryMenu: 0 craft result, 1-4 craft grid, 5 head, 6 chest, 7 legs, 8 feet,
    // 9-35 main, 36-44 hotbar, 45 offhand.
    private static int invToMenuSlot(int inv) {
        if (inv >= 0 && inv <= 8) return 36 + inv;
        if (inv >= 9 && inv <= 35) return inv;
        if (inv >= 36 && inv <= 39) return 44 - inv; // 36 feet->8, 37 legs->7, 38 chest->6, 39 head->5
        if (inv == 40) return 45;
        throw new IllegalArgumentException("inventory slot must be 0-40: " + inv);
    }

    private void requireNoContainer(Minecraft mc, String op) {
        if (mc.player == null || mc.gameMode == null) throw new IllegalStateException("not in world");
        var menu = mc.player.containerMenu;
        if (menu != null && menu != mc.player.inventoryMenu)
            throw new IllegalStateException(op + " needs the player inventory; close the open container first (close_screen)");
    }

    /**
     * GUI3: full container click types. click_type values (button semantics are
     * vanilla ContainerInput): pickup (button 0=left, 1=right), shift (QUICK_MOVE),
     * swap (button = hotbar index 0-8 or 40 for offhand), clone (middle, creative),
     * throw (button 0=one item, 1=whole stack), double (PICKUP_ALL),
     * drag (QUICK_CRAFT over "slots": drag_mode even|one|clone, encoded
     * button = header | (type<<2), header 0=start/-999, 1=add/slot, 2=end/-999).
     * Default (no click_type) preserves the original PICKUP behaviour.
     */
    private Map<String, Object> clickSlot(Map<String, Object> params) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null) throw new IllegalStateException("not in world");
        var menu = mc.player.containerMenu;
        if (menu == null || menu == mc.player.inventoryMenu) throw new IllegalStateException("no container open");
        String type = Json.str(params, "click_type", "pickup").toLowerCase();
        int button = (int) Json.num(params, "button", 0);
        if (type.equals("drag")) {
            Object raw = params.get("slots");
            if (!(raw instanceof java.util.List<?> slots) || slots.isEmpty())
                throw new IllegalArgumentException("drag needs a non-empty slots array");
            String mode = Json.str(params, "drag_mode", "even").toLowerCase();
            int dtype = switch (mode) { case "even" -> 0; case "one" -> 1; case "clone" -> 2;
                default -> throw new IllegalArgumentException("drag_mode must be even|one|clone"); };
            mc.gameMode.handleContainerInput(menu.containerId, -999, dtype << 2, ContainerInput.QUICK_CRAFT, mc.player);
            for (Object o : slots) {
                int s = ((Number) o).intValue();
                if (s < 0 || s >= menu.slots.size()) throw new IllegalArgumentException("slot out of range: " + s);
                mc.gameMode.handleContainerInput(menu.containerId, s, 1 | (dtype << 2), ContainerInput.QUICK_CRAFT, mc.player);
            }
            mc.gameMode.handleContainerInput(menu.containerId, -999, 2 | (dtype << 2), ContainerInput.QUICK_CRAFT, mc.player);
            return Json.map("clicked", true, "click_type", "drag", "drag_mode", mode, "slots", slots.size());
        }
        int slot = (int) Json.num(params, "slot", -1);
        if (slot < 0 || slot >= menu.slots.size()) throw new IllegalArgumentException("slot out of range: " + slot);
        ContainerInput input = switch (type) {
            case "pickup", "left" -> { button = 0; yield ContainerInput.PICKUP; }
            case "right" -> { button = 1; yield ContainerInput.PICKUP; }
            case "shift", "quick_move" -> ContainerInput.QUICK_MOVE;
            case "swap" -> {
                if (!((button >= 0 && button <= 8) || button == 40))
                    throw new IllegalArgumentException("swap button must be a hotbar index 0-8 or 40 (offhand)");
                yield ContainerInput.SWAP;
            }
            case "clone", "middle" -> { button = 2; yield ContainerInput.CLONE; }
            case "throw", "throw_one" -> { button = 0; yield ContainerInput.THROW; }
            case "throw_stack" -> { button = 1; yield ContainerInput.THROW; }
            case "double", "pickup_all" -> { button = 0; yield ContainerInput.PICKUP_ALL; }
            default -> throw new IllegalArgumentException("unknown click_type: " + type);
        };
        mc.gameMode.handleContainerInput(menu.containerId, slot, button, input, mc.player);
        return Json.map("clicked", slot, "click_type", type, "input", input.name(), "button", button,
                "carried", itemJson(menu.getCarried(), -1));
    }

    /** INV4: swap the contents of two player-inventory slots (indices 0-40, see invToMenuSlot). */
    private Map<String, Object> swapSlots(Map<String, Object> params) {
        Minecraft mc = Minecraft.getInstance();
        requireNoContainer(mc, "swap_slots");
        int a = (int) Json.num(params, "a", -1);
        int b = (int) Json.num(params, "b", -1);
        if (a == b) throw new IllegalArgumentException("swap_slots needs two different slots");
        int ma = invToMenuSlot(a), mb = invToMenuSlot(b);
        var menu = mc.player.inventoryMenu;
        var inv = mc.player.getInventory();
        // General swap via 3 PICKUP clicks on the inventory menu (works for any
        // pair incl. armor/offhand, unlike ContainerInput.SWAP which only
        // targets a hotbar button): pick up a, place onto b, place remainder on a.
        mc.gameMode.handleContainerInput(menu.containerId, ma, 0, ContainerInput.PICKUP, mc.player);
        mc.gameMode.handleContainerInput(menu.containerId, mb, 0, ContainerInput.PICKUP, mc.player);
        mc.gameMode.handleContainerInput(menu.containerId, ma, 0, ContainerInput.PICKUP, mc.player);
        return Json.map("swapped", true, "a", a, "b", b,
                "a_item", itemJson(inv.getItem(a), a), "b_item", itemJson(inv.getItem(b), b));
    }

    /** INV5: drop items from a player-inventory slot (index 0-40). all=true drops the whole stack. */
    private Map<String, Object> dropItem(Map<String, Object> params) {
        Minecraft mc = Minecraft.getInstance();
        requireNoContainer(mc, "drop_item");
        int slot = (int) Json.num(params, "slot", -1);
        int mslot = invToMenuSlot(slot);
        boolean all = Json.bool(params, "all", false);
        var inv = mc.player.getInventory();
        ItemStack before = inv.getItem(slot);
        if (before.isEmpty()) return Json.map("dropped", false, "reason", "slot empty", "slot", slot);
        Map<String, Object> droppedItem = itemJson(before.copy(), slot);
        var menu = mc.player.inventoryMenu;
        mc.gameMode.handleContainerInput(menu.containerId, mslot, all ? 1 : 0, ContainerInput.THROW, mc.player);
        return Json.map("dropped", true, "slot", slot, "all", all, "item", droppedItem,
                "remaining", itemJson(inv.getItem(slot), slot));
    }

    // ---- G4 offhand + placement (CB6 / BK3 / BK2, Dec 11, 2026) ----

    /** CB6: swap the main-hand (selected hotbar) stack with the offhand stack.
     *  Uses the vanilla ContainerInput.SWAP with button 40 (offhand) on the
     *  selected hotbar slot of the inventory menu — the same packet a player's
     *  swap-hands key produces. No container may be open. */
    private Map<String, Object> swapHands(Map<String, Object> params) {
        Minecraft mc = Minecraft.getInstance();
        requireNoContainer(mc, "swap_hands");
        LocalPlayer p = mc.player;
        var inv = p.getInventory();
        int selected = inv.getSelectedSlot();
        ItemStack mainBefore = inv.getSelectedItem().copy();
        ItemStack offBefore = p.getOffhandItem().copy();
        var menu = p.inventoryMenu;
        mc.gameMode.handleContainerInput(menu.containerId, invToMenuSlot(selected), 40, ContainerInput.SWAP, p);
        return Json.map("swapped", true, "selected_slot", selected,
                "main_hand", itemJson(inv.getSelectedItem(), selected),
                "offhand", itemJson(p.getOffhandItem(), 40),
                "was_main", itemJson(mainBefore, selected),
                "was_offhand", itemJson(offBefore, 40));
    }

    /** BK3: pick block. Resolves the target block (explicit x/y/z, else the
     *  crosshair block), finds its item in the inventory and selects it:
     *  hotbar items are selected, main-inventory items are swapped into the
     *  selected hotbar slot (same route as equip). In creative, when the item
     *  is not carried, vanilla pick behaviour is mirrored via addAndPickItem.
     *  In survival an uncarried block returns picked:false (no item is created). */
    private Map<String, Object> pickBlock(Map<String, Object> params) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.gameMode == null) throw new IllegalStateException("not in world");
        LocalPlayer p = mc.player;
        BlockPos pos;
        if (params.containsKey("x") && params.containsKey("y") && params.containsKey("z")) {
            pos = new BlockPos((int) Json.num(params, "x", 0), (int) Json.num(params, "y", 0), (int) Json.num(params, "z", 0));
        } else if (mc.hitResult instanceof BlockHitResult bhr) {
            pos = bhr.getBlockPos();
        } else {
            return Json.map("picked", false, "reason", "no x/y/z given and crosshair is not on a block");
        }
        BlockState state = mc.level.getBlockState(pos);
        if (state.isAir()) return Json.map("picked", false, "reason", "target is air", "pos", posJson(pos));
        ItemStack template = new ItemStack(state.getBlock());
        if (template.isEmpty()) return Json.map("picked", false, "reason", "block has no item form", "pos", posJson(pos),
                "block", BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
        var inv = p.getInventory();
        int found = inv.findSlotMatchingItem(template);
        String blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
        if (found < 0) {
            boolean creative = String.valueOf(mc.gameMode.getPlayerMode()).equalsIgnoreCase("CREATIVE");
            if (!creative) return Json.map("picked", false, "reason", "block item not in inventory (survival)", "pos", posJson(pos), "block", blockId);
            inv.addAndPickItem(template.copy());
            return Json.map("picked", true, "mode", "creative_add", "pos", posJson(pos), "block", blockId,
                    "slot", inv.getSelectedSlot(), "item", itemJson(inv.getSelectedItem(), inv.getSelectedSlot()));
        }
        if (found == inv.getSelectedSlot())
            return Json.map("picked", true, "mode", "already_selected", "pos", posJson(pos), "block", blockId,
                    "slot", found, "item", itemJson(inv.getSelectedItem(), found));
        if (found < 9) {
            inv.setSelectedSlot(found);
            return Json.map("picked", true, "mode", "selected_hotbar", "pos", posJson(pos), "block", blockId,
                    "slot", found, "item", itemJson(inv.getSelectedItem(), found));
        }
        if (found == 40) { // offhand: swap it into the main hand first
            swapHands(Json.map());
            return Json.map("picked", true, "mode", "offhand_swapped_to_main", "pos", posJson(pos), "block", blockId,
                    "slot", inv.getSelectedSlot(), "item", itemJson(inv.getSelectedItem(), inv.getSelectedSlot()));
        }
        int selected = inv.getSelectedSlot();
        mc.gameMode.handleContainerInput(p.inventoryMenu.containerId, found, selected, ContainerInput.SWAP, p);
        return Json.map("picked", true, "mode", "swapped_into_hotbar", "pos", posJson(pos), "block", blockId,
                "slot", found, "item", itemJson(inv.getSelectedItem(), selected));
    }

    private static Map<String, Object> posJson(BlockPos pos) {
        return Json.map("x", pos.getX(), "y", pos.getY(), "z", pos.getZ());
    }

    /** BK2: place the held block with an explicit face + facing choice.
     *  Target is a block position (explicit x/y/z, else the crosshair block);
     *  face (up/down/north/south/east/west, default: crosshair face or up)
     *  chooses which side of the target the held block is placed against;
     *  facing (north/south/east/west) optionally turns the player first so
     *  directional blocks (stairs, logs, furnaces...) orient that way.
     *  hand: main (default) or offhand. Placement goes through the game mode's
     *  useItemOn with a constructed BlockHitResult on the chosen face centre,
     *  exactly the packet a player right-click on that face produces; the
     *  server decides success (reach/protection rules are server-side). */
    private Map<String, Object> placeBlock(Map<String, Object> params) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.gameMode == null) throw new IllegalStateException("not in world");
        LocalPlayer p = mc.player;
        BlockPos pos; Direction face = null;
        if (params.containsKey("x") && params.containsKey("y") && params.containsKey("z")) {
            pos = new BlockPos((int) Json.num(params, "x", 0), (int) Json.num(params, "y", 0), (int) Json.num(params, "z", 0));
        } else if (mc.hitResult instanceof BlockHitResult bhr) {
            pos = bhr.getBlockPos(); face = bhr.getDirection();
        } else {
            return Json.map("placed", false, "reason", "no x/y/z given and crosshair is not on a block");
        }
        String faceName = Json.str(params, "face", "").toLowerCase();
        if (!faceName.isEmpty()) {
            face = Direction.byName(faceName);
            if (face == null) throw new IllegalArgumentException("face must be up|down|north|south|east|west: " + faceName);
        }
        if (face == null) face = Direction.UP;
        String facingName = Json.str(params, "facing", "").toLowerCase();
        if (!facingName.isEmpty()) {
            Direction facing = Direction.byName(facingName);
            if (facing == null || facing.getAxis() == Direction.Axis.Y)
                throw new IllegalArgumentException("facing must be north|south|east|west: " + facingName);
            // turn the player to that yaw before placing so directional blocks orient
            look(Json.map("yaw", (double) facing.toYRot(), "pitch", (double) p.getXRot()));
        }
        String handName = Json.str(params, "hand", "main").toLowerCase();
        InteractionHand hand = handName.equals("offhand") || handName.equals("off_hand")
                ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        ItemStack held = p.getItemInHand(hand);
        if (held.isEmpty()) return Json.map("placed", false, "reason", "hand is empty", "hand", handName,
                "pos", posJson(pos), "face", face.getName());
        Vec3 hitVec = Vec3.atCenterOf(pos).add(face.getUnitVec3().scale(0.5));
        double dist = p.getEyePosition().distanceTo(hitVec);
        if (dist > 6.0) return Json.map("placed", false, "reason", "target face out of reach (>6 blocks)", "distance", dist,
                "pos", posJson(pos), "face", face.getName());
        BlockHitResult bhr = new BlockHitResult(hitVec, face, pos, false);
        var result = mc.gameMode.useItemOn(p, hand, bhr);
        p.swing(hand, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        BlockPos placedPos = pos.relative(face);
        return Json.map("placed", true, "result", String.valueOf(result),
                "pos", posJson(pos), "face", face.getName(),
                "placed_pos", posJson(placedPos),
                "facing", facingName.isEmpty() ? null : facingName,
                "hand", handName, "item", itemJson(held.copy(), -1),
                "note", "placed=true means useItemOn was issued on the chosen face; verify the block at placed_pos via get_state crosshair/look or a re-read — server rules decide the final state");
    }

    private Map<String, Object> sendText(Map<String, Object> params, boolean command) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) throw new IllegalStateException("not in world");
        String text = Json.str(params, command ? "command" : "message", "");
        if (text.startsWith("/")) text = text.substring(1);
        if (command) mc.player.connection.sendCommand(text);
        else mc.player.connection.sendChat(text);
        return Json.map("sent", true, "kind", command ? "command" : "chat");
    }

    // ================= state =================

    private Map<String, Object> statusSnapshot() {
        Minecraft mc = Minecraft.getInstance();
        return Json.map(
                "in_world", mc.player != null && mc.level != null,
                "locked", lockToken != null,
                "controller", lockController,
                "generation", generation,
                "screen", screenJson(mc),
                "frames_buffered", countFrames());
    }

    private int countFrames() {
        int n = 0;
        synchronized (ring) { for (Frame f : ring) if (f != null) n++; }
        return n;
    }

    private Map<String, Object> screenJson(Minecraft mc) {
        Screen s = null;
        try { s = mc.gui.screen(); } catch (Exception ignored) {}
        if (s == null) return null;
        String title = "";
        try { title = s.getTitle().getString(); } catch (Exception ignored) {}
        return Json.map("class", s.getClass().getSimpleName(), "title", title);
    }

    private Map<String, Object> itemJson(ItemStack s, int slot) {
        if (s == null || s.isEmpty()) return Json.map("slot", slot, "empty", true);
        // INV1 completion: lore lines (DataComponents.LORE), plain-text per line.
        List<Object> lore = new ArrayList<>();
        try {
            var loreComp = s.get(net.minecraft.core.component.DataComponents.LORE);
            if (loreComp != null) for (Component line : loreComp.lines()) lore.add(line.getString());
        } catch (Exception ignored) {}
        return Json.map("slot", slot, "empty", false,
                "id", BuiltInRegistries.ITEM.getKey(s.getItem()).toString(),
                "count", s.getCount(),
                "name", s.getHoverName().getString(),
                "lore", lore);
    }

    private static String invSection(int i) {
        if (i >= 0 && i <= 8) return "hotbar";
        if (i >= 9 && i <= 35) return "main";
        return switch (i) {
            case 36 -> "armor_feet"; case 37 -> "armor_legs";
            case 38 -> "armor_chest"; case 39 -> "armor_head";
            case 40 -> "offhand";
            default -> "other";
        };
    }

    private Map<String, Object> buildState(Map<String, Object> params) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("in_world", p != null && mc.level != null);
        out.put("screen", screenJson(mc));
        out.put("generation", generation);
        if (p == null || mc.level == null) return out;

        out.put("name", p.getName().getString());
        out.put("uuid", p.getUUID().toString());
        out.put("pos", Json.map("x", p.getX(), "y", p.getY(), "z", p.getZ()));
        out.put("yaw", p.getYRot());
        out.put("pitch", p.getXRot());
        out.put("health", p.getHealth());
        out.put("max_health", p.getMaxHealth());
        out.put("absorption", p.getAbsorptionAmount());
        out.put("hunger", p.getFoodData().getFoodLevel());
        out.put("saturation", p.getFoodData().getSaturationLevel());
        // ST2 status-effects read (G5, Dec 11, 2026): every active effect
        // with amplifier and remaining duration, on every get_state.
        try {
            List<Object> effs = new ArrayList<>();
            for (var inst : p.getActiveEffects()) {
                String id = "?";
                try { id = String.valueOf(BuiltInRegistries.MOB_EFFECT.getKey(inst.getEffect().value())); } catch (Exception ignored) {}
                effs.add(Json.map("id", id, "amplifier", inst.getAmplifier(), "level", inst.getAmplifier() + 1,
                        "duration_ticks", inst.getDuration(), "infinite", inst.isInfiniteDuration(),
                        "visible", inst.isVisible()));
            }
            out.put("effects", effs);
        } catch (Exception ignored) { out.put("effects", new ArrayList<>()); }
        out.put("xp_level", p.experienceLevel);
        out.put("xp_progress", p.experienceProgress);
        out.put("on_ground", p.onGround());
        out.put("sprinting", p.isSprinting());
        // G8 state (Dec 11, 2026): sneak + fall readback for tap/crit proofs.
        try { out.put("sneaking", p.isShiftKeyDown()); } catch (Exception ignored) {}
        try { out.put("fall_distance", p.fallDistance); } catch (Exception ignored) {}
        try { out.put("velocity", Json.map("x", p.getDeltaMovement().x, "y", p.getDeltaMovement().y, "z", p.getDeltaMovement().z)); } catch (Exception ignored) {}
        // MV6/MV7 state (Dec 11, 2026): vehicle + gliding surfaced every read.
        out.put("is_passenger", p.isPassenger());
        out.put("fall_flying", p.isFallFlying());
        out.put("fall_fly_ticks", p.getFallFlyingTicks());
        try {
            Entity veh = p.getVehicle();
            out.put("vehicle", veh == null ? null : Json.map(
                    "type", BuiltInRegistries.ENTITY_TYPE.getKey(veh.getType()).toString(),
                    "name", veh.getName().getString(),
                    "uuid", veh.getUUID().toString(),
                    "pos", Json.map("x", veh.getX(), "y", veh.getY(), "z", veh.getZ())));
        } catch (Exception ignored) { out.put("vehicle", null); }
        try {
            ItemStack chest = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
            out.put("elytra_equipped", !chest.isEmpty()
                    && BuiltInRegistries.ITEM.getKey(chest.getItem()).toString().equals("minecraft:elytra"));
        } catch (Exception ignored) {}
        try { out.put("gamemode", String.valueOf(mc.gameMode.getPlayerMode())); } catch (Exception ignored) {}
        try { out.put("dimension", mc.level.dimension().identifier().toString()); } catch (Exception e) { out.put("dimension", String.valueOf(mc.level.dimension())); }
        out.put("day_time", mc.level.getDefaultClockTime());
        out.put("game_time", mc.level.getOverworldClockTime());

        var inv = p.getInventory();
        out.put("selected_slot", inv.getSelectedSlot());
        List<Object> items = new ArrayList<>();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty()) {
                Map<String, Object> ij = itemJson(s, i);
                ij.put("section", invSection(i));
                items.add(ij);
            }
        }
        out.put("inventory", items);
        // INV1 completion: armor slots enumerated separately by piece.
        try {
            out.put("armor", Json.map(
                    "head", itemJson(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD), 39),
                    "chest", itemJson(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST), 38),
                    "legs", itemJson(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS), 37),
                    "feet", itemJson(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET), 36)));
        } catch (Exception ignored) {}
        try {
            var menu = p.containerMenu;
            if (menu != null && menu != p.inventoryMenu) {
                List<Object> cslots = new ArrayList<>();
                for (int i = 0; i < menu.slots.size(); i++) {
                    ItemStack s = menu.slots.get(i).getItem();
                    if (!s.isEmpty()) cslots.add(itemJson(s, i));
                }
                out.put("container", Json.map("slot_count", menu.slots.size(), "slots", cslots,
                        "carried", itemJson(menu.getCarried(), -1)));
            }
        } catch (Exception ignored) {}
        out.put("combat_mode", Json.map("armed", combatArmed, "accuracy_pct", combatArmedAccuracy));
        out.put("main_hand", itemJson(inv.getSelectedItem(), inv.getSelectedSlot()));
        out.put("off_hand", itemJson(p.getOffhandItem(), 40));

        // nearby entities
        double radius = Json.num(params, "entity_radius", 16);
        radius = Math.max(1, Math.min(64, radius));
        AABB box = p.getBoundingBox().inflate(radius);
        List<Object> ents = new ArrayList<>();
        for (Entity e : mc.level.getEntities(p, box, e -> true)) {
            Map<String, Object> em = new LinkedHashMap<>();
            em.put("type", BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString());
            em.put("name", e.getName().getString());
            em.put("distance", p.distanceTo(e));
            em.put("pos", Json.map("x", e.getX(), "y", e.getY(), "z", e.getZ()));
            em.put("uuid", e.getUUID().toString());
            if (e instanceof LivingEntity le) em.put("health", le.getHealth());
            ents.add(em);
        }
        ents.sort((a, b) -> Double.compare(((Number) ((Map<?, ?>) a).get("distance")).doubleValue(), ((Number) ((Map<?, ?>) b).get("distance")).doubleValue()));
        out.put("entities", ents);

        // crosshair target
        out.put("target", targetJson(mc));
        out.put("chat_tail", chatTail((int) Json.num(params, "chat_lines", 20)));
        // G2 HUD text reads (VIS3/VIS4/VIS5): boss bars, titles, scoreboard, tab list.
        out.put("hud", hudTextJson(mc));
        return out;
    }

    private Map<String, Object> targetJson(Minecraft mc) {
        HitResult hit = mc.hitResult;
        if (hit == null) return Json.map("type", "none");
        if (hit instanceof BlockHitResult bhr) {
            BlockPos pos = bhr.getBlockPos();
            BlockState state = mc.level.getBlockState(pos);
            return Json.map("type", "block",
                    "pos", Json.map("x", pos.getX(), "y", pos.getY(), "z", pos.getZ()),
                    "block", BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(),
                    "face", String.valueOf(bhr.getDirection()));
        }
        if (hit instanceof EntityHitResult ehr) {
            Entity e = ehr.getEntity();
            return Json.map("type", "entity",
                    "entity_type", BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString(),
                    "name", e.getName().getString(),
                    "distance", mc.player.distanceTo(e),
                    "pos", Json.map("x", e.getX(), "y", e.getY(), "z", e.getZ()));
        }
        return Json.map("type", "miss");
    }

    @SuppressWarnings("unchecked")
    private List<Object> chatTail(int n) {
        List<Object> out = new ArrayList<>();
        try {
            Minecraft mc = Minecraft.getInstance();
            Field hudField = mc.gui.getClass().getField("hud");
            Object hud = hudField.get(mc.gui);
            Field chatField = hud.getClass().getDeclaredField("chat");
            chatField.setAccessible(true);
            Object chat = chatField.get(hud);
            Field msgField = chat.getClass().getDeclaredField("allMessages");
            msgField.setAccessible(true);
            List<Object> messages = (List<Object>) msgField.get(chat);
            int from = Math.max(0, messages.size() - n);
            for (int i = from; i < messages.size(); i++) {
                Object msg = messages.get(i);
                var contentMethod = msg.getClass().getMethod("content");
                Component c = (Component) contentMethod.invoke(msg);
                out.add(c.getString());
            }
        } catch (Exception e) {
            out.add("<chat unavailable: " + e.getClass().getSimpleName() + ">");
        }
        return out;
    }

    // ================= HUD text reads (G2: VIS3 boss bars, VIS4 titles/action bar, VIS5 scoreboard/tab) =================

    private static Object reflectField(Object target, String name) throws Exception {
        Class<?> c = target.getClass();
        while (c != null) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(target);
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static String compStr(Component c) {
        return c == null ? null : c.getString();
    }

    /**
     * HUD text state, read the way a player sees it: active boss bars (from the
     * boss overlay's live event map), the current title/subtitle and action-bar
     * (overlay) message with their remaining display ticks, every scoreboard
     * display slot that carries an objective (sidebar included) with its top
     * entries in display order, and the tab list (header/footer + listed
     * players with latency/game mode/team). Each section degrades to an
     * "unavailable" note instead of failing the whole state read.
     */
    private Map<String, Object> hudTextJson(Minecraft mc) {
        Map<String, Object> hud = new LinkedHashMap<>();
        Object hudObj = null;
        try { hudObj = mc.gui.hud; } catch (Exception ignored) {}
        if (hudObj == null) {
            hud.put("unavailable", "no hud");
            return hud;
        }

        // VIS3: boss bars
        try {
            Object overlay = reflectField(hudObj, "bossOverlay");
            @SuppressWarnings("unchecked")
            Map<UUID, ?> events = (Map<UUID, ?>) reflectField(overlay, "events");
            List<Object> bars = new ArrayList<>();
            if (events != null) {
                for (Object ev : events.values()) {
                    net.minecraft.world.BossEvent be = (net.minecraft.world.BossEvent) ev;
                    bars.add(Json.map(
                            "id", be.getId().toString(),
                            "name", be.getName().getString(),
                            "progress", be.getProgress(),
                            "color", String.valueOf(be.getColor()),
                            "overlay", String.valueOf(be.getOverlay()),
                            "darken_screen", be.shouldDarkenScreen(),
                            "boss_music", be.shouldPlayBossMusic(),
                            "world_fog", be.shouldCreateWorldFog()));
                }
            }
            hud.put("boss_bars", bars);
        } catch (Exception e) {
            hud.put("boss_bars_unavailable", e.getClass().getSimpleName());
        }

        // VIS4: title / subtitle / action bar
        try {
            Component title = (Component) reflectField(hudObj, "title");
            Component subtitle = (Component) reflectField(hudObj, "subtitle");
            int titleTime = ((Number) reflectField(hudObj, "titleTime")).intValue();
            Component actionBar = (Component) reflectField(hudObj, "overlayMessageString");
            int actionBarTime = ((Number) reflectField(hudObj, "overlayMessageTime")).intValue();
            hud.put("titles", Json.map(
                    "title", compStr(title),
                    "subtitle", compStr(subtitle),
                    "title_time_ticks", titleTime,
                    "action_bar", compStr(actionBar),
                    "action_bar_time_ticks", actionBarTime));
        } catch (Exception e) {
            hud.put("titles_unavailable", e.getClass().getSimpleName());
        }

        // VIS5a: scoreboard display slots (sidebar / list / below_name / team sidebars)
        try {
            var scoreboard = mc.level.getScoreboard();
            Map<String, Object> slots = new LinkedHashMap<>();
            for (net.minecraft.world.scores.DisplaySlot slot
                    : net.minecraft.world.scores.DisplaySlot.values()) {
                var objective = scoreboard.getDisplayObjective(slot);
                if (objective == null) continue;
                List<net.minecraft.world.scores.PlayerScoreEntry> entries =
                        new ArrayList<>(scoreboard.listPlayerScores(objective));
                entries.removeIf(net.minecraft.world.scores.PlayerScoreEntry::isHidden);
                entries.sort((a, b) -> Integer.compare(b.value(), a.value()));
                int total = entries.size();
                if (entries.size() > 15) entries = entries.subList(0, 15); // vanilla sidebar shows top 15
                List<Object> rows = new ArrayList<>();
                for (var e : entries) {
                    String display = null;
                    try {
                        Component d = e.display() != null ? e.display()
                                : e.formatValue(objective.numberFormatOrDefault(
                                        net.minecraft.network.chat.numbers.BlankFormat.INSTANCE));
                        display = compStr(d);
                    } catch (Exception ignored) {}
                    rows.add(Json.map("owner", e.owner(), "value", e.value(), "display", display));
                }
                slots.put(slot.getSerializedName(), Json.map(
                        "objective", objective.getName(),
                        "display_name", objective.getDisplayName().getString(),
                        "render_type", String.valueOf(objective.getRenderType()),
                        "entry_count", total,
                        "entries", rows));
            }
            hud.put("scoreboard", slots);
        } catch (Exception e) {
            hud.put("scoreboard_unavailable", e.getClass().getSimpleName());
        }

        // VIS5b: tab list (header/footer + listed players)
        try {
            Object tabList = reflectField(hudObj, "tabList");
            Map<String, Object> tab = new LinkedHashMap<>();
            tab.put("header", compStr((Component) reflectField(tabList, "header")));
            tab.put("footer", compStr((Component) reflectField(tabList, "footer")));
            List<Object> players = new ArrayList<>();
            Object conn = mc.player == null ? null : mc.player.connection;
            if (conn != null) {
                @SuppressWarnings("unchecked")
                java.util.Set<?> listed = (java.util.Set<?>) reflectField(conn, "listedPlayers");
                List<net.minecraft.client.multiplayer.PlayerInfo> infos = new ArrayList<>();
                if (listed != null) {
                    for (Object o : listed) {
                        if (o instanceof net.minecraft.client.multiplayer.PlayerInfo pi) infos.add(pi);
                    }
                }
                infos.sort((a, b) -> {
                    int c = Integer.compare(a.getTabListOrder(), b.getTabListOrder());
                    return c != 0 ? c : a.getProfile().name().compareToIgnoreCase(b.getProfile().name());
                });
                for (var pi : infos) {
                    String team = null;
                    try {
                        var t = pi.getTeam();
                        if (t != null) team = t.getName();
                    } catch (Exception ignored) {}
                    players.add(Json.map(
                            "name", pi.getProfile().name(),
                            "uuid", pi.getProfile().id().toString(),
                            "display_name", compStr(pi.getTabListDisplayName()),
                            "latency_ms", pi.getLatency(),
                            "gamemode", String.valueOf(pi.getGameMode()),
                            "team", team));
                }
            }
            tab.put("players", players);
            hud.put("tab_list", tab);
        } catch (Exception e) {
            hud.put("tab_list_unavailable", e.getClass().getSimpleName());
        }
        return hud;
    }

    // ================= vision =================

    private void maybeCaptureFrame(Minecraft mc) {
        if (mc.player == null || mc.level == null) return;
        if (tickCount % 2 != 0) return; // ~10 fps at 20 ticks/s
        if (captureInFlight) return;
        captureInFlight = true;
        try {
            Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), img -> {
                try {
                    Frame f = new Frame();
                    f.w = img.getWidth();
                    f.h = img.getHeight();
                    f.pixels = img.getPixelsABGR();
                    f.capturedAtMs = System.currentTimeMillis();
                    synchronized (ring) {
                        ring[ringHead] = f;
                        ringHead = (ringHead + 1) % RING;
                    }
                    lastCaptureAtMs = f.capturedAtMs;
                } catch (Exception e) {
                    IrisBodyMod.LOGGER.debug("[IrisBody] frame store failed", e);
                } finally {
                    captureInFlight = false;
                }
            });
        } catch (Exception e) {
            captureInFlight = false;
        }
    }

    private Map<String, Object> getFrame(Map<String, Object> params) throws Exception {
        long ageWanted = (long) Json.num(params, "age_ms", 0);
        // if nothing fresh enough, wait briefly for the ring to fill
        long deadline = System.currentTimeMillis() + 4000;
        Frame best = null;
        while (System.currentTimeMillis() < deadline) {
            synchronized (ring) {
                long now = System.currentTimeMillis();
                long bestDelta = Long.MAX_VALUE;
                for (Frame f : ring) {
                    if (f == null) continue;
                    long age = now - f.capturedAtMs;
                    long delta = Math.abs(age - ageWanted);
                    if (delta < bestDelta) { bestDelta = delta; best = f; }
                }
            }
            if (best != null && System.currentTimeMillis() - best.capturedAtMs < 3000) break;
            Thread.sleep(100);
        }
        if (best == null) throw new IllegalStateException("no frame captured yet (not in world?)");
        byte[] png = encodePng(best);
        return Json.map(
                "width", best.w, "height", best.h,
                "age_ms", System.currentTimeMillis() - best.capturedAtMs,
                "captured_at_ms", best.capturedAtMs,
                "png_base64", Base64.getEncoder().encodeToString(png));
    }

    private byte[] encodePng(Frame f) throws Exception {
        BufferedImage bi = new BufferedImage(f.w, f.h, BufferedImage.TYPE_INT_ARGB);
        int[] argb = new int[f.pixels.length];
        for (int i = 0; i < f.pixels.length; i++) {
            int abgr = f.pixels[i];
            int a = (abgr >>> 24) & 0xFF, b = (abgr >>> 16) & 0xFF, g = (abgr >>> 8) & 0xFF, r = abgr & 0xFF;
            argb[i] = (a << 24) | (r << 16) | (g << 8) | b;
        }
        bi.setRGB(0, 0, f.w, f.h, argb, 0, f.w);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(bi, "png", baos);
        return baos.toByteArray();
    }

    // kept for debugging: dump a frame to disk
    @SuppressWarnings("unused")
    private void dumpFrame(Frame f, String name) throws Exception {
        File tmp = File.createTempFile(name, ".png");
        Files.write(tmp.toPath(), encodePng(f));
        IrisBodyMod.LOGGER.info("[IrisBody] frame dumped to {}", tmp);
    }
}
