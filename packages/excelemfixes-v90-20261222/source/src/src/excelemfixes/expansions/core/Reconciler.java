package excelemfixes.expansions.core;
import java.io.*; import java.nio.charset.StandardCharsets; import java.nio.file.*; import java.time.Instant; import java.util.*;
/** GAP-3 reconciliation (Board Supervisor run 1540, Mike-approved
 *  Dec 4 2026): automated reconciliation among the three expansions
 *  data sources that previously drifted silently -
 *  (1) the bundled data-of-record (expansions-releases.yml rows),
 *  (2) the live release-state overlay (ReleaseState), and
 *  (3) the live anchored isEnabled flags in each row's content files,
 *  plus (4) discovery of EliteMobs content packages on disk that no
 *  bundled row references - the future-58th-pack case. An unknown
 *  package is REGISTERED (persisted register, see saveRegister) and
 *  logged, never auto-released and never assigned an invented band,
 *  phase, or floor: registration makes it visible; a bundled data
 *  update (human/Mike-gated) makes it evaluable. Pure core: the disk
 *  overload reads files, the map overload is the test surface. */
public final class Reconciler {
 public enum Flag { ON, OFF, MISSING, NO_FLAG }
 public enum Kind { RELEASED_BUT_DISABLED, UNRELEASED_BUT_ENABLED, MIXED_FLAGS,
   MISSING_CONTENT_FILE, NO_FLAG_FILE, ORPHAN_OVERLAY_ENTRY,
   UNKNOWN_CONTENT_PACKAGE, KNOWN_UNREGISTERED }
 public record Finding(Kind kind, String subject, String detail){}
 public record Report(List<Finding> findings, int rowsChecked, int filesChecked,
   int unknownCount, int knownUnregisteredCount, int driftCount){
  public String summaryLine(){ return "rows "+rowsChecked+", files "+filesChecked
   +", drift "+driftCount+", unknown packs "+unknownCount
   +", known-unregistered "+knownUnregisteredCount+", findings "+findings.size(); }
 }
 /** Anchored-flag read, same rule as Releaser: the first line whose
  *  core starts with "isEnabled:" at column 0; comment lookalikes
  *  deeper in the file are never the flag. Null = no anchored flag. */
 public static Boolean anchoredEnabled(String text){
  if(text==null) return null;
  for(String raw : text.split("\n",-1)){ String core=raw.endsWith("\r")? raw.substring(0,raw.length()-1) : raw;
   if(core.startsWith("isEnabled:")){ String v=core.substring("isEnabled:".length()).trim();
    if(v.equals("true")) return Boolean.TRUE; if(v.equals("false")) return Boolean.FALSE; return null; } }
  return null; }
 private static String base(String rel){ int i=rel.lastIndexOf('/'); return i<0? rel : rel.substring(i+1); }
 /** Pure reconciliation.
  *  flagByRel: every referenced content file -> its live flag state.
  *  discovered: EliteMobs/content_packages *.yml basenames on disk.
  *  discoveredEnabled: anchored flag per discovered basename (may be null).
  *  knownUnregistered: basenames acknowledged as sub-pieces/extras of
  *  known packs (config reconcile.known-unregistered) - registered as
  *  KNOWN_UNREGISTERED (info), never as unknown-pack alarms. */
 public static Report reconcile(List<ManifestRow> rows, ReleaseState state,
   Map<String,Flag> flagByRel, Collection<String> discovered,
   Map<String,Boolean> discoveredEnabled, Set<String> knownUnregistered){
  List<Finding> out=new ArrayList<>(); int filesChecked=0; int drift=0;
  Set<String> rowIds=new LinkedHashSet<>(); Set<String> referencedBase=new LinkedHashSet<>();
  for(ManifestRow r : rows){ rowIds.add(r.id()); for(String f : r.contentFiles()) referencedBase.add(base(f)); }
  for(ManifestRow r : rows){
   String eff=state.stateOf(r); boolean expectOn=ReleaseState.RELEASED.equals(eff);
   int on=0, off=0;
   for(String rel : r.contentFiles()){ filesChecked++;
    Flag fl=flagByRel.getOrDefault(rel, Flag.MISSING);
    if(fl==Flag.MISSING){ out.add(new Finding(Kind.MISSING_CONTENT_FILE, r.id(), rel+" not found under plugins/")); drift++; }
    else if(fl==Flag.NO_FLAG){ out.add(new Finding(Kind.NO_FLAG_FILE, r.id(), rel+" has no anchored isEnabled line")); drift++; }
    else if(fl==Flag.ON) on++; else off++; }
   // Expectation applies only to release-gated rows: support rows and
   // phase-unassigned rows (always-on / bench content, classes E/F in
   // the Dec 4 compat census) carry enabled files by design while
   // their storyline state stays unreleased - the watcher itself
   // returns SUPPORT_NEVER / UNASSIGNED_NEVER for them.
   if(!r.support() && !r.unassigned() && !r.contentFiles().isEmpty() && on+off==r.contentFiles().size()){
    if(on>0 && off>0){ out.add(new Finding(Kind.MIXED_FLAGS, r.id(), "content files disagree: "+on+" enabled, "+off+" disabled (effective state "+eff+")")); drift++; }
    else if(expectOn && off>0){ out.add(new Finding(Kind.RELEASED_BUT_DISABLED, r.id(), "effective state released but all "+off+" content file(s) isEnabled: false")); drift++; }
    else if(!expectOn && on>0){ out.add(new Finding(Kind.UNRELEASED_BUT_ENABLED, r.id(), "effective state "+eff+" but all "+on+" content file(s) isEnabled: true")); drift++; } }
  }
  for(ReleaseState.Entry e : state.all()) if(!rowIds.contains(e.rowId())){
   out.add(new Finding(Kind.ORPHAN_OVERLAY_ENTRY, e.rowId(), "release-state overlay entry has no bundled row (state "+e.state()+")")); drift++; }
  int unknown=0, known=0;
  Set<String> seen=new TreeSet<>(); if(discovered!=null) seen.addAll(discovered);
  for(String name : seen){ if(referencedBase.contains(name)) continue;
   Boolean en=discoveredEnabled==null? null : discoveredEnabled.get(name);
   if(knownUnregistered!=null && knownUnregistered.contains(name)){ known++;
    out.add(new Finding(Kind.KNOWN_UNREGISTERED, name, "on disk, not a bundled content_file; acknowledged known-unregistered (sub-piece/extra)")); }
   else { unknown++;
    out.add(new Finding(Kind.UNKNOWN_CONTENT_PACKAGE, name, "on disk under EliteMobs/content_packages, referenced by NO bundled row - invisible to the watcher until a data update assigns id/band/phase; isEnabled="+(en==null?"unknown":en)+"; registered, never auto-released")); } }
  return new Report(List.copyOf(out), rows.size(), filesChecked, unknown, known, drift);
 }
 /** Disk overload: reads referenced files + scans the EM content
  *  packages directory (regular *.yml files only - .bak siblings and
  *  other extensions are not packages). */
 public static Report reconcileOnDisk(List<ManifestRow> rows, ReleaseState state,
   Path pluginsDir, Set<String> knownUnregistered) throws IOException {
  Map<String,Flag> flags=new LinkedHashMap<>();
  for(ManifestRow r : rows) for(String rel : r.contentFiles()){
   Path f=pluginsDir.resolve(rel);
   if(!Files.isRegularFile(f)) flags.put(rel, Flag.MISSING);
   else { Boolean b=anchoredEnabled(Files.readString(f, StandardCharsets.UTF_8));
    flags.put(rel, b==null? Flag.NO_FLAG : (b? Flag.ON : Flag.OFF)); } }
  List<String> discovered=new ArrayList<>(); Map<String,Boolean> discEn=new LinkedHashMap<>();
  Path dir=pluginsDir.resolve("EliteMobs/content_packages");
  if(Files.isDirectory(dir)){ try(DirectoryStream<Path> ds=Files.newDirectoryStream(dir)){
   for(Path p : ds){ String n=p.getFileName().toString();
    if(Files.isRegularFile(p) && n.endsWith(".yml")){ discovered.add(n);
     try{ discEn.put(n, anchoredEnabled(Files.readString(p, StandardCharsets.UTF_8))); }catch(Exception ignored){} } } } }
  return reconcile(rows, state, flags, discovered, discEn, knownUnregistered);
 }
 // --- persistent register of unknown packages (first-seen) ---
 public record Registered(String fileName, Instant firstSeen, Boolean enabled){}
 public static Map<String,Registered> loadRegister(Path f) throws IOException {
  Map<String,Registered> m=new LinkedHashMap<>(); if(!Files.exists(f)) return m;
  for(String l : Files.readAllLines(f, StandardCharsets.UTF_8)){ if(l.isBlank()||l.startsWith("#")) continue;
   String[] p=l.split("\\|",-1); if(p.length<3) continue;
   m.put(p[0], new Registered(p[0], Instant.ofEpochMilli(Long.parseLong(p[1].trim())),
     p[2].isBlank()? null : Boolean.valueOf(p[2].trim()))); } return m; }
 public static void saveRegister(Path f, Collection<Registered> regs) throws IOException {
  List<String> ls=new ArrayList<>(); ls.add("# ExcelExpansions discovered content packages - fileName, firstSeenMs, isEnabled (blank=unknown). Registration only: never auto-released, no band/phase/floor invented.");
  for(Registered r : regs) ls.add(r.fileName()+"|"+r.firstSeen().toEpochMilli()+"|"+(r.enabled()==null?"":r.enabled()));
  Path tmp=f.resolveSibling(f.getFileName()+".tmp"); Files.write(tmp,ls,StandardCharsets.UTF_8);
  try{ Files.move(tmp,f,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
  catch(AtomicMoveNotSupportedException x){ Files.move(tmp,f,StandardCopyOption.REPLACE_EXISTING); } }
 /** Merge a report's unknown packages into the register: new names
  *  get firstSeen=now; existing names keep their first-seen and
  *  refresh only the enabled flag. Returns the merged register. */
 public static Map<String,Registered> mergeRegister(Map<String,Registered> existing,
   Report report, Map<String,Boolean> discoveredEnabled, Instant now){
  Map<String,Registered> m=new LinkedHashMap<>(existing);
  for(Finding fd : report.findings()) if(fd.kind()==Kind.UNKNOWN_CONTENT_PACKAGE){
   Registered old=m.get(fd.subject()); Boolean en=discoveredEnabled==null? null : discoveredEnabled.get(fd.subject());
   m.put(fd.subject(), new Registered(fd.subject(), old!=null? old.firstSeen() : now, en!=null? en : (old!=null? old.enabled() : null))); }
  return m; }
}
