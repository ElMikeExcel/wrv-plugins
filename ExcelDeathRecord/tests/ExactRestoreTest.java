import com.winkreyes.exceldeathrecord.core.BurnFormat;
import com.winkreyes.exceldeathrecord.core.DeathRecord;
import com.winkreyes.exceldeathrecord.core.DeathSnapshot;
import com.winkreyes.exceldeathrecord.core.DestructionRecord;
import com.winkreyes.exceldeathrecord.core.RecordFormat;
import com.winkreyes.exceldeathrecord.core.RecordIndex;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/**
 * 0.3.1 exact-restore close-out, ported onto the 0.3.0 lineage:
 * the byte round-trip (capture -> record -> the exact Base64 the
 * restore path deserializes), the ender-chest section, and the
 * capture-failed marker — in both ledgers — plus the guarantee
 * that a pre-0.3.1 record still parses clean.
 */
public class ExactRestoreTest {

    private static DeathSnapshot.RawItem raw(String slot, String id, int count, String bytesText) {
        DeathSnapshot.RawItem ri = new DeathSnapshot.RawItem();
        ri.slot = slot; ri.id = id; ri.count = count; ri.damage = -1;
        ri.enchants = Map.of(); ri.customName = "";
        ri.bytes = bytesText == null ? null : bytesText.getBytes(StandardCharsets.UTF_8);
        return ri;
    }

    private static DeathRecord death(List<DeathSnapshot.RawItem> drops,
                                     List<DeathSnapshot.RawItem> inv,
                                     List<DeathSnapshot.RawItem> ender) {
        return DeathSnapshot.build(
            "Sam", "00000000-0000-0000-0009-0000000000aa",
            1793200000000L, "2026-11-29 12:00:00",
            "minecraft:overworld", 10.5, 64.0, -20.5, "SURVIVAL",
            "Sam fell", "FALL", "none",
            12, 400, 30, false,
            drops, inv, ender);
    }

    public static void run() {
        System.out.println("ExactRestoreTest (0.3.1):");

        // ---- the byte round-trip: what capture stored is what restore gets ----
        byte[] swordBytes = "EXACT-SWORD-BYTES\u0001\u0002~".getBytes(StandardCharsets.UTF_8);
        DeathSnapshot.RawItem sword = raw("drop-0", "minecraft:diamond_sword", 1, null);
        sword.bytes = swordBytes;
        DeathRecord r = death(List.of(sword), List.of(), List.of());
        DeathRecord back = RecordFormat.read(RecordFormat.write(r));
        Check.eq(Base64.getEncoder().encodeToString(swordBytes), back.drops.get(0).bytesB64,
                "byte round-trip: stored Base64 identical after write/read");
        Check.ok(java.util.Arrays.equals(swordBytes, Base64.getDecoder().decode(back.drops.get(0).bytesB64)),
                "byte round-trip: decoded payload is the captured bytes, byte for byte");
        Check.eq(r, back, "byte round-trip: whole record equal");

        // ---- ender-chest section ----
        DeathRecord withEnder = death(
                List.of(raw("drop-0", "minecraft:cobblestone", 64, "COBBLE")),
                List.of(raw("storage-0", "minecraft:cobblestone", 64, "COBBLE")),
                List.of(raw("ender-0", "minecraft:netherite_shovel", 1, "SHOVEL-BYTES"),
                        raw("ender-26", "minecraft:elytra", 1, "ELYTRA-BYTES")));
        String text = RecordFormat.write(withEnder);
        Check.ok(text.contains("ender-chest:"), "ender section is written");
        DeathRecord enderBack = RecordFormat.read(text);
        Check.eq(withEnder, enderBack, "ender record round-trips equal");
        Check.eq(2, enderBack.enderChest.size(), "ender section holds both items");
        Check.eq("ender-26", enderBack.enderChest.get(1).slot, "ender slot names survive");

        // Restorable numbering: dropped/carried first (numbers unchanged), ender after.
        List<DeathRecord.ItemEntry> restorable = RecordIndex.restorable(enderBack);
        Check.eq(3, restorable.size(), "restorable = drops + ender");
        Check.eq("drop-0", restorable.get(0).slot, "restorable #1 is the drop, as before");
        Check.ok(RecordIndex.isEnder(restorable.get(1)) && RecordIndex.isEnder(restorable.get(2)),
                "restorable tail is the ender entries");
        Check.ok(!RecordIndex.isEnder(restorable.get(0)), "drop entry is not an ender entry");

        // An ender entry's restore mark round-trips like any other entry's.
        enderBack.enderChest.get(0).restoredTimes = 1;
        enderBack.enderChest.get(0).restoredTo = "Sam";
        enderBack.enderChest.get(0).restoredBy = "Op";
        enderBack.enderChest.get(0).restoredAt = "2026-11-29 12:30:00 UTC";
        DeathRecord marked = RecordFormat.read(RecordFormat.write(enderBack));
        Check.ok(marked.enderChest.get(0).isRestored(), "ender entry keeps its restore mark");

        // ---- capture-failed marker (death ledger) ----
        DeathSnapshot.RawItem failed = raw("storage-3", "minecraft:enchanted_book", 1, null);
        failed.captureFailed = true;
        DeathRecord failRec = death(List.of(), List.of(failed), List.of());
        String failText = RecordFormat.write(failRec);
        Check.ok(failText.contains("capture-failed: true"), "capture-failed line written when set");
        DeathRecord failBack = RecordFormat.read(failText);
        Check.ok(failBack.inventory.get(0).captureFailed, "capture-failed survives the round-trip");
        Check.eq("", failBack.inventory.get(0).bytesB64, "capture-failed entry has no bytes");
        Check.ok(RecordIndex.itemLine(failBack.inventory.get(0)).contains("capture failed"),
                "item line names the capture failure");

        DeathRecord cleanRec = death(List.of(raw("drop-0", "minecraft:apple", 3, "APPLE")), List.of(), List.of());
        Check.ok(!RecordFormat.write(cleanRec).contains("capture-failed"),
                "no capture-failed line for a clean entry");
        Check.ok(!RecordFormat.read(RecordFormat.write(cleanRec)).drops.get(0).captureFailed,
                "clean entry parses captureFailed=false");

        // ---- capture-failed marker (Burn Ledger) ----
        DestructionRecord burn = new DestructionRecord();
        burn.ownerName = "Sam"; burn.ownerUuid = "00000000-0000-0000-0009-0000000000aa";
        burn.epochMillis = 1793200001000L; burn.timeText = "2026-11-29 12:00:01";
        burn.cause = "LAVA"; burn.world = "minecraft:the_nether";
        burn.x = 1.5; burn.y = 32.0; burn.z = -4.5; burn.ageSeconds = 42;
        burn.item = new DeathRecord.ItemEntry();
        burn.item.slot = "destroyed"; burn.item.id = "minecraft:diamond_sword"; burn.item.count = 1;
        burn.item.captureFailed = true;
        String burnText = BurnFormat.write(burn);
        Check.ok(burnText.contains("capture-failed: true"), "burn record writes the marker");
        Check.ok(BurnFormat.read(burnText).item.captureFailed, "burn marker round-trips");

        // ---- pre-0.3.1 records still parse clean ----
        String oldText = "# ExcelDeathRecord snapshot v1\n"
                + "player: \"Sam\"\n"
                + "uuid: \"00000000-0000-0000-0009-0000000000aa\"\n"
                + "epoch-millis: 1792724644000\n"
                + "time: \"2026-10-22 21:24:04\"\n"
                + "world: \"minecraft:overworld\"\n"
                + "x: 1.5\n" + "y: 64.0\n" + "z: -2.5\n"
                + "gamemode: \"SURVIVAL\"\n"
                + "death-message: \"Sam fell\"\n"
                + "damage-cause: \"FALL\"\n"
                + "killer: \"none\"\n"
                + "xp-level: 3\n" + "total-experience: 40\n" + "dropped-exp: 7\n"
                + "keep-inventory: false\n"
                + "drops:\n"
                + "  - slot: \"drop-0\"\n"
                + "    id: \"minecraft:apple\"\n"
                + "    count: 3\n"
                + "    bytes: \"QVBQTEU=\"\n"
                + "inventory: []\n";
        DeathRecord old = RecordFormat.read(oldText);
        Check.ok(old.enderChest.isEmpty(), "old record: ender section parses empty");
        Check.ok(!old.drops.get(0).captureFailed, "old record: captureFailed defaults false");
        Check.ok(RecordFormat.write(old).contains("ender-chest: []"),
                "old record re-writes with an empty ender section");
        Check.eq(1, RecordIndex.restorable(old).size(), "old record: restorable unchanged");
    }
}
