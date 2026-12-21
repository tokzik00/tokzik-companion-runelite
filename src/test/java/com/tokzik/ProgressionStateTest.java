package com.tokzik;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.Map;
import java.util.List;
import net.runelite.api.Actor;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.gameval.ItemID;

public class ProgressionStateTest {
 private static class Feed implements GameFeed {
  int calls;
  long accountHash = -1L;
  public long accountHash(){return accountHash;}
  public QuestState questState(Quest quest) {
   calls++;
   return quest == Quest.HORROR_FROM_THE_DEEP ? QuestState.FINISHED : QuestState.NOT_STARTED;
  }
  public Integer diaryFlag(int id){return id==net.runelite.api.gameval.VarbitID.WILDERNESS_DIARY_EASY_COMPLETE?1:0;}
  public int questPoints(){return 50;}
  public GameState state(){return GameState.LOGGED_IN;}
  public String name(){return "private";}
  public int world(){return 302;}
  public int region(){return 1;}
  public boolean wilderness(){return false;}
  public int killCounter(){return 0;}
  public boolean local(Actor a){return false;}
  public int xp(Skill s){return 0;}
  public int level(Skill s){return s==Skill.HITPOINTS?10:s==Skill.RANGED?20:1;}
  public Item[] inventory(){return new Item[0];}
  public int canonical(int id){return id;}
  public long price(int id){return 0;}
 }
 @Test public void boundedQuestScanAndNewProfile() {
  Feed feed=new Feed();
  ProgressionState state=new ProgressionState();
  int count=Quest.values().length;
  for(int tick=0;tick<(count+1)/2;tick++){
   int before=feed.calls;
   state.sample(feed);
   assertTrue(feed.calls-before<=2);
  }
  assertEquals(count,feed.calls);
  Map<?,?> report=state.snapshot(feed,null);
  assertEquals("FINISHED",((Map<?,?>)report.get("quests")).get("HORROR_FROM_THE_DEEP"));
  assertEquals(45,((Map<?,?>)report.get("diaries")).size());
  assertEquals(1,((Map<?,?>)report.get("diaries")).get("Wilderness/Easy"));
  assertEquals(50,report.get("questPoints"));
  assertEquals(20,((Map<?,?>)report.get("levels")).get("RANGED"));
  assertEquals(List.of(),report.get("observedItems"));
  assertFalse(report.containsKey("name"));assertFalse(report.containsKey("world"));
  assertTrue(((Map<?,?>)new ProgressionState().snapshot(feed,null).get("quests")).isEmpty());
  state.sample(feed);assertEquals(count,feed.calls);
 }
 @Test public void bankObservationIsRestrictedAndNotAnAcquisitionClaim(){
  Feed feed=new Feed();UnlockJournal journal=new UnlockJournal();
  ProgressionState.observeKnown(new Item[]{new Item(ItemID.HOLY_BOOK_Z_PAGE1,1),new Item(ItemID.COINS,10)},feed,journal);
  
  assertEquals(List.of(ItemID.HOLY_BOOK_Z_PAGE1),new ProgressionState().snapshot(feed,journal).get("observedItems"));
 }
 @Test public void bronzemanLinkIsHashedAccountSpecificAndOptIn(){
  Feed feed=new Feed();ProgressionState state=new ProgressionState();UnlockJournal journal=new UnlockJournal();
  assertFalse(state.snapshot(feed,journal).containsKey("bronzemanLink"));
  feed.accountHash=1234567890123456789L;
  assertFalse(state.snapshot(feed,null).containsKey("bronzemanLink"));
  assertEquals("65297134fc8cf05fb2cc595ef2737bd8367d95ba6eb17bd54ba55136739597ec",state.snapshot(feed,journal).get("bronzemanLink"));
  feed.accountHash=42L;
  assertNotEquals("65297134fc8cf05fb2cc595ef2737bd8367d95ba6eb17bd54ba55136739597ec",state.snapshot(feed,journal).get("bronzemanLink"));
  assertFalse(state.snapshot(feed,journal).containsKey("accountHash"));
 }

 @Test public void catalogAccuracyUsesBoundedPublicStatsAndRetriesMissingValues(){
  class BonusFeed extends Feed {
   long time=100; int lookups; boolean ready;
   public long time(){return time;}
   public Map<String,Integer> attackBonuses(int id){
    lookups++;
    if (!ready) return null;
    if(id==9185)return Map.of("ranged",90,"magic",-10,"unexpected",99);
    if(id==861)return Map.of("ranged",251,"magic",0);
    return null;
   }
  }
  BonusFeed feed=new BonusFeed();ProgressionState state=new ProgressionState();
  assertFalse(state.snapshot(feed,null).containsKey("attackBonuses"));
  int batch=feed.lookups;assertTrue(batch>0&&batch<120);
  feed.ready=true;feed.time=1000;
  assertFalse(state.snapshot(feed,null).containsKey("attackBonuses"));assertEquals(batch,feed.lookups);
  feed.time=30100;
  assertEquals(Map.of("9185",Map.of("ranged",90,"magic",-10)),state.snapshot(feed,null).get("attackBonuses"));
  assertEquals(batch*2,feed.lookups);
 }

 @Test public void sessionUsesAccountBoundaryAndExportsNoOpponentOrLocation(){
  class Player extends Feed {
   long now=100000;int gain;
   public long time(){return now;}
   public long timestamp(){return now;}
   public int xp(Skill skill){return skill==Skill.RANGED?10000+gain:0;}
   public boolean wilderness(){return true;}
   public Item[] inventory(){return new Item[]{new Item(ItemID.XBOWS_CROSSBOW_RUNITE,1)};}
  }
  Player f=new Player();f.accountHash=1234567890123456789L;
  Session session=new Session(f);
  Map<String,Object> first=session.sample(f,true,false);
  assertEquals(0L,first.get("totalGained"));
  assertFalse(first.toString().contains("bronzemanLink"));
  assertFalse(first.toString().contains("1234567890123456789"));
  assertFalse(first.toString().contains("world="));assertFalse(first.toString().contains("region="));
  assertFalse(first.toString().contains("private"));
  assertEquals(List.of(9185),((Map<?,?>)first.get("progression")).get("observedItems"));
  f.gain=700;Map<String,Object> next=null;
  for(int i=0;i<5;i++){f.now+=600;next=session.sample(f,false,true);}
  assertEquals(700L,next.get("totalGained"));assertEquals(3L,next.get("sessionSeconds"));
  assertTrue(((Map<?,?>)next.get("progression")).containsKey("bronzemanLink"));
  f.accountHash=52;assertNull(session.sample(f,true,true));
  Map<String,Object> fresh=new Session(f).sample(f,false,false);
  assertNotEquals(first.get("profile"),fresh.get("profile"));assertEquals(0L,fresh.get("totalGained"));
  assertEquals(List.of(),((Map<?,?>)fresh.get("progression")).get("observedItems"));
 }
 @Test public void aggregateOnlyAfterHopLootAndReconnect(){
  ActivitySession a=new ActivitySession();
  a.observe(true,1000);
  a.counter(20,1000);
  a.counter(21,1200);
  a.counter(-1,0);
  a.counter(22,2000);
  a.stopObserving(3000);
  a.observe(true,5000);
  a.loot(true,List.of(new net.runelite.client.game.ItemStack(ItemID.COINS,500)),id->1,6000);
  var result=new java.util.HashMap<String,Object>();
  a.append(result,7000);
  assertEquals(java.util.Set.of("killIncrements","encounters","pk","npcLoot","wilderness"),result.keySet());
  assertEquals(Map.of("visits",2,"seconds",4L),result.get("wilderness"));
  assertEquals(Map.of("playerDrops",1,"estimatedGp",500L,"wildernessDeaths",0),result.get("pk"));
  assertEquals(List.of(Map.of("event","killIncrement","at",1200L)),result.get("encounters"));
 }
 @Test public void unavailableAccountNeverProducesSnapshot(){
  Feed f=new Feed();
  assertNull(new Session(f).sample(f,true,true));
 }
}
