package com.tokzik;

import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Item;
import net.runelite.api.gameval.ItemID;

/**
 * Observed decreases, not proven consumption: trades, drops and other stack changes
 * cannot be distinguished reliably. No opponent data, no automatic net deduction.
 */
final class PkSupplyJournal {
 private static final long LIMIT = 9007199254740991L;
 private static final class Unit {
  final int group, doses, priceId, divisor;
  Unit(int group,int doses,int priceId,int divisor) {
   this.group=group; this.doses=doses; this.priceId=priceId; this.divisor=divisor;
  }
 }
 private static final Map<Integer,Unit> UNITS = units();
 private static Map<Integer,Unit> units() {
  Map<Integer,Unit> out=new HashMap<>();
  for (int id : new int[]{ItemID.SHARK,ItemID.MANTARAY,ItemID.ANGLERFISH,ItemID.TBWT_COOKED_KARAMBWAN,
    ItemID.MONKFISH, ItemID.BLIGHTED_MANTARAY,ItemID.BLIGHTED_ANGLERFISH,ItemID.BLIGHTED_KARAMBWAN,
    ItemID.BLIGHTED_SACK_ICEBARRAGE,ItemID.BLIGHTED_SACK_ENTANGLE,ItemID.BLIGHTED_SACK_TELEBLOCK,
    ItemID.BLIGHTED_SACK_BIND,ItemID.BLIGHTED_SACK_SNARE,ItemID.BLIGHTED_SACK_WAVE,ItemID.BLIGHTED_SACK_SURGE,
    ItemID.AIRRUNE,ItemID.WATERRUNE,ItemID.EARTHRUNE,ItemID.FIRERUNE,ItemID.MINDRUNE,ItemID.DEATHRUNE,
    ItemID.NATURERUNE,ItemID.CHAOSRUNE,ItemID.LAWRUNE,ItemID.BLOODRUNE,ItemID.SOULRUNE,
    ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE_TIPPED_DRAGONSTONE_ENCHANTED,
    ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_RUBY_ENCHANTED,
    ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_DIAMOND_ENCHANTED,
    ItemID.DRAGON_BOLTS_ENCHANTED_DRAGONSTONE,ItemID.DRAGON_BOLTS_ENCHANTED_DIAMOND,
    ItemID.DRAGON_BOLTS_ENCHANTED_RUBY,ItemID.DRAGON_BOLTS_ENCHANTED_ONYX,
    ItemID.ADAMANT_ARROW,ItemID.RUNE_ARROW,ItemID.AMETHYST_ARROW,ItemID.DRAGON_ARROW}) {
   out.put(id,new Unit(id,1,id,1));
  }
  restore(out,new int[]{ItemID.BLIGHTED_1DOSE2RESTORE,ItemID.BLIGHTED_2DOSE2RESTORE,
    ItemID.BLIGHTED_3DOSE2RESTORE,ItemID.BLIGHTED_4DOSE2RESTORE});
  restore(out,new int[]{ItemID._1DOSE2RESTORE,ItemID._2DOSE2RESTORE,ItemID._3DOSE2RESTORE,ItemID._4DOSE2RESTORE});
  restore(out,new int[]{ItemID._1DOSEPRAYERRESTORE,ItemID._2DOSEPRAYERRESTORE,ItemID._3DOSEPRAYERRESTORE,ItemID._4DOSEPRAYERRESTORE});
  restore(out,new int[]{ItemID._1DOSERANGERSPOTION,ItemID._2DOSERANGERSPOTION,ItemID._3DOSERANGERSPOTION,ItemID._4DOSERANGERSPOTION});
  restore(out,new int[]{ItemID._1DOSEPOTIONOFSARADOMIN,ItemID._2DOSEPOTIONOFSARADOMIN,ItemID._3DOSEPOTIONOFSARADOMIN,ItemID._4DOSEPOTIONOFSARADOMIN});
  restore(out,new int[]{ItemID._1DOSE2COMBAT,ItemID._2DOSE2COMBAT,ItemID._3DOSE2COMBAT,ItemID._4DOSE2COMBAT});
  return Map.copyOf(out);
 }
 private static void restore(Map<Integer,Unit> out,int[] ids) {
  for(int i=0;i<ids.length;i++) { out.put(ids[i],new Unit(ids[3],i+1,ids[3],4)); }
 }
 private static long add(long a,long b) { return a >= LIMIT-b ? LIMIT : a+b; }
 private Map<Integer,Long> previous;
 private int world;
 private boolean afterDeath;
 private long gp,units,unpriced;
 private int quarterRemainder;
 private static void count(Map<Integer,Long> result,Item[] items,GameFeed feed) {
  for(Item item:items) {
   if(item==null||item.getId()<=0||item.getQuantity()<=0)continue;
   Unit u=UNITS.get(feed.canonical(item.getId()));
   if(u!=null)result.merge(u.group,(long)item.getQuantity()*u.doses,PkSupplyJournal::add);
  }
 }
 void interrupt(){previous=null;}
 void death(){interrupt();afterDeath=true;}
 void sample(GameFeed feed,boolean enabled){
  if(!enabled||!feed.wilderness()||feed.world()<=0){
   interrupt();afterDeath=false;world=0;return;
  }
  int currentWorld=feed.world();
  if(currentWorld!=world){interrupt();afterDeath=false;world=currentWorld;}
  if(afterDeath||feed.bankOpen()){interrupt();return;}
  Item[] bag=feed.inventory(),worn=feed.worn();
  if(bag==null||worn==null){interrupt();return;}
  Map<Integer,Long> present=new HashMap<>();
  count(present,bag,feed);count(present,worn,feed);
  if(previous!=null) {
   for(var entry:previous.entrySet()){
    long decrease=entry.getValue()-present.getOrDefault(entry.getKey(),0L);
    if(decrease<=0)continue;
    Unit u=UNITS.get(entry.getKey());
    long price=feed.price(u.priceId);
    units=add(units,decrease);
    if(price<=0||price>LIMIT/Math.max(1,decrease)){unpriced=add(unpriced,decrease);continue;}
    long value=decrease*price;
    gp=add(gp,value/u.divisor);
    if(u.divisor==4){
     quarterRemainder+=(int)(value%4);
     if(quarterRemainder>=4){gp=add(gp,quarterRemainder/4);quarterRemainder%=4;}
    }
   }
  }
  previous=present;
 }
 Map<String,Long> snapshot(){return Map.of("estimatedGp",gp,"observedUnits",units,"unpricedUnits",unpriced);}
}
