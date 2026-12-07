package excelemfixes.expansions;
import excelemfixes.expansions.core.*;
import java.io.*; import java.nio.charset.StandardCharsets; import java.nio.file.*;
import java.time.*; import java.util.*;
/** FIXED-BAND AUTO-RELEASE TEST for 0.1.5 (Mike, Dec 3 2026, 5:34 PM CT):
 *  M-24 Iron League Arena (50-100), M-27 Diamond League Arena (100-200) and
 *  M-29 Binder of Worlds (asserted band 140-180, Mike FINAL ruling Dec 5 2026) release
 *  automatically on a DUE verdict (strict majority in band). Every other
 *  fixed row, every seasonal row, and retirement proposals keep the tap
 *  path. Real 57-row manifest, pattern mirrors AutoReleaseTest (0.1.4). */
public class FixedBandAutoReleaseTest {
 static int pass=0, fail=0;
 static void ck(String n, boolean b){ if(b)pass++; else fail++; System.out.println((b?"PASS ":"FAIL ")+n); }
 static final Map<String,Integer> LADDER=new LinkedHashMap<>();
 static { LADDER.put("M-03",35); LADDER.put("M-04",40); LADDER.put("M-05",45); LADDER.put("M-07",50); LADDER.put("M-09",55); LADDER.put("M-10",60); LADDER.put("M-13",65); LADDER.put("M-14",70); LADDER.put("M-15",75); LADDER.put("M-16",80); LADDER.put("M-17",85); LADDER.put("M-18",90); LADDER.put("M-19",95); LADDER.put("M-20",100); LADDER.put("M-21",105); LADDER.put("M-22",110); LADDER.put("M-23",115); LADDER.put("M-28",120); }
 static Watcher.Player pl(String n,int lvl,long mins,Instant now){ return new Watcher.Player(UUID.randomUUID(),n,n,now,mins,OptionalInt.of(lvl)); }
 static Set<String> slugsExcept(List<ManifestRow> rows, String keepId){
  Set<String> s=new LinkedHashSet<>(); for(ManifestRow r: rows) if(!r.id().equals(keepId)) s.add(r.slug()); return s; }
 public static void main(String[] a) throws Exception {
  List<ManifestRow> rows; try(InputStream in=FixedBandAutoReleaseTest.class.getResourceAsStream("/releases.yml")){ rows=ManifestLoader.load(in); }
  Map<String,ManifestRow> byId=new HashMap<>(); for(ManifestRow r: rows) byId.put(r.id(),r);
  Instant now=Instant.now();
  ManifestRow m24=byId.get("M-24"), m27=byId.get("M-27"), m29=byId.get("M-29");
  // --- scope: autoReleasable ---
  ck("M-24 fixed-band 50-100: autoReleasable", ReleaseService.autoReleasable(m24,LADDER));
  ck("M-27 fixed-band 100-200: autoReleasable", ReleaseService.autoReleasable(m27,LADDER));
  ck("M-29 fixed-band (asserted 140-180): autoReleasable", ReleaseService.autoReleasable(m29,LADDER));
  ck("M-02 (fixed, not named): NOT autoReleasable", !ReleaseService.autoReleasable(byId.get("M-02"),LADDER));
  ck("M-06 (fixed 10-55, not named): NOT autoReleasable", !ReleaseService.autoReleasable(byId.get("M-06"),LADDER));
  ck("M-08 (fixed 20-55, not named): NOT autoReleasable", !ReleaseService.autoReleasable(byId.get("M-08"),LADDER));
  ck("M-25 (utility-range, not named): NOT autoReleasable", !ReleaseService.autoReleasable(byId.get("M-25"),LADDER));
  ck("M-30 (seasonal): NOT autoReleasable - seasonal keeps tap", !ReleaseService.autoReleasable(byId.get("M-30"),LADDER));
  ck("M-31 (seasonal): NOT autoReleasable - seasonal keeps tap", !ReleaseService.autoReleasable(byId.get("M-31"),LADDER));
  ck("M-03 (ladder dynamic): still autoReleasable (0.1.4 scope kept)", ReleaseService.autoReleasable(byId.get("M-03"),LADDER));
  ck("M-29 manifest asserts band 140-180 (Mike FINAL ruling Dec 5 2026)", Integer.valueOf(140).equals(m29.bandMin()) && Integer.valueOf(180).equals(m29.bandMax()));
  ck("M-27 manifest asserts band 100-200 (Mike ruling Dec 5 2026 03:13 CT)", Integer.valueOf(100).equals(m27.bandMin()) && Integer.valueOf(200).equals(m27.bandMax()));
  ck("M-29 asserted floor is 140 (not stale contentLevel 50)", Integer.valueOf(140).equals(Watcher.existingBandFloor(m29)));
  // --- watcher verdicts (strict majority in band) ---
  Watcher w=new Watcher(25,2,Set.of("mike","rylie"),Set.of(),LADDER);
  ck("M-24 DUE at 60/70 (majority >= 50)", w.evaluate(m24,rows,List.of(pl("jester",60,1500,now),pl("marvin",70,1200,now)),slugsExcept(rows,"M-24"),Month.DECEMBER,false).verdict()==Watcher.Verdict.DUE);
  ck("M-24 NOT_DUE at 40/70 (1 of 2 in band, no strict majority)", w.evaluate(m24,rows,List.of(pl("jester",40,1500,now),pl("marvin",70,1200,now)),slugsExcept(rows,"M-24"),Month.DECEMBER,false).verdict()==Watcher.Verdict.NOT_DUE);
  ck("M-27 DUE at 110/120 (majority >= 100)", w.evaluate(m27,rows,List.of(pl("jester",110,1500,now),pl("marvin",120,1200,now)),slugsExcept(rows,"M-27"),Month.DECEMBER,false).verdict()==Watcher.Verdict.DUE);
  ck("M-27 NOT_DUE at 90/120 (1 of 2 in band)", w.evaluate(m27,rows,List.of(pl("jester",90,1500,now),pl("marvin",120,1200,now)),slugsExcept(rows,"M-27"),Month.DECEMBER,false).verdict()==Watcher.Verdict.NOT_DUE);
  Watcher.Result r29=w.evaluate(m29,rows,List.of(pl("jester",140,1500,now),pl("marvin",140,1200,now)),slugsExcept(rows,"M-29"),Month.DECEMBER,false);
  ck("M-29 DUE at HLK 140/140 actives (asserted band 140-180)", r29.verdict()==Watcher.Verdict.DUE && r29.reason().contains("asserted band 140-180"));
  ck("M-29 NOT_DUE at HLK 140/139 actives (1 of 2 at/above 140, no strict majority)", w.evaluate(m29,rows,List.of(pl("jester",140,1500,now),pl("marvin",139,1200,now)),slugsExcept(rows,"M-29"),Month.DECEMBER,false).verdict()==Watcher.Verdict.NOT_DUE);
  ck("M-11 manifest asserts band 1-10 (Mike ruling Dec 6 2026)", Integer.valueOf(1).equals(byId.get("M-11").bandMin()) && Integer.valueOf(10).equals(byId.get("M-11").bandMax()));
  ck("M-11 (fixed 1-10, not named): NOT autoReleasable - keeps the tap path", !ReleaseService.autoReleasable(byId.get("M-11"),LADDER));
  ck("M-11 DUE at 5/8 (majority in asserted band 1-10)", w.evaluate(byId.get("M-11"),rows,List.of(pl("jester",5,1500,now),pl("marvin",8,1200,now)),slugsExcept(rows,"M-11"),Month.DECEMBER,false).verdict()==Watcher.Verdict.DUE);
  ck("M-11 NOT_DUE at 0/0 (0 of 2 at/above asserted floor 1)", w.evaluate(byId.get("M-11"),rows,List.of(pl("jester",0,1500,now),pl("marvin",0,1200,now)),slugsExcept(rows,"M-11"),Month.DECEMBER,false).verdict()==Watcher.Verdict.NOT_DUE);
  ck("M-11 DUE at 55/60 (watcher band test is floor-based: majority at/above band_min 1, same as every fixed band)", w.evaluate(byId.get("M-11"),rows,List.of(pl("jester",55,1500,now),pl("marvin",60,1200,now)),slugsExcept(rows,"M-11"),Month.DECEMBER,false).verdict()==Watcher.Verdict.DUE);
  // --- end to end: proposer DUE -> autoRelease for M-24, no tap ---
  Path dir=Files.createTempDirectory("ee015-fixed");
  for(String rel: m24.contentFiles()){ Path f=dir.resolve(rel); Files.createDirectories(f.getParent()); Files.writeString(f,"isEnabled: false\nx: 1\n",StandardCharsets.UTF_8); }
  ck("M-24 carries content files to flip", !m24.contentFiles().isEmpty());
  ReleaseState st=new ReleaseState();
  for(ManifestRow r: rows){ int pk; try{ pk=Integer.parseInt(r.phase()); }catch(Exception e){ pk=99; }
   if(pk<5 && !r.id().equals("M-24") && !r.seasonal() && !r.support() && !r.unassigned()) st.put(new ReleaseState.Entry(r.id(),ReleaseState.RELEASED,now,now,now,"fixture",null,"fixture")); }
  st.put(new ReleaseState.Entry("M-30",ReleaseState.RELEASED,now,now,now,"fixture",null,"fixture")); // seasonal released + in its December window: no proposal, no retirement (AutoReleaseTest fixture shape)
  Proposer prop=new Proposer(w);
  List<Watcher.Player> roster=w.activePersons(List.of(pl("jester",60,1500,now),pl("marvin",70,1200,now)),now);
  List<Proposer.Proposal> p=prop.tick(rows,roster,st,now,Month.DECEMBER,false);
  ck("DUE M-24: exactly one proposal, M-24 (one per cycle, storyline order)", p.size()==1 && p.get(0).rowId().equals("M-24"));
  ReleaseService svc=new ReleaseService();
  ReleaseService.TapResult res=svc.autoRelease(m24,st,dir,now);
  ck("autoRelease M-24: RELEASED with no token and no tap", res.outcome()==ReleaseService.Outcome.RELEASED && ReleaseState.RELEASED.equals(st.stateOf(m24)));
  ck("autoRelease M-24: releasedBy names auto-release + Dec 3 2026 ruling + 0.1.5", st.get("M-24").orElseThrow().releasedBy().contains("auto-release") && st.get("M-24").orElseThrow().releasedBy().contains("Dec 3 2026") && st.get("M-24").orElseThrow().releasedBy().contains("0.1.5"));
  ck("autoRelease M-24: note names automatic follow-ons (beacon + Whats New + Guide + announcement)", st.get("M-24").orElseThrow().note().contains("beacon sync") && st.get("M-24").orElseThrow().note().contains("Whats New") && st.get("M-24").orElseThrow().note().contains("Guide") && st.get("M-24").orElseThrow().note().contains("announcement"));
  boolean allOn=true; for(String rel: m24.contentFiles()) allOn &= Files.readString(dir.resolve(rel)).startsWith("isEnabled: true");
  ck("autoRelease M-24: every content file flipped isEnabled true", allOn);
  ck("autoRelease M-24: double auto-release returns ALREADY_RELEASED", svc.autoRelease(m24,st,dir,now).outcome()==ReleaseService.Outcome.ALREADY_RELEASED);
  // --- retirement negative: a retirement proposal is never auto-released ---
  ReleaseState stR=new ReleaseState(); stR.put(new ReleaseState.Entry("M-30",ReleaseState.RETIREMENT_PROPOSED,now,now,now,"fixture","tok","season window closed - retirement proposed"));
  ReleaseService.TapResult rr=svc.autoRelease(byId.get("M-30"),stR,dir,now);
  ck("retirement proposal: autoRelease REJECTED_NOT_PROPOSED, state stays retirement-proposed (tap-held)", rr.outcome()==ReleaseService.Outcome.REJECTED_NOT_PROPOSED && ReleaseState.RETIREMENT_PROPOSED.equals(stR.stateOf(byId.get("M-30"))));
  // --- flip failure: M-27 proposed, missing file -> FLIP_FAILED, stays proposed ---
  Path dir2=Files.createTempDirectory("ee015-fail");
  ReleaseState st3=new ReleaseState(); st3.put(new ReleaseState.Entry("M-27",ReleaseState.PROPOSED,now,now,null,null,"tok","proposed: fixture"));
  ReleaseService.TapResult f=svc.autoRelease(m27,st3,dir2,now);
  ck("autoRelease M-27 flip failure: FLIP_FAILED and row stays proposed for retry", f.outcome()==ReleaseService.Outcome.FLIP_FAILED && ReleaseState.PROPOSED.equals(st3.stateOf(m27)));
  System.out.println("RESULT pass="+pass+" fail="+fail); if(fail>0) System.exit(1);
 }
}
