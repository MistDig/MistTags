package com.mistdig.misttags;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class GroupTagManager {
   private final MistTagsRuntime plugin;
   private final Map<String, String> prefixes = new LinkedHashMap<>();
   private final Map<String, String> suffixes = new LinkedHashMap<>();

   public GroupTagManager(MistTagsRuntime var1) {
      this.plugin = var1;
   }

   public void load() {
      this.prefixes.clear();
      this.suffixes.clear();
      File var1 = new File(this.plugin.getDataFolder(), "groups.yml");
      if (!var1.exists()) {
         this.plugin.saveResource("groups.yml", false);
      }

      YamlConfiguration var2 = YamlConfiguration.loadConfiguration(var1);
      ConfigurationSection var3 = var2.getConfigurationSection("groups");
      if (var3 != null) {
         for (String var5 : var3.getKeys(false)) {
            String var6 = var5.toLowerCase(Locale.ROOT);
            String var7 = var3.getString(var5 + ".prefix", "");
            String var8 = var3.getString(var5 + ".suffix", "");
            if (var7 != null && !var7.isBlank()) {
               this.prefixes.put(var6, var7);
            }

            if (var8 != null && !var8.isBlank()) {
               this.suffixes.put(var6, var8);
            }
         }

         this.plugin
            .getLogger()
            .info("Loaded " + this.prefixes.size() + " group prefix(es) and " + this.suffixes.size() + " group suffix(es) from groups.yml.");
      }
   }

   public String getPrefix(Player var1) {
      String var2 = this.lookup(var1, this.prefixes);
      return var2 == null ? null : this.render(var1, var2);
   }

   public String getSuffix(Player var1) {
      String var2 = this.lookup(var1, this.suffixes);
      return var2 == null ? null : this.render(var1, var2);
   }

   private String lookup(Player var1, Map<String, String> var2) {
      if (var2.isEmpty()) {
         return null;
      } else {
         String var3 = this.primaryGroup(var1);
         return var3 == null ? null : (String)var2.get(var3);
      }
   }

   private String render(Player var1, String var2) {
      int var3 = var2.toLowerCase(Locale.ROOT).indexOf("anim:");
      String var4 = var3 > 0 ? var2.substring(0, var3) : "";
      String var5 = var3 >= 0 ? var2.substring(var3) : var2;
      String var6 = var4 + this.plugin.renderStoredRaw(var5);
      return this.resolvePlaceholders(var1, var6);
   }

   private String resolvePlaceholders(Player var1, String var2) {
      if (var2 != null && !var2.isEmpty()) {
         if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) {
            return var2;
         } else {
            String var3 = PlaceholderAPI.setPlaceholders(var1, var2);
            return var3 == null ? var2 : var3;
         }
      } else {
         return var2;
      }
   }

   private String primaryGroup(Player var1) {
      if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) {
         return null;
      } else {
         String var2 = PlaceholderAPI.setPlaceholders(var1, "%luckperms_primary_group_name%");
         return var2 != null && !var2.isBlank() && !var2.equalsIgnoreCase("%luckperms_primary_group_name%") ? var2.toLowerCase(Locale.ROOT) : null;
      }
   }
}
