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
                        "yggdrasil_realm.yml", "unreleased")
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
