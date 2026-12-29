package com.mistdig.misttags;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class MessageManager {
   private final JavaPlugin plugin;
   private FileConfiguration config;

   public MessageManager(JavaPlugin var1) {
      this.plugin = var1;
      this.reload();
   }

   public void reload() {
      File var1 = new File(this.plugin.getDataFolder(), "msg.yml");
      if (!var1.exists()) {
         this.plugin.saveResource("msg.yml", false);
      }

      this.config = YamlConfiguration.loadConfiguration(var1);

      try (InputStream var2 = this.plugin.getResource("msg.yml")) {
         if (var2 != null) {
            YamlConfiguration var3 = YamlConfiguration.loadConfiguration(new InputStreamReader(var2, StandardCharsets.UTF_8));
            this.config.setDefaults(var3);
            int var4 = mergeMissing(this.config, var3);
            if (var4 > 0) {
               try {
                  this.config.save(var1);
                  this.plugin.getLogger().info("Added " + var4 + " missing message settings to msg.yml; existing values were kept.");
               } catch (IOException var7) {
                  this.plugin.getLogger().warning("New message defaults are active, but could not update msg.yml: " + var7.getMessage());
               }
            }
         }
      } catch (Exception var9) {
         this.plugin.getLogger().warning("Could not load default msg.yml fallback: " + var9.getMessage());
      }
   }

   public void send(CommandSender var1, String var2) {
      this.send(var1, var2, Collections.emptyMap());
   }

   public void send(CommandSender var1, String var2, Map<String, String> var3) {
      List<String> var4 = this.config.getStringList("messages." + var2);
      if (var4.isEmpty()) {
         var1.sendMessage(this.format(readMessage(this.config, var2), var3));
      } else {
         for (String var6 : var4) {
            var1.sendMessage(this.format(var6, var3));
         }
      }
   }

   public String raw(String var1, Map<String, String> var2) {
      return this.format(readMessage(this.config, var1), var2);
   }

   static String readMessage(FileConfiguration var0, String var1) {
      String var2 = var0.getString("messages." + var1);
      return var2 == null ? var1 : var2;
   }

   static int mergeMissing(FileConfiguration var0, FileConfiguration var1) {
      int var2 = 0;

      for (String var4 : var1.getKeys(true)) {
         if (!var1.isConfigurationSection(var4) && !var0.contains(var4, true)) {
            var0.set(var4, var1.get(var4));
            var2++;
         }
      }

      return var2;
   }

   public String prefix() {
      return this.color(this.config.getString("prefix", "&8[&bMistTags&8]&r"));
   }

   private String format(String var1, Map<String, String> var2) {
      String var3 = var1.replace("{prefix}", this.prefix());

      for (Entry var5 : var2.entrySet()) {
         var3 = var3.replace("{" + (String)var5.getKey() + "}", (CharSequence)(var5.getValue() == null ? "" : (CharSequence)var5.getValue()));
      }

      return this.color(var3);
   }

   private String color(String var1) {
      return ChatColor.translateAlternateColorCodes('&', var1);
   }
}
