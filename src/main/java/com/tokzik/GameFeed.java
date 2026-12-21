package com.tokzik;

import java.util.Map;
import java.util.concurrent.TimeUnit;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.Skill;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.game.ItemManager;

interface GameFeed {
 GameState state();

 int world();

 boolean wilderness();
 int killCounter();
 boolean local(Actor actor);
 int xp(Skill skill);
 int level(Skill skill);
 Item[] inventory();
 default Item[] worn() { return null; }
 default Item[] bank() { return null; }
 default QuestState questState(Quest quest) { return null; }
 default Integer diaryFlag(int id) { return null; }
 default Map<String,Integer> attackBonuses(int id) { return null; }
 default int questPoints() { return -1; }
 default long accountHash() { return -1L; }
 default boolean bankOpen() { return false; }
 int canonical(int id);
 long price(int id);
 default long time() { return TimeUnit.NANOSECONDS.toMillis(System.nanoTime()); }
 default long timestamp() { return System.currentTimeMillis(); }

 static GameFeed from(Client client, ItemManager items) {
  return new GameFeed() {
   public GameState state() { return client.getGameState(); }
   public int world() { return client.getWorld(); }
   public boolean bankOpen() {
    var bank = client.getWidget(InterfaceID.Bankmain.FRAME);
    return bank != null && !bank.isHidden();
   }
   public int killCounter() { return client.getVarbitValue(VarbitID.KDR_TRANSMIT_KILLS); }
   public boolean wilderness() { return client.getVarbitValue(VarbitID.INSIDE_WILDERNESS) == 1; }
   public boolean local(Actor actor) { return actor != null && actor == client.getLocalPlayer(); }
   public int xp(Skill skill) { return client.getSkillExperience(skill); }
   public int level(Skill skill) { return client.getRealSkillLevel(skill); }
   public Item[] worn() {
    var equipment = client.getItemContainer(InventoryID.WORN);
    return equipment == null ? null : equipment.getItems();
   }
   public QuestState questState(Quest quest) { return quest.getState(client); }
   public Integer diaryFlag(int id) { return client.getVarbitValue(id); }
   public Map<String,Integer> attackBonuses(int id) {
    var stats = items.getItemStats(id);
    if (stats == null || stats.getEquipment() == null) { return null; }
    var equipment = stats.getEquipment();
    return Map.of("ranged", equipment.getArange(), "magic", equipment.getAmagic());
   }
   public int questPoints() { return client.getVarpValue(VarPlayerID.QP); }
   public long accountHash() { return client.getAccountHash(); }
   public Item[] bank() {
    var container = client.getItemContainer(InventoryID.BANK);
    return container == null ? null : container.getItems();
   }
   public Item[] inventory() {
    var bag = client.getItemContainer(InventoryID.INV);
    return bag == null ? null : bag.getItems();
   }
   public int canonical(int id) { return items.canonicalize(id); }
   public long price(int id) { return items.getItemPrice(id); }
  };
 }
}
