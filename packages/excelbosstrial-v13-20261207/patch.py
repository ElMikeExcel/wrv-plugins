import pathlib
root = pathlib.Path.home() / "workspace/retro-grant-route-20261207/src-v13"

# 1. GrantClaimPlan
p = root / "src/com/winkreyes/excelbosstrial/core/GrantClaimPlan.java"
s = p.read_text()
addition = '''
    /** v13: the emlootlevel form's mode word -
     *  {@code grantclaim <player> emlootlevel <loot-file> <level> <key>}
     *  credits ONE class-loot item generated at an explicit level,
     *  exactly once per key (the retro-grant route: the plain emloot
     *  form cannot set a level - its trailing word is a count - and
     *  carries no exactly-once key). */
    public static boolean isEmLootLevelForm(String modeWord) {
        return modeWord != null && modeWord.strip().equalsIgnoreCase("emlootlevel");
    }

    /** Why an emlootlevel parse failed. */
    public enum EmLootLevelError { LOOT_FILE, LEVEL, KEY }

    /** A validated emlootlevel grant: loot file, level, once-key. */
    public record EmLootLevelPlan(String lootFile, int level, String key) {
    }

    /** EmLootLevel parse outcome: exactly one of plan / error non-null. */
    public record EmLootLevelResult(EmLootLevelPlan plan, EmLootLevelError error) {
        public boolean ok() {
            return plan != null;
        }
    }

    /** The highest level an emlootlevel grant may build at. */
    public static final int MAX_LEVEL = 250;

    /**
     * Validate an emlootlevel grant: a bare loot file name (as the
     * emloot form), a level in 1..MAX_LEVEL, and a once-key naming
     * the (quest, reward) pair this grant pays - key convention
     * {@code <quest-file>:<reward-file>}; the key charset excludes
     * whitespace and slashes so the key can ride the claims
     * ledger's scope/run ids verbatim (its valid() forbids '/').
     */
    public static EmLootLevelResult parseEmLootLevel(String lootFile, String levelText, String keyText) {
        String file = lootFile == null ? "" : lootFile.strip();
        if (file.isEmpty() || file.indexOf('/') >= 0 || file.indexOf('\\\\') >= 0) {
            return new EmLootLevelResult(null, EmLootLevelError.LOOT_FILE);
        }
        int level;
        try {
            level = Integer.parseInt(levelText == null ? "" : levelText.strip());
        } catch (NumberFormatException notANumber) {
            return new EmLootLevelResult(null, EmLootLevelError.LEVEL);
        }
        if (level < 1 || level > MAX_LEVEL) {
            return new EmLootLevelResult(null, EmLootLevelError.LEVEL);
        }
        String key = keyText == null ? "" : keyText.strip();
        if (key.isEmpty() || key.length() > 120
                || key.chars().anyMatch(c -> Character.isWhitespace(c) || c == '/' || c == '\\\\')) {
            return new EmLootLevelResult(null, EmLootLevelError.KEY);
        }
        return new EmLootLevelResult(new EmLootLevelPlan(file, level, key), null);
    }

    /** The claims-ledger once-scope for a retro grant: one scope
     *  per (player, key), so a repeat invocation for the same
     *  player and key is a no-op and a different player or key is
     *  a different grant. Length stays inside the ledger's
     *  200-char id bound for any validated key. */
    public static String retroScope(java.util.UUID owner, String key) {
        return "retrogrant:" + owner + ":" + key;
    }
'''
s = s.rstrip()
assert s.endswith("}")
p.write_text(s[:s.rfind("}")] + addition + "}\n")
print("1 ok")

# 2. EmLootGateway buildAtLevel
p = root / "src/com/winkreyes/excelbosstrial/emloot/EmLootGateway.java"
s = p.read_text()
addition = '''
    /**
     * v13: build ONE stack of the named loot file at an explicit
     * level - the level-aware channel the plain build() lacks.
     * A CLASS_LOOT template goes through EliteMobs' own
     * ClassLootItemConstructor at the requested level (NORMAL
     * difficulty, BOSS rank - the same construction the
     * quest-class-rewards swap uses for a boss-drop-shaped
     * generation); any other item type goes through
     * CustomItem.generateItemStack(level, player, null), EM's
     * own levelled generation. Same never-throws contract as
     * build(): a non-OK status means nothing was built.
     */
    public Build buildAtLevel(String lootFile, Player recipient, int level) {
        if (seamDead) {
            return FAILED;
        }
        Plugin em = Bukkit.getPluginManager().getPlugin("EliteMobs");
        if (em == null || !em.isEnabled()) {
            return UNAVAILABLE;
        }
        try {
            if (!resolve(em)) {
                return FAILED;
            }
            Object customItem = getCustomItemMethod.invoke(null, lootFile);
            if (customItem == null) {
                return UNKNOWN;
            }
            ClassLoader cl = em.getClass().getClassLoader();
            Object built = null;
            boolean classLoot = false;
            try {
                Object type = customItem.getClass().getMethod("getItemType").invoke(customItem);
                classLoot = type != null && "CLASS_LOOT".equals(String.valueOf(type));
            } catch (Throwable ignored) {
                classLoot = false;
            }
            if (classLoot) {
                Class<?> ctor = Class.forName(
                        "com.magmaguy.elitemobs.items.itemconstructor.ClassLootItemConstructor", true, cl);
                Class<?> settings = Class.forName(
                        "com.magmaguy.elitemobs.config.ClassLootSettingsConfig", true, cl);
                Class<?> difficulty = Class.forName(
                        "com.magmaguy.elitemobs.config.ClassLootSettingsConfig$Difficulty", true, cl);
                Class<?> rank = Class.forName(
                        "com.magmaguy.elitemobs.config.ClassLootSettingsConfig$Rank", true, cl);
                Class<?> eliteEntity = Class.forName(
                        "com.magmaguy.elitemobs.mobconstructor.EliteEntity", true, cl);
                @SuppressWarnings({"unchecked", "rawtypes"})
                Object diff = Enum.valueOf((Class<Enum>) difficulty, "NORMAL");
                @SuppressWarnings({"unchecked", "rawtypes"})
                Object rnk = Enum.valueOf((Class<Enum>) rank, "BOSS");
                Method construct = ctor.getMethod("construct", customItem.getClass(),
                        int.class, difficulty, rank, eliteEntity, Player.class);
                built = construct.invoke(null, customItem, level, diff, rnk, null, recipient);
            }
            if (built == null) {
                Method gen = customItem.getClass().getMethod("generateItemStack",
                        int.class, Player.class,
                        Class.forName("com.magmaguy.elitemobs.mobconstructor.EliteEntity", true, cl));
                built = gen.invoke(customItem, level, recipient, null);
            }
            if (!(built instanceof ItemStack stack) || stack.getAmount() < 1
                    || stack.getType().isAir()) {
                markDead("EliteMobs built no usable levelled stack for " + lootFile);
                return FAILED;
            }
            return new Build(Status.OK, stack);
        } catch (Throwable t) {
            markDead("EliteMobs levelled item build failed for " + lootFile + ": " + t);
            return FAILED;
        }
    }
'''
s = s.rstrip()
assert s.endswith("}")
p.write_text(s[:s.rfind("}")] + addition + "}\n")
print("2 ok")

# 3. TeamClaims grantClaimOnce
p = root / "src/com/winkreyes/excelbosstrial/TeamClaims.java"
s = p.read_text()
addition = '''
 /** v13: whether a retro-grant once-scope is already consumed
  *  (the repeat-invocation check the adapter runs BEFORE it
  *  builds anything, so a repeat stores nothing new and builds
  *  nothing either). */
 boolean retroScopeConsumed(String scope){
  return ledger.consumedScopes().containsKey(scope);
 }
 /** v13: store one retro grant exactly once per scope, through
  *  the ledger's own winOnceScope path: the scope is consumed
  *  atomically with the win, so even a crash-shaped double call
  *  cannot pay twice (a second win under a consumed scope for a
  *  different encounter is refused by the ledger itself; the
  *  adapter's pre-check turns the ordinary repeat into a clean
  *  no-op before that point). The encounter id IS the scope, so
  *  the claims ledger names the (player, quest, reward) grant
  *  it holds. Returns the encounter id, or null when the scope
  *  was already consumed (nothing stored). */
 String grantClaimOnce(UUID owner,List<ItemStack> stacks,String scope)throws IOException{
  if(ledger.consumedScopes().containsKey(scope))return null;
  ledger.openEncounter(scope);
  ledger.qualify(scope,owner);
  List<TeamRewardLedger.RewardUnit> units=new ArrayList<>();
  for(int i=0;i<stacks.size();i++)units.add(new TeamRewardLedger.RewardUnit("grant:"+owner+":"+i,encode(stacks.get(i))));
  ledger.winOnceScope(scope,scope,"retro-grant-v1",Map.of(owner,List.copyOf(units)));
  presentToOwners(List.of(owner));
  return scope;
 }
'''
idx = s.rfind(" void offerMarkers(")
assert idx > 0
p.write_text(s[:idx] + addition + s[idx:])
print("3 ok")
