# ExcelMenu entry — staged spec for the v50 surfaces pass

Status: STAGED Dec 3, 2026. ExcelMenu is config-driven (live pull Dec 2, 2026: plugins/ExcelMenu/menus/server-menu.yml, format `player: <command>`). Placement route: a live-edit text placement in the post-install surfaces pass (or a follow-on TEXT entry if the surfaces lane prefers), adding ONE button and renaming the rewards-chest references.

## Add: The Vault button (Server Menu)

```yaml
  vault:
    material: ENDER_CHEST
    name: '&5&lThe Vault'
    lore:
    - '&7Banked boss kills never expire.'
    - '&7On Wednesdays and Sundays, spend 30 kills'
    - '&7of one boss on a missing set piece.'
    slot: 43
    left-click:
    - '[player] vault'
```

Notes: slot 43 is a free slot in the live 54-slot layout as pulled Dec 2, 2026 (verify against the then-live file at placement time; pick any free slot if 43 is taken). The /vault command is registered by ExcelEMFixes v50 for Java players; Bedrock players reach the same menu through the Excel menu family (ExcelEMFixes serves the Bedrock form itself when a Bedrock player runs /vault).

## Rename: rewards-chest references

Any ExcelMenu entry whose click runs or names `bossrewards` switches to `rewardschest` (the command's primary name from ExcelBossTrial 0.5.10). /bossrewards remains a working alias, so this is a naming pass, not a repair.
