package com.winkreyes.tapdetails;

import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Consumer;

/**
 * Public entry point for caller plugins.
 *
 * TapDetails.show(player, title, entries, onSelect):
 *   - Bedrock player + form transport available: shows the list form.
 *     First tap on an entry opens its detail screen (name + detail lines)
 *     with Select / Back buttons. Only Select reports the entry id to
 *     onSelect. Back returns to the list. Closing any screen reports
 *     nothing.
 *   - Anything else (Java player, no Geyser/Floodgate, transport failure):
 *     returns false and the caller falls back to its own direct-selection
 *     menu, exactly as if TapDetails were absent.
 */
public final class TapDetailsAPI {

    private TapDetailsAPI() {}

    /** True when this player can be shown a TapDetails form right now. */
    public static boolean isAvailable(Player player) {
        return TapDetailsPlugin.instance() != null && FormBridge.isBedrockPlayer(player);
    }

    /**
     * Show the two-tap list for {@code entries}.
     * @return true if the form was sent; false = caller must fall back.
     */
    public static boolean show(Player player, String title, List<TapEntry> entries,
                               Consumer<String> onSelect) {
        return show(player, title, entries, onSelect, () -> {});
    }

    public static boolean show(Player player, String title, List<TapEntry> entries,
                               Consumer<String> onSelect, Runnable onCancel) {
        TapDetailsPlugin plugin = TapDetailsPlugin.instance();
        if (plugin == null || player == null || entries == null || entries.isEmpty()) return false;
        if (!FormBridge.isBedrockPlayer(player)) return false;
        DetailFlow flow = new DetailFlow(entries);
        return sendList(plugin, player, title, flow, onSelect, onCancel);
    }

    private static boolean sendList(TapDetailsPlugin plugin, Player player, String title,
                                    DetailFlow flow, Consumer<String> onSelect, Runnable onCancel) {
        List<String> buttons = flow.entries().stream().map(TapEntry::label).toList();
        return FormBridge.sendForm(player, title, "", buttons,
            idx -> {
                flow.tap(idx);
                switch (flow.state()) {
                    case DETAIL -> sendDetail(plugin, player, title, flow, onSelect, onCancel);
                    case CLOSED -> onCancel.run();
                    default -> { /* LIST/SELECTED cannot occur from a list tap */ }
                }
            },
            () -> { flow.close(); onCancel.run(); },
            plugin.getLogger());
    }

    private static void sendDetail(TapDetailsPlugin plugin, Player player, String title,
                                   DetailFlow flow, Consumer<String> onSelect, Runnable onCancel) {
        TapEntry e = flow.detailEntry();
        if (e == null) return;
        List<String> buttons = List.of(plugin.selectWord(), plugin.backWord());
        boolean sent = FormBridge.sendForm(player, e.label(), e.detail(), buttons,
            idx -> {
                flow.tap(idx);
                switch (flow.state()) {
                    case SELECTED -> onSelect.accept(flow.selectedId());
                    case LIST -> sendList(plugin, player, title, flow, onSelect, onCancel);
                    case CLOSED -> onCancel.run();
                    default -> { /* DETAIL cannot occur from a detail tap */ }
                }
            },
            () -> { flow.close(); onCancel.run(); },
            plugin.getLogger());
        if (!sent) onCancel.run();
    }
}
