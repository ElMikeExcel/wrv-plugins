package excelemfixes.expansions;
import excelemfixes.expansions.core.*;
import excelemfixes.FixModule;
import excelemfixes.ModuleContext;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit; import org.bukkit.OfflinePlayer;
import org.bukkit.command.*; import org.bukkit.entity.Player;
import org.bukkit.event.*; import org.bukkit.event.player.*;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.*; import java.nio.file.*; import java.time.*; import java.util.*;
/** ExcelExpansions 0.1.5 - WRV release watcher, TAP-CARD PROPOSER and RELEASER,
 *  plus the plugin-owned per-player LEVEL STORE (Mike, Nov 14 2026): EliteMobs
 *  stores no canonical combat level (LOCK-PREP #16), so this plugin persists
 *  the named EM signals itself - PlayerData.HighestLevelKilled +
 *  PlayerData.Score read read-only from plugins/EliteMobs/data/player_data.db -
 *  plus a last-active timestamp (Bukkit last-seen / join / quit) feeding the
 *  watcher's 14-day ACTIVE window. Refresh cadence: on enable, on join, on
 *  quit, and every level-store.refresh-minutes while online (async).
 *  The watcher reads the store via StoreCombatLevelSource; it never reads an
 *  invented or XP-converted number.
 *  0.1.1 adds the DESIGN section 3/4.2/5 flow on top of the 0.1.0 watcher:
 *  a proposer tick every watcher.cadence-hours (DESIGN 2.6) evaluates the
 *  manifest against the store roster; a pack that goes DUE produces ONE
 *  proposal per due episode, rendered to Mike in game as a chat card
 *  (Adventure click component for Java + the typed tap command spelled out
 *  for Bedrock). Untapped stays due silently; re-surfacing is the rundown
 *  command + delivery of the pending card on Mike's join. A tap is honoured
 *  only from Mike (console, a proposal.mike-uuids player, or op when
 *  proposal.allow-op) and only against the live proposal's token; the
 *  releaser then flips the anchored isEnabled flag in the row's
 *  content_package files (backup first, per file). 0.1.5 (Mike, Dec 3 2026): a DUE ladder pack (dynamic, non-seasonal, per-pack gate in watcher.dynamic-floors) or a DUE fixed-band M-24/M-27/M-29 AUTO-RELEASES in the same proposer tick, one headline per tick, no tap. Seasonal and retirement proposals keep the tap path; all other packs keep the tap path. */
public final class ExpansionsModule implements FixModule, CommandExecutor, Listener {
 private ModuleContext ctx; private org.bukkit.plugin.java.JavaPlugin plugin;
 private ConfigurationSection cfg; private Path dataDir; private Path legacyDir;
 private final java.util.List<org.bukkit.scheduler.BukkitTask> tasks=new java.util.ArrayList<>();
 @Override public String id(){ return "expansions"; }
 @Override public String displayName(){ return "Expansions (ExcelExpansions fold)"; }
 private java.util.logging.Logger log(){ return ctx.logger(); }
 private org.bukkit.configuration.ConfigurationSection getConfig(){ return cfg; }
 private List<ManifestRow> rows=List.of(); private Watcher watcher;
 private LevelStore store=new LevelStore(); private Path storeFile;
 private CombatLevelSource levelSource; private volatile String refreshNote="not refreshed yet";
 // --- 0.1.1 proposer / releaser ---
 private Proposer proposer; private final ReleaseService releaseService=new ReleaseService();
 private ReleaseState releaseState=new ReleaseState(); private Path stateFile; private Path pluginsDir;
 private volatile Reconciler.Report lastReconcile=null; private Path registerFile;
 private final Object tickLock=new Object();
 public void onEnable(ModuleContext ctx){ this.ctx=ctx; this.plugin=ctx.plugin();
  pluginsDir=plugin.getDataFolder().toPath().getParent();
  legacyDir=pluginsDir.resolve("ExcelExpansions");
  dataDir=plugin.getDataFolder().toPath().resolve("expansions");
  try{ java.nio.file.Files.createDirectories(dataDir); }catch(Exception e){ log().warning("expansions: data dir create failed: "+e); }
  migrateLegacyData();
  cfg=resolveSettings();
  try(InputStream in=plugin.getResource("expansions-releases.yml")){ rows=ManifestLoader.load(in); }catch(Exception e){ log().severe("expansions-releases.yml load failed: "+e); }
  String f=getConfig().getString("watcher.dynamic-floor",""); Integer floor=(f==null||f.isBlank()||f.equals("null"))?null:Integer.valueOf(f.trim());
  int minActives=getConfig().getInt("watcher.active-floor",2);
  java.util.Set<String> exclPersons=new java.util.LinkedHashSet<>(getConfig().getStringList("watcher.excluded-persons"));
  java.util.Set<String> exclNames=new java.util.LinkedHashSet<>(getConfig().getStringList("watcher.excluded-names"));
  // 0.1.3: per-pack dynamic floors (watcher.dynamic-floors, keyed by row id) - Mike's Dec 3 2026 ladder.
  java.util.Map<String,Integer> perPack=new java.util.LinkedHashMap<>();
  org.bukkit.configuration.ConfigurationSection dfSec=getConfig().getConfigurationSection("watcher.dynamic-floors");
  if(dfSec!=null) for(String k : dfSec.getKeys(false)){ String v=dfSec.getString(k); if(v==null && dfSec.get(k)!=null) v=String.valueOf(dfSec.get(k));
   if(v==null||v.isBlank()||v.equals("null")){ log().warning("watcher.dynamic-floors."+k+": blank value skipped"); continue; }
   try{ perPack.put(k.trim().toUpperCase(java.util.Locale.ROOT), Integer.valueOf(v.trim())); }catch(Exception e){ log().warning("watcher.dynamic-floors."+k+": bad value skipped: "+v); } }
  watcher=new Watcher(floor, minActives, exclPersons, exclNames, perPack);
  buildPersonMaps();
  // --- level store: load persisted state, wire as the watcher's band source ---
  String storeName=getConfig().getString("level-store.file","level-store.txt");
  storeFile=dataDir.resolve(storeName);
  try{ store=LevelStore.load(storeFile); }catch(Exception e){ log().warning("level store load failed ("+e+"); starting empty"); store=new LevelStore(); }
  levelSource=new StoreCombatLevelSource(store);
  // --- release state overlay (0.1.1): load persisted due/proposed/released state ---
  
  String stateName=getConfig().getString("release.state-file","release-state.txt");
  stateFile=dataDir.resolve(stateName);
  try{ releaseState=ReleaseState.load(stateFile); }catch(Exception e){ log().warning("release state load failed ("+e+"); starting empty"); releaseState=new ReleaseState(); }
  proposer=new Proposer(watcher);
  long cadenceH=Math.max(1L,getConfig().getLong("watcher.cadence-hours",6L));
  StringBuilder ladderSb=new StringBuilder(); for(ManifestRow r : rows){ Integer lf=watcher.floorFor(r); if(r.dynamic() && !r.seasonal() && watcher.dynamicFloors().containsKey(r.id().trim().toUpperCase(java.util.Locale.ROOT))) ladderSb.append(ladderSb.length()==0?"":" ").append(r.id()).append("=").append(lf); }
  log().info("ExcelExpansions module (ExcelEMFixes v54; standalone 0.1.5 fold): "+rows.size()+" manifest rows loaded; IN-BAND source: "+levelSource.name()+"; level store: "+store.size()+" players; release state: "+releaseState.size()+" rows off initial; proposer cadence: "+cadenceH+"h; dynamic floor: "+(floor==null?"unset (TBD at build)":floor)+"; per-pack dynamic floors: "+(ladderSb.length()==0?"none":ladderSb.toString()));
  ctx.registerCommand("excelexpansions", java.util.List.of("expansions"), "/excelexpansions [status|list|store|rundown|tap <row id> <token>]", this);
  plugin.getServer().getPluginManager().registerEvents(this,plugin);
  long mins=Math.max(1L,getConfig().getLong("level-store.refresh-minutes",15L));
  tasks.add(Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, this::refreshStore, 40L));
  tasks.add(Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::refreshStore, mins*1200L, mins*1200L));
  tasks.add(Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, this::proposerTick, 1200L));
  tasks.add(Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, this::proposerTick, cadenceH*72000L, cadenceH*72000L));
  registerFile=dataDir.resolve("discovered-packs.txt");
  tasks.add(Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, this::reconcileNow, 100L));
 }
 public void onDisable(){ for(org.bukkit.scheduler.BukkitTask t: tasks) t.cancel(); tasks.clear(); org.bukkit.event.HandlerList.unregisterAll(this); try{ store.save(storeFile); }catch(Exception e){ log().warning("level store save on disable failed: "+e); }
  try{ releaseState.save(stateFile); }catch(Exception e){ log().warning("release state save on disable failed: "+e); } }
 @EventHandler public void onJoin(PlayerJoinEvent e){ touchOnline(e.getPlayer()); Bukkit.getScheduler().runTaskAsynchronously(plugin,this::refreshStore);
  // Delivery, not a new proposal (DESIGN 3.3/3.4): if Mike joins with a card
  // already in flight, hand him that same episode's card again.
  if(isMike(e.getPlayer())){ Player mike=e.getPlayer();
   Bukkit.getScheduler().runTaskLater(plugin, ()->{ for(ManifestRow r: rows) proposer.pendingCard(r,releaseState).ifPresent(p->sendCard(mike,p)); }, 60L); } }
 @EventHandler public void onQuit(PlayerQuitEvent e){ touchOnline(e.getPlayer()); try{ store.save(storeFile); }catch(Exception ex){ log().warning("level store save on quit failed: "+ex); } }
 private void touchOnline(Player p){ store.touch(p.getUniqueId(), Instant.now(), "Bukkit last-seen / join-quit (ExcelExpansions store)"); }
 /** One refresh pass (async): Bukkit last-seen sweep for the ACTIVE window,
  *  then a read-only EM PlayerData read for the named signals. A failed or
  *  unavailable EM read retains last-known signals (noted, never wiped). */
 private void refreshStore(){
  for(OfflinePlayer op : Bukkit.getOfflinePlayers()){ long ls=op.getLastSeen(); if(ls>0L) store.touch(op.getUniqueId(), Instant.ofEpochMilli(ls), "Bukkit OfflinePlayer.getLastSeen");
   try{ store.putName(op.getUniqueId(), op.getName()); }catch(Exception ignored){}
   try{ int ticks=op.getStatistic(org.bukkit.Statistic.PLAY_ONE_MINUTE); store.applyPlaySample(op.getUniqueId(), ticks/1200L, Instant.now()); }catch(Exception ignored){} }
  for(Player p : Bukkit.getOnlinePlayers()) touchOnline(p);
  File db=emDbFile();
  if(!EmDbReader.driverPresent()){ refreshNote="EM read skipped: SQLite JDBC driver absent at runtime - last-known signals retained"; log().warning(refreshNote); persist(); return; }
  if(!db.isFile()){ refreshNote="EM read skipped: player_data.db not found at "+db.getPath()+" - last-known signals retained"; log().warning(refreshNote); persist(); return; }
  try{ Map<UUID,EmDbReader.Signals> all=EmDbReader.readAll(db);
   int applied=0; for(Map.Entry<UUID,EmDbReader.Signals> e : all.entrySet()){ store.putSignals(e.getKey(), e.getValue().highestLevelKilled(), e.getValue().score(), "EliteMobs PlayerData (player_data.db): HighestLevelKilled/Score"); applied++; }
   refreshNote="EM PlayerData read OK: "+applied+" rows applied from "+db.getPath();
  }catch(Exception e){ refreshNote="EM read failed ("+e.getMessage()+") - last-known signals retained"; log().warning(refreshNote); }
  persist();
 }
 private File emDbFile(){ String rel=getConfig().getString("level-store.em-db-path","EliteMobs/data/player_data.db");
  return new File(pluginsDir.toFile(), rel); }
 private void persist(){ try{ store.save(storeFile); }catch(Exception e){ log().warning("level store save failed: "+e); } }
 private void persistState(){ try{ releaseState.save(stateFile); }catch(Exception e){ log().warning("release state save failed: "+e); } }
 // ================= 0.1.1 proposer / releaser wiring =================
 private ZoneId zone(){ try{ return ZoneId.of(getConfig().getString("watcher.timezone","America/Chicago")); }catch(Exception e){ return ZoneId.of("America/Chicago"); } }
 /** The New Year turn (DESIGN 4, LOCKED occasion, no exact dates): the days
  *  straddling Dec 31 -> Jan 1 in the watcher timezone - the design's own
  *  wording. No wider exact-day window is invented anywhere. */
 static boolean newYearTurn(ZonedDateTime z){ return (z.getMonth()==Month.DECEMBER && z.getDayOfMonth()==31) || (z.getMonth()==Month.JANUARY && z.getDayOfMonth()==1); }
 /** One proposer tick (async): build the roster from the level store (the
  *  watcher's only level source), evaluate, persist state, and deliver any
  *  NEW proposal cards to Mike if he is online. Untapped proposals are NOT
  *  re-posted - delivery of a pending card happens on Mike's join and via
  *  the rundown command only (DESIGN 3.3/3.4). */
 private final Map<UUID,String> personByUuid=new java.util.HashMap<>(); private final Map<String,String> personByName=new java.util.HashMap<>();
 private static String normNameKey(String n){ if(n==null) return ""; String s=n.trim().toLowerCase(java.util.Locale.ROOT); return s.startsWith(".")? s.substring(1): s; }
 private void buildPersonMaps(){ personByUuid.clear(); personByName.clear();
  org.bukkit.configuration.ConfigurationSection sec=getConfig().getConfigurationSection("persons");
  if(sec==null) return;
  for(String person : sec.getKeys(false)){ String base="persons."+person;
   for(String u : getConfig().getStringList(base+".uuids")){ try{ personByUuid.put(UUID.fromString(u.trim()), person); }catch(Exception e){ log().warning("persons."+person+": bad UUID skipped: "+u); } }
   for(String n : getConfig().getStringList(base+".names")) personByName.put(normNameKey(n), person); } }
 private String personIdFor(LevelStore.Entry e){ String byUuid=personByUuid.get(e.uuid()); if(byUuid!=null) return byUuid;
  if(e.name()!=null){ String byName=personByName.get(normNameKey(e.name())); if(byName!=null) return byName; }
  return null; }
 private void proposerTick(){
  reconcileNow();
  synchronized(tickLock){
   Instant now=Instant.now(); ZonedDateTime z=now.atZone(zone());
   List<Watcher.Player> all=new ArrayList<>();
   for(LevelStore.Entry e : store.all()) all.add(new Watcher.Player(e.uuid(), e.name(), personIdFor(e), e.lastActive(), e.windowPlayMinutes(), levelSource.combatLevel(e.uuid())));
   List<Watcher.Player> active=watcher.activePersons(all, now);
   List<Proposer.Proposal> fresh;
   try{ fresh=proposer.tick(rows, active, releaseState, now, z.getMonth(), newYearTurn(z)); }
   catch(Exception e){ log().warning("proposer tick failed: "+e); return; }
   persistState();
   boolean auto=getConfig().getBoolean("release.auto-release",true);
   for(Proposer.Proposal p : fresh){
    ManifestRow row=rowById(p.rowId());
    if(auto && p.kind()==Proposer.Kind.RELEASE && row!=null && ReleaseService.autoReleasable(row, watcher.dynamicFloors())){
     ReleaseService.TapResult res=releaseService.autoRelease(row, releaseState, pluginsDir, now);
     persistState();
     if(res.outcome()==ReleaseService.Outcome.RELEASED){
      log().info("AUTO-RELEASE "+row.id()+" "+row.displayName()+" - "+p.reason()+" | "+res.message()+" | automatic follow-ons owed: beacon sync verification + Whats New (in-game + website) + Guide note + player announcement");
      if(res.flip()!=null) for(Releaser.FileResult fr : res.flip().files()) log().info("  AUTO-RELEASE flip "+fr.relPath()+" - "+fr.status()+" ("+fr.detail()+")");
      continue; }
     log().warning("AUTO-RELEASE FAILED "+row.id()+" - "+res.message()+" - row stays proposed; tap card delivered as fallback"); }
    log().info("PROPOSAL "+p.kind()+" "+p.rowId()+" "+p.displayName()+" - "+p.reason()+" | tap: "+p.tapCommand());
    Bukkit.getScheduler().runTask(plugin, ()->deliverCard(p)); }
  }
 }
 private Set<UUID> mikeUuids(){ Set<UUID> out=new LinkedHashSet<>();
  for(String s : getConfig().getStringList("proposal.mike-uuids")){ try{ out.add(UUID.fromString(s.trim())); }catch(Exception e){ log().warning("proposal.mike-uuids: bad UUID skipped: "+s); } }
  return out; }
 private boolean isMike(Player p){ return mikeUuids().contains(p.getUniqueId()) || (p.isOp() && getConfig().getBoolean("proposal.allow-op",true)); }
 private boolean isMikeSender(CommandSender s){ return !(s instanceof Player) || isMike((Player)s); }
 private void deliverCard(Proposer.Proposal p){
  boolean delivered=false;
  for(Player pl : Bukkit.getOnlinePlayers()) if(isMike(pl)){ sendCard(pl,p); delivered=true; }
  if(!delivered) log().info("proposal "+p.rowId()+" posted; Mike not online - the same card delivers on his join (no re-post, DESIGN 3.3)"); }
 /** Render one proposal as an in-game chat card (DESIGN 3.1 contents): pack +
  *  phase, band + its contents-check source, the watcher reason (incl. the
  *  in-band count), any fixed-band urgency note and band note, then the tap
  *  affordance - a clickable component for Java and the typed command spelled
  *  out for Bedrock (Floodgate chat cannot be relied on for clicks). */
 private void sendCard(Player mike, Proposer.Proposal p){
  boolean retire=p.kind()==Proposer.Kind.RETIREMENT;
  mike.sendMessage(Component.text("----- ExcelExpansions -----", NamedTextColor.DARK_GRAY));
  mike.sendMessage(Component.text((retire? "Season over: " : "New content is DUE: ")+p.displayName(), retire? NamedTextColor.AQUA : NamedTextColor.GOLD, TextDecoration.BOLD));
  mike.sendMessage(Component.text("Phase "+p.phase()+"  ·  Band: "+p.bandLabel()+(p.bandText()==null||p.bandText().isBlank()? "" : " - "+p.bandText()), NamedTextColor.WHITE));
  if(p.bandSource()!=null && !p.bandSource().isBlank()) mike.sendMessage(Component.text("Band source: "+p.bandSource(), NamedTextColor.GRAY));
  mike.sendMessage(Component.text("Why now: "+p.reason(), NamedTextColor.WHITE));
  if(p.urgencyNote()!=null && !p.urgencyNote().isBlank()) mike.sendMessage(Component.text(p.urgencyNote(), NamedTextColor.YELLOW));
  if(p.bandNote()!=null && !p.bandNote().isBlank()) mike.sendMessage(Component.text("Note: "+p.bandNote(), NamedTextColor.GRAY));
  mike.sendMessage(Component.text(retire? "[ TAP TO RETIRE FOR THE SEASON ]" : "[ TAP TO RELEASE ]", NamedTextColor.GREEN, TextDecoration.BOLD)
    .clickEvent(ClickEvent.runCommand(p.tapCommand())).hoverEvent(HoverEvent.showText(Component.text("Runs: "+p.tapCommand()))));
  mike.sendMessage(Component.text("No click? Type:  "+p.tapCommand(), NamedTextColor.GRAY));
  mike.sendMessage(Component.text("No tap = no "+(retire? "retirement" : "release")+". It stays "+(retire? "open" : "due")+", silently.", NamedTextColor.DARK_GRAY));
 }
 private ManifestRow rowById(String id){ for(ManifestRow r: rows) if(r.id().equalsIgnoreCase(id)) return r; return null; }
 private boolean cmdTap(CommandSender s, String[] a){
  if(a.length<2){ s.sendMessage("Usage: /excelexpansions tap <row id> <token from the card>"); return true; }
  ManifestRow r=rowById(a[1]); if(r==null){ s.sendMessage("No manifest row "+a[1]); return true; }
  if(!isMikeSender(s)){ s.sendMessage("Only Mike can tap a release."); return true; }
  boolean console=!(s instanceof Player);
  String token=a.length>2? a[2] : null;
  ReleaseService.TapResult res=releaseService.tap(r, releaseState, token, console, console? "console" : s.getName(), pluginsDir, Instant.now());
  persistState();
  s.sendMessage(res.message());
  if(res.flip()!=null) for(Releaser.FileResult fr : res.flip().files()) s.sendMessage("  "+fr.relPath()+" - "+fr.status()+" ("+fr.detail()+")");
  if(res.outcome()==ReleaseService.Outcome.RELEASED || res.outcome()==ReleaseService.Outcome.RETIRED){
   log().info("TAP "+res.outcome()+" "+r.id()+" "+r.displayName()+" by "+s.getName()+"; surfaces owed (supervisor, same pass) - see the release-state note");
   // DESIGN 3.6: once the in-flight proposal is tapped, the next due pack
   // may propose - run a tick shortly instead of waiting out the cadence.
   Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, this::proposerTick, 100L);
  }
  return true; }
 /** GAP-3 reconciliation (run 1540): runs on enable and at the head of
  *  every proposer tick. Compares bundled rows vs the release-state
  *  overlay vs live anchored isEnabled flags, and registers any EM
  *  content package no bundled row references (a future pack) in
  *  discovered-packs.txt - visible in status/rundown and the log,
  *  never auto-released, no band/phase/floor invented for it. */
 private void reconcileNow(){
  try{
   java.util.Set<String> known=new java.util.LinkedHashSet<>(getConfig().getStringList("reconcile.known-unregistered"));
   Reconciler.Report rep=Reconciler.reconcileOnDisk(rows, releaseState, pluginsDir, known);
   lastReconcile=rep;
   // refresh the register with current enabled flags for unknown packs
   java.util.Map<String,Boolean> discEn=new java.util.LinkedHashMap<>();
   java.nio.file.Path dir=pluginsDir.resolve("EliteMobs/content_packages");
   if(java.nio.file.Files.isDirectory(dir)){ try(java.util.stream.Stream<java.nio.file.Path> st=java.nio.file.Files.list(dir)){
     for(java.nio.file.Path fp : (Iterable<java.nio.file.Path>)st::iterator){ String n=fp.getFileName().toString();
      if(n.endsWith(".yml")){ try{ discEn.put(n, Reconciler.anchoredEnabled(java.nio.file.Files.readString(fp, java.nio.charset.StandardCharsets.UTF_8))); }catch(Exception ignored){} } } } }
   java.util.Map<String,Reconciler.Registered> reg=Reconciler.mergeRegister(Reconciler.loadRegister(registerFile), rep, discEn, Instant.now());
   Reconciler.saveRegister(registerFile, reg.values());
   log().info("RECONCILE "+rep.summaryLine()+" - register holds "+reg.size()+" unknown pack(s)");
   for(Reconciler.Finding fd : rep.findings()){
    if(fd.kind()==Reconciler.Kind.UNKNOWN_CONTENT_PACKAGE) log().warning("RECONCILE UNKNOWN-PACK "+fd.subject()+" - "+fd.detail());
    else if(fd.kind()!=Reconciler.Kind.KNOWN_UNREGISTERED) log().warning("RECONCILE "+fd.kind()+" "+fd.subject()+" - "+fd.detail()); }
  }catch(Exception e){ log().warning("reconcile failed: "+e); }
 }
 private boolean cmdReconcile(CommandSender s){
  reconcileNow(); Reconciler.Report rep=lastReconcile;
  if(rep==null){ s.sendMessage("Reconcile produced no report (see log)."); return true; }
  s.sendMessage("Reconcile: "+rep.summaryLine());
  for(Reconciler.Finding fd : rep.findings()) s.sendMessage(" "+fd.kind()+" "+fd.subject()+" - "+fd.detail());
  return true; }
 private boolean cmdRundown(CommandSender s){
  // DESIGN 3.4: the rundown is the ONLY re-surfacing path for untapped due
  // packs. Lines only - plus, for Mike himself in game, the pending cards.
  int shown=0;
  for(ManifestRow r: rows){ String eff=releaseState.stateOf(r);
   if(ReleaseState.UNRELEASED.equals(eff)) continue;
   ReleaseState.Entry e=releaseState.get(r.id()).orElse(null);
   s.sendMessage(r.id()+" "+r.displayName()+" - "+eff+(e!=null && e.dueSince()!=null? " (due since "+e.dueSince()+")" : "")+(e!=null && e.note()!=null && !e.note().isBlank()? " - "+e.note() : ""));
   shown++; }
  if(shown==0) s.sendMessage("Rundown: nothing due, proposed, or released off its initial state.");
  if(s instanceof Player && isMike((Player)s)) for(ManifestRow r: rows) proposer.pendingCard(r,releaseState).ifPresent(p->sendCard((Player)s,p));
  return true; }
 public boolean onCommand(CommandSender s,Command c,String l,String[] a){ String sub=a.length>0?a[0]:"status";
  if(sub.equals("tap")) return cmdTap(s,a);
  if(sub.equals("rundown")) return cmdRundown(s);
  if(sub.equals("reconcile")) return cmdReconcile(s);
  if(sub.equals("list")){ for(ManifestRow r: rows) s.sendMessage(r.id()+" "+r.slug()+" phase="+r.phase()+" band="+(r.bandMin()==null?"TBD/dynamic":r.bandMin()+"-"+r.bandMax())+" "+releaseState.stateOf(r)); return true; }
  if(sub.equals("store")){ s.sendMessage("Level store: "+store.size()+" players; IN-BAND source: "+levelSource.name()); s.sendMessage("Last refresh: "+refreshNote);
   for(LevelStore.Entry e : store.all()) s.sendMessage(" "+e.uuid()+" HLK="+(e.highestLevelKilled()==null?"?":e.highestLevelKilled())+" Score="+(e.score()==null?"?":e.score())+" lastActive="+(e.lastActive()==null?"?":e.lastActive())); return true; }
  long proposed=rows.stream().filter(r->ReleaseState.PROPOSED.equals(releaseState.stateOf(r))||ReleaseState.RETIREMENT_PROPOSED.equals(releaseState.stateOf(r))).count();
  long due=rows.stream().filter(r->ReleaseState.DUE.equals(releaseState.stateOf(r))).count();
  long released=rows.stream().filter(r->ReleaseState.RELEASED.equals(releaseState.stateOf(r))).count();
  s.sendMessage("Reconcile: "+(lastReconcile==null?"not run yet":lastReconcile.summaryLine()));
  s.sendMessage("ExcelExpansions module (ExcelEMFixes v54) - rows: "+rows.size()+" (M-01..M-57); watcher + proposer + releaser live; auto-release ON for ladder packs + fixed-band M-24/M-27/M-29 (Mike Dec 3 2026), tap for seasonal, retirement and all other packs. States: "+proposed+" proposed, "+due+" due, "+released+" released. IN-BAND source: "+levelSource.name()+". Level store: "+store.size()+" players ("+refreshNote+")."); return true; }
 public List<ManifestRow> rows(){return rows;} public Watcher watcher(){return watcher;}
 public LevelStore store(){return store;} public CombatLevelSource levelSource(){return levelSource;}
 public ReleaseState releaseState(){return releaseState;} public Proposer proposer(){return proposer;}

 private void migrateLegacyData(){
  for(String name : new String[]{"release-state.txt","level-store.txt"}){
   Path dst=dataDir.resolve(name), srcF=legacyDir.resolve(name);
   try{
    if(!java.nio.file.Files.exists(dst) && java.nio.file.Files.exists(srcF)){
     java.nio.file.Files.copy(srcF,dst);
     byte[] b=java.nio.file.Files.readAllBytes(dst);
     String sha=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(b));
     log().info("EXPANSIONS MIGRATION: copied legacy "+name+" ("+b.length+" B, sha256 "+sha+") from plugins/ExcelExpansions/ to the module data folder - byte-identical, gates and state carry over unchanged");
    }
   }catch(Exception e){ log().warning("expansions migration of "+name+" failed: "+e); } } }
 private ConfigurationSection resolveSettings(){
  // Settings are read from parsed FILES, never from Bukkit's live
  // config sections: a section that exists only through jar defaults
  // reports subsections and keys while its leaf values read null
  // (defaults do not deep-merge), which silently unset every gate
  // in the first two mirror boots of this fold. Parsed-file
  // sections carry real values, so both sources are file-parsed.
  java.io.File packCfg=new java.io.File(plugin.getDataFolder(),"config.yml");
  if(packCfg.isFile()){ ConfigurationSection sec=YamlConfiguration.loadConfiguration(packCfg).getConfigurationSection("modules.expansions");
   if(sec!=null && gateValuesPresent(sec)){ log().info("EXPANSIONS: settings source = ExcelEMFixes config modules.expansions"); return sec; } }
  java.io.File legacyCfg=legacyDir.resolve("config.yml").toFile();
  if(legacyCfg.isFile()){ log().info("EXPANSIONS MIGRATION: settings source = legacy plugins/ExcelExpansions/config.yml (imported wholesale; identical gates)"); return YamlConfiguration.loadConfiguration(legacyCfg); }
  log().warning("EXPANSIONS: no pack config section and no legacy config - watcher defaults apply (dynamic floor unset)");
  return new org.bukkit.configuration.MemoryConfiguration(); }
 private static boolean gateValuesPresent(ConfigurationSection sec){
  ConfigurationSection w=sec.getConfigurationSection("watcher"); if(w==null) return false;
  if(w.getString("dynamic-floor")!=null) return true;
  ConfigurationSection df=w.getConfigurationSection("dynamic-floors");
  return df!=null && !df.getKeys(false).isEmpty(); }
}
