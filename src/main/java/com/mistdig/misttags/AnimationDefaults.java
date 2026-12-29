package com.mistdig.misttags;

import com.mistdig.misttags.format.MiniMessageSanitizer;

import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

final class AnimationDefaults {
   private AnimationDefaults() {
   }

   static boolean needsCatalogUpgrade(YamlConfiguration var0, YamlConfiguration var1) {
      return var0.getInt("builtin-catalog-version", 0) < var1.getInt("builtin-catalog-version", 1);
   }

   static int mergeMissing(YamlConfiguration var0, YamlConfiguration var1) {
      ConfigurationSection var2 = var1.getConfigurationSection("animations");
      int var3 = 0;
      if (var2 != null) {
         for (String var5 : var2.getKeys(false)) {
            String var6 = "animations." + var5;
            if (!var0.contains(var6, true)) {
               var0.createSection(var6, var1.getConfigurationSection(var6).getValues(false));
               var3++;
            }
         }
      }

      return var3;
   }

   static int migrateLegacyBuiltins(YamlConfiguration var0) {
      int var1 = 0;

      for (Entry<String, String> var3 : Map.of("rainbow", "[VIP]", "pulse", "[STAFF]").entrySet()) {
         String var4 = "animations." + (String)var3.getKey();
         String var5 = (String)var3.getValue();
         List<String> var6 = var0.getStringList(var4 + ".frames");
         if (!var6.isEmpty() && var6.stream().allMatch(var1x -> var1x.contains(var5) && MiniMessageSanitizer.plainText(var1x).trim().equals(var5))) {
            var0.set(var4 + ".frames", var6.stream().map(var1x -> var1x.replace(var5, "{text}")).toList());
            if (!var0.contains(var4 + ".default-text", true)) {
               var0.set(var4 + ".default-text", var5);
            }

            var1++;
         }
      }

      return var1;
   }
}
