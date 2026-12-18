package excelemfixes.expansions;
import excelemfixes.expansions.core.*;
import java.io.*; import java.time.*; import java.util.*;
/** LADDER TEST for ExcelExpansions 0.1.3 (Dec 3, 2026): Mike's DYNAMIC
 *  RELEASE LADDER - every UNRELEASED dynamic storyline pack is judged
 *  against its OWN gate, +5 in storyline order (phase, then phase_order):
 *  M-03 35, M-04 40, M-05 45, M-07 50, M-09 55, M-10 60, M-13 65, M-14 70,
 *  M-15 75, M-16 80, M-17 85, M-18 90, M-19 95, M-20 100, M-21 105,
 *  M-22 110, M-23 115, M-28 120. Runs against the REAL 57-row manifest.
 *  Already-released dynamics (M-12, M-30) carry no override and stay
 *  released; seasonals (M-31/32/33) stay calendar-driven. */
public class LadderTest {
 static int pass=0, fail=0;
 static void ck(String n, boolean b){ if(b)pass++; else fail++; System.out.println((b?"PASS ":"FAIL ")+n); }
 static final Map<String,Integer> LADDER = new LinkedHashMap<>();
 static { LADDER.put("M-03",35); LADDER.put("M-04",40); LADDER.put("M-05",45); LADDER.put("M-07",50);
  LADDER.put("M-09",55); LADDER.put("M-10",60); LADDER.put("M-13",65); LADDER.put("M-14",70);
  LADDER.put("M-15",75); LADDER.put("M-16",80); LADDER.put("M-17",85); LADDER.put("M-18",90);
  LADDER.put("M-19",95); LADDER.put("M-20",100); LADDER.put("M-21",105); LADDER.put("M-22",110);
  LADDER.put("M-23",115); LADDER.put("M-28",120); }
 static Watcher.Player pl(String name, int lvl, long mins, Instant now){
  return new Watcher.Player(UUID.randomUUID(), name, name.toLowerCase(Locale.ROOT), now, mins, OptionalInt.of(lvl)); }
 public static void main(String[] a) throws Exception {
  List<ManifestRow> rows;
  try(InputStream in=LadderTest.class.getResourceAsStream("/releases.yml")){ rows=ManifestLoader.load(in); }
  ck("manifest loads 57 rows", rows.size()==57);
  Map<String,ManifestRow> byId=new HashMap<>(); for(ManifestRow r: rows) byId.put(r.id(), r);
  Instant now=Instant.now();
  Watcher w=new Watcher(25, 2, Set.of("mike","rylie"), Set.of("MikeExcel",".MikeExcel","RylieDSunflower",".RylieDSunflower"), LADDER);
  // Ladder integrity: exactly the 18 unreleased dynamic storyline rows, in storyline order, +5 steps from 35.
  List<String> dynOrder=new ArrayList<>();
  List<ManifestRow> sorted=new ArrayList<>(rows);
  sorted.sort(Comparator.comparingInt((ManifestRow r)->{ try{return Integer.parseInt(r.phase());}catch(Exception e){return 99;} }).thenComparingInt(ManifestRow::phaseOrder));
  Set<String> releasedDyn=Set.of("M-12","M-30");
  for(ManifestRow r: sorted) if(r.dynamic() && !r.seasonal() && !releasedDyn.contains(r.id())) dynOrder.add(r.id());
  ck("unreleased dynamic storyline rows in storyline order = the 18 ladder rows", dynOrder.equals(new ArrayList<>(LADDER.keySet())));
  int expect=35; boolean steps=true; for(String id: dynOrder){ if(LADDER.get(id)!=expect) steps=false; expect+=5; }
  ck("ladder gates climb +5 from 35 to 120 in storyline order", steps && expect-5==120);
  boolean floors=true; for(Map.Entry<String,Integer> e: LADDER.entrySet()) floors &= e.getValue().equals(w.floorFor(byId.get(e.getKey())));
  ck("floorFor returns each row's OWN ladder gate for all 18 rows", floors);
  ck("M-12 (released dynamic) has NO override - falls back to global floor 25, unchanged", w.floorFor(byId.get("M-12"))==25 && !LADDER.containsKey("M-12"));
  ck("seasonals M-30/M-31/M-32/M-33 have NO ladder override", !LADDER.containsKey("M-30") && !LADDER.containsKey("M-31") && !LADDER.containsKey("M-32") && !LADDER.containsKey("M-33"));
  // Released slugs fixture: every row except the row under test counts as released,
  // so phase order / requires never mask the floor verdict being measured.
  java.util.function.Function<String,Set<String>> relExcept = id -> { Set<String> s=new LinkedHashSet<>(); for(ManifestRow r: rows) if(!r.id().equals(id)) s.add(r.slug()); return s; };
  // --- M-03 = 35: the real roster (HLK 25/25) was DUE under the old global 25; at its own gate it is NOT.
  List<Watcher.Player> roster25=List.of(pl("jester",25,1500,now), pl("marvin",25,1200,now));
  Watcher.Result r25=w.evaluate(byId.get("M-03"), rows, roster25, relExcept.apply("M-03"), Month.DECEMBER, false);
  ck("M-03 at HLK 25/25 (real roster): NOT_DUE at ladder gate 35 ("+r25.reason()+")", r25.verdict()==Watcher.Verdict.NOT_DUE && r25.reason().contains("floor 35 for M-03"));
  Watcher oldW=new Watcher(25, 2, Set.of("mike","rylie"), Set.of(), Map.of());
  ck("control: same roster under pre-ladder global-25 watcher WAS due (the change is what gates it)",
     oldW.evaluate(byId.get("M-03"), rows, roster25, relExcept.apply("M-03"), Month.DECEMBER, false).verdict()==Watcher.Verdict.DUE);
  List<Watcher.Player> roster35=List.of(pl("jester",35,1500,now), pl("marvin",40,1200,now));
  Watcher.Result r35=w.evaluate(byId.get("M-03"), rows, roster35, relExcept.apply("M-03"), Month.DECEMBER, false);
  ck("M-03 at HLK 35/40: DUE at ladder gate 35 ("+r35.reason()+")", r35.verdict()==Watcher.Verdict.DUE);
  // Strict majority still applies at the ladder gate.
  List<Watcher.Player> rosterMix=List.of(pl("jester",35,1500,now), pl("marvin",35,1200,now), pl("kailey",10,900,now));
  ck("M-03 strict majority at gate 35: 2/3 in band = DUE", w.evaluate(byId.get("M-03"), rows, rosterMix, relExcept.apply("M-03"), Month.DECEMBER, false).verdict()==Watcher.Verdict.DUE);
  List<Watcher.Player> rosterMix2=List.of(pl("jester",35,1500,now), pl("marvin",10,1200,now), pl("kailey",10,900,now));
  ck("M-03 strict majority at gate 35: 1/3 in band = NOT_DUE", w.evaluate(byId.get("M-03"), rows, rosterMix2, relExcept.apply("M-03"), Month.DECEMBER, false).verdict()==Watcher.Verdict.NOT_DUE);
  // --- Higher ladder case 1: M-13 Bone Monastery = 65.
  List<Watcher.Player> roster60=List.of(pl("jester",60,1500,now), pl("marvin",60,1200,now));
  Watcher.Result r60=w.evaluate(byId.get("M-13"), rows, roster60, relExcept.apply("M-13"), Month.DECEMBER, false);
  ck("M-13 at HLK 60/60: NOT_DUE at ladder gate 65 ("+r60.reason()+")", r60.verdict()==Watcher.Verdict.NOT_DUE && r60.reason().contains("floor 65 for M-13"));
  List<Watcher.Player> roster65=List.of(pl("jester",65,1500,now), pl("marvin",70,1200,now));
  ck("M-13 at HLK 65/70: DUE at ladder gate 65", w.evaluate(byId.get("M-13"), rows, roster65, relExcept.apply("M-13"), Month.DECEMBER, false).verdict()==Watcher.Verdict.DUE);
  // --- Higher ladder case 2 (top of ladder): M-28 Vampire Manor = 120.
  List<Watcher.Player> roster115=List.of(pl("jester",115,1500,now), pl("marvin",115,1200,now));
  Watcher.Result r115=w.evaluate(byId.get("M-28"), rows, roster115, relExcept.apply("M-28"), Month.DECEMBER, false);
  ck("M-28 at HLK 115/115: NOT_DUE at ladder gate 120 ("+r115.reason()+")", r115.verdict()==Watcher.Verdict.NOT_DUE && r115.reason().contains("floor 120 for M-28"));
  List<Watcher.Player> roster120=List.of(pl("jester",120,1500,now), pl("marvin",125,1200,now));
  ck("M-28 at HLK 120/125: DUE at ladder gate 120", w.evaluate(byId.get("M-28"), rows, roster120, relExcept.apply("M-28"), Month.DECEMBER, false).verdict()==Watcher.Verdict.DUE);
  // --- Seasonals stay calendar-driven (ladder never applies).
  ck("M-30 North Pole in December: SEASONAL_DUE (calendar, not floor)", w.evaluate(byId.get("M-30"), rows, roster25, relExcept.apply("M-30"), Month.DECEMBER, false).verdict()==Watcher.Verdict.SEASONAL_DUE);
  ck("M-30 North Pole in June: NOT_DUE (outside season window)", w.evaluate(byId.get("M-30"), rows, roster25, relExcept.apply("M-30"), Month.JUNE, false).verdict()==Watcher.Verdict.NOT_DUE);
  ck("M-32 Hallowed Haunt in October: SEASONAL_DUE (calendar, not floor)", w.evaluate(byId.get("M-32"), rows, roster25, relExcept.apply("M-32"), Month.OCTOBER, false).verdict()==Watcher.Verdict.SEASONAL_DUE);
  // --- Override is self-sufficient: no global floor set, ladder rows still evaluable; unlisted dynamic row is not.
  Watcher wNoGlobal=new Watcher(null, 2, Set.of("mike","rylie"), Set.of(), LADDER);
  ck("global floor unset + ladder: M-03 still evaluable at its own gate 35", wNoGlobal.evaluate(byId.get("M-03"), rows, roster35, relExcept.apply("M-03"), Month.DECEMBER, false).verdict()==Watcher.Verdict.DUE);
  ck("global floor unset + ladder: M-12 (no override) is NOT_EVALUABLE, exactly as pre-ladder unset behavior", wNoGlobal.evaluate(byId.get("M-12"), rows, roster35, relExcept.apply("M-12"), Month.DECEMBER, false).verdict()==Watcher.Verdict.NOT_EVALUABLE);
  // --- Proposer integration: the watcher cannot PROPOSE below the ladder gate.
  ReleaseState st=new ReleaseState();
  for(ManifestRow r: rows){ int pk; try{ pk=Integer.parseInt(r.phase()); }catch(Exception e){ pk=99; }
   if(pk<2 && !r.seasonal() && !r.support() && !r.unassigned()) st.put(new ReleaseState.Entry(r.id(), ReleaseState.RELEASED, now, now, now, "fixture", null, "ladder test fixture: earlier-phase rows released")); }
  for(String id : List.of("M-06","M-08","M-11","M-25","M-26","M-30","M-12")) st.put(new ReleaseState.Entry(id, ReleaseState.RELEASED, now, now, now, "fixture", null, "ladder test fixture: live released rows incl. M-12 + M-30"));
  Proposer prop=new Proposer(w);
  List<Watcher.Player> active25=w.activePersons(roster25, now);
  List<Proposer.Proposal> pLow=prop.tick(rows, active25, st, now, Month.DECEMBER, false);
  ck("proposer at HLK 25/25 emits NO proposal (M-03 gated at 35; nothing proposed below its gate)", pLow.isEmpty());
  List<Watcher.Player> active35=w.activePersons(roster35, now);
  List<Proposer.Proposal> pHigh=prop.tick(rows, active35, st, now, Month.DECEMBER, false);
  ck("proposer at HLK 35/40 emits EXACTLY ONE proposal and it is M-03", pHigh.size()==1 && pHigh.get(0).rowId().equals("M-03"));
  ck("NO auto-release under the ladder: M-03 is proposed, not released", ReleaseState.PROPOSED.equals(st.stateOf(byId.get("M-03"))));
  System.out.println("RESULT pass="+pass+" fail="+fail);
  if(fail>0) System.exit(1);
 }
}
