package excelemfixes.rewardsinbox;

/**
 * One reward waiting for a player, as the inbox shows it.
 *
 * @param providerId    the provider that owns it (routes the claim)
 * @param rewardId      the provider's own id for it (a pouch row id,
 *                      a rewards-chest claim id, ...)
 * @param itemName      plain item name, e.g. "Diamond Sword"
 * @param sourceLabel   plain source label, e.g. "Boss loot pouch"
 * @param arrivedMillis when it arrived (epoch ms), or 0 when the
 *                      source does not record it
 * @param icon          Java-menu icon material name (STONE fallback
 *                      is the renderer's)
 * @param opensSource   true when claiming opens the source's own
 *                      screen (the player takes it there) instead
 *                      of handing the item straight over
 */
public record WaitingReward(String providerId, String rewardId, String itemName,
                            String sourceLabel, long arrivedMillis, String icon,
                            boolean opensSource) {
    public WaitingReward {
        itemName = itemName == null || itemName.isBlank() ? "Reward" : itemName;
        sourceLabel = sourceLabel == null ? "" : sourceLabel;
        icon = icon == null || icon.isBlank() ? "CHEST" : icon;
    }
}
