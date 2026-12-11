package excelemfixes.rewardsinbox;
import excelemfixes.exceldrops.*;
import excelemfixes.questclassrewards.PendingChoiceStore;
import excelemfixes.shared.ItemNames;
import excelemfixes.shared.Views;
import org.bukkit.entity.Player;
import java.io.*;
import java.lang.reflect.Proxy;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import java.util.function.Supplier;
/** v87 Rewards Inbox harness (plain JVM, house pattern): the provider
 *  registry's count/list across providers, claim routing exactly-once
 *  per provider (against the REAL pouch store and a real BossTrial-format
 *  claims file), the login reminder firing only when the inbox is
 *  non-empty, the shared menu definition, and the one-class future
 *  provider. Run: see run-tests-rewardsinbox.sh. */
public final class RewardsInboxHarness {
  static int pass=0, fail=0;
  static void check(String n, boolean c){ if(c){pass++; System.out.println("PASS "+n);} else {fail++; System.out.println("FAIL "+n);} }

  // ---------------------------------------------------------- fakes
  static final List<String> said = new ArrayList<>();
  static Player player(UUID id, String name) {
    return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class}, (p, m, a) -> {
      switch (m.getName()) {
        case "getUniqueId": return id;
        case "getName": return name;
        case "isOnline": return true;
        case "sendMessage": said.add(String.valueOf(a[0])); return null;
        case "hashCode": return id.hashCode();
        case "equals": return p == a[0];
        case "toString": return "FakePlayer[" + name + "]";
        default:
          Class<?> r = m.getReturnType();
          if (r == boolean.class) return false;
          if (r == int.class || r == long.class || r == double.class || r == float.class || r == short.class || r == byte.class) return 0;
          return null;
      }
    });
  }

  /** Writes a claims file in ExcelBossTrial's TRW1 v2 layout (TeamRewardLedger.encode). */
  record C(String id, String enc, String plan, UUID owner, String state, List<String> payloads) {}
  static byte[] trw1(List<C> claims) throws Exception {
    ByteArrayOutputStream b = new ByteArrayOutputStream();
    try (DataOutputStream d = new DataOutputStream(b)) {
      d.writeInt(0x54525731); d.writeInt(2);
      Map<String, C> encs = new LinkedHashMap<>(); for (C c : claims) encs.putIfAbsent(c.enc(), c);
      d.writeInt(encs.size());
      for (C c : encs.values()) { d.writeUTF(c.enc()); d.writeUTF("WON"); d.writeUTF(c.plan()); d.writeInt(1); d.writeUTF(c.owner().toString()); }
      d.writeInt(claims.size());
      for (C c : claims) {
        d.writeUTF(c.id()); d.writeUTF(c.enc()); d.writeUTF(c.plan()); d.writeUTF(c.owner().toString()); d.writeUTF(c.state());
        d.writeUTF(c.state().equals("OWED") ? "" : UUID.randomUUID().toString());
        d.writeInt(c.payloads().size());
        int i = 0; for (String p : c.payloads()) { d.writeUTF("grant:" + c.owner() + ":" + (i++)); d.writeUTF(p); }
      }
      d.writeInt(0);
    }
    byte[] body = b.toByteArray();
    b.write(MessageDigest.getInstance("SHA-256").digest(body));
    return b.toByteArray();
  }

  /** A counting provider (routing proofs + the one-class future provider). */
  static final class CountingProvider implements RewardProvider {
    final String id; final Map<UUID, List<WaitingReward>> rows = new HashMap<>(); boolean available = true; boolean explode = false;
    int claimOneCalls = 0, claimAllCalls = 0; final List<String> claimedIds = new ArrayList<>();
    CountingProvider(String id) { this.id = id; }
    CountingProvider add(UUID p, String rid, long at) { rows.computeIfAbsent(p, k -> new ArrayList<>()).add(new WaitingReward(id, rid, "Thing " + rid, "Mailbox", at, "PAPER", false)); return this; }
    public String id() { return id; }
    public String displayName() { return id; }
    public boolean isAvailable() { return available; }
    public List<WaitingReward> waiting(UUID p) { if (explode) throw new IllegalStateException("boom"); return new ArrayList<>(rows.getOrDefault(p, List.of())); }
    public ClaimOutcome claimOne(Player p, String rid) { claimOneCalls++; claimedIds.add(rid); boolean had = rows.getOrDefault(p.getUniqueId(), new ArrayList<>()).removeIf(r -> r.rewardId().equals(rid)); return had ? ClaimOutcome.claimed(1, "ok") : ClaimOutcome.alreadyClaimed(); }
    public ClaimOutcome claimAll(Player p) { claimAllCalls++; int n = rows.getOrDefault(p.getUniqueId(), List.of()).size(); rows.remove(p.getUniqueId()); return ClaimOutcome.claimed(n, "ok"); }
  }

  public static void main(String[] a) throws Exception {
    ZoneId zone = ZoneId.of("America/Chicago");
    UUID alice = UUID.fromString("00000000-0000-0000-0000-00000000a11c");
    UUID bob = UUID.fromString("00000000-0000-0000-0000-000000000b0b");
    Player pa = player(alice, "Alice"), pb = player(bob, "Bob");
    Path tmp = Files.createTempDirectory("rewards-inbox");

    // ----- the REAL pouch store, wrapped exactly as the live adapter wraps it
    ExcelDropsStateStore store = new ExcelDropsStateStore(tmp.resolve("exceldrops-state.yml").toFile(), null);
    ExcelDropsStateStore.PendingDelivery r1 = store.addDelivery(alice.toString(), "chest-1", "0-DIAMOND_SWORD", "U1RBQ0stMQ==", ExcelDropsStateStore.DeliveryReason.OVERFLOW, 1_000_000L);
    ExcelDropsStateStore.PendingDelivery r2 = store.addDelivery(alice.toString(), "chest-1", "1-GOLDEN_APPLE", "U1RBQ0stMg==", ExcelDropsStateStore.DeliveryReason.OFFLINE_WINNER, 3_000_000L);
    ExcelDropsStateStore.PendingDelivery rb = store.addDelivery(bob.toString(), "chest-2", "0-SHIELD", "U1RBQ0stMw==", ExcelDropsStateStore.DeliveryReason.OVERFLOW, 2_000_000L);
    final int[] nameReads = {0};
    final int[] handOvers = {0}; final boolean[] handOverWorks = {true}; final int[] pouchClaimAllCalls = {0};
    ExcelDropsPouchProvider.Pouch realPouch = new ExcelDropsPouchProvider.Pouch() {
      public List<ExcelDropsStateStore.PendingDelivery> waitingRows(String pid) { return store.deliveriesFor(pid); }
      public String itemName(ExcelDropsStateStore.PendingDelivery row) { nameReads[0]++; return ItemNames.prettyMaterial(ItemNames.materialOfKey(row.itemKey)); }
      public String icon(ExcelDropsStateStore.PendingDelivery row) { return ItemNames.materialOfKey(row.itemKey); }
      public PouchRowClaim.Result claimRow(Player p, String id) { return PouchRowClaim.claim(store, p.getUniqueId().toString(), id, s -> { if (!handOverWorks[0]) return false; handOvers[0]++; return true; }, "inbox"); }
      public ExcelDropsFixModule.PouchClaim claimAll(Player p) { pouchClaimAllCalls[0]++; int n = 0; for (ExcelDropsStateStore.PendingDelivery d : new ArrayList<>(store.deliveriesFor(p.getUniqueId().toString()))) { handOvers[0]++; if (store.removeDelivery(d.deliveryId)) n++; } return new ExcelDropsFixModule.PouchClaim(n, List.of(), false); }
    };
    final ExcelDropsPouchProvider.Pouch[] pouchRef = {realPouch};
    ExcelDropsPouchProvider pouch = new ExcelDropsPouchProvider(() -> pouchRef[0]);

    // ----- a real BossTrial-format claims file
    String pay = "paper-item-v1:QUJD";
    List<C> claims = List.of(
        new C("console-grant:20261210-151500-1/" + alice, "console-grant:20261210-151500-1", "console-grant-v1", alice, "OWED", List.of(pay)),
        new C("seal:wither:77/" + alice, "seal:wither:77", "repeat-layer-v1", alice, "OWED", List.of(pay, pay, pay)),
        new C("seal:wither:70/" + alice, "seal:wither:70", "repeat-layer-v1", alice, "DELIVERED", List.of(pay)),
        new C("trio:elder:1/" + alice, "trio:elder:1", "component-credit:x", alice, "OWED", List.of()),
        new C("console-grant:20261209-090000-2/" + bob, "console-grant:20261209-090000-2", "console-grant-v1", bob, "OWED", List.of(pay)),
        new C("quest-retro:q1/" + alice, "quest-retro:q1", "retro-grant-v1", alice, "REVIEW", List.of(pay)));
    final byte[][] file = {trw1(claims)};
    final byte[] original = file[0].clone();
    final int[] chestOpens = {0};
    RewardsChestProvider.Chest fakeChest = new RewardsChestProvider.Chest() {
      public boolean present() { return true; }
      public byte[] readClaimsFile() { return file[0]; }
      public String unitName(String p) { return "Wither Blade"; }
      public String unitIcon(String p) { return "NETHERITE_SWORD"; }
      public boolean openChest(Player p) { chestOpens[0]++; return true; }
    };
    RewardsChestProvider chest = new RewardsChestProvider(fakeChest, zone);

    // ----- quest weapon picks through the real PendingChoiceStore
    PendingChoiceStore picksStore = new PendingChoiceStore(tmp.resolve("pending-choices.txt"));
    PendingChoiceStore.Choice pick = new PendingChoiceStore.Choice(alice, "quest_a.yml", "rusty_axe.yml", 12, "AXES", 2_500_000L, PendingChoiceStore.State.PENDING, "", "Rusty Axe", "p1");
    picksStore.create(pick);
    final int[] pickerOpens = {0};
    QuestWeaponPickProvider.Picks fakePicks = new QuestWeaponPickProvider.Picks() {
      public List<PendingChoiceStore.Choice> pending(UUID p) { return picksStore.pendingFor(p); }
      public void openPicker(Player p) { pickerOpens[0]++; }
    };
    QuestWeaponPickProvider picks = new QuestWeaponPickProvider(() -> fakePicks);

    RewardRegistry reg = new RewardRegistry(List.of(pouch, chest, picks), null, null);

    // ========== 1. registry count / list across providers
    check("count-across-providers", reg.totalWaiting(alice) == 5);
    check("pouch-count-reads-no-items", nameReads[0] == 0);
    check("count-per-provider", reg.countsByProvider(alice).equals(Map.of(ExcelDropsPouchProvider.ID, 2, RewardsChestProvider.ID, 2, QuestWeaponPickProvider.ID, 1)));
    List<WaitingReward> la = reg.allWaiting(alice);
    check("list-size-matches-count", la.size() == reg.totalWaiting(alice));
    check("list-has-every-provider", la.stream().map(WaitingReward::providerId).distinct().count() == 3);
    check("count-is-per-player", reg.totalWaiting(bob) == 2 && reg.allWaiting(bob).stream().allMatch(r -> r.rewardId().contains(bob.toString()) || r.rewardId().equals(rb.deliveryId)));
    check("chest-waiting-is-bosstrial-definition", chest.waiting(alice).size() == 2
        && chest.waiting(alice).stream().noneMatch(r -> r.rewardId().contains(":70/") || r.rewardId().startsWith("trio:") || r.rewardId().startsWith("quest-retro")));
    check("list-oldest-first", isSorted(la));
    check("source-labels", la.stream().anyMatch(r -> r.sourceLabel().equals("Boss loot pouch"))
        && la.stream().anyMatch(r -> r.sourceLabel().equals(RewardsChestFile.LABEL_GRANT))
        && la.stream().anyMatch(r -> r.sourceLabel().equals(RewardsChestFile.LABEL_BOSS))
        && la.stream().anyMatch(r -> r.sourceLabel().equals(QuestWeaponPickProvider.LABEL)));
    check("arrival-times-carried", la.stream().anyMatch(r -> r.arrivedMillis() == 1_000_000L)
        && la.stream().anyMatch(r -> r.arrivedMillis() == LocalDateTime.of(2026, 12, 10, 15, 15).atZone(zone).toInstant().toEpochMilli()));
    check("multi-item-claim-named", la.stream().anyMatch(r -> r.itemName().equals("Wither Blade and 2 more")));
    check("pouch-item-plain-name", la.stream().anyMatch(r -> r.itemName().equals("Diamond Sword")));
    check("pick-item-plain-name", la.stream().anyMatch(r -> r.itemName().equals("Pick your weapon: Rusty Axe")));
    RewardRegistry onlyChest = new RewardRegistry(List.of(pouch, chest, picks), Set.of(RewardsChestProvider.ID), null);
    check("disabled-providers-not-counted", onlyChest.totalWaiting(alice) == 2 && onlyChest.allWaiting(alice).size() == 2 && onlyChest.provider(ExcelDropsPouchProvider.ID) == null);
    pouchRef[0] = null;
    check("unavailable-provider-counts-zero", reg.totalWaiting(alice) == 3 && reg.allWaiting(alice).size() == 3);
    check("unavailable-provider-claim-refused", reg.claimOne(pa, ExcelDropsPouchProvider.ID, r1.deliveryId).status() == ClaimOutcome.Status.UNAVAILABLE && store.deliveries().size() == 3);
    pouchRef[0] = realPouch;
    CountingProvider broken = new CountingProvider("broken").add(alice, "x", 1); broken.explode = true;
    RewardRegistry withBroken = new RewardRegistry(List.of(pouch, broken, chest), null, null);
    check("broken-provider-fail-soft", withBroken.totalWaiting(alice) == 4 && withBroken.allWaiting(alice).size() == 4);
    RewardProvider liar = new RewardProvider() {
      public String id() { return "liar"; } public String displayName() { return "liar"; } public boolean isAvailable() { return true; }
      public List<WaitingReward> waiting(UUID p) { return List.of(new WaitingReward(ExcelDropsPouchProvider.ID, r1.deliveryId, "x", "y", 0, "STONE", false)); }
      public ClaimOutcome claimOne(Player p, String r) { return ClaimOutcome.nothing(); } public ClaimOutcome claimAll(Player p) { return ClaimOutcome.nothing(); } };
    check("provider-cannot-list-foreign-rows", new RewardRegistry(List.of(liar), null, null).allWaiting(alice).isEmpty());
    check("chest-file-fail-closed-corrupt", RewardsChestFile.waitingFor(corrupt(file[0]), alice).isEmpty());
    check("chest-file-fail-closed-absent", RewardsChestFile.waitingFor(null, alice).isEmpty() && RewardsChestFile.waitingFor(new byte[10], alice).isEmpty());

    // ========== 2. claim routing exactly-once per provider
    CountingProvider p1 = new CountingProvider("one").add(alice, "a", 1).add(alice, "b", 2);
    CountingProvider p2 = new CountingProvider("two").add(alice, "c", 3);
    CountingProvider p3 = new CountingProvider("three");
    CountingProvider p4 = new CountingProvider("four").add(alice, "d", 4);
    RewardRegistry routing = new RewardRegistry(List.of(p1, p2, p3, p4), Set.of("one", "two", "three"), null);
    ClaimOutcome o = routing.claimOne(pa, "two", "c");
    check("claim-one-routes-to-owner-only", o.status() == ClaimOutcome.Status.CLAIMED && p2.claimOneCalls == 1 && p1.claimOneCalls == 0 && p3.claimOneCalls == 0 && p4.claimOneCalls == 0 && p2.claimedIds.equals(List.of("c")));
    check("claim-one-unknown-provider-refused", routing.claimOne(pa, "nope", "c").status() == ClaimOutcome.Status.UNAVAILABLE && p2.claimOneCalls == 1);
    check("claim-one-disabled-provider-refused", routing.claimOne(pa, "four", "d").status() == ClaimOutcome.Status.UNAVAILABLE && p4.claimOneCalls == 0);
    List<ClaimOutcome> outs = routing.claimAll(pa);
    check("claim-all-each-provider-once", p1.claimAllCalls == 1 && p2.claimAllCalls == 0 && p3.claimAllCalls == 0 && p4.claimAllCalls == 0 && outs.size() == 1);
    routing.claimAll(pa);
    check("claim-all-again-calls-nobody", p1.claimAllCalls == 1 && routing.totalWaiting(alice) == 0);

    // pouch: the real store, the real deliver-then-remove rule
    handOvers[0] = 0;
    handOverWorks[0] = false;
    o = reg.claimOne(pa, ExcelDropsPouchProvider.ID, r1.deliveryId);
    check("pouch-failed-handover-kept", o.status() == ClaimOutcome.Status.KEPT && store.deliveriesFor(alice.toString()).size() == 2 && handOvers[0] == 0);
    handOverWorks[0] = true;
    o = reg.claimOne(pa, ExcelDropsPouchProvider.ID, r1.deliveryId);
    check("pouch-claim-one-delivers", o.status() == ClaimOutcome.Status.CLAIMED && o.claimed() == 1 && handOvers[0] == 1 && store.deliveriesFor(alice.toString()).size() == 1 && o.message().equals("You got Diamond Sword."));
    o = reg.claimOne(pa, ExcelDropsPouchProvider.ID, r1.deliveryId);
    check("pouch-claim-one-exactly-once", o.status() == ClaimOutcome.Status.ALREADY_CLAIMED && handOvers[0] == 1);
    o = reg.claimOne(pa, ExcelDropsPouchProvider.ID, rb.deliveryId);
    check("pouch-cannot-claim-anothers-row", o.status() == ClaimOutcome.Status.ALREADY_CLAIMED && handOvers[0] == 1 && store.deliveriesFor(bob.toString()).size() == 1);
    try {
      ExcelDropsStateStore reread = new ExcelDropsStateStore(tmp.resolve("exceldrops-state.yml").toFile(), null);
      reread.load();
      check("pouch-claim-persisted", reread.deliveries().size() == 2 && reread.deliveries().stream().noneMatch(d -> d.deliveryId.equals(r1.deliveryId)));
    } catch (Exception e) { check("pouch-claim-persisted", false); }
    check("pouch-claim-audited", Files.readString(tmp.resolve("exceldrops-audit.log")).contains("delivered-pending row=" + r1.deliveryId + " item=0-DIAMOND_SWORD via=inbox"));
    o = pouch.claimAll(pa);
    check("pouch-claim-all-routes-once", pouchClaimAllCalls[0] == 1 && o.status() == ClaimOutcome.Status.CLAIMED && o.claimed() == 1 && store.deliveriesFor(alice.toString()).isEmpty());
    check("pouch-claim-all-empty-is-nothing", pouch.claimAll(pa).status() == ClaimOutcome.Status.NOTHING_WAITING && pouchClaimAllCalls[0] == 2);
    check("pouch-row-legacy-no-stack", PouchRowClaim.claim(store, bob.toString(), store.addDelivery(bob.toString(), "c", "k", null, ExcelDropsStateStore.DeliveryReason.SHUTDOWN, 1L).deliveryId, s -> true, "t") == PouchRowClaim.Result.NO_STACK);

    // rewards chest: hand-off to BossTrial's own screen, never a write
    String waitingId = "console-grant:20261210-151500-1/" + alice;
    o = reg.claimOne(pa, RewardsChestProvider.ID, waitingId);
    check("chest-claim-one-opens-source", o.status() == ClaimOutcome.Status.OPENS_SOURCE && o.handoff() != null && chestOpens[0] == 0);
    o.handoff().run();
    check("chest-claim-one-opens-once", chestOpens[0] == 1);
    check("chest-provider-never-writes", Arrays.equals(file[0], original));
    o = reg.claimOne(pa, RewardsChestProvider.ID, "seal:wither:70/" + alice);
    check("chest-delivered-claim-refused", o.status() == ClaimOutcome.Status.ALREADY_CLAIMED && o.handoff() == null && chestOpens[0] == 1);
    o = reg.claimOne(pa, RewardsChestProvider.ID, "console-grant:20261209-090000-2/" + bob);
    check("chest-anothers-claim-refused", o.status() == ClaimOutcome.Status.ALREADY_CLAIMED && chestOpens[0] == 1);
    List<C> taken = new ArrayList<>(claims); taken.set(0, new C(waitingId, "console-grant:20261210-151500-1", "console-grant-v1", alice, "DELIVERED", List.of(pay)));
    file[0] = trw1(taken);
    check("chest-read-back-sees-bosstrial-delivery", chest.waitingCount(alice) == 1 && reg.claimOne(pa, RewardsChestProvider.ID, waitingId).status() == ClaimOutcome.Status.ALREADY_CLAIMED);
    o = chest.claimAll(pa); o.handoff().run();
    check("chest-claim-all-one-handoff", o.status() == ClaimOutcome.Status.OPENS_SOURCE && chestOpens[0] == 2);
    check("chest-claim-all-empty-for-bob-after", new RewardsChestProvider(fakeChest, zone).claimAll(player(UUID.randomUUID(), "Nobody")).status() == ClaimOutcome.Status.NOTHING_WAITING && chestOpens[0] == 2);

    // weapon picks: hand-off to the existing pick screen
    o = reg.claimOne(pa, QuestWeaponPickProvider.ID, pick.key());
    check("pick-claim-opens-picker", o.status() == ClaimOutcome.Status.OPENS_SOURCE && pickerOpens[0] == 0);
    o.handoff().run();
    check("pick-claim-opens-once", pickerOpens[0] == 1);
    check("pick-unknown-refused", reg.claimOne(pa, QuestWeaponPickProvider.ID, "nope").status() == ClaimOutcome.Status.ALREADY_CLAIMED && pickerOpens[0] == 1);

    // ========== 3. login reminder fires only when non-empty
    said.clear();
    List<String> sent = new ArrayList<>();
    RewardRegistry emptyReg = new RewardRegistry(List.of(new CountingProvider("e1"), new CountingProvider("e2")), null, null);
    check("reminder-silent-when-empty", !LoginReminder.fire(true, emptyReg, alice, sent::add) && sent.isEmpty());
    RewardRegistry three = new RewardRegistry(List.of(new CountingProvider("x").add(alice, "1", 1).add(alice, "2", 2), new CountingProvider("y").add(alice, "3", 3)), null, null);
    check("reminder-fires-once-when-waiting", LoginReminder.fire(true, three, alice, sent::add) && sent.size() == 1);
    check("reminder-line-text", sent.get(0).equals("&eYou have 3 rewards waiting — &f/rewards"));
    check("reminder-counts-all-providers", sent.get(0).contains(" 3 "));
    check("reminder-off-switch", !LoginReminder.fire(false, three, alice, sent::add) && sent.size() == 1);
    check("reminder-other-player-empty", !LoginReminder.fire(true, three, bob, sent::add) && sent.size() == 1);
    check("reminder-singular", InboxMenuModel.reminderLine(1).equals("&eYou have 1 reward waiting — &f/rewards") && InboxMenuModel.reminderLine(0) == null);

    // ========== 4. the one-class future provider shows up everywhere
    CountingProvider mailbox = new CountingProvider("mailbox").add(alice, "letter-1", 5L);
    RewardRegistry future = new RewardRegistry(List.of(new CountingProvider("old").add(alice, "o", 4L), mailbox), null, null);
    List<String> fs = new ArrayList<>();
    check("future-provider-in-count", future.totalWaiting(alice) == 2);
    check("future-provider-in-list", future.allWaiting(alice).stream().anyMatch(r -> r.providerId().equals("mailbox")));
    check("future-provider-in-reminder", LoginReminder.fire(true, future, alice, fs::add) && fs.get(0).contains(" 2 "));
    check("future-provider-in-menu-count", RewardsInboxExpansion.buttonLabel(future.totalWaiting(alice)).equals("Rewards (2 waiting)") && RewardsInboxExpansion.buttonLabel(0).equals("Rewards"));
    Views.View fv = InboxMenuModel.inboxView(future.allWaiting(alice), 0, 10L, zone);
    check("future-provider-in-inbox", fv.buttons().stream().anyMatch(b -> b.action().equals("rewardsinbox:claim:mailbox:letter-1")));
    check("future-provider-claim-routed", future.claimOne(pa, "mailbox", "letter-1").status() == ClaimOutcome.Status.CLAIMED && mailbox.claimOneCalls == 1);

    // ========== 5. the shared menu definition (Java GUI + Bedrock form from one View)
    long now = LocalDateTime.of(2026, 12, 10, 18, 0).atZone(zone).toInstant().toEpochMilli();
    List<WaitingReward> sample = List.of(
        new WaitingReward("boss-loot-pouch", "r-1", "Diamond Sword", "Boss loot pouch", now - 3_600_000L, "DIAMOND_SWORD", false),
        new WaitingReward("rewards-chest", "console-grant:20261210-151500-1/" + alice, "Wither Blade", RewardsChestFile.LABEL_GRANT, 0L, "NETHERITE_SWORD", true));
    Views.View v = InboxMenuModel.inboxView(sample, 0, now, zone);
    List<Views.Button> content = v.buttons().stream().filter(b -> !b.nav()).toList();
    List<Views.Button> nav = v.buttons().stream().filter(Views.Button::nav).toList();
    check("view-one-button-per-reward", content.size() == 2);
    check("view-names-carry-source-and-time-for-bedrock", content.get(0).name().contains("Diamond Sword") && content.get(0).name().contains("Boss loot pouch") && content.get(0).name().contains("today, 5:00 PM")
        && content.get(1).name().contains(RewardsChestFile.LABEL_GRANT) && content.get(1).name().contains("a while ago"));
    check("view-claim-all-and-close-nav", nav.size() == 3 && nav.get(0).action().equals(InboxMenuModel.ACTION_ALL) && nav.get(0).name().contains("(2)") && nav.get(1).action().equals(InboxMenuModel.ACTION_VIEW_LIST) && nav.get(2).action().equals("core:close"));
    check("view-intro-for-forms", v.intro().equals("You have 2 rewards waiting. Tap one to claim it, or claim everything at once."));
    check("view-claim-action-round-trip", Arrays.equals(InboxMenuModel.parseClaim(content.get(1).action()), new String[]{"rewards-chest", "console-grant:20261210-151500-1/" + alice}));
    Views.View empty = InboxMenuModel.inboxView(List.of(), 0, now, zone);
    check("view-empty-no-claim-all", empty.buttons().stream().noneMatch(b -> b.action().equals(InboxMenuModel.ACTION_ALL)) && empty.buttons().stream().anyMatch(b -> b.action().equals("core:close")) && empty.intro().equals("Nothing is waiting for you right now."));
    List<WaitingReward> many = new ArrayList<>(); for (int i = 0; i < 50; i++) many.add(new WaitingReward("p", "id" + i, "Item " + i, "Boss loot pouch", i, "STONE", false));
    Views.View pg0 = InboxMenuModel.inboxView(many, 0, now, zone), pg1 = InboxMenuModel.inboxView(many, 1, now, zone);
    check("view-paged", pg0.buttons().stream().filter(b -> !b.nav()).count() == 45 && pg1.buttons().stream().filter(b -> !b.nav()).count() == 5
        && pg0.title().equals("Rewards Inbox (1/2)") && pg0.buttons().stream().anyMatch(b -> b.action().equals("rewardsinbox:page:1")) && pg1.buttons().stream().anyMatch(b -> b.action().equals("rewardsinbox:page:0"))
        && InboxMenuModel.parsePage("rewardsinbox:page:1") == 1 && InboxMenuModel.parsePage("rewardsinbox:open") == -1);
    Views.View confirm = InboxMenuModel.confirmAllView(sample);
    check("confirm-step", confirm.buttons().stream().anyMatch(b -> b.action().equals(InboxMenuModel.ACTION_ALL_YES)) && confirm.buttons().stream().anyMatch(b -> b.nav() && b.action().equals("core:back"))
        && confirm.intro().startsWith("Claim all 2 rewards?"));
    check("when-text", InboxMenuModel.whenText(now - 86_400_000L, now, zone).startsWith("yesterday, ")
        && InboxMenuModel.whenText(LocalDateTime.of(2026, 12, 1, 12, 0).atZone(zone).toInstant().toEpochMilli(), now, zone).equals("Dec 1"));
    check("arrival-line", InboxMenuModel.arrivalLine("Diamond Sword").equals("&eDiamond Sword was saved for you — &f/rewards &eto claim it."));
    check("claim-all-summary", InboxMenuModel.claimAllSummary(List.of(ClaimOutcome.claimed(2, ""), ClaimOutcome.opensSource("", () -> {}))).equals("You got 2 rewards. The rest open next so you can take them."));

    // ========== 5b. v88 view choice: defaults, toggle, store, list entries
    check("v88-default-java-chest-bedrock-list", ViewMode.defaultFor(false) == ViewMode.CHEST && ViewMode.defaultFor(true) == ViewMode.LIST);
    check("v88-mode-other-and-parse", ViewMode.CHEST.other() == ViewMode.LIST && ViewMode.LIST.other() == ViewMode.CHEST
        && ViewMode.parse("list") == ViewMode.LIST && ViewMode.parse(" Chest ") == ViewMode.CHEST && ViewMode.parse("bogus") == null && ViewMode.parse(null) == null);
    check("v88-toggle-action-points-away", InboxMenuModel.viewToggleAction(ViewMode.CHEST).equals(InboxMenuModel.ACTION_VIEW_LIST)
        && InboxMenuModel.viewToggleAction(ViewMode.LIST).equals(InboxMenuModel.ACTION_VIEW_CHEST)
        && InboxMenuModel.parseView(InboxMenuModel.ACTION_VIEW_LIST) == ViewMode.LIST && InboxMenuModel.parseView("rewardsinbox:open") == null);
    Views.View listModeView = InboxMenuModel.inboxView(sample, 0, now, zone, ViewMode.LIST);
    check("v88-list-mode-toggle-points-to-chest", listModeView.buttons().stream().anyMatch(b -> b.action().equals(InboxMenuModel.ACTION_VIEW_CHEST) && b.name().contains("Chest view")));
    ViewChoiceStore viewStore = new ViewChoiceStore(null);
    check("v88-store-default-until-chosen", viewStore.modeFor(alice, false) == ViewMode.CHEST && viewStore.modeFor(alice, true) == ViewMode.LIST && !viewStore.hasChoice(alice));
    viewStore.set(alice, ViewMode.LIST); viewStore.set(bob, ViewMode.CHEST);
    check("v88-store-remembers-choice", viewStore.modeFor(alice, false) == ViewMode.LIST && viewStore.modeFor(bob, true) == ViewMode.CHEST && viewStore.size() == 2);
    java.util.Map<UUID, ViewMode> roundTrip = ViewChoiceStore.parse(ViewChoiceStore.serialize(viewStore.snapshot()));
    check("v88-store-serialize-round-trip", roundTrip.equals(viewStore.snapshot()));
    check("v88-store-parse-skips-bad-lines", ViewChoiceStore.parse("not-a-uuid=LIST\n" + alice + "=MAYBE\n\n# comment\n" + bob + "=list\n").equals(java.util.Map.of(bob, ViewMode.LIST)));
    List<InboxMenuModel.ListEntry> entries = InboxMenuModel.listEntries(sample, now, zone);
    check("v88-list-entries-shape", entries.size() == 4 && entries.get(0).id().equals("boss-loot-pouch:r-1")
        && entries.get(2).id().equals(InboxMenuModel.ENTRY_CLAIM_ALL) && entries.get(3).id().equals(InboxMenuModel.ENTRY_VIEW_CHEST));
    check("v88-list-entry-detail-carries-hover-words", entries.get(0).label().contains("Diamond Sword") && entries.get(0).detail().contains("From: Boss loot pouch")
        && entries.get(0).detail().contains("Arrived:") && entries.get(0).detail().contains("goes straight to your bag")
        && entries.get(1).detail().contains("open it and take it"));
    check("v88-list-reward-id-round-trip", Arrays.equals(InboxMenuModel.parseListRewardId(entries.get(1).id()), new String[]{"rewards-chest", "console-grant:20261210-151500-1/" + alice})
        && InboxMenuModel.parseListRewardId("nocolon") == null && InboxMenuModel.parseListRewardId(null) == null);
    check("v88-list-entries-empty-only-view-switch", InboxMenuModel.listEntries(List.of(), now, zone).size() == 1
        && InboxMenuModel.listEntries(List.of(), now, zone).get(0).id().equals(InboxMenuModel.ENTRY_VIEW_CHEST));

    // ========== 6. plain language on every player surface
    List<String> playerText = new ArrayList<>();
    for (Views.View vv : List.of(v, empty, confirm, pg0)) { playerText.add(vv.title()); playerText.add(vv.intro()); for (Views.Button b : vv.buttons()) { playerText.add(b.name()); playerText.addAll(b.lore()); } }
    playerText.add(InboxMenuModel.reminderLine(4)); playerText.add(InboxMenuModel.arrivalLine("X"));
    for (RewardsChestFile.Claim c : RewardsChestFile.readClaims(original)) playerText.add(RewardsChestFile.sourceLabel(c));
    for (ClaimOutcome oc : List.of(ClaimOutcome.alreadyClaimed(), ClaimOutcome.unavailable())) playerText.add(oc.message());
    String jargon = "(?i).*(exceldrops|bosstrial|provider|registry|pending-deliver|claim id|team-rewards|\\.dat|\\.yml|serializ|module|ledger|payload|grantclaim|null).*";
    List<String> bad = playerText.stream().filter(s -> s != null && s.matches(jargon)).toList();
    if (!bad.isEmpty()) System.out.println("  jargon: " + bad);
    check("plain-language-player-text", bad.isEmpty());
    check("pretty-material", ItemNames.prettyMaterial("DIAMOND_SWORD").equals("Diamond Sword") && ItemNames.materialOfKey("12-GOLDEN_APPLE").equals("GOLDEN_APPLE"));

    System.out.println("RESULT pass="+pass+" fail="+fail);
    if(fail>0) System.exit(1);
  }

  static boolean isSorted(List<WaitingReward> l) { for (int i = 1; i < l.size(); i++) if (l.get(i - 1).arrivedMillis() > l.get(i).arrivedMillis()) return false; return true; }
  static byte[] corrupt(byte[] b) { byte[] c = b.clone(); c[20] ^= 0x55; return c; }
}
