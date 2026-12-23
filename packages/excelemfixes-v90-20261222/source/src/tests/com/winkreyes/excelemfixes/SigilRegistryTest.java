import excelemfixes.bedrockabilities.SigilItem;

/**
 * The Class Sigil registry pin (ExcelEMFixes v63,
 * P-CENSUS-SIGIL-ID8-20261202): the definition the new
 * class-sigil module registers at enable must stay exactly
 * the permanent ID 8 / key class_sigil that ExcelShops'
 * live config names (excelitems_id: 8) - the census verdict
 * was that the registry side was stale, never the shop
 * reference, so this pin fails if anyone "fixes" the
 * mismatch by moving the ID or the key.
 */
public final class SigilRegistryTest {

    public static void run() {
        System.out.println("== SigilRegistryTest ==");
        Check.eq(8, SigilItem.REGISTRY_ID, "Class Sigil registry id is permanently 8");
        Check.eq("class_sigil", SigilItem.KEY, "Class Sigil registry key is class_sigil");
        Check.eq(8, SigilItem.DEFINITION.id(), "Sigil definition carries id 8");
        Check.eq("class_sigil", SigilItem.DEFINITION.key(),
                "Sigil definition carries key class_sigil");
        Check.eq("excelemfixes:bedrock-abilities", SigilItem.HANDLER_ID,
                "Sigil behavior label unchanged");
    }
}
