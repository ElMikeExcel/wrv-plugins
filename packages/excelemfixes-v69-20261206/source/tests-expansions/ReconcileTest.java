package excelemfixes.expansions;
import excelemfixes.expansions.core.*;
import java.nio.file.*; import java.time.*; import java.util.*;
/** GAP-3 reconciliation harness (run 1540). PASS/FAIL + RESULT
 *  contract like ReleaseTest; exits non-zero on any failure. */
public class ReconcileTest {
 static int pass=0, fail=0;
 static void check(String name, boolean cond){ if(cond){ pass++; System.out.println("PASS "+name); } else { fail++; System.out.println("FAIL "+name); } }
 static ManifestRow row(String id,String state,List<String> files){
  return new ManifestRow(id,"slug-"+id,id+" display","headline","1",1,10,20,"fixed","pack-read: test",false,null,null,null,List.of(),state,"parked","","band text",files); }
 static boolean has(Reconciler.Report r, Reconciler.Kind k, String subj){
  return r.findings().stream().anyMatch(f->f.kind()==k && f.subject().equals(subj)); }
 public static void main(String[] args) throws Exception {
  String A="EliteMobs/content_packages/a.yml", B="EliteMobs/content_packages/b.yml";
  ManifestRow rel=row("M-01","released",List.of(A));
  ManifestRow unrel=row("M-02","unreleased",List.of(B));
  // clean: released+ON, unreleased+OFF, no unknowns
  Reconciler.Report r1=Reconciler.reconcile(List.of(rel,unrel), new ReleaseState(),
   Map.of(A,Reconciler.Flag.ON, B,Reconciler.Flag.OFF), List.of("a.yml","b.yml"), Map.of(), Set.of());
  check("clean state produces zero findings", r1.findings().isEmpty() && r1.driftCount()==0 && r1.unknownCount()==0);
  // released but disabled = drift (the GAP-3 headline shape)
  Reconciler.Report r2=Reconciler.reconcile(List.of(rel), new ReleaseState(),
   Map.of(A,Reconciler.Flag.OFF), List.of("a.yml"), Map.of(), Set.of());
  check("released row with disabled files is RELEASED_BUT_DISABLED", has(r2,Reconciler.Kind.RELEASED_BUT_DISABLED,"M-01") && r2.driftCount()==1);
  // overlay makes bundled-unreleased row released; flags ON = clean
  ReleaseState st3=new ReleaseState(); st3.put(new ReleaseState.Entry("M-02",ReleaseState.RELEASED,null,null,null,"test",null,""));
  Reconciler.Report r3=Reconciler.reconcile(List.of(unrel), st3,
   Map.of(B,Reconciler.Flag.ON), List.of("b.yml"), Map.of(), Set.of());
  check("overlay effective state (not bundled) drives expectation", r3.findings().isEmpty());
  // unreleased but enabled
  Reconciler.Report r4=Reconciler.reconcile(List.of(unrel), new ReleaseState(),
   Map.of(B,Reconciler.Flag.ON), List.of("b.yml"), Map.of(), Set.of());
  check("unreleased row with enabled files is UNRELEASED_BUT_ENABLED", has(r4,Reconciler.Kind.UNRELEASED_BUT_ENABLED,"M-02"));
  // mixed flags
  ManifestRow two=row("M-03","released",List.of(A,B));
  Reconciler.Report r5=Reconciler.reconcile(List.of(two), new ReleaseState(),
   Map.of(A,Reconciler.Flag.ON, B,Reconciler.Flag.OFF), List.of("a.yml","b.yml"), Map.of(), Set.of());
  check("mixed flags flagged once, no false released/disabled pair", has(r5,Reconciler.Kind.MIXED_FLAGS,"M-03") && r5.driftCount()==1);
  // missing + no-flag files
  Reconciler.Report r6=Reconciler.reconcile(List.of(two), new ReleaseState(),
   Map.of(A,Reconciler.Flag.MISSING, B,Reconciler.Flag.NO_FLAG), List.of(), Map.of(), Set.of());
  check("missing and no-flag files are individual findings", has(r6,Reconciler.Kind.MISSING_CONTENT_FILE,"M-03") && has(r6,Reconciler.Kind.NO_FLAG_FILE,"M-03"));
  // orphan overlay entry
  ReleaseState st7=new ReleaseState(); st7.put(new ReleaseState.Entry("M-99",ReleaseState.RELEASED,null,null,null,"test",null,""));
  Reconciler.Report r7=Reconciler.reconcile(List.of(rel), st7,
   Map.of(A,Reconciler.Flag.ON), List.of("a.yml"), Map.of(), Set.of());
  check("overlay entry with no bundled row is ORPHAN_OVERLAY_ENTRY", has(r7,Reconciler.Kind.ORPHAN_OVERLAY_ENTRY,"M-99"));
  // THE 58th pack: unknown package detected + registered; known-unregistered is info only
  Reconciler.Report r8=Reconciler.reconcile(List.of(rel), new ReleaseState(),
   Map.of(A,Reconciler.Flag.ON), List.of("a.yml","future_pack.yml","primis_sewers.yml"),
   Map.of("future_pack.yml",Boolean.TRUE), Set.of("primis_sewers.yml"));
  check("unknown package detected with its isEnabled flag", has(r8,Reconciler.Kind.UNKNOWN_CONTENT_PACKAGE,"future_pack.yml")
   && r8.findings().stream().anyMatch(f->f.subject().equals("future_pack.yml") && f.detail().contains("isEnabled=true")));
  check("known-unregistered is not counted as unknown", has(r8,Reconciler.Kind.KNOWN_UNREGISTERED,"primis_sewers.yml") && r8.unknownCount()==1 && r8.knownUnregisteredCount()==1);
  // register merge: first-seen preserved, enabled refreshed
  Instant t0=Instant.ofEpochMilli(1000), t1=Instant.ofEpochMilli(2000);
  Map<String,Reconciler.Registered> m1=Reconciler.mergeRegister(Map.of(), r8, Map.of("future_pack.yml",Boolean.TRUE), t0);
  Map<String,Reconciler.Registered> m2=Reconciler.mergeRegister(m1, r8, Map.of("future_pack.yml",Boolean.FALSE), t1);
  check("register keeps first-seen, refreshes flag", m2.get("future_pack.yml").firstSeen().equals(t0) && m2.get("future_pack.yml").enabled()==Boolean.FALSE);
  // register persistence round-trip
  Path rf=Files.createTempDirectory("ee-reconcile").resolve("discovered-packs.txt");
  Reconciler.saveRegister(rf, m2.values()); Map<String,Reconciler.Registered> back=Reconciler.loadRegister(rf);
  check("register save/load round-trip", back.size()==1 && back.get("future_pack.yml").firstSeen().equals(t0));
  // anchored flag parsing matches Releaser rules
  check("anchoredEnabled: comment lookalike is not the flag", Reconciler.anchoredEnabled("# isEnabled: true\nfoo: 1\n")==null);
  check("anchoredEnabled: first anchored line wins", Reconciler.anchoredEnabled("isEnabled: false\n# isEnabled: true\n")==Boolean.FALSE);
  // disk overload end-to-end (the 58th-pack fixture)
  Path dir=Files.createTempDirectory("ee-reconcile-disk");
  Path pkg=dir.resolve(A); Files.createDirectories(pkg.getParent()); Files.writeString(pkg,"isEnabled: true\n");
  Files.writeString(dir.resolve("EliteMobs/content_packages/future_pack.yml"),"isEnabled: false\n");
  Files.writeString(dir.resolve("EliteMobs/content_packages/a.yml.bak-test"),"isEnabled: false\n");
  Reconciler.Report r9=Reconciler.reconcileOnDisk(List.of(rel), new ReleaseState(), dir, Set.of());
  check("disk overload: clean released row + unknown future pack, .bak ignored",
   r9.unknownCount()==1 && has(r9,Reconciler.Kind.UNKNOWN_CONTENT_PACKAGE,"future_pack.yml") && r9.driftCount()==0);
  // unassigned/support rows: enabled files by design, no expectation
  ManifestRow bench=new ManifestRow("M-50","slug-bench","bench display","filler","unassigned",1,null,null,null,null,false,null,null,null,List.of(),"unreleased","parked","","band text",List.of(B));
  Reconciler.Report r10=Reconciler.reconcile(List.of(bench), new ReleaseState(),
   Map.of(B,Reconciler.Flag.ON), List.of("b.yml"), Map.of(), Set.of());
  check("unassigned bench row with enabled files is NOT drift (live M-34..M-51 shape)", r10.findings().isEmpty());
  System.out.println("RESULT: "+pass+" passed, "+fail+" failed");
  if(fail>0) System.exit(1);
 }
}
