package com.excelmc.irisbody;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A timed list of body actions, scheduled on the client tick.
 *
 * The controller sends the whole list once (run_sequence). Each client tick,
 * BodyCore calls tick(); steps whose time has come run in that tick, in list
 * order, on the client thread. Nothing in a running sequence crosses the
 * network or the 50 ms key ticker, so its timing is the game's own timing.
 *
 * Step fields
 *   op      keys | attack | use | look | look_at | hotbar | wait_until
 *   delay   whole client ticks after the previous step finished (0 = same tick)
 *   keys    {"sneak": true, ...} for op keys; only the named keys change
 *   yaw, pitch            for op look
 *   x, y, z               for op look_at
 *   slot    0..8          for op hotbar
 *   cond    falling | on_ground | sprinting | not_sprinting | charge
 *   min     0..1          for cond charge
 *   timeout ticks to wait for cond before the sequence fails
 *
 * Limits: 1..64 steps; all delays plus all timeouts at most 1200 ticks (60 s).
 * When the sequence ends for any reason (done, failed, cancelled) every key
 * this body can hold is released.
 *
 * This class has no Minecraft imports. BodyCore supplies a Body adapter.
 */
public final class Sequence {

    /** What a sequence needs from the game. All calls are on the client thread. */
    public interface Body {
        boolean inWorld();
        boolean screenOpen();
        void setKey(String key, boolean down);   // forward back left right jump sneak sprint attack use
        void releaseAllKeys();
        String attack();                         // one click at the crosshair; returns what it hit
        String use();
        void look(float yaw, float pitch);
        void lookAt(double x, double y, double z);
        void hotbar(int slot);
        boolean onGround();
        boolean falling();
        boolean sprinting();
        double charge();                         // attack strength 0..1
        long gameTime();
    }

    public static final int MAX_STEPS = 64;
    public static final int MAX_TICKS = 1200;
    static final Set<String> KEYS = Set.of("forward", "back", "left", "right", "jump", "sneak", "sprint", "attack", "use");
    static final Set<String> OPS = Set.of("keys", "attack", "use", "look", "look_at", "hotbar", "wait_until");
    static final Set<String> CONDS = Set.of("falling", "on_ground", "sprinting", "not_sprinting", "charge");

    private static final class Step {
        String op; int delay;
        Map<String, Boolean> keys; float yaw, pitch; double x, y, z; int slot;
        String cond; double min; int timeout;
    }

    public final int id;
    private final List<Step> steps;
    private final List<Map<String, Object>> trace = new ArrayList<>();
    private String status = "running";
    private String detail = "";
    private int tick = -1;          // ticks since start; first tick() call is tick 0
    private int next = 0;           // index of the next step to run
    private int dueTick = 0;        // tick at which steps[next] may run
    private int waitStarted = -1;   // tick a wait_until began waiting

    private Sequence(int id, List<Step> steps) {
        this.id = id;
        this.steps = steps;
        this.dueTick = steps.get(0).delay;
    }

    // ---------------------------------------------------------------- parse

    /** Builds a sequence from run_sequence params, or throws IllegalArgumentException naming the problem. */
    @SuppressWarnings("unchecked")
    public static Sequence parse(int id, Map<String, Object> params) {
        Object raw = params == null ? null : params.get("steps");
        if (!(raw instanceof List)) throw new IllegalArgumentException("steps must be a list");
        List<Object> list = (List<Object>) raw;
        if (list.isEmpty()) throw new IllegalArgumentException("steps is empty");
        if (list.size() > MAX_STEPS) throw new IllegalArgumentException("more than " + MAX_STEPS + " steps");
        List<Step> out = new ArrayList<>();
        long budget = 0;
        for (int i = 0; i < list.size(); i++) {
            if (!(list.get(i) instanceof Map)) throw new IllegalArgumentException("step " + i + " is not an object");
            Map<String, Object> m = (Map<String, Object>) list.get(i);
            Step s = new Step();
            s.op = str(m, "op", i);
            if (!OPS.contains(s.op)) throw new IllegalArgumentException("step " + i + ": unknown op " + s.op);
            s.delay = intIn(m, "delay", 0, 0, MAX_TICKS, i);
            budget += s.delay;
            switch (s.op) {
                case "keys": {
                    Object k = m.get("keys");
                    if (!(k instanceof Map) || ((Map<String, Object>) k).isEmpty())
                        throw new IllegalArgumentException("step " + i + ": keys must name at least one key");
                    s.keys = new LinkedHashMap<>();
                    for (Map.Entry<String, Object> e : ((Map<String, Object>) k).entrySet()) {
                        if (!KEYS.contains(e.getKey()))
                            throw new IllegalArgumentException("step " + i + ": unknown key " + e.getKey());
                        if (!(e.getValue() instanceof Boolean))
                            throw new IllegalArgumentException("step " + i + ": key " + e.getKey() + " must be true or false");
                        s.keys.put(e.getKey(), (Boolean) e.getValue());
                    }
                    break;
                }
                case "look":
                    s.yaw = (float) num(m, "yaw", i, true);
                    s.pitch = (float) Math.max(-90, Math.min(90, num(m, "pitch", i, true)));
                    break;
                case "look_at":
                    s.x = num(m, "x", i, true); s.y = num(m, "y", i, true); s.z = num(m, "z", i, true);
                    break;
                case "hotbar":
                    s.slot = intIn(m, "slot", -1, 0, 8, i);
                    break;
                case "wait_until":
                    s.cond = str(m, "cond", i);
                    if (!CONDS.contains(s.cond)) throw new IllegalArgumentException("step " + i + ": unknown cond " + s.cond);
                    if (s.cond.equals("charge")) {
                        s.min = num(m, "min", i, true);
                        if (s.min < 0 || s.min > 1) throw new IllegalArgumentException("step " + i + ": min must be 0..1");
                    }
                    s.timeout = intIn(m, "timeout", -1, 1, MAX_TICKS, i);
                    budget += s.timeout;
                    break;
                default: break; // attack, use: no fields
            }
            out.add(s);
        }
        if (budget > MAX_TICKS)
            throw new IllegalArgumentException("delays and timeouts add up to " + budget + " ticks; the limit is " + MAX_TICKS);
        return new Sequence(id, out);
    }

    private static String str(Map<String, Object> m, String k, int i) {
        Object v = m.get(k);
        if (!(v instanceof String)) throw new IllegalArgumentException("step " + i + ": " + k + " is required");
        return (String) v;
    }

    private static double num(Map<String, Object> m, String k, int i, boolean required) {
        Object v = m.get(k);
        if (!(v instanceof Number)) {
            if (required) throw new IllegalArgumentException("step " + i + ": " + k + " must be a number");
            return 0;
        }
        double d = ((Number) v).doubleValue();
        if (Double.isNaN(d) || Double.isInfinite(d)) throw new IllegalArgumentException("step " + i + ": " + k + " is not finite");
        return d;
    }

    private static int intIn(Map<String, Object> m, String k, int def, int lo, int hi, int i) {
        Object v = m.get(k);
        if (v == null) {
            if (def < lo) throw new IllegalArgumentException("step " + i + ": " + k + " is required");
            return def;
        }
        if (!(v instanceof Number)) throw new IllegalArgumentException("step " + i + ": " + k + " must be a whole number");
        double d = ((Number) v).doubleValue();
        if (d != Math.rint(d) || d < lo || d > hi)
            throw new IllegalArgumentException("step " + i + ": " + k + " must be a whole number " + lo + ".." + hi);
        return (int) d;
    }

    // ---------------------------------------------------------------- run

    /** Call once per client tick, at the start of the tick, on the client thread. */
    public void tick(Body b) {
        if (!status.equals("running")) return;
        tick++;
        if (!b.inWorld()) { finish(b, "failed", "left the world"); return; }
        if (tick > MAX_TICKS) { finish(b, "failed", "ran past " + MAX_TICKS + " ticks"); return; }
        while (next < steps.size() && tick >= dueTick) {
            Step s = steps.get(next);
            String result;
            if (s.op.equals("wait_until")) {
                if (waitStarted < 0) waitStarted = tick;
                if (!condMet(s, b)) {
                    if (tick - waitStarted >= s.timeout) {
                        record(next, s, b, "timed out waiting for " + s.cond);
                        finish(b, "failed", "step " + next + ": " + s.cond + " not seen within " + s.timeout + " ticks");
                    }
                    return; // keep waiting; later steps are held back
                }
                result = s.cond + " after " + (tick - waitStarted) + " ticks";
                waitStarted = -1;
            } else {
                result = perform(s, b);
            }
            record(next, s, b, result);
            next++;
            if (next < steps.size()) dueTick = tick + steps.get(next).delay;
        }
        if (next >= steps.size()) finish(b, "done", "");
    }

    private boolean condMet(Step s, Body b) {
        switch (s.cond) {
            case "falling": return b.falling();
            case "on_ground": return b.onGround();
            case "sprinting": return b.sprinting();
            case "not_sprinting": return !b.sprinting();
            case "charge": return b.charge() >= s.min;
            default: return false;
        }
    }

    private String perform(Step s, Body b) {
        switch (s.op) {
            case "keys":
                for (Map.Entry<String, Boolean> e : s.keys.entrySet()) b.setKey(e.getKey(), e.getValue());
                return b.screenOpen() ? "keys set (a screen is open, so the game ignores them)" : "keys set";
            case "attack": return "attack: " + b.attack();
            case "use": return "use: " + b.use();
            case "look": b.look(s.yaw, s.pitch); return "look";
            case "look_at": b.lookAt(s.x, s.y, s.z); return "look_at";
            case "hotbar": b.hotbar(s.slot); return "hotbar " + s.slot;
            default: return "skipped";
        }
    }

    private void record(int i, Step s, Body b, String result) {
        Map<String, Object> t = new LinkedHashMap<>();
        t.put("step", i);
        t.put("op", s.op);
        t.put("tick", tick);
        t.put("game_time", b.gameTime());
        t.put("on_ground", b.onGround());
        t.put("sprinting", b.sprinting());
        t.put("charge", Math.round(b.charge() * 1000) / 1000.0);
        t.put("result", result);
        trace.add(t);
    }

    private void finish(Body b, String st, String why) {
        status = st;
        detail = why;
        b.releaseAllKeys();
    }

    /** Stops a running sequence and releases its keys. */
    public void cancel(Body b, String why) {
        if (status.equals("running")) finish(b, "cancelled", why);
    }

    public String status() { return status; }

    public boolean running() { return status.equals("running"); }

    /** What sequence_status returns. */
    public Map<String, Object> report() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("id", id);
        r.put("status", status);
        r.put("detail", detail);
        r.put("ticks", Math.max(tick, 0));
        r.put("steps_done", next);
        r.put("steps_total", steps.size());
        r.put("trace", new ArrayList<>(trace));
        return r;
    }
}
