package com.mistdig.misttags;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

public final class IntegrationAutoConfigurator {
   private static final String DISPLAY_PREFIX = "%misttags_display_prefix%";
   private static final String DISPLAY_SUFFIX = "%misttags_display_suffix%";
   private static final Set<String> TAB_FIELDS = Set.of("tabprefix", "tagprefix", "tabsuffix", "tagsuffix");
   private final MistTagsRuntime plugin;

   public IntegrationAutoConfigurator(MistTagsRuntime var1) {
      this.plugin = var1;
   }

   public boolean configureDetectedIntegrations() {
      if (!this.plugin.getConfig().getBoolean("integrations.auto-configure", false)) {
         return false;
      } else if (!this.isPluginPresent("PlaceholderAPI")) {
         this.plugin.getLogger().warning("Integration auto-config skipped: PlaceholderAPI is required for TAB/LPC placeholders.");
         return false;
      } else {
         boolean var1 = false;
         if (this.plugin.getConfig().getBoolean("integrations.tab.enabled", true) && this.isPluginPresent("TAB")) {
            var1 |= this.configureTab();
         }

         if (this.plugin.getConfig().getBoolean("integrations.lpc.enabled", true) && this.isPluginPresent("LPC")) {
            var1 |= this.configureLpc();
         }

         if (var1 && this.plugin.getConfig().getBoolean("integrations.auto-reload", true)) {
            this.plugin.getScheduler().runGlobalDelayed(this::reloadDetectedIntegrations, 60L);
         }

         return var1;
      }
   }

   private boolean configureTab() {
      File var1 = new File("plugins/TAB/groups.yml");
      if (!var1.isFile()) {
         this.plugin.getLogger().warning("TAB detected, but plugins/TAB/groups.yml was not found. TAB auto-config skipped.");
         return false;
      } else {
         YamlConfiguration var2 = YamlConfiguration.loadConfiguration(var1);
         boolean var3 = false;
         ConfigurationSection var4 = var2.getConfigurationSection("_DEFAULT_");
         if (var4 == null) {
            var4 = var2.createSection("_DEFAULT_");
         }

         var3 |= this.setIfDifferent(var4, "tabprefix", "%misttags_display_prefix%");
         var3 |= this.setIfDifferent(var4, "tagprefix", "%misttags_display_prefix%");
         var3 |= this.setIfDifferent(var4, "tabsuffix", "%misttags_display_suffix%");
         var3 |= this.setIfDifferent(var4, "tagsuffix", "%misttags_display_suffix%");

         for (String var6 : var2.getKeys(false)) {
            if (!"_DEFAULT_".equalsIgnoreCase(var6)) {
               ConfigurationSection var7 = var2.getConfigurationSection(var6);
               if (var7 != null) {
                  var3 |= this.configureTabSection(var7);
               }
            }
         }

         if (!var3) {
            return false;
         } else {
            try {
               this.backupOnce(var1);
               var2.save(var1);
               this.plugin.getLogger().info("TAB groups.yml auto-configured with MistTags smart placeholders.");
               return true;
            } catch (IOException var8) {
               this.plugin.getLogger().warning("Could not auto-configure TAB groups.yml: " + var8.getMessage());
               return false;
            }
         }
      }
   }

   private boolean configureTabSection(ConfigurationSection var1) {
      boolean var2 = false;
      boolean var3 = TAB_FIELDS.stream().anyMatch(var1::contains);
      if (var3) {
         var2 |= this.setIfDifferent(var1, "tabprefix", "%misttags_display_prefix%");
         var2 |= this.setIfDifferent(var1, "tagprefix", "%misttags_display_prefix%");
         var2 |= this.setIfDifferent(var1, "tabsuffix", "%misttags_display_suffix%");
         var2 |= this.setIfDifferent(var1, "tagsuffix", "%misttags_display_suffix%");
      }

      for (String var5 : var1.getKeys(false)) {
         ConfigurationSection var6 = var1.getConfigurationSection(var5);
         if (var6 != null) {
            var2 |= this.configureTabSection(var6);
         }
      }

      return var2;
   }

   private boolean configureLpc() {
      File var1 = new File("plugins/LPC/config.yml");
      if (!var1.isFile()) {
         this.plugin.getLogger().warning("LPC detected, but plugins/LPC/config.yml was not found. LPC auto-config skipped.");
         return false;
      } else {
         YamlConfiguration var2 = YamlConfiguration.loadConfiguration(var1);
         String var3 = "%misttags_display_prefix%{name}%misttags_display_suffix%<dark_gray> »<reset> {message}";
         boolean var4 = this.setIfDifferent(var2, "chat-format", var3);
         var4 |= this.configureLpcFormatSection(var2.getConfigurationSection("group-formats"));
         var4 |= this.configureLpcFormatSection(var2.getConfigurationSection("track-formats"));
         if (!var4) {
            return false;
         } else {
            try {
               this.backupOnce(var1);
               var2.save(var1);
               this.plugin.getLogger().info("LPC config.yml auto-configured with MistTags smart placeholders.");
               return true;
            } catch (IOException var6) {
               this.plugin.getLogger().warning("Could not auto-configure LPC config.yml: " + var6.getMessage());
               return false;
            }
         }
      }
   }

   private void reloadDetectedIntegrations() {
      if (this.isPluginPresent("TAB")) {
         Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "tab reload");
      }

      if (this.isPluginPresent("LPC")) {
         Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lpc reload");
      }
   }

   private boolean configureLpcFormatSection(ConfigurationSection var1) {
      if (var1 == null) {
         return false;
      } else {
         boolean var2 = false;

         for (String var4 : var1.getKeys(false)) {
            String var5 = var1.getString(var4);
            if (var5 != null) {
               String var6 = var5.replace("{prefixes}", "%misttags_display_prefix%")
                  .replace("{prefix}", "%misttags_display_prefix%")
                  .replace("{suffixes}", "%misttags_display_suffix%")
                  .replace("{suffix}", "%misttags_display_suffix%");
               var2 |= this.setIfDifferent(var1, var4, var6);
            }
         }

         return var2;
      }
   }

   private boolean setIfDifferent(ConfigurationSection var1, String var2, String var3) {
      if (var3.equals(var1.getString(var2))) {
         return false;
      } else {
         var1.set(var2, var3);
         return true;
      }
   }

   private boolean isPluginPresent(String var1) {
      return Bukkit.getPluginManager().getPlugin(var1) != null;
   }

   private void backupOnce(File var1) throws IOException {
      File var2 = new File(var1.getParentFile(), var1.getName() + ".misttags-backup");
      if (!var2.exists()) {
         Files.copy(var1.toPath(), var2.toPath(), StandardCopyOption.COPY_ATTRIBUTES);
      }
   }
}
