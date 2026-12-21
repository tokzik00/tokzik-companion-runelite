package com.tokzik;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("tokzikcompanionexport")
public interface CompanionConfig extends Config {
 @ConfigItem(keyName="local", name="Enable local export",
  description="Write your character's progress, observed items and personal loot statistics to a private local file for Tokzik Companion.")
 default boolean local(){ return false; }
 @ConfigItem(keyName="bronzeLink", name="Match local Bronzeman records",
  description="Include a pseudonymous account link for optional desktop matching with a local Bronzeman Unleashed file.")
 default boolean bronzeLink(){ return false; }
}
