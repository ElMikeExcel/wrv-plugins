package com.winkreyes.excelemfixes;

import excelemfixes.gearsets.vault.VaultConfirmFlow;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Regression suite for ExcelEMFixes v53 (Dec 3, 2026, Mike's
 * direct): the Vault on Bedrock uses the SAME chest GUI as Java
 * (the Cumulus form path for /vault is dropped entirely), and the
 * pick flow gains a CONFIRM step on both platforms.
 *
 * Pins three things:
 * 1. Form-path removal - VaultForms.java is gone and no Vault
 *    source references the form path (checked against the actual
 *    source files, the same evidence style as the filed grep).
 * 2. Confirm flow - a begun pick spends/delivers NOTHING until
 *    confirm() releases it, confirm() releases exactly once, and
 *    Back (cancel) leaves nothing confirmable.
 * 3. Real-stack lore preservation - VaultService.displayStack
 *    returns the real EliteMobs stack untouched (its source
 *    segment contains no name/lore rewriting), while the labelled
 *    fallback is a separate method.
 */
public final class VaultChestConfirmTest {
    static int passed, failed;
    static void check(boolean cond, String label) {
        if (cond) { passed++; } else { failed++; System.out.println("FAIL: " + label); }
    }

    public static void main(String[] args) throws Exception {
        Path vaultDir = Path.of("src/src/excelemfixes/gearsets/vault");

        // --- 1. Form-path removal (source evidence) ---
        check(!Files.exists(vaultDir.resolve("VaultForms.java")),
                "VaultForms.java is deleted");
        String service = Files.readString(vaultDir.resolve("VaultService.java"));
        for (String token : List.of("VaultForms", "Cumulus", "sendForm",
                "SimpleForm", "isBedrockPlayer", "openBossForm")) {
            check(!service.contains(token),
                    "VaultService has no form-path token: " + token);
        }
        StringBuilder allVault = new StringBuilder();
        try (var stream = Files.list(vaultDir)) {
            for (Path f : stream.sorted().toList()) {
                if (f.getFileName().toString().endsWith(".java")) {
                    allVault.append(Files.readString(f)).append('\n');
                }
            }
        }
        for (String token : List.of("Cumulus", "SimpleForm", "VaultForms")) {
            check(!allVault.toString().contains(token),
                    "vault package has no form-path token: " + token);
        }
        check(service.contains("openConfirmGui"),
                "VaultService opens the confirm GUI");
        check(service.contains("EmVaultItems.realStack"),
                "VaultService renders real EliteMobs stacks");

        // --- 3. Lore preservation (structural pin on displayStack) ---
        int dStart = service.indexOf("private ItemStack displayStack");
        int dEnd = service.indexOf("private ItemStack fallbackStack");
        check(dStart >= 0 && dEnd > dStart, "displayStack/fallbackStack methods present in order");
        String displaySeg = service.substring(dStart, dEnd);
        check(displaySeg.contains("return real.clone();"),
                "displayStack returns the real stack");
        check(!displaySeg.contains("setDisplayName") && !displaySeg.contains("setLore"),
                "displayStack never rewrites the real stack's name or lore");
        String fallbackSeg = service.substring(dEnd,
                service.indexOf("private static String itemFileFor"));
        check(fallbackSeg.contains("setDisplayName") && fallbackSeg.contains("entry.label()"),
                "fallback placeholder is labelled with the piece name");

        // --- 2. Confirm flow: no spend before Confirm ---
        VaultConfirmFlow flow = new VaultConfirmFlow();
        check(flow.confirm() == null, "confirm with nothing begun releases nothing");
        flow.begin(new VaultConfirmFlow.PendingPick("set-a", 0, "Crown"));
        check(flow.hasPending(), "begin arms a pending pick");
        check(flow.pending() != null && flow.pending().slot() == 0,
                "pending pick is the tapped piece (peek does not release it)");
        VaultConfirmFlow.PendingPick released = flow.confirm();
        check(released != null && released.setId().equals("set-a") && released.slot() == 0,
                "Confirm releases the pending pick for the pick/spend path");
        check(flow.confirm() == null, "a second Confirm releases nothing (no double spend)");
        check(!flow.hasPending(), "flow is empty after Confirm");

        // --- Back spends nothing ---
        VaultConfirmFlow flow2 = new VaultConfirmFlow();
        flow2.begin(new VaultConfirmFlow.PendingPick("set-a", 2, "Leggings"));
        VaultConfirmFlow.PendingPick cancelled = flow2.cancel();
        check(cancelled != null && cancelled.slot() == 2, "Back reports the cancelled pick");
        check(flow2.confirm() == null, "after Back, Confirm releases nothing - no spend");
        check(!flow2.hasPending(), "flow is empty after Back");

        // --- A new tap replaces the pending pick ---
        VaultConfirmFlow flow3 = new VaultConfirmFlow();
        flow3.begin(new VaultConfirmFlow.PendingPick("set-a", 0, "Crown"));
        flow3.begin(new VaultConfirmFlow.PendingPick("set-a", 3, "Boots"));
        VaultConfirmFlow.PendingPick r3 = flow3.confirm();
        check(r3 != null && r3.slot() == 3, "Confirm releases the latest tapped piece only");

        // --- Confirm screen layout + text ---
        check(VaultConfirmFlow.actionForSlot(VaultConfirmFlow.CONFIRM_SLOT)
                        == VaultConfirmFlow.SlotAction.CONFIRM,
                "confirm slot maps to CONFIRM");
        check(VaultConfirmFlow.actionForSlot(VaultConfirmFlow.BACK_SLOT)
                        == VaultConfirmFlow.SlotAction.BACK,
                "back slot maps to BACK");
        check(VaultConfirmFlow.actionForSlot(VaultConfirmFlow.DISPLAY_SLOT)
                        == VaultConfirmFlow.SlotAction.IGNORE,
                "display slot is inert");
        check(VaultConfirmFlow.actionForSlot(0) == VaultConfirmFlow.SlotAction.IGNORE
                        && VaultConfirmFlow.actionForSlot(26) == VaultConfirmFlow.SlotAction.IGNORE,
                "filler slots are inert");
        String text = VaultConfirmFlow.confirmText("Drowned King's Crown", "Drowned King");
        check(text.contains("Drowned King's Crown") && text.contains("spends 30 banked"),
                "confirm text names the piece and the 30-kill spend: " + text);

        System.out.println("VaultChestConfirmTest: " + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
}
