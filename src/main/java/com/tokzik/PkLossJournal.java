package com.tokzik;

import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Item;

/** Personal pre-death and stable post-respawn inventory differences, not proof of actual loss.
 * Reclaims, untradeables, final-tick consumption, and delayed containers remain ambiguous.
 * No item list, world, position, opponent, or protected-item prediction is exported.
 */
final class PkLossJournal {
 private static final long LIMIT=9007199254740991L;
 private Map<Integer,Long> previous,atDeath,candidate;
 private int world,stable,remaining;
 private long sampledAt,gp,missing,unpriced,observed,matched,unmatched;
 private static long add(long a,long b){return a>=LIMIT-b?LIMIT:a+b;}
 private static Map<Integer,Long> quantities(GameFeed f){
  Item[] bag=f.inventory(),worn=f.worn();
  if(bag==null||worn==null)return null;
  Map<Integer,Long> out=new HashMap<>();
  for(Item[] list:new Item[][]{bag,worn})for(Item item:list){
   if(item==null||item.getId()<=0||item.getQuantity()<=0)continue;
   int id=f.canonical(item.getId());
   if(id>0)out.merge(id,(long)item.getQuantity(),PkLossJournal::add);
  }
  return out;
 }
 private void clearPending(){
  atDeath=null;candidate=null;stable=remaining=0;
 }
 void interrupt(){
  if(atDeath!=null){unmatched=add(unmatched,1);clearPending();}
  previous=null;world=0;
 }
 void death(GameFeed f,boolean enabled){
  if(!enabled)return;
  if(atDeath!=null){unmatched=add(unmatched,1);clearPending();}
  observed=add(observed,1);
  long age=f.time()-sampledAt;
  if(previous==null||world!=f.world()||age<0||age>2000){
   unmatched=add(unmatched,1);previous=null;return;
  }
  atDeath=previous;previous=null;remaining=25;candidate=null;stable=0;
 }
 void sample(GameFeed f,boolean enabled){
  if(!enabled||f.world()<=0||f.bankOpen()){interrupt();return;}
  if(world!=f.world()){interrupt();world=f.world();}
  if(atDeath!=null){
   if(--remaining<=0){interrupt();return;}
   if(f.wilderness()){candidate=null;stable=0;return;}
   Map<Integer,Long> now=quantities(f);
   if(now==null){candidate=null;stable=0;return;}
   if(!now.equals(candidate)){candidate=now;stable=1;return;}
   if(++stable<2)return;
   for(var before:atDeath.entrySet()){
    long change=before.getValue()-now.getOrDefault(before.getKey(),0L);
    if(change<=0)continue;
    missing=add(missing,change);
    long price=f.price(before.getKey());
    if(price<=0||price>LIMIT/change){unpriced=add(unpriced,change);continue;}
    gp=add(gp,price*change);
   }
   matched=add(matched,1);clearPending();return;
  }
  previous=f.wilderness()?quantities(f):null;
  sampledAt=f.time();
 }
 Map<String,Long> snapshot(){
  return Map.of("estimatedGp",gp,"missingUnits",missing,"unpricedUnits",unpriced,
    "observedDeaths",observed,"matchedDeaths",matched,"unmatchedDeaths",unmatched,
    "pendingDeath",atDeath==null?0L:1L);
 }
}
