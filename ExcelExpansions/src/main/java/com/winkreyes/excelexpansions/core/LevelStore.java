package com.winkreyes.excelexpansions.core;
import java.io.*; import java.nio.charset.StandardCharsets; import java.nio.file.*; import java.time.*; import java.util.*;
/** ExcelExpansions' own persistent per-player level store (Mike, Nov 14 2026): EliteMobs stores no canonical
 *  combat level (em_player_data.db has Score / HighestLevelKilled / Kills, no level column - proven, #16).
 *  Band-signal fields carry NAMED EM sources only; last-active feeds the 14-day ACTIVE window.
 *  0.1.2 adds, per account: the account NAME (Bukkit OfflinePlayer.getName - the person-mapping and
 *  by-name exclusion key), and WINDOW PLAY MINUTES for Mike's Nov 30 2026 active definition (>6h in
 *  14 days). Window minutes are accumulated from Bukkit's own Statistic.PLAY_ONE_MINUTE total:
 *  each refresh samples the cumulative total; the delta since the previous sample is added to the
 *  window counter. The window counter resets when its start ages past 14 days (a resetting window,
 *  not a sliding one - documented in config.yml; it can only UNDER-count a person near the reset
 *  boundary, never over-count). A failed/absent statistic read retains last-known values.
 *  v1 store lines (5 fields) still load; their window minutes start at 0 and accrue from the
 *  first 0.1.2 sample. */
public final class LevelStore {
 public record Entry(UUID uuid, Integer highestLevelKilled, Long score, Instant lastActive, String name,
   long windowPlayMinutes, Long totalPlayMinutes, Instant sampleAt, Instant windowStart, String sourceNote){
  public Entry(UUID uuid, Integer highestLevelKilled, Long score, Instant lastActive, String sourceNote){
   this(uuid, highestLevelKilled, score, lastActive, null, 0L, null, null, null, sourceNote); } }
 private final Map<UUID,Entry> map=new LinkedHashMap<>();
 public synchronized void put(Entry e){map.put(e.uuid(),e);} public synchronized Optional<Entry> get(UUID u){return Optional.ofNullable(map.get(u));}
 public synchronized Collection<Entry> all(){return List.copyOf(map.values());} public synchronized int size(){return map.size();}
 private static Entry with(Entry o, Integer h, Long s, Instant la, String name, long wm, Long tm, Instant sa, Instant ws, String note){
  return new Entry(o.uuid(), h, s, la, name, wm, tm, sa, ws, note); }
 /** Stamp activity (Bukkit last-seen / join / quit - host-supplied, named at the call site).
  *  Creates a signal-less entry when none exists; NEVER moves lastActive backwards and
  *  NEVER touches stored signals - a refresh that cannot read EM retains last-known values. */
 public synchronized void touch(UUID u, Instant when, String note){
  if(when==null) return; Entry old=map.get(u);
  if(old==null){ map.put(u,new Entry(u,null,null,when,note)); return; }
  Instant la = (old.lastActive()==null || when.isAfter(old.lastActive())) ? when : old.lastActive();
  map.put(u,with(old, old.highestLevelKilled(), old.score(), la, old.name(), old.windowPlayMinutes(), old.totalPlayMinutes(), old.sampleAt(), old.windowStart(), old.sourceNote())); }
 /** Record the account's current name (Bukkit OfflinePlayer.getName). Names feed the
  *  config persons mapping and the by-name exclusions (Mike / Rylie). */
 public synchronized void putName(UUID u, String name){
  if(name==null||name.isBlank()) return; Entry old=map.get(u);
  if(old==null){ map.put(u,new Entry(u,null,null,null,name,0L,null,null,null,"Bukkit OfflinePlayer.getName")); return; }
  map.put(u,with(old, old.highestLevelKilled(), old.score(), old.lastActive(), name, old.windowPlayMinutes(), old.totalPlayMinutes(), old.sampleAt(), old.windowStart(), old.sourceNote())); }
 /** Apply one successful EM read (EmDbReader signals). Signals only - lastActive is
  *  activity-sourced and is not moved by a data read. A null signal in the read
  *  retains the previously stored value rather than erasing it. */
 public synchronized void putSignals(UUID u, Integer highestLevelKilled, Long score, String note){
  Entry old=map.get(u);
  Integer h = highestLevelKilled!=null ? highestLevelKilled : (old==null?null:old.highestLevelKilled());
  Long s = score!=null ? score : (old==null?null:old.score());
  if(old==null){ map.put(u,new Entry(u,h,s,null,note)); return; }
  map.put(u,with(old, h, s, old.lastActive(), old.name(), old.windowPlayMinutes(), old.totalPlayMinutes(), old.sampleAt(), old.windowStart(), note)); }
 /** Apply one Bukkit PLAY_ONE_MINUTE cumulative-total sample (host converts ticks to minutes).
  *  First sample only sets the baseline (no minutes credited - history before 0.1.2 is not
  *  invented). Later samples credit the positive delta to the window counter; a window whose
  *  start is more than 14 days old resets to just this delta. A total that goes backwards
  *  (stat reset / data wipe) re-baselines without crediting. */
 public synchronized void applyPlaySample(UUID u, long totalMinutes, Instant now){
  Entry old=map.get(u);
  if(old==null){ map.put(u,new Entry(u,null,null,null,null,0L,totalMinutes,now,now,"Bukkit Statistic.PLAY_ONE_MINUTE baseline")); return; }
  if(old.totalPlayMinutes()==null || old.sampleAt()==null){ map.put(u,with(old, old.highestLevelKilled(), old.score(), old.lastActive(), old.name(), old.windowPlayMinutes(), totalMinutes, now, old.windowStart()!=null? old.windowStart() : now, old.sourceNote())); return; }
  long delta = totalMinutes - old.totalPlayMinutes();
  if(delta<0){ map.put(u,with(old, old.highestLevelKilled(), old.score(), old.lastActive(), old.name(), old.windowPlayMinutes(), totalMinutes, now, old.windowStart(), old.sourceNote())); return; }
  Instant ws = old.windowStart(); long wm = old.windowPlayMinutes();
  if(ws==null || ws.isBefore(now.minus(Duration.ofDays(14)))){ ws=now; wm=delta; } else wm+=delta;
  map.put(u,with(old, old.highestLevelKilled(), old.score(), old.lastActive(), old.name(), wm, totalMinutes, now, ws, old.sourceNote())); }
 public synchronized void save(Path f) throws IOException { List<String> ls=new ArrayList<>(); ls.add("# ExcelExpansions level store v2 (0.1.2) - fields: uuid, highestLevelKilled (EM source), score (EM source), lastActiveEpochMs, name, windowPlayMinutes, totalPlayMinutes, sampleEpochMs, windowStartEpochMs, sourceNote");
  for(Entry e: map.values()) ls.add(e.uuid()+"|"+(e.highestLevelKilled()==null?"":e.highestLevelKilled())+"|"+(e.score()==null?"":e.score())+"|"+(e.lastActive()==null?"":e.lastActive().toEpochMilli())+"|"+(e.name()==null?"":e.name())+"|"+e.windowPlayMinutes()+"|"+(e.totalPlayMinutes()==null?"":e.totalPlayMinutes())+"|"+(e.sampleAt()==null?"":e.sampleAt().toEpochMilli())+"|"+(e.windowStart()==null?"":e.windowStart().toEpochMilli())+"|"+(e.sourceNote()==null?"":e.sourceNote()));
  Files.write(f,ls,StandardCharsets.UTF_8); }
 public static LevelStore load(Path f) throws IOException { LevelStore s=new LevelStore(); if(!Files.exists(f)) return s;
  for(String l: Files.readAllLines(f,StandardCharsets.UTF_8)){ if(l.isBlank()||l.startsWith("#")) continue; String[] p=l.split("\\|",-1); if(p.length<5) continue;
   try{
   if(p.length>=10){ s.put(new Entry(UUID.fromString(p[0]), p[1].isBlank()?null:Integer.valueOf(p[1]), p[2].isBlank()?null:Long.valueOf(p[2]), p[3].isBlank()?null:Instant.ofEpochMilli(Long.parseLong(p[3])), p[4].isBlank()?null:p[4], p[5].isBlank()?0L:Long.parseLong(p[5]), p[6].isBlank()?null:Long.valueOf(p[6]), p[7].isBlank()?null:Instant.ofEpochMilli(Long.parseLong(p[7])), p[8].isBlank()?null:Instant.ofEpochMilli(Long.parseLong(p[8])), p[9])); }
   else s.put(new Entry(UUID.fromString(p[0]), p[1].isBlank()?null:Integer.valueOf(p[1]), p[2].isBlank()?null:Long.valueOf(p[2]), p[3].isBlank()?null:Instant.ofEpochMilli(Long.parseLong(p[3])), p[4])); }catch(Exception e){ /* skip malformed line */ } } return s; }
}
