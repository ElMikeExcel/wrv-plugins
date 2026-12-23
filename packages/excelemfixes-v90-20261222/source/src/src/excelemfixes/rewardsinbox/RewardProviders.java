package excelemfixes.rewardsinbox;

import java.util.List;

/**
 * THE provider list — the Rewards Inbox's ModuleRegistry. Adding a
 * reward source to the inbox = write its provider class (implements
 * {@link RewardProvider}, constructor taking a {@link ProviderContext})
 * and add one line here. The inbox screen, the login reminder, the
 * arrival count and the Excel menu count all read the registry built
 * from this list, so the new source appears in every one of them with
 * no other change — and it never gets a box, command or inventory of
 * its own. Its config toggle is
 * modules.rewards-inbox.providers.<id>.enabled (default on, no config
 * edit needed).
 *
 * Order here is the inbox's tie-break order for rewards that arrived
 * at the same moment, and the order "claim all" visits sources in.
 */
public final class RewardProviders {

    private RewardProviders() {}

    public static List<RewardProvider> all(ProviderContext ctx) {
        return List.of(
                new ExcelDropsPouchProvider(ctx),
                new RewardsChestProvider(ctx),
                new QuestWeaponPickProvider(ctx)
        );
    }
}
