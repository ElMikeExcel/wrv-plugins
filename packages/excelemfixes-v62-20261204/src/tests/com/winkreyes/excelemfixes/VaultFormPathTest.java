package com.winkreyes.excelemfixes;

import excelemfixes.gearsets.vault.FormCallbackDispatch;

import java.util.ArrayList;
import java.util.List;

/**
 * Regression suite for Finding F2 (v52, Dec 3, 2026): the Bedrock
 * Vault pick threw IllegalStateException because the Cumulus
 * form-response callback runs on Geyser's async NetherNet thread
 * and VaultService.pick called player.closeInventory() (and, further
 * down the same path, inventory reads and ClaimRouter's
 * Bukkit.dispatchCommand) off the Bukkit main thread.
 *
 * The fix routes every form callback through FormCallbackDispatch
 * (VaultForms) and re-dispatches VaultService.pick itself onto the
 * main thread when entered off-thread. This suite pins the seam:
 * an off-thread (form-path) callback must NOT execute its body
 * inline - it must be handed to the scheduler exactly once, and
 * the body must run exactly once when the scheduler runs it. An
 * on-thread (Java GUI) callback runs inline with no scheduler hop.
 */
public final class VaultFormPathTest {
    static int passed, failed;
    static void check(boolean cond, String label) {
        if (cond) { passed++; } else { failed++; System.out.println("FAIL: " + label); }
    }

    public static void main(String[] args) {
        // --- F2 shape: form callback arrives OFF the main thread ---
        List<Runnable> scheduled = new ArrayList<>();
        int[] bodyRuns = {0};
        boolean inline = FormCallbackDispatch.dispatch(false, scheduled::add, () -> bodyRuns[0]++);
        check(!inline, "off-thread form callback does not run inline");
        check(bodyRuns[0] == 0, "off-thread form callback body has not run before the scheduler hop");
        check(scheduled.size() == 1, "off-thread form callback is scheduled exactly once");
        // Simulate the Bukkit scheduler running the hop on the main thread.
        scheduled.get(0).run();
        check(bodyRuns[0] == 1, "scheduled form callback body runs exactly once on the main thread");

        // --- Java GUI shape: callback already ON the main thread ---
        List<Runnable> scheduledSync = new ArrayList<>();
        int[] syncRuns = {0};
        boolean inlineSync = FormCallbackDispatch.dispatch(true, scheduledSync::add, () -> syncRuns[0]++);
        check(inlineSync, "on-thread callback runs inline");
        check(syncRuns[0] == 1, "on-thread callback body ran exactly once");
        check(scheduledSync.isEmpty(), "on-thread callback takes no scheduler hop");

        // --- Order preservation: boss-form then piece-form callbacks ---
        List<Runnable> queue = new ArrayList<>();
        List<String> order = new ArrayList<>();
        FormCallbackDispatch.dispatch(false, queue::add, () -> order.add("boss"));
        FormCallbackDispatch.dispatch(false, queue::add, () -> order.add("piece-pick"));
        check(order.isEmpty(), "queued form callbacks run in no order before the hop");
        for (Runnable r : queue) r.run();
        check(order.equals(List.of("boss", "piece-pick")),
                "queued form callbacks preserve submission order, got " + order);

        System.out.println("VaultFormPathTest: " + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
}
