package com.tokzik;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntToLongFunction;
import net.runelite.client.game.ItemStack;

/** Session-only aggregates. Never retain a player or NPC reference. */
final class ActivitySession {
 private static final int LIMIT = 25;
 private boolean visiting;
 private long enteredAt;
 private long visitedMillis;
 private int visits;
 private int npcDrops;
 private long npcValue;
 private int playerDrops;
 private long playerValue;
 private int wildernessDeaths;
 private int previousKills = -1;
 private int kills;
 private final Deque<Map<String, Object>> encounters = new ArrayDeque<>();

 void counter(int value, long timestamp) {
  // Rebaseline on reconnect, disabled tracking, resets and bulk stat loads.
  if (previousKills >= 0 && value > previousKills && value - previousKills == 1) {
   kills++;
   remember(encounters, Map.of("event", "killIncrement", "at", timestamp));
  }
  previousKills = value;
 }

 void death(long timestamp) {
  death();
  remember(encounters, Map.of("event", "death", "at", timestamp));
 }

 private static void remember(Deque<Map<String, Object>> list, Map<String, Object> entry) {
  if (list.size() == LIMIT) {
   list.removeFirst();
  }
  list.addLast(entry);
 }

 void observe(boolean inside, long now) {
  if (visiting == inside) return;
  visiting = inside;
  if (inside) {
   visits++;
   enteredAt = now;
  } else {
   visitedMillis += Math.max(0, now - enteredAt);
  }
 }

 void stopObserving(long now) {
  observe(false, now);
 }

 void death() {
  wildernessDeaths++;
 }

 void loot(boolean player, Collection<ItemStack> items, IntToLongFunction prices, long timestamp) {
  if (items == null) {
   return;
  }
  Map<Integer, Long> quantities = new LinkedHashMap<>();
  for (ItemStack item : items) {
   if (item == null) {
    continue;
   }
   int id = item.getId();
   if (id <= 0 || item.getQuantity() <= 0) {
    continue;
   }
   quantities.merge(id, (long) item.getQuantity(), ActivitySession::add);
  }
  if (quantities.isEmpty()) {
   return;
  }
  long value = 0;
  for (var entry : quantities.entrySet()) {
   int id = entry.getKey();
   long quantity = entry.getValue();
   long price = Math.max(0, prices.applyAsLong(id));
   long subtotal = price > Long.MAX_VALUE / quantity ? Long.MAX_VALUE : price * quantity;
   value = add(value, subtotal);
  }
  if (player) {
   playerDrops++;
   playerValue = add(playerValue, value);
  } else {
   npcDrops++;
   npcValue = add(npcValue, value);
  }
 }

 private static long add(long a, long b) {
  return Long.MAX_VALUE - a < b ? Long.MAX_VALUE : a + b;
 }

 void append(Map<String, Object> data, long now) {
  data.put("killIncrements", kills);
  data.put("encounters", List.copyOf(encounters));
  data.put("npcLoot", Map.of("drops", npcDrops, "estimatedGp", npcValue));
  data.put("pk", Map.of("playerDrops", playerDrops, "estimatedGp", playerValue,
    "wildernessDeaths", wildernessDeaths));
  long duration = visitedMillis + (visiting ? Math.max(0, now - enteredAt) : 0);
  data.put("wilderness", Map.of("visits", visits, "seconds", duration / 1000));
 }
}
