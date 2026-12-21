package com.tokzik;

import java.util.LinkedHashMap;
import java.util.Map;
import net.runelite.api.Item;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarbitID;

/** Local, read-only progression. Bound quest script calls and never infer acquisition provenance. */
final class ProgressionState {
 private static final Quest[] QUESTS = Quest.values();
 private static final Skill[] SKILLS = Skill.values();
 private static final int[] ITEMS = {
  ItemID.XBOWS_CROSSBOW_RUNITE, ItemID.XBOWS_CROSSBOW_DRAGON, ItemID.MAGIC_SHORTBOW,
  ItemID.MAGIC_SHORTBOW_I, ItemID.ZAMORAK_STAFF, ItemID.ZAMORAK_CAPE, ItemID.MA2_ZAMORAK_CAPE,
  ItemID.ANMA_30_REWARD, ItemID.ANMA_50_REWARD, ItemID.HUNDRED_GAUNTLETS_LEVEL_6,
  ItemID.JEWL_BRACELET_OF_COMBAT, ItemID.JEWL_BRACELET_OF_COMBAT_1,
  ItemID.JEWL_BRACELET_OF_COMBAT_2, ItemID.JEWL_BRACELET_OF_COMBAT_3, ItemID.JEWL_BRACELET_OF_COMBAT_4,
  ItemID.JEWL_BRACELET_OF_COMBAT_5, ItemID.JEWL_BRACELET_OF_COMBAT_6,
  ItemID.BLIGHTED_SACK_ICEBARRAGE, ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE_TIPPED_DRAGONSTONE_ENCHANTED,
  ItemID.UNFINISHED_SARADOMINBOOK, ItemID.UNFINISHED_ZAMORAKBOOK, ItemID.UNFINISHED_GUTHIXBOOK,
  ItemID.UNFINISHED_BANDOSBOOK, ItemID.UNFINISHED_ARMADYLBOOK, ItemID.UNFINISHED_ZAROSBOOK,
  ItemID.SARADOMINBOOK_COMPLETE, ItemID.ZAMORAKBOOK_COMPLETE, ItemID.GUTHIXBOOK_COMPLETE,
  ItemID.BANDOSBOOK_COMPLETE, ItemID.ARMADYLBOOK_COMPLETE, ItemID.ZAROSBOOK_COMPLETE,
  ItemID.HOLY_BOOK_S_PAGE1, ItemID.HOLY_BOOK_S_PAGE2, ItemID.HOLY_BOOK_S_PAGE3, ItemID.HOLY_BOOK_S_PAGE4,
  ItemID.HOLY_BOOK_Z_PAGE1, ItemID.HOLY_BOOK_Z_PAGE2, ItemID.HOLY_BOOK_Z_PAGE3, ItemID.HOLY_BOOK_Z_PAGE4,
  ItemID.HOLY_BOOK_G_PAGE1, ItemID.HOLY_BOOK_G_PAGE2, ItemID.HOLY_BOOK_G_PAGE3, ItemID.HOLY_BOOK_G_PAGE4,
  ItemID.BANDOS_PAGE1, ItemID.BANDOS_PAGE2, ItemID.BANDOS_PAGE3, ItemID.BANDOS_PAGE4,
  ItemID.ARMADYL_PAGE1, ItemID.ARMADYL_PAGE2, ItemID.ARMADYL_PAGE3, ItemID.ARMADYL_PAGE4,
  ItemID.ZAROS_PAGE1, ItemID.ZAROS_PAGE2, ItemID.ZAROS_PAGE3, ItemID.ZAROS_PAGE4,
  ItemID.COIF, ItemID.LEATHER_ARMOUR, ItemID.DRAGONHIDE_CHAPS, ItemID.BLUE_DRAGONHIDE_CHAPS,
  ItemID.RED_DRAGONHIDE_CHAPS, ItemID.BLACK_DRAGONHIDE_CHAPS, ItemID.DRAGON_VAMBRACES,
  ItemID.BLUEWIZHAT, ItemID.WIZARDS_ROBE, ItemID.ELDERCHAOS_HOOD, ItemID.ELDERCHAOS_TOP, ItemID.ELDERCHAOS_BOTTOM,
  ItemID.SECRET_GHOST_HAT, ItemID.SECRET_GHOST_TOP, ItemID.SECRET_GHOST_BOTTOM, ItemID.SECRET_GHOST_BOOTS, ItemID.SECRET_GHOST_GLOVES,
  ItemID.AMULET_OF_POWER, ItemID.AMULET_OF_GLORY, ItemID.AMULET_OF_GLORY_1, ItemID.AMULET_OF_GLORY_2,
  ItemID.AMULET_OF_GLORY_3, ItemID.AMULET_OF_GLORY_4, ItemID.AMULET_OF_GLORY_5, ItemID.AMULET_OF_GLORY_6,
  ItemID.ENCHANTED_ONYX_AMULET, ItemID.RING_OF_RECOIL, ItemID.LEATHER_BOOTS
 };
 private Map<String, Map<String,Integer>> bonuses = Map.of();
 private long lastBonusScan = Long.MIN_VALUE;
 private void refreshBonuses(GameFeed source){
  long now = source.time();
  if(lastBonusScan != Long.MIN_VALUE && now >= lastBonusScan && now-lastBonusScan < 30000L){return;}
  Map<String, Map<String,Integer>> refreshed = new LinkedHashMap<>();
  for(int id : ITEMS){
   Map<String,Integer> stats;
   try { stats = source.attackBonuses(id); } catch (RuntimeException unavailable) { continue; }
   if(stats == null){continue;}
   Integer ranged = stats.get("ranged"), magic = stats.get("magic");
   if(ranged != null && magic != null && ranged >= -250 && ranged <= 250 && magic >= -250 && magic <= 250){
    refreshed.put(Integer.toString(id), Map.of("ranged",ranged,"magic",magic));
   }
  }
  bonuses = Map.copyOf(refreshed); lastBonusScan = now;
 }
 // Named completion flags from pinned RuneLite 1.13.10. Karamja lower tiers
 // use legacy state; leave them unknown rather than infer reward claims.
 private static final Map<String,Integer> DIARY_FLAGS=Map.ofEntries(
  Map.entry("Ardougne/Easy", VarbitID.ARDOUGNE_DIARY_EASY_COMPLETE),
  Map.entry("Ardougne/Medium", VarbitID.ARDOUGNE_DIARY_MEDIUM_COMPLETE),
  Map.entry("Ardougne/Hard", VarbitID.ARDOUGNE_DIARY_HARD_COMPLETE),
  Map.entry("Ardougne/Elite", VarbitID.ARDOUGNE_DIARY_ELITE_COMPLETE),
  Map.entry("Desert/Easy", VarbitID.DESERT_DIARY_EASY_COMPLETE),
  Map.entry("Desert/Medium", VarbitID.DESERT_DIARY_MEDIUM_COMPLETE),
  Map.entry("Desert/Hard", VarbitID.DESERT_DIARY_HARD_COMPLETE),
  Map.entry("Desert/Elite", VarbitID.DESERT_DIARY_ELITE_COMPLETE),
  Map.entry("Falador/Easy", VarbitID.FALADOR_DIARY_EASY_COMPLETE),
  Map.entry("Falador/Medium", VarbitID.FALADOR_DIARY_MEDIUM_COMPLETE),
  Map.entry("Falador/Hard", VarbitID.FALADOR_DIARY_HARD_COMPLETE),
  Map.entry("Falador/Elite", VarbitID.FALADOR_DIARY_ELITE_COMPLETE),
  Map.entry("Fremennik/Easy", VarbitID.FREMENNIK_DIARY_EASY_COMPLETE),
  Map.entry("Fremennik/Medium", VarbitID.FREMENNIK_DIARY_MEDIUM_COMPLETE),
  Map.entry("Fremennik/Hard", VarbitID.FREMENNIK_DIARY_HARD_COMPLETE),
  Map.entry("Fremennik/Elite", VarbitID.FREMENNIK_DIARY_ELITE_COMPLETE),
  Map.entry("Kandarin/Easy", VarbitID.KANDARIN_DIARY_EASY_COMPLETE),
  Map.entry("Kandarin/Medium", VarbitID.KANDARIN_DIARY_MEDIUM_COMPLETE),
  Map.entry("Kandarin/Hard", VarbitID.KANDARIN_DIARY_HARD_COMPLETE),
  Map.entry("Kandarin/Elite", VarbitID.KANDARIN_DIARY_ELITE_COMPLETE),
  Map.entry("Karamja/Elite", VarbitID.KARAMJA_DIARY_ELITE_COMPLETE),
  Map.entry("Kourend & Kebos/Easy", VarbitID.KOUREND_DIARY_EASY_COMPLETE),
  Map.entry("Kourend & Kebos/Medium", VarbitID.KOUREND_DIARY_MEDIUM_COMPLETE),
  Map.entry("Kourend & Kebos/Hard", VarbitID.KOUREND_DIARY_HARD_COMPLETE),
  Map.entry("Kourend & Kebos/Elite", VarbitID.KOUREND_DIARY_ELITE_COMPLETE),
  Map.entry("Lumbridge & Draynor/Easy", VarbitID.LUMBRIDGE_DIARY_EASY_COMPLETE),
  Map.entry("Lumbridge & Draynor/Medium", VarbitID.LUMBRIDGE_DIARY_MEDIUM_COMPLETE),
  Map.entry("Lumbridge & Draynor/Hard", VarbitID.LUMBRIDGE_DIARY_HARD_COMPLETE),
  Map.entry("Lumbridge & Draynor/Elite", VarbitID.LUMBRIDGE_DIARY_ELITE_COMPLETE),
  Map.entry("Morytania/Easy", VarbitID.MORYTANIA_DIARY_EASY_COMPLETE),
  Map.entry("Morytania/Medium", VarbitID.MORYTANIA_DIARY_MEDIUM_COMPLETE),
  Map.entry("Morytania/Hard", VarbitID.MORYTANIA_DIARY_HARD_COMPLETE),
  Map.entry("Morytania/Elite", VarbitID.MORYTANIA_DIARY_ELITE_COMPLETE),
  Map.entry("Varrock/Easy", VarbitID.VARROCK_DIARY_EASY_COMPLETE),
  Map.entry("Varrock/Medium", VarbitID.VARROCK_DIARY_MEDIUM_COMPLETE),
  Map.entry("Varrock/Hard", VarbitID.VARROCK_DIARY_HARD_COMPLETE),
  Map.entry("Varrock/Elite", VarbitID.VARROCK_DIARY_ELITE_COMPLETE),
  Map.entry("Western Provinces/Easy", VarbitID.WESTERN_DIARY_EASY_COMPLETE),
  Map.entry("Western Provinces/Medium", VarbitID.WESTERN_DIARY_MEDIUM_COMPLETE),
  Map.entry("Western Provinces/Hard", VarbitID.WESTERN_DIARY_HARD_COMPLETE),
  Map.entry("Western Provinces/Elite", VarbitID.WESTERN_DIARY_ELITE_COMPLETE),
  Map.entry("Wilderness/Easy", VarbitID.WILDERNESS_DIARY_EASY_COMPLETE),
  Map.entry("Wilderness/Medium", VarbitID.WILDERNESS_DIARY_MEDIUM_COMPLETE),
  Map.entry("Wilderness/Hard", VarbitID.WILDERNESS_DIARY_HARD_COMPLETE),
  Map.entry("Wilderness/Elite", VarbitID.WILDERNESS_DIARY_ELITE_COMPLETE)
 );
 private final Map<String, Integer> diaries = new LinkedHashMap<>();
 private final Map<String, String> quests = new LinkedHashMap<>();
 private int cursor, pause;

 void sample(GameFeed source) {
  if (pause > 0) { pause--; return; }
  // Two local quest-status queries per game tick, then a quiet period after a complete sweep.
  for (int i = 0; i < 2 && cursor < QUESTS.length; i++) {
   Quest quest = QUESTS[cursor++];
   QuestState result = source.questState(quest);
   if (result != null) { quests.put(quest.name(), result.name()); }
  }
  if (cursor >= QUESTS.length) {
   for(var entry:DIARY_FLAGS.entrySet()){
    Integer value=source.diaryFlag(entry.getValue());
    if(value!=null&&(value==0||value==1))diaries.put(entry.getKey(),value);
   }
   cursor = 0; pause = 50;
  }
 }

 static void observeKnown(Item[] items, GameFeed source, UnlockJournal journal) {
  if (items == null) { return; }
  for (Item item : items) {
   if (item == null || item.getId() <= 0 || item.getQuantity() <= 0) { continue; }
   int id = source.canonical(item.getId());
   for (int known : ITEMS) {
    if (id == known) { journal.collect(id); break; }
   }
  }
 }

 Map<String, Object> snapshot(GameFeed source, UnlockJournal journal) {
  refreshBonuses(source);
  Map<String, Integer> levels = new LinkedHashMap<>();
  Map<String, Integer> experience = new LinkedHashMap<>();
  for (Skill skill : SKILLS) {
   int level = source.level(skill);
   int xp = source.xp(skill);
   if (level >= 1 && level <= 99 && xp >= 0 && xp <= 200000000) {
    levels.put(skill.name(), level); experience.put(skill.name(), xp);
   }
  }
  var observed = new java.util.ArrayList<Integer>();
  if (journal != null) {
   for (int id : ITEMS) { if (journal.observed(id)) { observed.add(id); } }
  }
  Map<String,Object> result = new LinkedHashMap<>(Map.of("levels", levels, "experience", experience, "quests", Map.copyOf(quests), "questCount", QUESTS.length,
    "diaries",Map.copyOf(diaries),"questPoints",source.questPoints(),
    "observedItems", observed, "journalReady", journal != null && "Ready".equals(journal.status())));
  if (!bonuses.isEmpty()) { result.put("attackBonuses", bonuses); }
  if (journal != null) {
   String link = CharacterProfile.bronzemanLink(source.accountHash());
   if (link != null) { result.put("bronzemanLink", link); }
  }
  return Map.copyOf(result);
 }
}
