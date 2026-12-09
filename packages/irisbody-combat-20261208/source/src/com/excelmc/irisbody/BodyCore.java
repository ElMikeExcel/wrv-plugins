package com.excelmc.irisbody;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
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
                case "click_slot": return ok(onMain(() -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.player == null || mc.gameMode == null) throw new IllegalStateException("not in world");
                    var menu = mc.player.containerMenu;
                    if (menu == null || menu == mc.player.inventoryMenu) throw new IllegalStateException("no container open");
                    int slot = (int) Json.num(params, "slot", -1);
                    int button = (int) Json.num(params, "button", 0);
                    if (slot < 0 || slot >= menu.slots.size()) throw new IllegalArgumentException("slot out of range: " + slot);
                    mc.gameMode.handleContainerInput(menu.containerId, slot, button,
                            net.minecraft.world.inventory.ContainerInput.PICKUP, mc.player);
                    return Json.map("clicked", slot);
                }));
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
                case "select_hotbar": return ok(onMain(() -> selectHotbar(params)));
                case "equip": return ok(onMain(() -> equip(params)));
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
        boolean moving = kFwd || kBack || kLeft || kRight || kJump || kAttack || kUse
                || (reflex != null && reflex.status.equals("running"))
                || (combat != null && combat.status.equals("running"));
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
        clearMoveKeys();
        kAttack = kUse = false;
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
        return Json.map("slot", slot, "empty", false,
                "id", BuiltInRegistries.ITEM.getKey(s.getItem()).toString(),
                "count", s.getCount(),
                "name", s.getHoverName().getString());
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
        out.put("xp_level", p.experienceLevel);
        out.put("xp_progress", p.experienceProgress);
        out.put("on_ground", p.onGround());
        out.put("sprinting", p.isSprinting());
        try { out.put("gamemode", String.valueOf(mc.gameMode.getPlayerMode())); } catch (Exception ignored) {}
        try { out.put("dimension", mc.level.dimension().identifier().toString()); } catch (Exception e) { out.put("dimension", String.valueOf(mc.level.dimension())); }
        out.put("day_time", mc.level.getDefaultClockTime());
        out.put("game_time", mc.level.getOverworldClockTime());

        var inv = p.getInventory();
        out.put("selected_slot", inv.getSelectedSlot());
        List<Object> items = new ArrayList<>();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty()) items.add(itemJson(s, i));
        }
        out.put("inventory", items);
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
