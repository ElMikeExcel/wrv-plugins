import excelemfixes.bedrockabilities.SwapVault;

import java.util.List;

/**
 * The swap vault's bookkeeping (ExcelEMFixes v35,
 * bedrock-abilities): store/restore round-trips over empty,
 * full and mixed slots, the overflow path and its restore
 * order, restore idempotence, and the double-store refusal
 * that keeps real stacks in exactly one place at a time.
 * String handles stand in for ItemStacks.
 */
public final class SwapVaultTest {

    public static void run() {
        System.out.println("== SwapVaultTest ==");
        roundTrips();
        overflowOrder();
        idempotence();
        guards();
        persistenceShape();
    }

    private static void roundTrips() {
        SwapVault<String> full = new SwapVault<>();
        Check.ok(full.store("sword", "pick", "food", 100L), "store of three stacks lands");
        Check.ok(full.isEngaged(), "vault engaged after store");
        SwapVault.RestorePlan<String> plan = full.planRestore();
        Check.eq(List.of("sword", "pick", "food"), plan.slotStacks(),
                "full round-trip returns the three stacks in position order");
        Check.eq(List.of(), plan.overflowStacks(), "no overflow in normal play");
        Check.ok(!full.isEngaged(), "vault empty after the restore plan");

        SwapVault<String> empty = new SwapVault<>();
        empty.store(null, null, null, 0L);
        SwapVault.RestorePlan<String> emptyPlan = empty.planRestore();
        Check.eq(3, emptyPlan.slotStacks().size(), "empty store still plans three slots");
        Check.ok(emptyPlan.slotStacks().stream().allMatch(s -> s == null),
                "empty slots restore as the same empties - no phantom items");

        SwapVault<String> mixed = new SwapVault<>();
        mixed.store(null, "sigil", null, 5L);
        Check.eq("sigil", mixed.originalAt(1), "a real item in slot 2 reads back");
        Check.eq(null, mixed.originalAt(0), "an empty slot 1 reads back empty");
        SwapVault.RestorePlan<String> mixedPlan = mixed.planRestore();
        Check.eq("sigil", mixedPlan.slotStacks().get(1),
                "mixed round-trip keeps the middle stack in position");
    }

    private static void overflowOrder() {
        SwapVault<String> vault = new SwapVault<>();
        vault.store("a", "b", "c", 1L);
        vault.addOverflow("intruder-1");
        vault.addOverflow("intruder-2");
        SwapVault.RestorePlan<String> plan = vault.planRestore();
        Check.eq(List.of("a", "b", "c"), plan.slotStacks(),
                "originals restore to slots 1-3 first");
        Check.eq(List.of("intruder-1", "intruder-2"), plan.overflowStacks(),
                "overflow restores after the originals, in rescue order");
    }

    private static void idempotence() {
        SwapVault<String> vault = new SwapVault<>();
        vault.store("x", null, "z", 7L);
        vault.planRestore();
        SwapVault.RestorePlan<String> second = vault.planRestore();
        Check.ok(second.slotStacks().stream().allMatch(s -> s == null),
                "a second restore plan is empty - restore is idempotent");
        Check.eq(List.of(), second.overflowStacks(),
                "a second restore plan has no overflow");

        SwapVault<String> cleared = new SwapVault<>();
        cleared.store("x", "y", "z", 7L);
        cleared.clear();
        Check.ok(!cleared.isEngaged(), "clear drops the vault (the death path)");
        Check.ok(cleared.planRestore().slotStacks().stream().allMatch(s -> s == null),
                "nothing restores after a clear - the drops carried the items");
    }

    private static void guards() {
        SwapVault<String> vault = new SwapVault<>();
        Check.ok(vault.store("a", "b", "c", 1L), "first store lands");
        Check.ok(!vault.store("d", "e", "f", 2L),
                "a double store is refused - real stacks live in exactly one place");
        Check.eq("a", vault.originalAt(0), "the refused store changed nothing");
        vault.addOverflow(null);
        Check.eq(List.of(), vault.overflow(), "a null overflow add is ignored");
        Check.eq(null, vault.originalAt(9), "an out-of-range read is empty, not an error");
        Check.eq(null, new SwapVault<String>().originalAt(0),
                "an unengaged vault reads empty");
    }

    private static void persistenceShape() {
        SwapVault<String> source = new SwapVault<>();
        source.store("sword", null, "food", 4242L);
        source.addOverflow("rescued");
        SwapVault<String> loaded = new SwapVault<>();
        loaded.load(source.originals(), source.overflow(),
                source.engagedAtTick(), source.formatVersion());
        Check.ok(loaded.isEngaged(), "a loaded vault is engaged (crash recovery)");
        Check.eq(4242L, loaded.engagedAtTick(), "the engage tick survives the round-trip");
        SwapVault.RestorePlan<String> plan = loaded.planRestore();
        Check.eq("sword", plan.slotStacks().get(0), "loaded original 1 restores");
        Check.eq(null, plan.slotStacks().get(1), "loaded empty slot restores empty");
        Check.eq("food", plan.slotStacks().get(2), "loaded original 3 restores");
        Check.eq(List.of("rescued"), plan.overflowStacks(), "loaded overflow restores");

        SwapVault<String> shortLoad = new SwapVault<>();
        shortLoad.load(List.of("only"), null, 0L, 1);
        Check.eq(3, shortLoad.planRestore().slotStacks().size(),
                "a short persisted list still plans three slots");
    }
}
