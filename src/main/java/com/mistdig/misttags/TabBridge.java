package com.mistdig.misttags;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;

public class TabBridge {
   private final MistTagsRuntime plugin;
   private Object api;
   private Method getTabPlayer;
   private Object nameTagManager;
   private Object tabListFormatManager;
   private Method nameTagPrefix;
   private Method nameTagSuffix;
   private Method tabListPrefix;
   private Method tabListSuffix;
   private Method getProperty;
   private Method getCurrentRawValue;
   private boolean available;
   private boolean canReadForeignValue;
   private final Map<String, String> foreignBaseCache = new ConcurrentHashMap<>();

   public TabBridge(MistTagsRuntime var1) {
      this.plugin = var1;
      this.available = this.bind();
   }

   public boolean isAvailable() {
      return this.available;
   }

   public void apply(Player var1, String var2, String var3) {
      if (this.available) {
         try {
            Object var4 = this.getTabPlayer.invoke(this.api, var1.getUniqueId());
            if (var4 == null) {
               return;
            }

            String var5 = this.plugin.getConfig().getString("display.tab-active-tag-behavior", "override");
            boolean var6 = var5.equalsIgnoreCase("combine");
            boolean var7 = "misttags-first".equalsIgnoreCase(this.plugin.getConfig().getString("display.tab-combine-order", "existing-first"));
            String var8 = this.plugin.getConfig().getString("display.tab-combine-separator", " ");
            if (this.nameTagManager != null) {
               String var9 = this.combine(var4, var1.getUniqueId(), "tagprefix", var2, var6, var7, var8);
               String var10 = this.combine(var4, var1.getUniqueId(), "tagsuffix", var3, var6, var7, var8);
               this.nameTagPrefix.invoke(this.nameTagManager, var4, var9);
               this.nameTagSuffix.invoke(this.nameTagManager, var4, var10);
            }

            if (this.tabListFormatManager != null) {
               String var12 = this.combine(var4, var1.getUniqueId(), "tabprefix", var2, var6, var7, var8);
               String var13 = this.combine(var4, var1.getUniqueId(), "tabsuffix", var3, var6, var7, var8);
               this.tabListPrefix.invoke(this.tabListFormatManager, var4, var12);
               this.tabListSuffix.invoke(this.tabListFormatManager, var4, var13);
            }
         } catch (RuntimeException | ReflectiveOperationException var11) {
            this.available = false;
            this.plugin.getLogger().warning("TAB integration failed and was disabled: " + var11.getMessage());
         }
      }
   }

   public void clear(Player var1) {
      this.apply(var1, "", "");
   }

   public void clearCache(UUID var1) {
      String var2 = var1.toString() + ":";
      this.foreignBaseCache.keySet().removeIf(var1x -> var1x.startsWith(var2));
   }

   private String combine(Object var1, UUID var2, String var3, String var4, boolean var5, boolean var6, String var7) {
      if (!this.canReadForeignValue) {
         return var4;
      } else {
         String var8 = this.foreignBaseCache.computeIfAbsent(var2 + ":" + var3, var3x -> this.readCurrentRawValue(var1, var3));
         if (!var5) {
            return var4.isEmpty() ? var8 : var4;
         } else if (var8.isEmpty()) {
            return var4;
         } else if (var4.isEmpty()) {
            return var8;
         } else {
            return var6 ? var4 + var7 + var8 : var8 + var7 + var4;
         }
      }
   }

   private String readCurrentRawValue(Object var1, String var2) {
      try {
         Object var3 = this.getProperty.invoke(var1, var2);
         if (var3 == null) {
            return "";
         } else {
            Object var4 = this.getCurrentRawValue.invoke(var3);
            return var4 == null ? "" : var4.toString();
         }
      } catch (RuntimeException | ReflectiveOperationException var5) {
         return "";
      }
   }

   private boolean bind() {
      try {
         Class var1 = Class.forName("me.neznamy.tab.api.TabAPI");
         this.api = var1.getMethod("getInstance").invoke(null);
         this.getTabPlayer = var1.getMethod("getPlayer", UUID.class);
         this.nameTagManager = this.invokeOptional(this.api, "getNameTagManager");
         this.tabListFormatManager = this.invokeOptional(this.api, "getTabListFormatManager");
         Class var2 = Class.forName("me.neznamy.tab.api.TabPlayer");
         if (this.nameTagManager != null) {
            this.nameTagPrefix = this.nameTagManager.getClass().getMethod("setPrefix", var2, String.class);
            this.nameTagSuffix = this.nameTagManager.getClass().getMethod("setSuffix", var2, String.class);
         }

         if (this.tabListFormatManager != null) {
            this.tabListPrefix = this.tabListFormatManager.getClass().getMethod("setPrefix", var2, String.class);
            this.tabListSuffix = this.tabListFormatManager.getClass().getMethod("setSuffix", var2, String.class);
         }

         this.bindForeignValueReader(var2);
         boolean var3 = this.nameTagManager != null || this.tabListFormatManager != null;
         if (var3) {
            this.plugin
               .getLogger()
               .info(
                  "TAB integration active: MistTags will push prefixes/suffixes into TAB"
                     + (
                        this.canReadForeignValue
                           ? " (combining with TAB's existing value)."
                           : " (plain overwrite -- couldn't hook TAB's Property API to read its existing value on this TAB version)."
                     )
               );
         }

         return var3;
      } catch (RuntimeException | ReflectiveOperationException var4) {
         this.plugin.getLogger().warning("TAB was detected, but its API could not be hooked: " + var4.getMessage());
         return false;
      }
   }

   private void bindForeignValueReader(Class<?> var1) {
      try {
         this.getProperty = var1.getMethod("getProperty", String.class);
         Class var2 = Class.forName("me.neznamy.tab.api.Property");
         this.getCurrentRawValue = var2.getMethod("getCurrentRawValue");
         this.canReadForeignValue = true;
      } catch (RuntimeException | ReflectiveOperationException var3) {
         this.canReadForeignValue = false;
         this.plugin
            .getLogger()
            .info(
               "TAB integration: couldn't hook TAB's Property API on this TAB version, so MistTags can't read TAB/LuckPerms' existing prefix/suffix before applying its own. Players with active MistTags will still be overridden, but players without active MistTags may not preserve TAB's current value through this bridge. Consider display.mode: placeholder-only if that's undesirable."
            );
      }
   }

   private Object invokeOptional(Object var1, String var2) {
      try {
         Method var3 = var1.getClass().getMethod(var2);
         return var3.invoke(var1);
      } catch (RuntimeException | ReflectiveOperationException var4) {
         return null;
      }
   }
}
