package com.winkreyes.exceltestgear;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.UUID;

/** Builds the tagged TEST GEAR items. Every item carries the PDC tag
 *  exceltestgear:item so the guard can recognise it in any inventory. */
public final class GearFactory {
    private final Plugin plugin;
    private final NamespacedKey tagKey;

    public GearFactory(Plugin plugin) {
        this.plugin = plugin;
        this.tagKey = new NamespacedKey(plugin, "item");
    }

    public NamespacedKey tagKey() { return tagKey; }

    public boolean isTestGear(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(tagKey, PersistentDataType.STRING);
    }

    public String kindOf(ItemStack item) {
        if (!isTestGear(item)) return null;
        return item.getItemMeta().getPersistentDataContainer().get(tagKey, PersistentDataType.STRING);
    }

    private Enchantment ench(String key) {
        try {
            return RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT)
                    .get(NamespacedKey.minecraft(key));
        } catch (Throwable t) {
            return null;
        }
    }

    private Attribute attr(String key) {
        try {
            return RegistryAccess.registryAccess().getRegistry(RegistryKey.ATTRIBUTE)
                    .get(NamespacedKey.minecraft(key));
        } catch (Throwable t) {
            return null;
        }
    }

    private ItemMeta baseMeta(ItemStack item, String kind, String display, List<String> lore) {
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(display, NamedTextColor.RED).decoration(TextDecoration.ITALIC, false));
        meta.lore(lore.stream().map(s -> Component.text(s, NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false)).toList());
        meta.setUnbreakable(true);
        meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES);
        meta.getPersistentDataContainer().set(tagKey, PersistentDataType.STRING, kind);
        return meta;
    }

    public ItemStack sword() {
        ItemStack item = new ItemStack(Material.NETHERITE_SWORD);
        ItemMeta meta = baseMeta(item, "sword", "[TEST] Test Sword of Doom", List.of(
                "Tester-only proof weapon. One-hits nearly anything.",
                "Locked: non-testers cannot hold or use it."));
        Enchantment sharp = ench("sharpness");
        if (sharp != null) meta.addEnchant(sharp, 255, true);
        Enchantment loot = ench("looting");
        if (loot != null) meta.addEnchant(loot, 10, true);
        Attribute dmg = attr("attack_damage");
        if (dmg != null) meta.addAttributeModifier(dmg, new AttributeModifier(
                new NamespacedKey(plugin, "sword_damage"), 1000.0,
                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
        Attribute spd = attr("attack_speed");
        if (spd != null) meta.addAttributeModifier(spd, new AttributeModifier(
                new NamespacedKey(plugin, "sword_speed"), 3.0,
                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND));
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack armorPiece(Material mat, String kind, String display) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = baseMeta(item, kind, display, List.of(
                "Tester-only proof armor. Near-immunity while worn.",
                "Locked: non-testers cannot hold or wear it."));
        Enchantment prot = ench("protection");
        if (prot != null) meta.addEnchant(prot, 255, true);
        Enchantment thorns = ench("thorns");
        if (thorns != null) meta.addEnchant(thorns, 10, true);
        Attribute armor = attr("armor");
        if (armor != null) meta.addAttributeModifier(armor, new AttributeModifier(
                new NamespacedKey(plugin, "armor_" + kind), 100.0,
                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ARMOR));
        Attribute tough = attr("armor_toughness");
        if (tough != null) meta.addAttributeModifier(tough, new AttributeModifier(
                new NamespacedKey(plugin, "tough_" + kind), 100.0,
                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ARMOR));
        Attribute kb = attr("knockback_resistance");
        if (kb != null) meta.addAttributeModifier(kb, new AttributeModifier(
                new NamespacedKey(plugin, "kb_" + kind), 1.0,
                AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.ARMOR));
        item.setItemMeta(meta);
        return item;
    }

    public ItemStack bow() {
        ItemStack item = new ItemStack(Material.BOW);
        ItemMeta meta = baseMeta(item, "bow", "[TEST] Test Bow", List.of(
                "Tester-only proof weapon. Tags anything from range.",
                "Locked: non-testers cannot hold or use it."));
        Enchantment power = ench("power");
        if (power != null) meta.addEnchant(power, 255, true);
        Enchantment flame = ench("flame");
        if (flame != null) meta.addEnchant(flame, 10, true);
        Enchantment infinity = ench("infinity");
        if (infinity != null) meta.addEnchant(infinity, 1, true);
        item.setItemMeta(meta);
        return item;
    }

    public List<ItemStack> fullSet() {
        return List.of(
                sword(),
                bow(),
                armorPiece(Material.NETHERITE_HELMET, "helmet", "[TEST] Test Helm"),
                armorPiece(Material.NETHERITE_CHESTPLATE, "chestplate", "[TEST] Test Chestplate"),
                armorPiece(Material.NETHERITE_LEGGINGS, "leggings", "[TEST] Test Leggings"),
                armorPiece(Material.NETHERITE_BOOTS, "boots", "[TEST] Test Boots"));
    }

    /** Stable per-build id so evidence/logs can name the gear revision. */
    public static String gearRevision() { return "v2/" + UUID.nameUUIDFromBytes("ExcelTestGear-v2".getBytes()).toString().substring(0, 8); }
}
