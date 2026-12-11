package excelemfixes.rewardsinbox;

import excelemfixes.shared.Views;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The Rewards Inbox view model and every line of its player text:
 * waiting rewards in, shared Views out. No Bukkit types live here
 * (the skills-menu pattern), so the screens and wording are tested
 * on a plain JVM.
 *
 * One definition, both platforms: the shared MenuRenderer draws
 * these Views as a Java chest GUI or a Bedrock form. Everything a
 * Bedrock player needs (item, where it came from, when it arrived)
 * is in the button name itself, because forms have no hover lore.
 *
 * Plain language only: no plugin names, file names or internal
 * terms on any player surface.
 */
public final class InboxMenuModel {

    private InboxMenuModel() {}

    public static final String TITLE = "Rewards Inbox";
    public static final int PAGE_SIZE = 45;

    // ------------------------------------------------------------ actions

    public static final String ACTION_OPEN = "rewardsinbox:open";
    public static final String ACTION_ALL = "rewardsinbox:all";
    public static final String ACTION_ALL_YES = "rewardsinbox:all-yes";
    public static final String ACTION_VIEW_CHEST = "rewardsinbox:view:chest";
    public static final String ACTION_VIEW_LIST = "rewardsinbox:view:list";

    /** The action that switches AWAY from the given mode (the toggle). */
    public static String viewToggleAction(ViewMode mode) {
        return mode == ViewMode.CHEST ? ACTION_VIEW_LIST : ACTION_VIEW_CHEST;
    }

    /** Parses a view action into the mode it switches TO, or null. */
    public static ViewMode parseView(String action) {
        if (ACTION_VIEW_CHEST.equals(action)) return ViewMode.CHEST;
        if (ACTION_VIEW_LIST.equals(action)) return ViewMode.LIST;
        return null;
    }

    public static String pageAction(int page) {
        return "rewardsinbox:page:" + page;
    }

    public static String claimAction(WaitingReward r) {
        return "rewardsinbox:claim:" + r.providerId() + ":" + r.rewardId();
    }

    /** Parses a claim action into {providerId, rewardId}, or null. The
     *  reward id is everything after the provider id (it may hold ':'). */
    public static String[] parseClaim(String action) {
        if (action == null) return null;
        String[] parts = action.split(":", 4);
        if (parts.length != 4 || !parts[0].equals("rewardsinbox")
                || !parts[1].equals("claim") || parts[2].isEmpty() || parts[3].isEmpty()) {
            return null;
        }
        return new String[]{parts[2], parts[3]};
    }

    /** Parses a page action into its 0-based page, or -1. */
    public static int parsePage(String action) {
        if (action == null || !action.startsWith("rewardsinbox:page:")) return -1;
        try {
            return Math.max(0, Integer.parseInt(action.substring("rewardsinbox:page:".length())));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // -------------------------------------------------------------- views

    /** The inbox: one button per waiting reward, Claim everything, pages, Close. */
    public static Views.View inboxView(List<WaitingReward> rewards, int page,
                                       long nowMillis, ZoneId zone) {
        return inboxView(rewards, page, nowMillis, zone, ViewMode.CHEST);
    }

    /** The inbox in the player's chosen view (v88). The screens are
     *  the same shared definition either way; the mode only changes
     *  how the module renders it (chest menu vs TapDetails list)
     *  and which way the View toggle button points. */
    public static Views.View inboxView(List<WaitingReward> rewards, int page,
                                       long nowMillis, ZoneId zone, ViewMode mode) {
        int pages = Math.max(1, (rewards.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int p = Math.max(0, Math.min(page, pages - 1));
        List<Views.Button> buttons = new ArrayList<>();
        if (rewards.isEmpty()) {
            buttons.add(Views.Button.content("core:noop", "&7Nothing is waiting for you",
                    "LIGHT_GRAY_STAINED_GLASS_PANE",
                    List.of("&7Boss loot, rewards chest items and",
                            "&7quest weapon picks show up here",
                            "&7when they are saved for you.")));
        } else {
            int from = p * PAGE_SIZE;
            int to = Math.min(rewards.size(), from + PAGE_SIZE);
            for (WaitingReward r : rewards.subList(from, to)) {
                buttons.add(rewardButton(r, nowMillis, zone));
            }
            buttons.add(Views.Button.nav(ACTION_ALL,
                    "&aClaim everything (" + rewards.size() + ")", "HOPPER"));
        }
        if (p > 0) buttons.add(Views.Button.nav(pageAction(p - 1), "&fPrevious page", "ARROW"));
        if (p < pages - 1) buttons.add(Views.Button.nav(pageAction(p + 1), "&fNext page", "ARROW"));
        buttons.add(Views.Button.nav(viewToggleAction(mode),
                "&fView: " + mode.other().label().replace(" view", "") + " view", "COMPASS"));
        buttons.add(Views.Button.nav("core:close", "&fClose", "BARRIER"));
        String title = pages > 1 ? TITLE + " (" + (p + 1) + "/" + pages + ")" : TITLE;
        return new Views.View(title, buttons, intro(rewards.size()));
    }

    static String intro(int count) {
        if (count <= 0) return "Nothing is waiting for you right now.";
        return "You have " + count + " reward" + (count == 1 ? "" : "s")
                + " waiting. Tap one to claim it, or claim everything at once.";
    }

    static Views.Button rewardButton(WaitingReward r, long nowMillis, ZoneId zone) {
        String when = whenText(r.arrivedMillis(), nowMillis, zone);
        String name = "&f" + r.itemName() + " &7— " + r.sourceLabel() + ", " + when;
        List<String> lore = new ArrayList<>();
        lore.add("&7From: &f" + r.sourceLabel());
        lore.add("&7Arrived: &f" + when);
        lore.add(r.opensSource()
                ? "&eClick to open it and take it"
                : "&eClick to claim it — it goes straight to your bag");
        return Views.Button.content(claimAction(r), name, r.icon(), lore);
    }

    /** The claim-everything confirm step. */
    public static Views.View confirmAllView(List<WaitingReward> rewards) {
        int direct = 0;
        int opens = 0;
        for (WaitingReward r : rewards) {
            if (r.opensSource()) opens++; else direct++;
        }
        List<String> lore = new ArrayList<>();
        if (direct > 0) {
            lore.add("&7" + direct + " item" + (direct == 1 ? "" : "s")
                    + " will go straight to your bag.");
        }
        if (opens > 0) {
            lore.add("&7Rewards chest items and weapon picks open");
            lore.add("&7so you can take or pick them there.");
        }
        lore.add("&7Make room in your bag first.");
        List<Views.Button> buttons = new ArrayList<>();
        buttons.add(Views.Button.content(ACTION_ALL_YES,
                "&aYes, claim everything (" + rewards.size() + ")", "LIME_DYE", lore));
        buttons.add(Views.Button.nav("core:back", "&fBack", "ARROW"));
        StringBuilder intro = new StringBuilder("Claim all " + rewards.size() + " reward"
                + (rewards.size() == 1 ? "" : "s") + "?");
        if (direct > 0) {
            intro.append(' ').append(direct).append(direct == 1 ? " item goes" : " items go")
                    .append(" straight to your bag.");
        }
        if (opens > 0) {
            intro.append(" Rewards chest items and weapon picks open so you can take or pick them.");
        }
        return new Views.View("Claim everything?", buttons, intro.toString());
    }

    // ---------------------------------------------------------- list view

    /** One entry of the LIST view, in TapDetails' shape (id, short
     *  label, full detail text). Pure data: the module hands these
     *  to TapDetails when it is present, and the harness checks
     *  them without a server. */
    public record ListEntry(String id, String label, String detail) {}

    /** Special list-entry ids that are not rewards. */
    public static final String ENTRY_CLAIM_ALL = "__claim_all__";
    public static final String ENTRY_VIEW_CHEST = "__view_chest__";

    /**
     * The LIST view's entries for one inbox: one per waiting reward
     * (id = the claim route "provider:reward"), then Claim
     * everything (which still goes through its confirm step), then
     * the switch back to the chest view. A reward's detail names
     * the item, where it came from, when it arrived, and what
     * Select does — the words a hover would have shown.
     */
    public static List<ListEntry> listEntries(List<WaitingReward> rewards,
                                              long nowMillis, ZoneId zone) {
        List<ListEntry> out = new ArrayList<>();
        for (WaitingReward r : rewards) {
            String when = whenText(r.arrivedMillis(), nowMillis, zone);
            String detail = "From: " + r.sourceLabel()
                    + "\nArrived: " + when
                    + (r.opensSource()
                        ? "\nChoose Select to open it and take it there."
                        : "\nChoose Select to claim it — it goes straight to your bag.");
            out.add(new ListEntry(r.providerId() + ":" + r.rewardId(),
                    r.itemName() + " — " + r.sourceLabel() + ", " + when, detail));
        }
        if (!rewards.isEmpty()) {
            out.add(new ListEntry(ENTRY_CLAIM_ALL,
                    "Claim everything (" + rewards.size() + ")",
                    "Claim every reward waiting for you. You will be asked to confirm first."));
        }
        out.add(new ListEntry(ENTRY_VIEW_CHEST, "View: Chest view",
                "Switch to the chest view: rewards in a chest menu, one tap to claim."));
        return out;
    }

    /** Parses a list-entry reward id into {providerId, rewardId}, or null. */
    public static String[] parseListRewardId(String id) {
        if (id == null) return null;
        int cut = id.indexOf(':');
        if (cut <= 0 || cut == id.length() - 1) return null;
        return new String[]{id.substring(0, cut), id.substring(cut + 1)};
    }

    // --------------------------------------------------------------- text

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("h:mm a", Locale.US);
    private static final DateTimeFormatter DAY =
            DateTimeFormatter.ofPattern("MMM d", Locale.US);

    /** "today, 3:15 PM" / "yesterday, 9:02 AM" / "Dec 8" / "a while ago". */
    public static String whenText(long arrivedMillis, long nowMillis, ZoneId zone) {
        if (arrivedMillis <= 0) return "a while ago";
        ZonedDateTime at = Instant.ofEpochMilli(arrivedMillis).atZone(zone);
        LocalDate today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate();
        LocalDate day = at.toLocalDate();
        if (day.equals(today)) return "today, " + TIME.format(at);
        if (day.equals(today.minusDays(1))) return "yesterday, " + TIME.format(at);
        return DAY.format(at);
    }

    /** The login reminder line, or null when nothing is waiting. */
    public static String reminderLine(int waiting) {
        if (waiting <= 0) return null;
        return "&eYou have " + waiting + " reward" + (waiting == 1 ? "" : "s")
                + " waiting — &f/rewards";
    }

    /** The mid-session heads-up when boss loot lands in the pouch. */
    public static String arrivalLine(String itemName) {
        String item = itemName == null || itemName.isBlank() ? "A boss loot item" : itemName;
        return "&e" + item + " was saved for you — &f/rewards &eto claim it.";
    }

    /** One plain summary line for a claim-everything pass. */
    public static String claimAllSummary(List<ClaimOutcome> outs) {
        int got = 0;
        boolean kept = false;
        boolean opens = false;
        for (ClaimOutcome o : outs) {
            if (o.status() == ClaimOutcome.Status.CLAIMED) got += o.claimed();
            if (o.status() == ClaimOutcome.Status.KEPT) { kept = true; got += o.claimed(); }
            if (o.status() == ClaimOutcome.Status.OPENS_SOURCE) opens = true;
        }
        StringBuilder line = new StringBuilder();
        if (got > 0) line.append("You got ").append(got).append(" reward")
                .append(got == 1 ? "" : "s").append('.');
        if (kept) {
            if (line.length() > 0) line.append(' ');
            line.append("Some items could not be handed to you right now and are still saved for you.");
        }
        if (opens) {
            if (line.length() > 0) line.append(' ');
            line.append("The rest open next so you can take them.");
        }
        if (line.length() == 0) line.append("Nothing was waiting.");
        return line.toString();
    }
}
