import pathlib
root = pathlib.Path.home() / "workspace/retro-grant-route-20261207/src-v13"
p = root / "src/com/winkreyes/excelbosstrial/ExcelBossTrial.java"
s = p.read_text()

# dispatch shape: allow 6-word emlootlevel form
old = """        boolean emLootShape = args.length >= 3 && GrantClaimPlan.isEmLootForm(args[2]);
        boolean fmmShape = args.length >= 3 && GrantClaimPlan.isFmmForm(args[2]);
        if (args.length != 4 && !((emLootShape || fmmShape) && args.length == 5)) {"""
new = """        boolean emLootShape = args.length >= 3 && GrantClaimPlan.isEmLootForm(args[2]);
        boolean fmmShape = args.length >= 3 && GrantClaimPlan.isFmmForm(args[2]);
        boolean emLootLevelShape = args.length >= 3 && GrantClaimPlan.isEmLootLevelForm(args[2]);
        if (args.length != 4 && !((emLootShape || fmmShape) && args.length == 5)
                && !(emLootLevelShape && args.length == 6)) {"""
assert old in s; s = s.replace(old, new)

old = """                    + " - or grantclaim <player> emloot <loot-file> [count]"
                    + " - or grantclaim <player> fmm <fmm-item-id> [count]"));"""
new = """                    + " - or grantclaim <player> emloot <loot-file> [count]"
                    + " - or grantclaim <player> emlootlevel <loot-file> <level> <key>"
                    + " - or grantclaim <player> fmm <fmm-item-id> [count]"));"""
assert old in s; s = s.replace(old, new)

old = """        if (GrantClaimPlan.isEmLootForm(args[2])) {
            handleGrantClaimEmLoot(sender, args, target, targetName, joined);
            return;
        }"""
new = """        if (GrantClaimPlan.isEmLootForm(args[2])) {
            handleGrantClaimEmLoot(sender, args, target, targetName, joined);
            return;
        }
        // v13: the emlootlevel form - ONE class-loot item built
        // at an explicit level, exactly once per (player, key).
        if (GrantClaimPlan.isEmLootLevelForm(args[2])) {
            handleGrantClaimEmLootLevel(sender, args, target, targetName, joined);
            return;
        }"""
assert old in s; s = s.replace(old, new)

# handler inserted before the fmm handler javadoc
marker = """    /**
     * 0.5.11: the fmm form of grantclaim -"""
handler = '''    /**
     * v13: the emlootlevel form of grantclaim -
     * {@code /bosstrial grantclaim <player> emlootlevel <loot-file> <level> <key>}
     * credits ONE EliteMobs class-loot item generated at the
     * named level into the player's claims, exactly once per
     * (player, key) - the level-aware retro-grant route (the
     * plain emloot form's trailing word is a count, not a level,
     * and its build path has no level channel at all, so an owed
     * class-loot weapon at a quest's level could not be credited
     * through it). The stack is built by EliteMobs' own
     * ClassLootItemConstructor at the requested level
     * (EmLootGateway.buildAtLevel) and stored through
     * TeamClaims.grantClaimOnce under the ledger's winOnceScope
     * for the (player, key) scope. The repeat check runs BEFORE
     * the build: a repeat invocation stores nothing new and
     * builds nothing. Any refusal (bad level, bad key, unknown
     * loot, EM absent, build failure) stores nothing. Every
     * attempt is audit-logged, like the other forms.
     */
    private void handleGrantClaimEmLootLevel(CommandSender sender, String[] args,
                                             UUID target, String targetName, String joined) {
        if (teamClaims == null) {
            getLogger().severe("BossTrial grantclaim FAILED (team claims unavailable) by "
                    + sender.getName() + ": " + joined);
            sender.sendMessage(color("&cTeam claims are unavailable; nothing was stored."));
            return;
        }
        GrantClaimPlan.EmLootLevelResult parsed = GrantClaimPlan.parseEmLootLevel(
                args[3], args[4], args[5]);
        if (!parsed.ok()) {
            getLogger().warning("BossTrial grantclaim REFUSED (" + parsed.error() + ") by "
                    + sender.getName() + ": " + joined);
            sender.sendMessage(color(parsed.error() == GrantClaimPlan.EmLootLevelError.LOOT_FILE
                    ? "&cLoot file must be a bare EliteMobs custom-item file name: " + args[3]
                    : parsed.error() == GrantClaimPlan.EmLootLevelError.LEVEL
                            ? "&cLevel must be a whole number from 1 to " + GrantClaimPlan.MAX_LEVEL
                                    + ": " + args[4]
                            : "&cKey must be 1-120 chars of [A-Za-z0-9._:-] naming the (quest, reward) pair: " + args[5]));
            return;
        }
        GrantClaimPlan.EmLootLevelPlan plan = parsed.plan();
        String scope = GrantClaimPlan.retroScope(target, plan.key());
        if (teamClaims.retroScopeConsumed(scope)) {
            getLogger().info("BossTrial grantclaim: retro grant ALREADY RECORDED for "
                    + targetName + " (" + target + ") key " + plan.key()
                    + " - repeat invocation, nothing new stored.");
            sender.sendMessage(color("&eRetro grant already recorded for " + targetName
                    + " (" + plan.key() + ") - nothing new stored."));
            return;
        }
        Player recipient = Bukkit.getPlayer(target);
        EmLootGateway.Build built = emLootGateway().buildAtLevel(plan.lootFile(), recipient, plan.level());
        if (built.status() != EmLootGateway.Status.OK) {
            refuseEmLoot(sender, joined, built.status(), plan.lootFile());
            return;
        }
        ItemStack stack = built.stack();
        stack.setAmount(1);
        String what = plan.lootFile() + " (" + stack.getType().name() + ") at level " + plan.level();
        try {
            String run = teamClaims.grantClaimOnce(target, List.of(stack), scope);
            if (run == null) {
                getLogger().info("BossTrial grantclaim: retro grant ALREADY RECORDED for "
                        + targetName + " (" + target + ") key " + plan.key()
                        + " - repeat invocation, nothing new stored.");
                sender.sendMessage(color("&eRetro grant already recorded for " + targetName
                        + " (" + plan.key() + ") - nothing new stored."));
                return;
            }
            getLogger().info("BossTrial grantclaim: " + sender.getName() + " granted "
                    + "1 x EM loot " + what + " to " + targetName
                    + " (" + target + ") as claim " + run + "/" + target
                    + " (key " + plan.key() + "); it waits in their /rewardschest.");
            sender.sendMessage(color("&aGranted 1 x " + what
                    + " to " + targetName + " - it waits in their /rewardschest."));
            notifyClaimRecipient(target);
        } catch (Exception failure) {
            getLogger().severe("BossTrial grantclaim FAILED by " + sender.getName() + " for "
                    + targetName + " (" + target + "), 1 x EM loot "
                    + what + ": " + failure.getMessage());
            sender.sendMessage(color("&cGrant failed; nothing was stored. See the server log."));
        }
    }


'''
assert marker in s; s = s.replace(marker, handler + marker)

# top usage line
old = "grantclaim <player> emloot <loot-file> [count]|grantclaim <player> fmm <fmm-item-id> [count]|armreturn"
new = "grantclaim <player> emloot <loot-file> [count]|grantclaim <player> emlootlevel <loot-file> <level> <key>|grantclaim <player> fmm <fmm-item-id> [count]|armreturn"
assert old in s; s = s.replace(old, new)
p.write_text(s)
print("ExcelBossTrial ok")

# BuildInfo v13
p = root / "src/com/winkreyes/excelbosstrial/core/BuildInfo.java"
s = p.read_text()
s = s.replace("EXC-BOSSTRIAL-v12-WRV-20261204-01-dep12", "EXC-BOSSTRIAL-v13-WRV-20261207-01-rg13")
s = s.replace('PART_B = "v12-WRV-"', 'PART_B = "v13-WRV-"')
s = s.replace('PART_C = "20261204-01-dep12"', 'PART_C = "20261207-01-rg13"')
s = s.replace('VERSION = "v12"', 'VERSION = "v13"')
s = s.replace("(SKU BOSSTRIAL, version v12, channel WRV - the family's own\n * server build, never distributed - minted Dec 4, 2026, seq 01.",
              "(SKU BOSSTRIAL, version v13, channel WRV - the family's own\n * server build, never distributed - minted Dec 7, 2026, seq 01.")
p.write_text(s)
print("BuildInfo ok")

# excel-build.txt
p = root / "excel-build.txt"
s = p.read_text()
s = s.replace("EXC-BOSSTRIAL-v12-WRV-20261204-01-dep12", "EXC-BOSSTRIAL-v13-WRV-20261207-01-rg13")
s = s.replace("version: v12", "version: v13")
s = s.replace("build-date: 2026-12-04", "build-date: 2026-12-07")
p.write_text(s)
print("excel-build ok", s)
