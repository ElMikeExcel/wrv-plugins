package excelemfixes.expansions;
import excelemfixes.expansions.core.*;
import java.nio.file.*; import java.util.*;
/** MIGRATION TEST for the ExcelEMFixes expansions module fold: the
 *  standalone's live release-state and level-store bytes (args[0] =
 *  folder holding the legacy files, the Dec 3 2026 live pull) load
 *  through the module's own core classes with identical semantics:
 *  same released set, same store size, save/load round-trip stable.
 *  This is the unit-level half of the migration proof; the mirror
 *  boot is the runtime half. */
public class MigrationTest {
 static int pass=0, fail=0;
 static void ck(String n, boolean b){ if(b)pass++; else fail++; System.out.println((b?"PASS ":"FAIL ")+n); }
 public static void main(String[] a) throws Exception {
  Path legacy=Path.of(a[0]);
  ReleaseState st=ReleaseState.load(legacy.resolve("release-state.txt"));
  ck("legacy release-state loads: 8 entries", st.size()==8);
  List<ManifestRow> rows; try(var in=MigrationTest.class.getResourceAsStream("/releases.yml")){ rows=ManifestLoader.load(in); }
  Map<String,ManifestRow> byId=new HashMap<>(); for(ManifestRow r: rows) byId.put(r.id(),r);
  Set<String> want=Set.of("M-02","M-06","M-08","M-11","M-12","M-25","M-26","M-30");
  boolean allRel=true; for(String id: want) allRel &= ReleaseState.RELEASED.equals(st.stateOf(byId.get(id)));
  ck("all 8 legacy released rows read back RELEASED through the module core", allRel);
  ck("unreleased rows stay unreleased (M-03, M-24, M-27, M-29 not released)", !ReleaseState.RELEASED.equals(st.stateOf(byId.get("M-03"))) && !ReleaseState.RELEASED.equals(st.stateOf(byId.get("M-24"))) && !ReleaseState.RELEASED.equals(st.stateOf(byId.get("M-27"))) && !ReleaseState.RELEASED.equals(st.stateOf(byId.get("M-29"))));
  // module-side save/load round trip: entries survive intact
  Path dir=Files.createTempDirectory("ee-fold-mig");
  Path out=dir.resolve("release-state.txt"); st.save(out);
  ReleaseState st2=ReleaseState.load(out);
  ck("module save/load round-trip preserves all 8 entries", st2.size()==8);
  boolean same=true; for(String id: want) same &= st.get(id).equals(st2.get(id));
  ck("round-tripped entries are field-identical to the legacy entries", same);
  LevelStore store=LevelStore.load(legacy.resolve("level-store.txt"));
  ck("legacy level-store loads through the module core (12 players)", store.size()==12);
  Path out2=dir.resolve("level-store.txt"); store.save(out2);
  ck("level-store round-trip preserves all 12 players", LevelStore.load(out2).size()==12);
  System.out.println("RESULT pass="+pass+" fail="+fail); if(fail>0) System.exit(1);
 }
}
