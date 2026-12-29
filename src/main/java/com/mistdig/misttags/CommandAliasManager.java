package com.mistdig.misttags;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.server.ServerCommandEvent;

public final class CommandAliasManager implements Listener {
   private static final Set<String> ALLOWED_TARGETS = Set.of("misttags", "addprefix", "addsuffix", "removeprefix", "removesuffix", "tags");
   private final JavaPlugin plugin;
   private final Map<String, String> aliases = new HashMap<>();

   public CommandAliasManager(JavaPlugin var1) {
      this.plugin = var1;
   }

   public void load() {
      this.aliases.clear();
      File var1 = new File(this.plugin.getDataFolder(), "commands.yml");
      if (!var1.exists()) {
         this.plugin.saveResource("commands.yml", false);
      }

      YamlConfiguration var2 = YamlConfiguration.loadConfiguration(var1);
      ConfigurationSection var3 = var2.getConfigurationSection("commands");
      if (var3 == null) {
         this.plugin.getLogger().warning("commands.yml is missing section 'commands'. Custom command aliases disabled.");
      } else {
         for (String var5 : var3.getKeys(false)) {
            String var6 = "commands." + var5 + ".";
            String var7 = this.clean(var2.getString(var6 + "target", var5));
            if (!ALLOWED_TARGETS.contains(var7)) {
               this.plugin.getLogger().warning("commands.yml alias group '" + var5 + "' uses invalid target '" + var7 + "'.");
            } else {
               for (String var9 : var2.getStringList(var6 + "aliases")) {
                  String var10 = this.clean(var9);
                  if (!var10.isEmpty()) {
                     this.aliases.put(var10, var7);
                  }
               }
            }
         }

         this.plugin.getLogger().info("Loaded " + this.aliases.size() + " MistTags command alias(es).");
      }
   }

   @EventHandler(priority = EventPriority.LOWEST)
   public void onPlayerCommand(PlayerCommandPreprocessEvent var1) {
      String var2 = this.rewrite(var1.getMessage());
      if (var2 != null) {
         var1.setMessage(var2);
      }
   }

   @EventHandler(priority = EventPriority.LOWEST)
   public void onServerCommand(ServerCommandEvent var1) {
      String var2 = this.rewrite("/" + var1.getCommand());
      if (var2 != null) {
         var1.setCommand(var2.substring(1));
      }
   }

   private String rewrite(String var1) {
      if (var1 != null && var1.startsWith("/")) {
         String var2 = var1.substring(1);
         String[] var3 = var2.split(" ", 2);
         String var4 = this.clean(var3[0]);
         String var5 = this.aliases.get(var4);
         return var5 != null && !var5.equals(var4) ? "/" + var5 + (var3.length > 1 ? " " + var3[1] : "") : null;
      } else {
         return null;
      }
   }

   private String clean(String var1) {
      if (var1 == null) {
         return "";
      } else {
         String var2 = var1.trim().toLowerCase(Locale.ROOT);

         while (var2.startsWith("/")) {
            var2 = var2.substring(1);
         }

         return var2;
      }
   }
}
