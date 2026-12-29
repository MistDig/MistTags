package com.mistdig.misttags;

import com.mistdig.misttags.tags.PlayerTagData;
import com.mistdig.misttags.tags.AnimationSpec;
import com.mistdig.misttags.format.MiniMessageSanitizer;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public final class TagPresetManager {
   private final MistTagsRuntime plugin;
   private volatile Map<String, TagPresetManager.Preset> presets = Map.of();
   private final Map<UUID, Set<String>> access = new ConcurrentHashMap<>();
   private final Map<UUID, List<String>> displayed = new ConcurrentHashMap<>();

   public TagPresetManager(MistTagsRuntime var1) {
      this.plugin = var1;
   }

   public synchronized void load() {
      File var1 = new File(this.plugin.getDataFolder(), "tags.yml");
      if (!var1.exists()) {
         this.plugin.saveResource("tags.yml", false);
      }

      YamlConfiguration var2 = new YamlConfiguration();

      try {
         var2.load(var1);
      } catch (Exception var9) {
         throw new IllegalArgumentException("Invalid tags.yml: " + var9.getMessage(), var9);
      }

      TreeMap var3 = new TreeMap();
      ConfigurationSection var4 = var2.getConfigurationSection("tags");
      if (var4 != null) {
         for (String var6 : var4.getKeys(false)) {
            String var7 = var4.getString(var6 + ".type", "");
            String var8 = var4.getString(var6 + ".text", "");
            if (!var6.matches("[a-z0-9_-]{1,48}") || !validType(var7) || var8.isBlank()) {
               throw new IllegalArgumentException("Invalid tags.yml preset: " + var6);
            }

            var3.put(
               var6,
               new TagPresetManager.Preset(var6, var7, MiniMessageSanitizer.toSafeString(var8), var4.getString(var6 + ".permission", "misttags.tag." + var6))
            );
         }
      }

      this.presets = Map.copyOf(var3);
   }

   public static boolean validType(String var0) {
      return var0.equals("prefix") || var0.equals("suffix");
   }

   public TagPresetManager.Preset get(String var1) {
      return this.presets.get(var1);
   }

   public List<TagPresetManager.Preset> list(Player var1, String var2) {
      return this.presets
         .values()
         .stream()
         .filter(var3 -> var3.type().equals(var2) && this.permitted(var1, var3))
         .sorted(Comparator.comparing(TagPresetManager.Preset::id))
         .toList();
   }

   public boolean permitted(Player var1, TagPresetManager.Preset var2) {
      return var2.permission().isBlank() || var1.hasPermission(var2.permission());
   }

   public TagPresetManager.Preset selected(Player var1, PlayerTagData var2, boolean var3) {
      if (var2 != null && var1.hasPermission("misttags.tags")) {
         String var4 = var3 ? var2.getSelectedPrefix() : var2.getSelectedSuffix();
         TagPresetManager.Preset var5 = var4 == null ? null : this.get(var4);
         return var5 != null && var5.type().equals(var3 ? "prefix" : "suffix") && this.permitted(var1, var5) ? var5 : null;
      } else {
         return null;
      }
   }

   public synchronized void create(String var1, String var2, String var3, String var4) throws IOException {
      if (var1.matches("[a-z0-9_-]{1,48}") && validType(var2) && !var3.isBlank() && !this.presets.containsKey(var1)) {
         AnimationSpec var5 = AnimationSpec.fromInput(var3);
         if (var5 != null) {
            if (!this.plugin.getAnimations().containsKey(var5.id())) {
               throw new IllegalArgumentException("Unknown animation");
            }

            var3 = var5.store();
         } else {
            var3 = MiniMessageSanitizer.toSafeString(var3);
         }

         if (var3.isBlank()) {
            throw new IllegalArgumentException("Tag text is empty");
         } else {
            File var6 = new File(this.plugin.getDataFolder(), "tags.yml");
            YamlConfiguration var7 = new YamlConfiguration();

            try {
               var7.load(var6);
            } catch (Exception var9) {
               throw new IOException("Cannot read tags.yml", var9);
            }

            var7.set("tags." + var1 + ".type", var2);
            var7.set("tags." + var1 + ".text", var3);
            var7.set("tags." + var1 + ".permission", var4);
            var7.save(var6);
            HashMap var8 = new HashMap<>(this.presets);
            var8.put(var1, new TagPresetManager.Preset(var1, var2, var3, var4));
            this.presets = Map.copyOf(var8);
         }
      } else {
         throw new IllegalArgumentException("Invalid or duplicate tag ID");
      }
   }

   public void refresh(Player var1) {
      HashSet var2 = new HashSet();
      if (var1.hasPermission("misttags.tags")) {
         for (TagPresetManager.Preset var4 : this.presets.values()) {
            if (this.permitted(var1, var4)) {
               var2.add(var4.id());
            }
         }
      }

      this.access.put(var1.getUniqueId(), Set.copyOf(var2));
      PlayerTagData var6 = this.plugin.getData(var1.getUniqueId());
      List var7 = Arrays.asList(this.effective(var6, true), this.effective(var6, false));
      List var5 = this.displayed.put(var1.getUniqueId(), var7);
      if (!var7.equals(var5) && this.plugin.getDisplayManager() != null) {
         this.plugin.getDisplayManager().refresh(var1.getUniqueId());
      }
   }

   public void start() {
      this.plugin.getScheduler().runGlobalTimer(() -> {
         for (Player var2 : Bukkit.getOnlinePlayers()) {
            this.plugin.getScheduler().runForPlayer(var2, () -> this.refresh(var2));
         }
      }, 1L, 20L);
   }

   public String effective(PlayerTagData var1, boolean var2) {
      if (var1 == null) {
         return null;
      } else {
         String var3 = var2 ? var1.getPrefix() : var1.getSuffix();
         boolean var4 = var2 ? var1.isPrefixExpired() : var1.isSuffixExpired();
         if (var3 != null && !var4) {
            return var3;
         } else {
            String var5 = var2 ? var1.getSelectedPrefix() : var1.getSelectedSuffix();
            TagPresetManager.Preset var6 = var5 == null ? null : this.presets.get(var5);
            return var6 != null && var6.type().equals(var2 ? "prefix" : "suffix") && this.access.getOrDefault(var1.getUuid(), Set.of()).contains(var5)
               ? var6.text()
               : null;
         }
      }
   }

   public record Preset(String id, String type, String text, String permission) {
   }
}
