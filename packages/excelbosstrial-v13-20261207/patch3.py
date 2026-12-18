import pathlib
root = pathlib.Path.home() / "workspace/retro-grant-route-20261207/src-v13"
p = root / "plugin.yml"
s = p.read_text()
s = s.replace("version: v12", "version: v13", 1)
old = "v12 declares the minor fail-soft seams in plugin.yml softdepend (floodgate, mcMMO, Vault) for completeness (dependency-map fix #9); no behaviour changes from 0.5.11."
new = old + " v13 adds the emlootlevel form of grantclaim - grantclaim <player> emlootlevel <loot-file> <level> <key> credits ONE EliteMobs class-loot item generated at the named level (EliteMobs' own ClassLootItemConstructor, NORMAL difficulty, BOSS rank) into a player's rewards claims, exactly once per (player, key) under the claims ledger's once-scope for that pair, so a quest's owed class-loot weapon can be retro-granted at the quest's own level and a repeat invocation stores nothing new; every other grantclaim form is exactly as v12 shipped it."
assert old in s; s = s.replace(old, new)
old = "grantclaim <player> emloot <loot-file> [count]|grantclaim <player> fmm <fmm-item-id> [count]|armreturn"
new = "grantclaim <player> emloot <loot-file> [count]|grantclaim <player> emlootlevel <loot-file> <level> <key>|grantclaim <player> fmm <fmm-item-id> [count]|armreturn"
assert old in s; s = s.replace(old, new)
p.write_text(s)
print("plugin.yml ok")

p = root / "tests/com/winkreyes/excelbosstrial/core/PluginYmlParseTest.java"
s = p.read_text()
s = s.replace('check("v12".equals(plugin.getString("version")),\n                "plugin.yml version is v12");',
              'check("v13".equals(plugin.getString("version")),\n                "plugin.yml version is v13");')
s = s.replace('check(description.contains("0.5.11 adds the fmm form of grantclaim"),\n                "plugin.yml description carries the 0.5.11 sentence");',
              'check(description.contains("0.5.11 adds the fmm form of grantclaim"),\n                "plugin.yml description carries the 0.5.11 sentence");\n        check(description.contains("v13 adds the emlootlevel form of grantclaim"),\n                "plugin.yml description carries the v13 sentence");')
p.write_text(s)
print("test ok")
