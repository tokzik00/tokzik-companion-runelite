package com.tokzik;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.runelite.api.Skill;

final class Session {
 final ActivitySession activity=new ActivitySession();
 final PkSupplyJournal supplies=new PkSupplyJournal();
 final PkLossJournal losses=new PkLossJournal();
 private final ProgressionState progress=new ProgressionState();
 private final UnlockJournal observed=new UnlockJournal();
 private final Map<Skill,Integer> baseline=new EnumMap<>(Skill.class);
 private final long account,started;
 private final String scope;
 private long last=-1,elapsed;
 private int untilExport;
 Session(GameFeed source){
  account=source.accountHash();started=source.timestamp();
  scope="char-"+CharacterProfile.digest("tokzik-profile-v1:",account);
 }
 boolean matches(GameFeed f){return account==f.accountHash();}
 void interrupt(long now){
  activity.stopObserving(now);activity.counter(-1,0);supplies.interrupt();losses.interrupt();last=-1;untilExport=0;
 }
 Map<String,Object> sample(GameFeed f,boolean dirty,boolean link){
  if(!matches(f)||account==-1L)return null;
  long now=f.time(),at=f.timestamp();
  if(last>=0&&now>=last&&now-last<5000)elapsed+=now-last;
  last=now;
  activity.counter(f.killCounter(),at);
  activity.observe(f.wilderness(),now);
  supplies.sample(f,true);losses.sample(f,true);
  progress.sample(f);
  if(dirty){
   ProgressionState.observeKnown(f.inventory(),f,observed);
   ProgressionState.observeKnown(f.worn(),f,observed);
   if(f.bankOpen())ProgressionState.observeKnown(f.bank(),f,observed);
  }
  if(untilExport-->0)return null;
  untilExport=4;
  Map<String,Object> out=new LinkedHashMap<>();
  long gained=0,total=0;
  int levels=0;
  for(Skill skill:Skill.values()){
   int xp=f.xp(skill),level=f.level(skill);
   if(xp<0||level<1||level>99||xp>200000000)continue;
   baseline.putIfAbsent(skill,xp);
   int delta=Math.max(0,xp-baseline.get(skill));
   gained+=delta;total+=xp;levels+=level;
   out.put(skill.name(),Map.of("level",level,"xp",xp,"gained",delta));
  }
  if(levels==0)return null;
  out.put("profile",scope);out.put("updatedAt",at);out.put("sessionStarted",started);
  out.put("sessionSeconds",elapsed/1000);out.put("sessionMillis",elapsed);
  out.put("totalGained",gained);out.put("totalXpHr",gained*3600000L/Math.max(60000,elapsed));
  out.put("accountXp",total);out.put("totalLevel",levels);
  var snapshot=new LinkedHashMap<>(progress.snapshot(f,observed));
  if(!link)snapshot.remove("bronzemanLink");
  out.put("progression",snapshot);
  out.put("stream",Map.of("updatedAt",at,"xp",gained));
  activity.append(out,now);
  out.put("pkSupplies",supplies.snapshot());out.put("pkLosses",losses.snapshot());
  return Map.copyOf(out);
 }
}
