import excelemfixes.questclassrewards.ChoicePolicy;
import excelemfixes.questclassrewards.ChoicePrefs;
import excelemfixes.questclassrewards.PendingChoiceStore;
import excelemfixes.questclassrewards.SwapLedger;
import excelemfixes.questclassrewards.SwapPolicy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Plain-JVM suite for the quest-class-rewards module's pure
 * policy and durable ledger — v75 unified parity: weapons +
 * skill books, authored-first ordering, per-payout ledger,
 * exclusions, bound-wand guard, lagging track, naming rule.
 */
public final class QuestClassRewardsTest {

    public static void run() {
        try {
            runAll();
        } catch (Exception e) {
            Check.ok(false, "suite threw: " + e);
        }
    }

    private static void runAll() throws Exception {
        System.out.println("QuestClassRewardsTest:");
        Set<String> mage = Set.of("WANDS", "STAVES");
        Set<String> paladin = Set.of("SWORDS", "SPEARS");

        Check.ok(SwapPolicy.shouldSwap(mage, "SWORDS"), "mage + sword reward swaps");
        Check.ok(SwapPolicy.shouldSwap(mage, "BOWS"), "mage + bow reward swaps");
        Check.ok(!SwapPolicy.shouldSwap(mage, "WANDS"), "mage + wand reward kept");
        Check.ok(!SwapPolicy.shouldSwap(mage, "STAVES"), "mage + staff reward kept");
        Check.ok(!SwapPolicy.shouldSwap(paladin, "SWORDS"), "paladin + sword kept");
        Check.ok(SwapPolicy.shouldSwap(paladin, "WANDS"), "paladin + wand swaps");
        Check.ok(!SwapPolicy.shouldSwap(mage, null), "null skill (armor/shield) never swaps");
        Check.ok(!SwapPolicy.shouldSwap(mage, "ARMOR"), "ARMOR is not a weapon skill");
        Check.ok(!SwapPolicy.shouldSwap(Set.of(), "SWORDS"), "unknown class never swaps");
        Check.ok(!SwapPolicy.shouldSwap(null, "SWORDS"), "null class set never swaps");

        // v75 ordering FLIP: authored named uniques FIRST, class-loot fallback
        var cands = List.of(
                new SwapPolicy.Candidate("authored_wand.yml", "WANDS", 20, false),
                new SwapPolicy.Candidate("cl_wand.yml", "WANDS", 24, true),
                new SwapPolicy.Candidate("cl_sword.yml", "SWORDS", 20, true));
        var pick = SwapPolicy.pickEquivalent(cands, mage, 20);
        Check.eq("authored_wand.yml", pick.filename(), "v75: authored unique preferred over class-loot");
        // generated fallback only when no authored fits
        var fallback = SwapPolicy.pickEquivalent(List.of(
                new SwapPolicy.Candidate("cl_wand.yml", "WANDS", 24, true),
                new SwapPolicy.Candidate("cl_sword.yml", "SWORDS", 20, true)), mage, 20);
        Check.eq("cl_wand.yml", fallback.filename(), "v75: class-loot is the fallback tier");
        // nearest level wins inside the same tier; filename breaks ties
        var cands2 = List.of(
                new SwapPolicy.Candidate("b_wand.yml", "WANDS", 30, false),
                new SwapPolicy.Candidate("a_wand.yml", "WANDS", 10, false),
                new SwapPolicy.Candidate("c_staff.yml", "STAVES", 22, false));
        var pick2 = SwapPolicy.pickEquivalent(cands2, mage, 20);
        Check.eq("c_staff.yml", pick2.filename(), "nearest level wins (staff 22 over wands 10/30)");
        var pickP = SwapPolicy.pickEquivalent(cands, paladin, 20);
        Check.eq("cl_sword.yml", pickP == null ? null : pickP.filename(),
                "paladin pick is the class-loot sword (no authored sword candidate)");
        var none = SwapPolicy.pickEquivalent(
                List.of(new SwapPolicy.Candidate("x.yml", "BOWS", 5, false)), mage, 5);
        Check.eq(null, none, "no class-fitting candidate -> null");

        // lagging track: within a tier, lagging family first even at worse level distance
        var lag = SwapPolicy.pickEquivalent(List.of(
                new SwapPolicy.Candidate("wand.yml", "WANDS", 20, true),
                new SwapPolicy.Candidate("staff.yml", "STAVES", 26, true)), mage, 20, "STAVES");
        Check.eq("staff.yml", lag.filename(), "lagging track (STAVES) preferred for generated equivalents");
        Check.eq("STAVES", SwapPolicy.laggingSkill(Map.of("STAVES", 3, "WANDS", 7), mage),
                "lagging skill = lowest level weapon skill");
        Check.eq(null, SwapPolicy.laggingSkill(Map.of("STAVES", 5, "WANDS", 5), mage),
                "tied levels -> no lagging preference");

        // bound-wand guard
        var guarded = SwapPolicy.pickEquivalent(List.of(
                new SwapPolicy.Candidate("bound_wand.yml", "WANDS", 20, false),
                new SwapPolicy.Candidate("plain_wand.yml", "WANDS", 22, false)), mage, 20);
        Check.eq("plain_wand.yml", guarded.filename(), "bound wand candidate never picked");

        // books: classification + enchant->skill table
        Check.eq("WANDS", SwapPolicy.bookSkillOf(List.of("freeminecraftmodels:multicast,1".split(",")[0])),
                "multicast book is a wand-skill book");
        Check.eq("STAVES", SwapPolicy.bookSkillOf(List.of("freeminecraftmodels:meteor_shower")),
                "meteor shower book is a staff-skill book");
        Check.eq("SWORDS", SwapPolicy.bookSkillOf(List.of("SHARPNESS")), "sharpness book is melee");
        Check.eq(null, SwapPolicy.bookSkillOf(List.of("PROTECTION_ENVIRONMENTAL")),
                "protection book is class-neutral");
        Check.eq(SwapPolicy.Kind.SKILL_BOOK, SwapPolicy.classify(null, "SWORDS"), "book classifies SKILL_BOOK");
        Check.eq(SwapPolicy.Kind.NEUTRAL, SwapPolicy.classify(null, null), "no skill classifies NEUTRAL");
        Check.eq(SwapPolicy.Kind.WEAPON, SwapPolicy.classify("SWORDS", null), "weapon classifies WEAPON");
        // a mage receiving a sharpness book swaps; a caster book is kept
        Check.ok(SwapPolicy.shouldSwap(mage, SwapPolicy.bookSkillOf(List.of("SHARPNESS"))),
                "mage + sharpness book swaps");
        Check.ok(!SwapPolicy.shouldSwap(mage, SwapPolicy.bookSkillOf(List.of("freeminecraftmodels:multicast"))),
                "mage + multicast book kept");

        // exclusions
        Check.ok(SwapPolicy.isExcluded("magmaguys_toothpick.yml", Set.of()), "toothpick excluded (reviewed)");
        Check.ok(!SwapPolicy.isExcluded("primis_monster_slaying_spear.yml", Set.of()), "spear not excluded");
        Check.ok(SwapPolicy.isExcluded("story_key.yml", Set.of("story_key.yml")), "caller exclusion honored");

        // naming rule
        Check.eq("Earth Splitter", SwapPolicy.renamedEquivalent("Earth Splitter", "STAVES"),
                "name without weapon word keeps original identity");
        Check.eq("Staff of Eternity", SwapPolicy.renamedEquivalent("Blade of Eternity", "STAVES"),
                "Blade of X -> Staff of X");
        Check.eq("Wand of X", SwapPolicy.renamedEquivalent("Sword of X", "WANDS"),
                "Sword of X -> Wand of X");
        Check.eq("A mighty Staff", SwapPolicy.renameLoreLine("A mighty Sword", "STAVES"),
                "lore weapon word mapped too");

        // Ledger legacy: claim once, persist, release re-opens
        Path dir = Files.createTempDirectory("qcr-ledger");
        Path file = dir.resolve("swap-ledger.txt");
        UUID p = UUID.randomUUID();
        SwapLedger l1 = new SwapLedger(file);
        Check.ok(l1.tryClaim(p, "q.yml", "r.yml"), "first claim succeeds");
        Check.ok(!l1.tryClaim(p, "q.yml", "r.yml"), "second claim refused");
        SwapLedger l2 = new SwapLedger(file);
        Check.ok(l2.isClaimed(p, "q.yml", "r.yml"), "claim persists across instances");
        l2.release(p, "q.yml", "r.yml");
        SwapLedger l3 = new SwapLedger(file);
        Check.ok(!l3.isClaimed(p, "q.yml", "r.yml"), "release clears the persisted claim");
        Check.ok(l3.tryClaim(p, "q.yml", "other.yml"), "different reward item claims fine");

        // Ledger v75 PER-PAYOUT: same payout refuses, new payout (repeat completion) swaps again
        SwapLedger lp = new SwapLedger(dir.resolve("per-payout.txt"));
        Check.ok(lp.tryClaim(p, "q.yml", "r.yml", "payout-1"), "payout-1 claim succeeds");
        Check.ok(!lp.tryClaim(p, "q.yml", "r.yml", "payout-1"), "same payout second claim refused");
        Check.ok(lp.tryClaim(p, "q.yml", "r.yml", "payout-2"),
                "repeat completion (new payout) claims — v74 key would have refused forever");
        // ChoicePolicy: bundle exclusion (>=3 distinct weapon skills)
        Check.ok(ChoicePolicy.isBundleQuest(List.of("SWORDS", "BOWS", "WANDS")),
                "bundle quest (3 skills) excluded");
        Check.ok(!ChoicePolicy.isBundleQuest(List.of("SWORDS", "AXES")),
                "2-skill quest is not a bundle");
        Check.ok(!ChoicePolicy.isBundleQuest(java.util.Arrays.asList("SWORDS", "SWORDS", null)),
                "duplicates + non-weapons do not make a bundle");
        // shouldCreateChoice: mismatch scope, ask-all, all-mode, kill semantics
        Check.ok(ChoicePolicy.shouldCreateChoice("mismatch", false, mage, "SWORDS"),
                "mismatch creates a choice in mismatch mode");
        Check.ok(!ChoicePolicy.shouldCreateChoice("mismatch", false, mage, "WANDS"),
                "matching reward does not create a choice (scope A)");
        Check.ok(ChoicePolicy.shouldCreateChoice("mismatch", true, mage, "WANDS"),
                "ask-all toggle creates a choice for a matching reward (pivot)");
        Check.ok(ChoicePolicy.shouldCreateChoice("all", false, mage, "WANDS"),
                "all mode creates a choice for every weapon reward");
        Check.ok(!ChoicePolicy.shouldCreateChoice("all", false, mage, null),
                "non-weapon never creates a choice");
        // buildOptions: one per skill with a candidate, omission rule, keep-original last
        var opts = ChoicePolicy.buildOptions(List.of(
                new SwapPolicy.Candidate("auth_sword.yml", "SWORDS", 20, false),
                new SwapPolicy.Candidate("cl_wand.yml", "WANDS", 18, true),
                new SwapPolicy.Candidate("auth_wand.yml", "WANDS", 30, false)),
                20, "orig_spear.yml", "SPEARS");
        Check.eq(3, opts.size(), "options: sword + wand + keep-original (empty skills omitted)");
        Check.eq("auth_wand.yml", opts.get(1).candidate().filename(),
                "wand option prefers the authored unique over generated");
        Check.ok(opts.get(2).keepOriginal(), "last option is keep-original");
        // naming rule: generated renamed from original, authored keeps its own name
        var genOpt = new ChoicePolicy.Option("WANDS",
                new SwapPolicy.Candidate("cl_wand.yml", "WANDS", 20, true), false);
        Check.eq("Monster Slaying Wand", ChoicePolicy.displayNameFor(genOpt,
                "Monster Slaying Spear", "Generated Wand"), "generated fallback renamed from original (adapted)");
        var authOpt = new ChoicePolicy.Option("WANDS",
                new SwapPolicy.Candidate("auth_wand.yml", "WANDS", 20, false), false);
        Check.eq("Authored Wand", ChoicePolicy.displayNameFor(authOpt,
                "Monster Slaying Spear", "Authored Wand"), "authored unique keeps its own name");
        // PendingChoiceStore: create once, persist, claim transitions exactly once
        Path cdir = Files.createTempDirectory("qcr-choice");
        Path cfile = cdir.resolve("pending-choices.txt");
        PendingChoiceStore st1 = new PendingChoiceStore(cfile);
        UUID cp = UUID.randomUUID();
        var ch = new PendingChoiceStore.Choice(cp, "q.yml", "r.yml", 3, "SPEARS",
                123L, PendingChoiceStore.State.PENDING, "WANDS,STAVES", "Spear Name", "payout-1");
        Check.ok(st1.create(ch), "pending choice created");
        Check.ok(!st1.create(ch), "duplicate pending choice refused");
        PendingChoiceStore st2 = new PendingChoiceStore(cfile);
        Check.eq(1, st2.pendingFor(cp).size(), "pending choice persists across instances");
        Check.ok(st2.markClaimed(st2.pendingFor(cp).get(0)), "claim transition succeeds");
        Check.ok(!st2.markClaimed(ch), "second claim transition refused (exactly once)");
        Check.eq(0, new PendingChoiceStore(cfile).pendingFor(cp).size(),
                "claimed choice no longer pending after reload");
        // ChoicePrefs: default OFF, toggle persists
        Path pfile = cdir.resolve("choice-prefs.txt");
        ChoicePrefs pr1 = new ChoicePrefs(pfile);
        Check.ok(!pr1.askAll(cp), "ask-all defaults OFF");
        Check.ok(pr1.toggle(cp), "toggle turns ask-all ON");
        Check.ok(new ChoicePrefs(pfile).askAll(cp), "ask-all persists across instances");

        SwapLedger lp2 = new SwapLedger(dir.resolve("per-payout.txt"));
        Check.ok(lp2.isClaimed(p, "q.yml", "r.yml", "payout-1"), "per-payout claim persists");
        lp2.release(p, "q.yml", "r.yml", "payout-2");
        Check.ok(lp2.tryClaim(p, "q.yml", "r.yml", "payout-2"), "released payout can re-claim");
    }
}
