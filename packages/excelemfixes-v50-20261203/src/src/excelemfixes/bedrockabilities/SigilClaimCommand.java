package excelemfixes.bedrockabilities;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * /classsigil - the Class Sigil claim (ExcelEMFixes v38, Mike's
 * Nov 29, 2026 ruling: the sigil is a FREE claim for anyone who
 * has an EliteMobs class, in both shops).
 *
 * <p>Three doors, one flow - the pack's arm/confirm shape, minus
 * money (the claim is free; nothing in this flow touches an
 * economy):
 * <ul>
 *   <li>{@code classsigil claim %player_name%} run by CONSOLE is
 *       the ExcelShops delivery template: tapping the sigil in
 *       the shop's EliteMobs tab (Java GUI or Bedrock form) ends
 *       here after ExcelShops' own guarded review.</li>
 *   <li>{@code classsigil claim npc} run AS THE PLAYER is the
 *       Adventurer's Guild vendor NPC's interaction command
 *       (EliteMobs runs NPC commands as the interacting
 *       player).</li>
 *   <li>{@code classsigil claim} typed by a player directly is
 *       the same door without a shop in front of it.</li>
 * </ul>
 * Arming delivers nothing: it opens a 30-second review
 * (SigilClaimMachine) the player confirms with
 * {@code /classsigil confirm}. The gate (SigilClaimGate) is
 * evaluated at arm AND at confirm: class held (the module
 * gateway's ClassView - the same determination the gesture and
 * swap legs use) and no sigil possessed (inventory + armor +
 * offhand + ender chest), so a lost sigil can be re-claimed and
 * duplicates cannot be farmed. Delivery is a fresh registry
 * stack from ExcelItems; a full inventory refuses BEFORE
 * delivery, so a claim never half-delivers.
 */
public final class SigilClaimCommand implements CommandExecutor {

    private final BedrockAbilitiesModule module;

    SigilClaimCommand(BedrockAbilitiesModule module) {
        this.module = module;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command,
                             String label, String[] args) {
        if (args.length < 1) {
            sender.sendMessage("Usage: /classsigil claim, then "
                    + "/classsigil confirm.");
            return true;
        }
        switch (args[0].toLowerCase(java.util.Locale.ROOT)) {
            case "claim" -> handleClaim(sender, args);
            case "confirm" -> handleConfirm(sender);
            default -> sender.sendMessage("Usage: /classsigil claim, then "
                    + "/classsigil confirm.");
        }
        return true;
    }

    private void handleClaim(CommandSender sender, String[] args) {
        Player target;
        boolean viaConsole = false;
        if (sender instanceof Player player) {
            if (args.length >= 2 && !args[1].equalsIgnoreCase("npc")) {
                player.sendMessage("Usage: /classsigil claim");
                return;
            }
            target = player;
        } else {
            if (args.length < 2) {
                sender.sendMessage("Usage: classsigil claim <player>");
                return;
            }
            target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                sender.sendMessage("Class Sigil claim: player not online: "
                        + args[1]);
                return;
            }
            viaConsole = true;
        }
        SigilClaimGate.Decision decision = module.claimGate(target);
        if (decision != SigilClaimGate.Decision.OK) {
            target.sendMessage(refusalLine(decision));
            if (viaConsole) {
                sender.sendMessage("Class Sigil claim for "
                        + target.getName() + " refused: " + decision);
            }
            return;
        }
        module.claimMachine().arm(target.getUniqueId(),
                System.currentTimeMillis());
        target.sendMessage("Class Sigil - free claim.");
        target.sendMessage("Yours because you have a class, and you "
                + "don't carry one yet.");
        target.sendMessage("Type /classsigil confirm within 30 seconds "
                + "to take it.");
        if (viaConsole) {
            sender.sendMessage("Class Sigil claim review armed for "
                    + target.getName() + ".");
        }
    }

    private void handleConfirm(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only a player can confirm a Class "
                    + "Sigil claim.");
            return;
        }
        SigilClaimMachine.ConfirmState state = module.claimMachine()
                .consume(player.getUniqueId(), System.currentTimeMillis());
        switch (state) {
            case NOT_ARMED -> player.sendMessage("You have no Class Sigil "
                    + "claim to confirm. Claim one in the shop's EliteMobs "
                    + "tab or at the guild vendor first.");
            case EXPIRED -> player.sendMessage("That claim expired. Start "
                    + "the claim again - it only takes a moment.");
            case READY -> deliver(player);
        }
    }

    /** Confirm-time gate re-check, then delivery. */
    private void deliver(Player player) {
        SigilClaimGate.Decision decision = module.claimGate(player);
        if (decision != SigilClaimGate.Decision.OK) {
            player.sendMessage(refusalLine(decision));
            return;
        }
        if (player.getInventory().firstEmpty() == -1) {
            player.sendMessage("Your inventory is full. Make room, then "
                    + "claim again.");
            return;
        }
        ItemStack stack = module.createSigil();
        if (stack == null) {
            player.sendMessage(refusalLine(
                    SigilClaimGate.Decision.UNAVAILABLE));
            module.logger().warning("bedrock-abilities: Class Sigil "
                    + "delivery failed for " + player.getName()
                    + " (ExcelItems returned no stack).");
            return;
        }
        java.util.Map<Integer, ItemStack> leftover =
                player.getInventory().addItem(stack);
        if (!leftover.isEmpty()) {
            // Unreachable after the firstEmpty check unless the
            // inventory changed mid-tick; nothing was delivered.
            player.sendMessage("Your inventory filled up. Make room, "
                    + "then claim again.");
            return;
        }
        module.logger().info("bedrock-abilities: Class Sigil claimed by "
                + player.getName() + ".");
        player.sendMessage("Class Sigil claimed. Hold it and click to "
                + "cast your class abilities - or keep using /abilities.");
    }

    private static String refusalLine(SigilClaimGate.Decision decision) {
        return switch (decision) {
            case DISABLED -> "Class Sigil claims are turned off on "
                    + "this server.";
            case UNAVAILABLE -> "Class Sigil claims are unavailable "
                    + "right now. Try again in a bit.";
            case NO_CLASS -> "You need an EliteMobs class to claim a "
                    + "Class Sigil. Choose a class first, then come back.";
            case ALREADY_OWNED -> "You already have a Class Sigil. One "
                    + "is all you need - if you lose it, you can claim "
                    + "another here.";
            case OK -> "";
        };
    }
}
