package excelemfixes.gearsets;

import java.util.List;

/**
 * The shipped pack bindings for auto-registration (fallback when
 * config carries no pack keys; config overrides per set id).
 *
 * Row ids + slugs are read from ExcelExpansions' manifest data of
 * record (excelexpansions-011-build-20261114/releases.yml, the live
 * 0.1.1 data); descriptor filenames are the packs' META content
 * packages from the same rows' content_files lists. Verified
 * against the live server Dec 1, 2026 (bridge pulls): descriptors
 * primis_meta_pack / free_story_mode_dungeon_meta_pack /
 * oasis_meta_pack / goblin_kingdom read isEnabled=true live, and
 * yggdrasil_realm reads isEnabled=false - matching which packs are
 * actually playable today.
 *
 * Coverage: every DESIGNED quest-line set (BRIEF gear-sets SS5,
 * design list items 1-5) is bound here. Quest packs with no
 * designed set (Catacombs, Pirate Ship, Airship, Vampire Manor,
 * Hallowed Haunt - no set material in the design sweep) bind
 * nothing. The Ruins and Colosseum sets are NOT bound yet by
 * design (SS9 Q4): the Ruins line is missing its chest+legs items
 * and the Colosseum's quest pieces are chance-decayed; both are
 * fixed inside their own release passes, and their set blocks are
 * added as config data then - auto-registration needs no code
 * change to pick them up.
 */
public final class PackBindings {

    private PackBindings() {}

    public static List<PackBinding> all() {
        return List.of(
                new PackBinding("pontis-mille", "primis", "M-02",
                        "primis_meta_pack.yml", "unreleased"),
                new PackBinding("eternity", "story-mode-chapter-one", "M-06",
                        "free_story_mode_dungeon_meta_pack.yml", "unreleased"),
                new PackBinding("oasis-sand", "the-oasis", "M-08",
                        "oasis_meta_pack.yml", "unreleased"),
                new PackBinding("oasis-desert", "the-oasis", "M-08",
                        "oasis_meta_pack.yml", "unreleased"),
                new PackBinding("oasis-guard", "the-oasis", "M-08",
                        "oasis_meta_pack.yml", "unreleased"),
                new PackBinding("oasis-military", "the-oasis", "M-08",
                        "oasis_meta_pack.yml", "unreleased"),
                new PackBinding("oasis-zanerun", "the-oasis", "M-08",
                        "oasis_meta_pack.yml", "unreleased"),
                new PackBinding("kingdom-miners", "goblin-kingdom", "M-11",
                        "goblin_kingdom.yml", "unreleased"),
                new PackBinding("tricksters", "yggdrasil", "M-12",
                        "yggdrasil_realm.yml", "unreleased"),
                // FARMABLE sets (Dec 3, 2026 program): bindings for
                // every farmable def in FarmableGearSetDefaults.
                // Slugs + rows + descriptor filenames are read from
                // ExcelExpansions' releases.yml (the same data of
                // record as the quest bindings above); each set
                // auto-registers when its pack releases at its
                // ladder gate (Catacombs 35, Sewers 40, Invasion 45, Steamworks
                // 50, Knight's Castle 55, Hallosseum 60, Bone
                // Monastery 65, Dark Cathedral 70, Beasts Sanctuary
                // 75, Under Grove 85, Frost Palace 95, Dark Spire
                // 100, Pirate Ship 105, Airship 110, Craftenmine's
                // Laboratory 115, Vampire Manor 120).
new PackBinding("catacombs-crypt-tank", "the-catacombs", "M-03",
                        "catacombs_lair.yml", "unreleased"),
                new PackBinding("catacombs-crypt-dps", "the-catacombs", "M-03",
                        "catacombs_lair.yml", "unreleased"),
                new PackBinding("catacombs-rattler-tank", "the-catacombs", "M-03",
                        "catacombs_lair.yml", "unreleased"),
                new PackBinding("catacombs-rattler-dps", "the-catacombs", "M-03",
                        "catacombs_lair.yml", "unreleased"),
                new PackBinding("sewers-drowned-king", "the-sewers", "M-04",
                        "sewers_minidungeon.yml", "unreleased"),
                new PackBinding("sewers-sewer-spelunker", "the-sewers", "M-04",
                        "sewers_minidungeon.yml", "unreleased"),
                new PackBinding("invasion-quality-tinfoil", "the-invasion", "M-05",
                        "invasion_minidungeon.yml", "unreleased"),
                new PackBinding("steamworks-clkwrx702", "steamworks", "M-07",
                        "steamworks_lair.yml", "unreleased"),
                new PackBinding("knights-castle-charlemagnes-regalia", "knights-castle", "M-09",
                        "knights_castle_lair.yml", "unreleased"),
                new PackBinding("hallosseum-dullahan-tank", "hallosseum", "M-10",
                        "hallosseum_lair.yml", "unreleased"),
                new PackBinding("hallosseum-dullahan-dps", "hallosseum", "M-10",
                        "hallosseum_lair.yml", "unreleased"),
                new PackBinding("bone-monastery-himiko-gift", "bone-monastery", "M-13",
                        "bone_monastery_dungeon.yml", "unreleased"),
                new PackBinding("bone-monastery-himiko-wrath", "bone-monastery", "M-13",
                        "bone_monastery_dungeon.yml", "unreleased"),
                new PackBinding("dark-cathedral-cursed", "dark-cathedral", "M-14",
                        "dark_cathedral_lair.yml", "unreleased"),
                new PackBinding("beasts-sanctuary-beast-tank", "beasts-sanctuary", "M-15",
                        "beasts_sanctuary_lair.yml", "unreleased"),
                new PackBinding("beasts-sanctuary-beast-dps", "beasts-sanctuary", "M-15",
                        "beasts_sanctuary_lair.yml", "unreleased"),
                new PackBinding("under-grove-rotroot", "under-grove", "M-17",
                        "under_grove_lair.yml", "unreleased"),
                new PackBinding("frost-palace-blizzard", "frost-palace", "M-19",
                        "frost_palace_sanctum.yml", "unreleased"),
                new PackBinding("frost-palace-frost", "frost-palace", "M-19",
                        "frost_palace_sanctum.yml", "unreleased"),
                new PackBinding("dark-spire-arzags-war", "dark-spire", "M-20",
                        "the_dark_spire.yml", "unreleased"),
                new PackBinding("pirate-ship-tier35-pirate", "pirate-ship", "M-21",
                        "pirate_ship_minidungeon.yml", "unreleased"),
                new PackBinding("airship-captain-davey", "airship", "M-22",
                        "the_airship.yml", "unreleased"),
                new PackBinding("craftenmines-lab-tank", "craftenmines-laboratory", "M-23",
                        "craftenmines_lab_sanctum.yml", "unreleased"),
                new PackBinding("craftenmines-lab-dps", "craftenmines-laboratory", "M-23",
                        "craftenmines_lab_sanctum.yml", "unreleased"),
                new PackBinding("vampire-manor-fanged", "vampire-manor", "M-28",
                        "vampire_manor_lair.yml", "unreleased")
        );
    }

    /** The binding for one set id, or null when the set is unbound. */
    public static PackBinding bySetId(List<PackBinding> bindings, String setId) {
        if (bindings == null || setId == null) return null;
        for (PackBinding b : bindings) if (b.setId().equals(setId)) return b;
        return null;
    }

    /**
     * Config overrides applied over a base list: an override with
     * the same set id replaces the base binding in place; a new
     * set id is appended. Malformed overrides are ignored.
     */
    public static List<PackBinding> withOverrides(List<PackBinding> base, List<PackBinding> overrides) {
        List<PackBinding> out = new java.util.ArrayList<>(base == null ? List.of() : base);
        if (overrides != null) {
            for (PackBinding o : overrides) {
                if (o == null || !o.wellFormed()) continue;
                int idx = -1;
                for (int i = 0; i < out.size(); i++) if (out.get(i).setId().equals(o.setId())) { idx = i; break; }
                if (idx >= 0) out.set(idx, o); else out.add(o);
            }
        }
        return List.copyOf(out);
    }
}
