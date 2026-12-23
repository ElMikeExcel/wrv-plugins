package excelemfixes.gearsets.vault;

import excelemfixes.gearsets.GearSetDef;

import java.util.List;

/**
 * The Vault selection box as DATA (one model, two renderers -
 * the Java chest GUI and the Bedrock form both render exactly
 * this, so the two platforms can never drift): one row per
 * farmable set whose boss the player has banked kills for, plus
 * one entry per missing piece of the opened boss's set.
 */
public final class VaultMenuModel {

    private VaultMenuModel() {}

    public record BossRow(String setId, String setDisplayName, String bossName,
                          int bankedKills, VaultPolicy.Gate gate) {
        public boolean openable() { return gate == VaultPolicy.Gate.OPEN; }
        public String label() {
            String base = bossName + " - " + setDisplayName + " (" + bankedKills
                    + "/" + VaultPolicy.PICK_COST + " kills banked)";
            return switch (gate) {
                case OPEN -> base + " - pick a missing piece";
                case NOT_VAULT_DAY -> base + " - the Vault opens Wednesday and Sunday";
                case NOT_ENOUGH_KILLS -> base + " - keep farming this boss";
                case SET_COMPLETE -> base + " - set complete, nothing missing";
                case SET_INACTIVE -> base + " - this pack is not released yet";
            };
        }
    }

    public record PieceEntry(String setId, int slot, String pieceName) {
        public String label() { return pieceName; }
    }

    /** Slot display names for menu text, HEAD..FEET. */
    public static String slotName(int slot) {
        return switch (slot) {
            case 0 -> "Helmet";
            case 1 -> "Chestplate";
            case 2 -> "Leggings";
            case 3 -> "Boots";
            default -> "Piece";
        };
    }

    /** Missing-piece entries for one opened set, in slot order. */
    public static List<PieceEntry> pieceEntries(GearSetDef def, List<Integer> missingSlots) {
        if (def == null || missingSlots == null) return List.of();
        return missingSlots.stream().sorted()
                .map(slot -> new PieceEntry(def.id(), slot,
                        slotName(slot) + ": " + def.pieceNames().get(slot)))
                .toList();
    }
}
