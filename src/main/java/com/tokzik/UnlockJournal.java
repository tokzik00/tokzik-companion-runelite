package com.tokzik;

import java.util.HashSet;
import java.util.Set;

/** Only known equipment and book IDs observed in this character session. */
final class UnlockJournal {
 private final Set<Integer> items=new HashSet<>();
 void collect(int id){items.add(id);}
 boolean observed(int id){return items.contains(id);}
 String status(){return "Ready";}
}
