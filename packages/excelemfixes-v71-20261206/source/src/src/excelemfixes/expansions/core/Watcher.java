package excelemfixes.expansions.core;
import java.time.*; import java.util.*;
/** ExcelExpansions watcher core.
 *  0.1.2 (Mike, Nov 30 2026 FINAL active definition): ACTIVE is counted per
 *  PERSON, not per account. Java+Bedrock accounts mapped to the same person
 *  (config persons block, resolved by the host) merge into ONE roster entry:
 *  window play minutes SUM across the person's accounts, the band signal is
 *  the MAX HighestLevelKilled across accounts, lastPlayed is the LATEST.
 *  A person is ACTIVE when they played within the last 14 days (336h) AND
 *  logged MORE than 6 hours (>360 minutes) inside that window. Persons on
 *  the exclusion list (Mike - all his accounts - and Rylie, by person id or
 *  by account name) never count. The fewer-than-N-actives guard is
 *  configurable (watcher.active-floor); 0.1.2 ships it at 2 (was 3 in
 *  0.1.0/0.1.1, which blocked the real 2-person roster). Majority rule is
 *  unchanged: strict majority, in_band x 2 > active_count (2/2 qualifies).
 *  Recency (14d) is applied by activePersons/activeRoster; evaluate()
 *  applies merge + exclusion + the >6h window-minutes rule to whatever
 *  roster it is handed, so the two paths can never disagree on counting. */
public final class Watcher {
 public record Player(UUID uuid, String name, String personId, Instant lastPlayed, long windowPlayMinutes, OptionalInt combatLevel){
  /** 0.1.1-shaped convenience: an unmapped account is its own person with no window minutes. */
  public Player(UUID uuid, Instant lastPlayed, OptionalInt combatLevel){ this(uuid, null, null, lastPlayed, 0L, combatLevel); }
  public String personKey(){ return (personId!=null && !personId.isBlank()) ? personId.trim().toLowerCase(Locale.ROOT) : uuid.toString(); }
 }
 public enum Verdict{ DUE, NOT_DUE, NOT_EVALUABLE, SUPPORT_NEVER, UNASSIGNED_NEVER, SEASONAL_DUE, RELEASED }
 public record Result(Verdict verdict,String reason){}
 public static final long ACTIVE_MIN_MINUTES = 360L; // >6 hours in the window (strictly greater)
 private final Integer dynamicFloor; // config watcher.dynamic-floor; null = unset (default) - never invented
 private final Map<String,Integer> dynamicFloors; // 0.1.3: per-pack overrides, config watcher.dynamic-floors, keyed by row id (M-03 etc.) - Mike's Dec 3 2026 ladder
 private final int minActives;
 private final Set<String> excludedPersons; // normalised person ids / names
 private final Set<String> excludedNames;   // normalised account names (leading '.' stripped)
 public Watcher(Integer dynamicFloor){ this(dynamicFloor, 2, Set.of(), Set.of()); }
 public Watcher(Integer dynamicFloor, int minActives, Set<String> excludedPersons, Set<String> excludedNames){
  this(dynamicFloor, minActives, excludedPersons, excludedNames, Map.of()); }
 public Watcher(Integer dynamicFloor, int minActives, Set<String> excludedPersons, Set<String> excludedNames, Map<String,Integer> dynamicFloors){
  this.dynamicFloor=dynamicFloor; this.minActives=Math.max(1,minActives);
  this.excludedPersons=normSet(excludedPersons); this.excludedNames=normNameSet(excludedNames);
  Map<String,Integer> m=new LinkedHashMap<>(); if(dynamicFloors!=null) for(Map.Entry<String,Integer> e: dynamicFloors.entrySet()){ if(e.getKey()!=null && e.getValue()!=null) m.put(e.getKey().trim().toUpperCase(Locale.ROOT), e.getValue()); }
  this.dynamicFloors=Map.copyOf(m); }
 public Integer dynamicFloor(){return dynamicFloor;}
 /** ASSERTED-BAND FLOORS (Mike, Dec 3 2026, 6:07 PM CT): M-29 Binder of
  *  Worlds asserts band 140-180 in releases data (band_min 140 / band_max
  *  180) - Mike FINAL ruling Dec 5 2026 (bands tile), superseding the Dec 3
  *  2026 100-150 ruling. Pack content is uniformly level 100; descriptor
  *  contentLevel 50 is stale upstream metadata nothing reads. This map
  *  mirrors that asserted floor (140) as a fallback only if band_min were ever null;
  *  evaluate() prefers band_min. No other row gets a floor from this map -
  *  a null band_min elsewhere stays NOT_EVALUABLE, exactly as before. */
 public static final Map<String,Integer> EXISTING_BAND_FLOORS=Map.of("M-29",140);
 public static Integer existingBandFloor(ManifestRow r){ return r==null? null : EXISTING_BAND_FLOORS.get(r.id().trim().toUpperCase(Locale.ROOT)); }
 public Map<String,Integer> dynamicFloors(){return dynamicFloors;}
 /** The floor a row is judged against. Dynamic rows (0.1.3): the per-pack
  *  override from watcher.dynamic-floors when one is configured for the row
  *  id, else the global watcher.dynamic-floor (which may be null = unset).
  *  Non-dynamic rows: band_min, exactly as before. Seasonal rows never reach
  *  this - evaluate() returns on the seasonal branch first. */
 public Integer floorFor(ManifestRow r){ if(r.dynamic()){ Integer o=dynamicFloors.get(r.id().trim().toUpperCase(Locale.ROOT)); return o!=null? o : dynamicFloor; } return r.bandMin(); }
 public int minActives(){return minActives;}
 private static String norm(String s){ return s==null? "" : s.trim().toLowerCase(Locale.ROOT); }
 private static String normName(String s){ String n=norm(s); return n.startsWith(".")? n.substring(1) : n; }
 private static Set<String> normSet(Set<String> in){ Set<String> o=new LinkedHashSet<>(); if(in!=null) for(String s:in){ String n=norm(s); if(!n.isEmpty()) o.add(n);} return Set.copyOf(o); }
 private static Set<String> normNameSet(Set<String> in){ Set<String> o=new LinkedHashSet<>(); if(in!=null) for(String s:in){ String n=normName(s); if(!n.isEmpty()) o.add(n);} return Set.copyOf(o); }
 public boolean excluded(Player p){ return excludedPersons.contains(norm(p.personKey())) || excludedNames.contains(normName(p.name())) || excludedPersons.contains(normName(p.name())); }
 /** Merge accounts into persons: one entry per personKey; minutes sum, level max, lastPlayed latest. */
 public static List<Player> mergePersons(List<Player> all){
  Map<String,Player> by=new LinkedHashMap<>();
  for(Player p: all){ String k=p.personKey(); Player old=by.get(k);
   if(old==null){ by.put(k,p); continue; }
   OptionalInt lvl = p.combatLevel().isPresent() ? (old.combatLevel().isPresent()? OptionalInt.of(Math.max(old.combatLevel().getAsInt(), p.combatLevel().getAsInt())) : p.combatLevel()) : old.combatLevel();
   Instant lp = old.lastPlayed()==null? p.lastPlayed() : (p.lastPlayed()!=null && p.lastPlayed().isAfter(old.lastPlayed())? p.lastPlayed() : old.lastPlayed());
   by.put(k, new Player(old.uuid(), old.name()!=null? old.name() : p.name(), old.personId()!=null? old.personId() : p.personId(), lp, old.windowPlayMinutes()+p.windowPlayMinutes(), lvl)); }
  return List.copyOf(by.values()); }
 /** Person-merge + exclusion + >6h window-minutes rule (no recency - the
  *  window minutes are by construction scoped to the same 14 days). */
 public List<Player> effectivePersons(List<Player> roster){
  return mergePersons(roster).stream().filter(p->!excluded(p)).filter(p->p.windowPlayMinutes()>ACTIVE_MIN_MINUTES).toList(); }
 /** ACTIVE roster (0.1.2): effectivePersons who also played within rolling 336h. */
 public List<Player> activePersons(List<Player> all, Instant now){
  return effectivePersons(all).stream().filter(p->p.lastPlayed()!=null && !p.lastPlayed().isBefore(now.minus(Duration.ofHours(336)))).toList(); }
 public static List<Player> activeRoster(List<Player> all, Instant now){ return new Watcher(null).activePersons(all, now); }
 public static boolean seasonalInWindow(ManifestRow r, Month currentMonth, boolean newYearTurn){ // LOCKED windows (Mike, Nov 14 2026): months/occasions only, no exact dates
   return switch(r.slug()){ case "north-pole"->currentMonth==Month.DECEMBER; case "fireworks"->newYearTurn; case "the-hallowed-haunt","craftenmines-harvester-event"->currentMonth==Month.OCTOBER; default->false; }; }
 public Result evaluate(ManifestRow r, List<ManifestRow> all, List<Player> rosterRaw, Set<String> releasedSlugs, Month currentMonth, boolean newYearTurn){
  if("released".equals(r.releasedState())) return new Result(Verdict.RELEASED,"already released - stays released");
  if(r.support()) return new Result(Verdict.SUPPORT_NEVER,"support rows never propose");
  if(r.unassigned()) return new Result(Verdict.UNASSIGNED_NEVER,"phase: unassigned - never DUE until Mike assigns a phase (#15)");
  if(r.seasonal()){ boolean in = seasonalInWindow(r,currentMonth,newYearTurn);
    // M-33 (craftenmines-harvester-event): Mike ruling Dec 3, 2026 — October seasonal paired with M-32; the former hard-coded UNASSIGNED_NEVER special case is retired, so it follows the normal seasonal branch (SEASONAL_DUE in October, tap-gated).
    return in? new Result(Verdict.SEASONAL_DUE,"season window open - Mike tap still gates") : new Result(Verdict.NOT_DUE,"outside season window"); }
  List<Player> active=effectivePersons(rosterRaw);
  if(active.size()<minActives) return new Result(Verdict.NOT_DUE,"ACTIVE floor of "+minActives+" not met: "+active.size()+" active person(s)");
  // phase order: every earlier non-seasonal row must be released
  for(ManifestRow o: all){ if(o.seasonal()||o.support()||o.unassigned()||o==r) continue;
    if(phaseKey(o)<phaseKey(r) || (phaseKey(o)==phaseKey(r)&&o.phaseOrder()<r.phaseOrder())) if(!"released".equals(o.releasedState()) && !releasedSlugs.contains(o.slug())) return new Result(Verdict.NOT_DUE,"phase order blocked by "+o.id()); }
  for(String req: r.requires()) if(!releasedSlugs.contains(req) && !"free-minecraft-models".equals(req)) return new Result(Verdict.NOT_DUE,"requires not released: "+req);
  if(!r.evaluable()) return new Result(Verdict.NOT_EVALUABLE,"band_source pending contents check");
  Integer floor;
  String bandDesc;
  if(r.dynamic()){ floor=floorFor(r); if(floor==null) return new Result(Verdict.NOT_EVALUABLE,"dynamic row "+r.id()+": no per-pack floor (config watcher.dynamic-floors) and watcher floor TBD at build (config watcher.dynamic-floor unset) - no floor invented"); bandDesc=" (dynamic floor "+floor+" for "+r.id()+")"; }
  else { floor=r.bandMin()!=null? r.bandMin() : existingBandFloor(r); if(floor==null) return new Result(Verdict.NOT_EVALUABLE,"no band_min asserted for this row (see band_note)"); bandDesc=r.bandMin()==null? " (asserted band floor "+floor+" for "+r.id()+"; Mike Dec 5 2026 FINAL 140-180 ruling)" : ("M-29".equals(r.id())? " (asserted band 140-180 for M-29)" : ""); }
  long inBand=active.stream().filter(p->p.combatLevel().isPresent() && p.combatLevel().getAsInt()>=floor).count();
  return (inBand*2>active.size())? new Result(Verdict.DUE,inBand+" of "+active.size()+" active person(s) in band"+bandDesc) : new Result(Verdict.NOT_DUE,inBand+" of "+active.size()+" active person(s) in band"+bandDesc+" - no strict majority"); }
 private static int phaseKey(ManifestRow r){ try{return Integer.parseInt(r.phase());}catch(Exception e){return 99;} }
}
