// SPDX-License-Identifier: MIT
package com.winkreyes.shops;

import static org.junit.jupiter.api.Assertions.*;

import com.winkreyes.excelitems.core.BuiltinItems;
import com.winkreyes.excelitems.core.ItemDefinition;
import java.io.File;
import java.nio.file.Files;
import java.util.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/**
 * M4 (ExcelShops -> ExcelItems): the four special products resolve
 * by registry ID from config, name/lore come from the registry
 * definition, delivery is the one registry-resolved console path,
 * and the never-created/repriced/shadowed guard fails closed
 * against registry IDs and keys.
 */
class RegistrySpecialsTest {
    private MobileCatalog catalog() {
        return new MobileCatalog(name -> YamlConfiguration.loadConfiguration(new File("mobile-menus/" + name + ".yml")));
    }
    private List<SpawnCatalog.OfferData> baseOffers() {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new File("spawn-catalog.yml"));
        ConfigurationSection root = Objects.requireNonNull(yaml.getConfigurationSection("offers"));
        List<SpawnCatalog.OfferData> offers = new ArrayList<>();
        for (String id : root.getKeys(false)) {
            ConfigurationSection s = Objects.requireNonNull(root.getConfigurationSection(id));
            offers.add(new SpawnCatalog.OfferData(id, s.getString("name", id), s.getInt("bundle-size"),
                com.winkreyes.shops.checkout.Money.parse(s.getString("bundle-price", "")), s.getString("category")));
        }
        return offers;
    }

    @Test void catalogInvariantIsTwentyTwoWithFourRegistrySpecials() {
        MobileCatalog catalog = catalog();
        assertEquals(22, catalog.categories().stream().mapToInt(c -> c.products().size()).sum());
        assertEquals(18, catalog.categories().stream().flatMap(c -> c.products().stream())
            .filter(p -> p.route() == MobileCatalog.Route.ORDINARY).count());
        assertEquals(4, catalog.categories().stream().flatMap(c -> c.products().stream())
            .filter(p -> p.route() == MobileCatalog.Route.SPECIAL).count());
        assertEquals(List.of("veil_potion", "deathprotection_basic", "deathpotion", "revive_potion"),
            catalog.category("potions_protection").products().stream().map(MobileCatalog.Product::id).toList());
    }

    @Test void specialsResolveByRegistryIdWithDefinitionNameAndLore() {
        MobileCatalog catalog = catalog();
        Object[][] expected = {
            {"veil_potion", 1, 200000L, "ExcelMobVeil", "mobveil buy Steve"},
            {"deathprotection_basic", 2, 1500000L, "ExcelDeathProtection", "deathprotection buy basic Steve"},
            {"deathpotion", 3, 3000000L, "ExcelDeathProtection", "deathprotection buy premium Steve"},
            {"revive_potion", 4, 500000L, "ExcelDowned", "downed revivepotion buy Steve"},
        };
        for (Object[] row : expected) {
            MobileCatalog.Product product = catalog.product((String) row[0]);
            ItemDefinition definition = BuiltinItems.registry().requireId((Integer) row[1]);
            assertEquals(MobileCatalog.Route.SPECIAL, product.route(), product.id());
            assertEquals(row[1], product.excelitemsId(), product.id());
            assertEquals(definition.key(), catalog.specials().byProduct(product.id()).orElseThrow().registryKey());
            assertEquals(MobileCatalog.plain(definition.displayName()), product.name(), product.id());
            assertEquals(definition.lore(), product.lore(), product.id());
            assertEquals(row[2], product.price(), product.id());
            assertEquals(row[3], product.ownerPlugin(), product.id());
            assertEquals(row[4], product.deliveryCommand("Steve"), product.id());
            assertEquals("[console] " + ((String) row[4]).replace("Steve", "%player_name%"),
                product.originalCommand(), product.id());
        }
        // ID 2 is ACTIVATION in the registry: Shops lists it for
        // activation delivery only; it never mints an item for it.
        assertEquals(ItemDefinition.Kind.ACTIVATION,
            BuiltinItems.registry().requireId(2).kind());
    }

    @Test void pluginYmlHardDependsOnExcelItemsAtNewVersion() throws Exception {
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(new File("plugin.yml"));
        assertEquals("1.3.13", yml.getString("version"));
        assertEquals(List.of("ExcelItems"), yml.getStringList("depend"));
    }

    @Test void configAndBundledResourceListingsAgree() {
        SpecialProducts fromConfig = SpecialProducts.shipped();
        YamlConfiguration resource = YamlConfiguration.loadConfiguration(new File("special-products.yml"));
        SpecialProducts fromResource = SpecialProducts.parse(
            Objects.requireNonNull(resource.getConfigurationSection("special-products")),
            SpecialProducts.builtinLookup());
        assertEquals(fromConfig.listings(), fromResource.listings());
    }

    @Test void catalogOfferCollidingWithAnyRegistrySpecialFailsClosed() {
        for (String clash : List.of("veil_potion", "deathprotection_basic", "deathpotion", "revive_potion")) {
            List<SpawnCatalog.OfferData> offers = new ArrayList<>(baseOffers());
            offers.add(new SpawnCatalog.OfferData(clash, "Fake", 1, 1, null));
            IllegalArgumentException failure = assertThrows(IllegalArgumentException.class, () ->
                new MobileCatalog(name -> YamlConfiguration.loadConfiguration(new File("mobile-menus/" + name + ".yml")), offers),
                clash);
            assertTrue(failure.getMessage().contains("protected special product"), clash);
        }
    }

    @Test void unknownRegistryIdInConfigFailsClosed() {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(new File("config.yml"));
        config.set("special-products.veil_potion.excelitems_id", 99);
        assertThrows(IllegalArgumentException.class, () -> SpecialProducts.parse(
            Objects.requireNonNull(config.getConfigurationSection("special-products")),
            SpecialProducts.builtinLookup()));
    }

    @Test void droppedBaselineListingFailsClosed() {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(new File("config.yml"));
        config.set("special-products.revive_potion", null);
        SpecialProducts specials = SpecialProducts.parse(
            Objects.requireNonNull(config.getConfigurationSection("special-products")),
            SpecialProducts.builtinLookup());
        assertThrows(IllegalArgumentException.class, () -> new MobileCatalog(
            name -> YamlConfiguration.loadConfiguration(new File("mobile-menus/" + name + ".yml")), null, specials));
    }

    @Test void menuCommandDriftAgainstListingFailsClosed() {
        assertThrows(IllegalArgumentException.class, () -> new MobileCatalog(name -> {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new File("mobile-menus/" + name + ".yml"));
            if (name.equals("spawnshop_potions_protection"))
                yaml.set("items.revive_potion.left_click_commands", List.of("[console] downed revivepotion give %player_name%"));
            return yaml;
        }));
    }

    @Test void menuPriceDriftAgainstConfigPriceFailsClosed() {
        assertThrows(IllegalArgumentException.class, () -> new MobileCatalog(name -> {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new File("mobile-menus/" + name + ".yml"));
            if (name.equals("spawnshop_potions_protection")) {
                List<String> lore = new ArrayList<>(yaml.getStringList("items.veil_potion.lore"));
                lore.replaceAll(line -> line.contains("$2,000") ? line.replace("$2,000", "$9,999") : line);
                yaml.set("items.veil_potion.lore", lore);
            }
            return yaml;
        }));
    }

    /**
     * The M4 proof-of-pattern gate, as a desk harness: an
     * already-registered item (registry ID 1) listed in a SECOND
     * category (food) by CONFIG ONLY — one extra listing in the
     * special-products config plus the matching menu entry; the
     * catalog code under test is byte-for-byte the shipped code.
     * The shipped tree is not modified: the modified configs live
     * only in this test's in-memory YAML.
     */
    @Test void configOnlyAdditionDemo_secondCategoryListingResolves() throws Exception {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(new File("config.yml"));
        config.set("special-products.veil_potion_food.category", "food");
        config.set("special-products.veil_potion_food.excelitems_id", 1);
        config.set("special-products.veil_potion_food.price", "2000.00");
        config.set("special-products.veil_potion_food.delivery", "mobveil buy %player_name%");
        config.set("special-products.veil_potion_food.owner", "ExcelMobVeil");
        SpecialProducts specials = SpecialProducts.parse(
            Objects.requireNonNull(config.getConfigurationSection("special-products")),
            SpecialProducts.builtinLookup());
        MobileCatalog demo = new MobileCatalog(name -> {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(new File("mobile-menus/" + name + ".yml"));
            if (name.equals("spawnshop_food")) {
                YamlConfiguration potions = YamlConfiguration.loadConfiguration(
                    new File("mobile-menus/spawnshop_potions_protection.yml"));
                ConfigurationSection veil = Objects.requireNonNull(
                    potions.getConfigurationSection("items.veil_potion"));
                for (String key : veil.getKeys(true)) {
                    if (!veil.isConfigurationSection(key)) yaml.set("items.veil_potion_food." + key, veil.get(key));
                }
                yaml.set("items.veil_potion_food.left_click_commands", List.of("[console] mobveil buy %player_name%"));
                yaml.set("items.veil_potion_food.right_click_commands", List.of("[console] mobveil buy %player_name%"));
            }
            return yaml;
        }, null, specials);
        MobileCatalog.Product added = demo.product("veil_potion_food");
        assertEquals("food", added.category());
        assertEquals(1, added.excelitemsId());
        assertEquals(MobileCatalog.Route.SPECIAL, added.route());
        assertEquals("Veil Potion", added.name());
        assertEquals(BuiltinItems.registry().requireId(1).lore(), added.lore());
        assertEquals(200000, added.price());
        assertEquals("mobveil buy Steve", added.deliveryCommand("Steve"));
        assertEquals(23, demo.categories().stream().mapToInt(c -> c.products().size()).sum());
        assertEquals(22, catalog().categories().stream().mapToInt(c -> c.products().size()).sum(),
            "the shipped catalog is unchanged after the demo (demo config was in-memory only)");
        String treeConfig = Files.readString(new File("config.yml").toPath());
        assertFalse(treeConfig.contains("veil_potion_food"), "demo listing must not leak into the shipped config");
    }

    /**
     * The 1.3.13 EliteMobs shelf, desk-proven in the WRV shape:
     * the Class Sigil as a $0 claim listing plus the two mount
     * charms, all config specials in the elitemobs category,
     * resolved against definitions for registry IDs 5/8/9 (which
     * ExcelEMFixes registers at runtime; here they are synthetic
     * stand-ins with the real keys). The $0 price must parse,
     * pair against a menu price line of $0, and resolve its
     * delivery command; a tampered menu price and a listing
     * with no menu block must both fail closed.
     */
    @Test void elitemobsShelfCarriesTheSigilClaimAndBothCharms() {
        SpecialProducts specials = elitemobsSpecials();
        MobileCatalog catalog = new MobileCatalog(name -> {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(
                new File("mobile-menus/" + name + ".yml"));
            if (name.equals("spawnshop_elitemobs")) addElitemobsBlocks(yaml, "$0");
            return yaml;
        }, null, specials);
        assertEquals(List.of("class_sigil", "mount_charm", "ghast_charm"),
            catalog.category("elitemobs").products().stream()
                .map(MobileCatalog.Product::id).toList());
        MobileCatalog.Product sigil = catalog.product("class_sigil");
        assertEquals(MobileCatalog.Route.SPECIAL, sigil.route());
        assertEquals(8, sigil.excelitemsId());
        assertEquals(0, sigil.price(), "the sigil claim is free: price 0");
        assertEquals("classsigil claim Steve", sigil.deliveryCommand("Steve"));
        assertEquals("[console] classsigil claim %player_name%",
            sigil.originalCommand());
        assertEquals(1500000, catalog.product("mount_charm").price());
        assertEquals(5000000, catalog.product("ghast_charm").price());
        assertEquals("mountcharm buy Steve",
            catalog.product("mount_charm").deliveryCommand("Steve"));
        assertEquals("ghastcharm buy Steve",
            catalog.product("ghast_charm").deliveryCommand("Steve"));
        // The charms left the travel shelf: it holds only its
        // five ordinary products again.
        assertEquals(List.of("saddle", "nametag", "lead", "pearl", "rocket"),
            catalog.category("travel_animals").products().stream()
                .map(MobileCatalog.Product::id).toList());
    }

    @Test void elitemobsMenuPriceDriftFailsClosed() {
        assertThrows(IllegalArgumentException.class, () -> new MobileCatalog(name -> {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(
                new File("mobile-menus/" + name + ".yml"));
            if (name.equals("spawnshop_elitemobs")) addElitemobsBlocks(yaml, "$1");
            return yaml;
        }, null, elitemobsSpecials()));
    }

    @Test void elitemobsListingWithoutMenuBlockFailsClosed() {
        assertThrows(IllegalArgumentException.class, () -> new MobileCatalog(
            name -> YamlConfiguration.loadConfiguration(
                new File("mobile-menus/" + name + ".yml")),
            null, elitemobsSpecials()));
    }

    /**
     * The 1.3.13 money boundary: a LISTING price may be zero (a
     * free claim), while every money-moving price keeps the
     * positive rule - Money.parse("0.00") still throws, and the
     * listing parser still rejects negatives and junk.
     */
    @Test void listingPriceAllowsZeroWhileMoneyPricesStayPositive() {
        assertEquals(0, com.winkreyes.shops.checkout.Money.parseListingPrice("0.00"));
        assertEquals(0, com.winkreyes.shops.checkout.Money.parseListingPrice("0"));
        assertEquals(1500000, com.winkreyes.shops.checkout.Money.parseListingPrice("15000.00"));
        assertThrows(IllegalArgumentException.class,
            () -> com.winkreyes.shops.checkout.Money.parse("0.00"));
        assertThrows(IllegalArgumentException.class,
            () -> com.winkreyes.shops.checkout.Money.parseListingPrice("-1.00"));
        assertThrows(IllegalArgumentException.class,
            () -> com.winkreyes.shops.checkout.Money.parseListingPrice("free"));
        assertThrows(IllegalArgumentException.class,
            () -> com.winkreyes.shops.checkout.Money.parseListingPrice(""));
    }

    /** The WRV-shaped specials set: shipped baseline + the three elitemobs listings. */
    private SpecialProducts elitemobsSpecials() {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(new File("config.yml"));
        config.set("special-products.class_sigil.category", "elitemobs");
        config.set("special-products.class_sigil.excelitems_id", 8);
        config.set("special-products.class_sigil.price", "0.00");
        config.set("special-products.class_sigil.delivery", "classsigil claim %player_name%");
        config.set("special-products.class_sigil.owner", "ExcelEMFixes");
        config.set("special-products.mount_charm.category", "elitemobs");
        config.set("special-products.mount_charm.excelitems_id", 5);
        config.set("special-products.mount_charm.price", "15000.00");
        config.set("special-products.mount_charm.delivery", "mountcharm buy %player_name%");
        config.set("special-products.mount_charm.owner", "ExcelEMFixes");
        config.set("special-products.ghast_charm.category", "elitemobs");
        config.set("special-products.ghast_charm.excelitems_id", 9);
        config.set("special-products.ghast_charm.price", "50000.00");
        config.set("special-products.ghast_charm.delivery", "ghastcharm buy %player_name%");
        config.set("special-products.ghast_charm.owner", "ExcelEMFixes");
        return SpecialProducts.parse(
            Objects.requireNonNull(config.getConfigurationSection("special-products")),
            elitemobsLookup());
    }

    /** Builtin definitions (IDs 1-4) plus synthetic 5/8/9 with the real keys. */
    private SpecialProducts.DefinitionLookup elitemobsLookup() {
        SpecialProducts.DefinitionLookup builtin = SpecialProducts.builtinLookup();
        Map<Integer, ItemDefinition> extra = Map.of(
            5, new ItemDefinition(5, "mount_charm", "&6&lMount Charm", "ECHO_SHARD",
                null, null, true, List.of("&7Right-click: call your horse."),
                ItemDefinition.Kind.ITEM, null, null, null, 0, "excelemfixes:summon-mount"),
            8, new ItemDefinition(8, "class_sigil", "&d&lClass Sigil", "AMETHYST_SHARD",
                null, null, false, List.of("&7Bound to your chosen class."),
                ItemDefinition.Kind.ITEM, null, null, null, 0, "excelemfixes:bedrock-abilities"),
            9, new ItemDefinition(9, "ghast_charm", "&b&lGhast Charm", "GHAST_TEAR",
                null, null, true, List.of("&7Right-click: call your ghast."),
                ItemDefinition.Kind.ITEM, null, null, null, 0, "excelemfixes:summon-mount"));
        return new SpecialProducts.DefinitionLookup() {
            public Optional<ItemDefinition> byId(int id) {
                ItemDefinition found = extra.get(id);
                return found != null ? Optional.of(found) : builtin.byId(id);
            }
            public Collection<ItemDefinition> all() {
                List<ItemDefinition> all = new ArrayList<>(builtin.all());
                all.addAll(extra.values());
                return all;
            }
        };
    }

    /** The deployment-shaped elitemobs menu blocks (sigil price line parameterized for the drift test). */
    private void addElitemobsBlocks(YamlConfiguration yaml, String sigilPriceLine) {
        yaml.set("items.class_sigil.material", "AMETHYST_SHARD");
        yaml.set("items.class_sigil.slot", 0);
        yaml.set("items.class_sigil.amount", 1);
        yaml.set("items.class_sigil.display_name", "&d&lClass Sigil");
        yaml.set("items.class_sigil.lore", List.of(
            "&7Free claim for anyone with a class.",
            "&ePrice: &f" + sigilPriceLine,
            "&8Tap to claim. No charge."));
        yaml.set("items.class_sigil.left_click_commands",
            List.of("[console] classsigil claim %player_name%"));
        yaml.set("items.class_sigil.right_click_commands",
            List.of("[console] classsigil claim %player_name%"));
        yaml.set("items.mount_charm.material", "ECHO_SHARD");
        yaml.set("items.mount_charm.slot", 1);
        yaml.set("items.mount_charm.amount", 1);
        yaml.set("items.mount_charm.display_name", "&6&lMount Charm");
        yaml.set("items.mount_charm.lore", List.of(
            "&ePrice: &f$15,000",
            "&8Tap to buy. No charge yet."));
        yaml.set("items.mount_charm.left_click_commands",
            List.of("[console] mountcharm buy %player_name%"));
        yaml.set("items.mount_charm.right_click_commands",
            List.of("[console] mountcharm buy %player_name%"));
        yaml.set("items.ghast_charm.material", "GHAST_TEAR");
        yaml.set("items.ghast_charm.slot", 2);
        yaml.set("items.ghast_charm.amount", 1);
        yaml.set("items.ghast_charm.display_name", "&b&lGhast Charm");
        yaml.set("items.ghast_charm.lore", List.of(
            "&ePrice: &f$50,000",
            "&8Tap to buy. No charge yet."));
        yaml.set("items.ghast_charm.left_click_commands",
            List.of("[console] ghastcharm buy %player_name%"));
        yaml.set("items.ghast_charm.right_click_commands",
            List.of("[console] ghastcharm buy %player_name%"));
    }
}
