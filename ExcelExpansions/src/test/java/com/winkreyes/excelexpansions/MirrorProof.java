package com.winkreyes.excelexpansions;
import com.winkreyes.excelexpansions.core.*;
import java.io.*; import java.nio.file.*; import java.time.*; import java.util.*;
/** MIRROR PROOF for ExcelExpansions 0.1.2 (Dec 1, 2026): the real 57-row
 *  manifest + the live-verified roster of record (Nov 30, 2026 RELEASE-LIST:
 *  Jester_Turtle HLK 25, GumGumJetPistol/Marvin HLK 25, .RylieDSunflower
 *  HLK 10, MikeExcel HLK 4, .MikeExcel HLK 1, .coolgirlkail HLK 0) with the
 *  post-catch-up release state (M-02 already released live; M-06, M-08,
 *  M-11, M-25, M-26 released Dec 1 04:07 CT per INSTALLED.txt; M-30
 *  released by tap Dec 1) and watcher.dynamic-floor = 25.
 *  Expected: active persons = exactly {jester, marvin}; the FIRST dynamic
 *  row in phase order (M-03 Catacombs, phase 2 order 1) goes DUE and the
 *  proposer emits EXACTLY ONE proposal (M-03), a second tick emits none,
 *  and nothing is auto-released (M-03 sits in state "proposed"). */
public class MirrorProof {
 static int pass=0, fail=0;
 static void ck(String n, boolean b){ if(b)pass++; else fail++; System.out.println((b?"PASS ":"FAIL ")+n); }
 public static void main(String[] a) throws Exception {
  List<ManifestRow> rows;
  try(InputStream in=MirrorProof.class.getResourceAsStream("/releases.yml")){ rows=ManifestLoader.load(in); }
  ck("manifest loads 57 rows", rows.size()==57);
  Instant now=Instant.now();
  Watcher w=new Watcher(25, 2, Set.of("mike","rylie"), Set.of("MikeExcel",".MikeExcel","RylieDSunflower",".RylieDSunflower"));
  List<Watcher.Player> roster=List.of(
   new Watcher.Player(UUID.fromString("e739fb4d-7cec-48f4-8a2b-7c25e27d8b9e"), "Jester_Turtle", "jester", now, 1500, OptionalInt.of(25)),
   new Watcher.Player(UUID.fromString("8399c623-786f-448c-8b11-f54504721819"), "GumGumJetPistol", "marvin", now, 1200, OptionalInt.of(25)),
   new Watcher.Player(UUID.randomUUID(), ".RylieDSunflower", "rylie", now, 900, OptionalInt.of(10)),
   new Watcher.Player(UUID.fromString("7401bc22-d42a-4492-a451-374bd12d9e2c"), "MikeExcel", "mike", now, 3000, OptionalInt.of(4)),
   new Watcher.Player(UUID.fromString("00000000-0000-0000-0009-01feb74ea7be"), ".MikeExcel", "mike", now, 3000, OptionalInt.of(1)),
   new Watcher.Player(UUID.randomUUID(), ".coolgirlkail", "kailey", now, 45, OptionalInt.of(0)));
  List<Watcher.Player> active=w.activePersons(roster, now);
  ck("active persons = exactly 2 (jester + marvin; Mike/Rylie excluded, Kailey under 6h)", active.size()==2
     && active.stream().anyMatch(p->p.personKey().equals("jester")) && active.stream().anyMatch(p->p.personKey().equals("marvin")));
  // Post-catch-up release state: every row in an earlier phase than M-03 released,
  // plus the earned set + M-30 (per INSTALLED.txt / live release-state pull Dec 1).
  ReleaseState st=new ReleaseState();
  for(ManifestRow r: rows){ int pk; try{ pk=Integer.parseInt(r.phase()); }catch(Exception e){ pk=99; }
   if(pk<2 && !r.seasonal() && !r.support() && !r.unassigned()) st.put(new ReleaseState.Entry(r.id(), ReleaseState.RELEASED, now, now, now, "external release (catch-up reconciliation)", null, "mirror fixture: earlier-phase rows released")); }
  for(String id : List.of("M-06","M-08","M-11","M-25","M-26","M-30")) st.put(new ReleaseState.Entry(id, ReleaseState.RELEASED, now, now, now, "external release Dec 1 2026 04:07 CT (window 20261201-0355)", null, "mirror fixture: earned set + North Pole"));
  ManifestRow m03=rows.stream().filter(r->r.id().equals("M-03")).findFirst().orElseThrow();
  Set<String> rel=new LinkedHashSet<>(); for(ManifestRow r: rows) if(ReleaseState.RELEASED.equals(st.stateOf(r))) rel.add(r.slug());
  Watcher.Result res=w.evaluate(m03, rows, roster, rel, Month.DECEMBER, false);
  ck("M-03 Catacombs evaluates DUE at floor 25 with 2/2 in band ("+res.reason()+")", res.verdict()==Watcher.Verdict.DUE);
  Proposer prop=new Proposer(w);
  List<Proposer.Proposal> p1=prop.tick(rows, active, st, now, Month.DECEMBER, false);
  ck("proposer emits EXACTLY ONE proposal", p1.size()==1);
  ck("the one proposal is M-03 Catacombs (first dynamic row, phase 2 order 1)", p1.size()==1 && p1.get(0).rowId().equals("M-03"));
  List<Proposer.Proposal> p2=prop.tick(rows, active, st, now.plus(Duration.ofHours(6)), Month.DECEMBER, false);
  ck("second tick emits NOTHING (one card per due episode, no re-spam)", p2.isEmpty());
  ck("NO auto-release: M-03 is proposed, not released", ReleaseState.PROPOSED.equals(st.stateOf(m03)));
  System.out.println("RESULT pass="+pass+" fail="+fail);
  if(fail>0) System.exit(1);
 }
}
