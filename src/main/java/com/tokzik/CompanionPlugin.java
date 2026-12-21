package com.tokzik;

import com.google.gson.Gson;
import com.google.inject.Inject;
import com.google.inject.Provides;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ClientShutdown;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.PlayerLootReceived;
import net.runelite.client.events.ServerNpcLoot;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@PluginDescriptor(name="Tokzik Companion", internalName="tokzik-companion",
 description="Export your own skill, quest, item and loot progress locally for Tokzik Companion")
public class CompanionPlugin extends Plugin {
 private static final Logger LOG=LoggerFactory.getLogger(CompanionPlugin.class);
 @Inject private Client client;
 @Inject private ItemManager items;
 @Inject private CompanionConfig config;
 @Inject private Gson gson;
 private GameFeed feed;
 private Session session;
 private ThreadPoolExecutor worker;
 private volatile Object generation;
 private volatile boolean reset;
 private boolean dirty;

 @Provides CompanionConfig config(ConfigManager manager){return manager.getConfig(CompanionConfig.class);}
 @Override protected void startUp(){
  feed=GameFeed.from(client,items);
  worker=new ThreadPoolExecutor(1,1,0L,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<>(1),new ThreadPoolExecutor.DiscardOldestPolicy());
  clear();
 }
 private void clear(){
  generation=new Object();
  session=null;
  dirty=true;
  if(worker!=null)worker.getQueue().clear();
 }
 @Override protected void shutDown(){clear();worker.shutdownNow();}
 @Subscribe public void onConfigChanged(ConfigChanged event){
  if("tokzikcompanionexport".equals(event.getGroup())){generation=new Object();reset=true;}
 }
 @Subscribe public void onClientShutdown(ClientShutdown event){clear();}
 @Subscribe public void onGameStateChanged(GameStateChanged event){
  GameState state=event.getGameState();
  if(state==GameState.LOGIN_SCREEN||state==GameState.LOGIN_SCREEN_AUTHENTICATOR){clear();}
  else if(session!=null&&state!=GameState.LOGGED_IN&&state!=GameState.LOADING){session.interrupt(feed.time());dirty=true;}
 }
 private boolean active(){return !reset&&config.local()&&session!=null&&feed.state()==GameState.LOGGED_IN&&session.matches(feed);}
 @Subscribe public void onServerNpcLoot(ServerNpcLoot event){
  if(active())session.activity.loot(false,event.getItems(),feed::price,feed.timestamp());
 }
 @Subscribe public void onPlayerLootReceived(PlayerLootReceived event){
  if(active())session.activity.loot(true,event.getItems(),feed::price,feed.timestamp());
 }
 @Subscribe public void onActorDeath(ActorDeath event){
  if(active()&&feed.local(event.getActor())&&feed.wilderness()){
   session.activity.death(feed.timestamp());session.supplies.death();session.losses.death(feed,true);
  }
 }
 @Subscribe public void onItemContainerChanged(ItemContainerChanged event){
  int id=event.getContainerId();
  if(id==InventoryID.INV||id==InventoryID.WORN||id==InventoryID.BANK)dirty=true;
 }
 @Subscribe public void onGameTick(GameTick event){
  if(reset){clear();reset=false;}
  if(!config.local()||feed.state()!=GameState.LOGGED_IN||feed.accountHash()==-1L||feed.world()<=0)return;
  if(session==null||!session.matches(feed)){clear();session=new Session(feed);}
  Map<String,Object> data=session.sample(feed,dirty,config.bronzeLink());
  dirty=false;
  if(data==null)return;
  Object token=generation;
  worker.execute(()->{
   try{
    if(token==generation)TrackerExport.write(getPluginDirectory().join("tokzik-tracker.json"),gson.toJson(data),()->token==generation);
   }catch(IOException|RuntimeException unavailable){LOG.debug("Local Companion snapshot unavailable");}
  });
 }
}
