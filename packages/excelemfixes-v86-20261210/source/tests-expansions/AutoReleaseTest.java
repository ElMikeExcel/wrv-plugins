package excelemfixes.expansions;
import excelemfixes.expansions.core.*;
import java.io.*; import java.nio.charset.StandardCharsets; import java.nio.file.*;
import java.time.*; import java.util.*;
/** AUTO-RELEASE TEST for 0.1.4 (Mike, Dec 3 2026): DUE ladder pack releases
 *  with no tap; non-ladder / seasonal / fixed rows never auto-release;
 *  flip failure stays proposed; one headline proposal per tick = one
 *  auto-release per evaluation cycle. Real 57-row manifest. */
public class AutoReleaseTest {
 static int pass=0, fail=0;
 static void ck(String n, boolean b){ if(b)pass++; else fail++; System.out.println((b?"PASS ":"FAIL ")+n); }
 static final Map<String,Integer> LADDER=new LinkedHashMap<>();
 static { LADDER.put("M-03",35); LADDER.put("M-04",40); LADDER.put("M-05",45); LADDER.put("M-07",50); LADDER.put("M-09",55); LADDER.put("M-10",60); LADDER.put("M-13",65); LADDER.put("M-14",70); LADDER.put("M-15",75); LADDER.put("M-16",80); LADDER.put("M-17",85); LADDER.put("M-18",90); LADDER.put("M-19",95); LADDER.put("M-20",100); LADDER.put("M-21",105); LADDER.put("M-22",110); LADDER.put("M-23",115); LADDER.put("M-28",120); }
 static Watcher.Player pl(String n,int lvl,long mins,Instant now){ return new Watcher.Player(UUID.randomUUID(),n,n,now,mins,OptionalInt.of(lvl)); }
 public static void main(String[] a) throws Exception {
  List<ManifestRow> rows; try(InputStream in=AutoReleaseTest.class.getResourceAsStream("/releases.yml")){ rows=ManifestLoader.load(in); }
  Map<String,ManifestRow> byId=new HashMap<>(); for(ManifestRow r: rows) byId.put(r.id(),r);
  Instant now=Instant.now();
  ManifestRow m03=byId.get("M-03");
  ck("M-03 is dynamic, non-seasonal, ladder-gated: autoReleasable", ReleaseService.autoReleasable(m03,LADDER));
  ck("M-12 (released dynamic, no ladder entry): NOT autoReleasable", !ReleaseService.autoReleasable(byId.get("M-12"),LADDER));
  ck("M-30 (seasonal): NOT autoReleasable", !ReleaseService.autoReleasable(byId.get("M-30"),LADDER));
  ck("M-02 (fixed band): NOT autoReleasable", !ReleaseService.autoReleasable(byId.get("M-02"),LADDER));
  ck("empty ladder: nothing autoReleasable", !ReleaseService.autoReleasable(m03,Map.of()));
  // Fixture plugins dir with M-03's real content files, all disabled.
  Path dir=Files.createTempDirectory("ee014-auto");
  for(String rel: m03.contentFiles()){ Path f=dir.resolve(rel); Files.createDirectories(f.getParent()); Files.writeString(f,"isEnabled: false\nx: 1\n",StandardCharsets.UTF_8); }
  ck("M-03 carries content files to flip", !m03.contentFiles().isEmpty());
  // State: earlier-phase rows released (phase order), M-03 proposed via proposer at gate 35.
  Watcher w=new Watcher(25,2,Set.of("mike","rylie"),Set.of(),LADDER);
  ReleaseState st=new ReleaseState();
  for(ManifestRow r: rows){ int pk; try{ pk=Integer.parseInt(r.phase()); }catch(Exception e){ pk=99; }
   if(pk<2 && !r.seasonal() && !r.support() && !r.unassigned()) st.put(new ReleaseState.Entry(r.id(),ReleaseState.RELEASED,now,now,now,"fixture",null,"fixture")); }
  for(String id: List.of("M-06","M-08","M-11","M-25","M-26","M-30","M-12")) st.put(new ReleaseState.Entry(id,ReleaseState.RELEASED,now,now,now,"fixture",null,"fixture"));
  Proposer prop=new Proposer(w);
  List<Watcher.Player> roster=w.activePersons(List.of(pl("jester",35,1500,now),pl("marvin",40,1200,now)),now);
  List<Proposer.Proposal> p=prop.tick(rows,roster,st,now,Month.DECEMBER,false);
  ck("DUE at gate 35: exactly one proposal, M-03 (one per cycle)", p.size()==1 && p.get(0).rowId().equals("M-03"));
  ReleaseService svc=new ReleaseService();
  ReleaseService.TapResult res=svc.autoRelease(m03,st,dir,now);
  ck("autoRelease: RELEASED with no token and no tap", res.outcome()==ReleaseService.Outcome.RELEASED && ReleaseState.RELEASED.equals(st.stateOf(m03)));
  ck("autoRelease: releasedBy names auto-release + Mike Dec 3 2026 ruling", st.get("M-03").orElseThrow().releasedBy().contains("auto-release") && st.get("M-03").orElseThrow().releasedBy().contains("Dec 3 2026"));
  ck("autoRelease: note names automatic follow-ons (beacon + Whats New + Guide + announcement)", st.get("M-03").orElseThrow().note().contains("beacon sync") && st.get("M-03").orElseThrow().note().contains("Whats New") && st.get("M-03").orElseThrow().note().contains("Guide") && st.get("M-03").orElseThrow().note().contains("announcement"));
  boolean allOn=true; for(String rel: m03.contentFiles()) allOn &= Files.readString(dir.resolve(rel)).startsWith("isEnabled: true");
  ck("autoRelease: every M-03 content file flipped isEnabled true", allOn);
  ck("autoRelease: double auto-release returns ALREADY_RELEASED", svc.autoRelease(m03,st,dir,now).outcome()==ReleaseService.Outcome.ALREADY_RELEASED);
  ck("proposer after auto-release: released row never re-proposed", prop.tick(rows,roster,st,now.plusSeconds(3600),Month.DECEMBER,false).stream().noneMatch(x->x.rowId().equals("M-03")));
  // Below gate: no proposal, autoRelease rejected, nothing flips.
  ReleaseState st2=new ReleaseState(); for(String id: List.of("M-02")) st2.put(new ReleaseState.Entry(id,ReleaseState.RELEASED,now,now,now,"fixture",null,"fixture"));
  ck("autoRelease with no live proposal: REJECTED_NOT_PROPOSED", svc.autoRelease(m03,st2,dir,now).outcome()==ReleaseService.Outcome.REJECTED_NOT_PROPOSED);
  // Flip failure: proposed row, missing file -> FLIP_FAILED, stays proposed.
  Path dir2=Files.createTempDirectory("ee014-fail");
  ReleaseState st3=new ReleaseState(); st3.put(new ReleaseState.Entry("M-03",ReleaseState.PROPOSED,now,now,null,null,"tok","proposed: fixture"));
  ReleaseService.TapResult f=svc.autoRelease(m03,st3,dir2,now);
  ck("autoRelease flip failure: FLIP_FAILED and row stays proposed for retry", f.outcome()==ReleaseService.Outcome.FLIP_FAILED && ReleaseState.PROPOSED.equals(st3.stateOf(m03)));
  System.out.println("RESULT pass="+pass+" fail="+fail); if(fail>0) System.exit(1);
 }
}
