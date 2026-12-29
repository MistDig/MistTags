package com.mistdig.misttags;

import com.mistdig.misttags.tags.PlayerTagData;
import com.mistdig.misttags.tags.AnimationSpec;
import com.mistdig.misttags.format.MiniMessageSanitizer;
import com.mistdig.misttags.format.TagColorUtil;
import com.mistdig.misttags.format.TagSpacingUtil;

import java.time.Duration;
import java.time.Instant;
import me.clip.placeholderapi.PlaceholderAPI;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

public class TagExpansion extends PlaceholderExpansion {
   private final MistTagsRuntime plugin;

   public TagExpansion(MistTagsRuntime var1) {
      this.plugin = var1;
   }

   public String getAuthor() {
      return "MistDig";
   }

   public String getIdentifier() {
      return "misttags";
   }

   public String getVersion() {
      return plugin.version();
   }

   public boolean persist() {
      return true;
   }

   public String onRequest(OfflinePlayer var1, String var2) {
      String var3 = var2.toLowerCase();
      String var4 = this.serverPlaceholder(var3);
      if (var4 != null) {
         return var4;
      } else if (var1 == null) {
         return "";
      } else {
         PlayerTagData var5 = this.plugin.getData(var1.getUniqueId());
         if (var5 == null) {
            return switch (var3) {
               case "has_prefix", "has_suffix", "has_any", "prefix_permanent", "suffix_permanent" -> "false";
               case "prefix_expires_at", "suffix_expires_at", "prefix_remaining_seconds", "suffix_remaining_seconds", "last_seen", "custom_prefix_cooldown_seconds", "custom_suffix_cooldown_seconds" -> "0";
               default -> "";
            };
         } else {
            return switch (var3) {
               case "prefix" -> TagSpacingUtil.prefix(this.render(this.plugin.effectiveTag(var5, true)));
               case "suffix" -> TagSpacingUtil.suffix(this.render(this.plugin.effectiveTag(var5, false)));
               case "selected_prefix_id" -> this.nullToEmpty(var5.getSelectedPrefix());
               case "selected_suffix_id" -> this.nullToEmpty(var5.getSelectedSuffix());
               case "display_prefix" -> TagSpacingUtil.prefix(this.displayValue(var1, var5.getPrefix(), true));
               case "display_suffix" -> TagSpacingUtil.suffix(this.displayValue(var1, var5.getSuffix(), false));
               case "prefix_or_none" -> this.valueOrNone(this.render(this.plugin.effectiveTag(var5, true)));
               case "suffix_or_none" -> this.valueOrNone(this.render(this.plugin.effectiveTag(var5, false)));
               case "display_prefix_or_none" -> this.valueOrNone(this.displayValue(var1, var5.getPrefix(), true));
               case "display_suffix_or_none" -> this.valueOrNone(this.displayValue(var1, var5.getSuffix(), false));
               case "prefix_raw" -> this.nullToEmpty(this.plugin.effectiveTag(var5, true));
               case "suffix_raw" -> this.nullToEmpty(this.plugin.effectiveTag(var5, false));
               case "prefix_plain" -> this.plain(this.render(this.plugin.effectiveTag(var5, true)));
               case "suffix_plain" -> this.plain(this.render(this.plugin.effectiveTag(var5, false)));
               case "has_prefix" -> String.valueOf(this.plugin.effectiveTag(var5, true) != null);
               case "has_suffix" -> String.valueOf(this.plugin.effectiveTag(var5, false) != null);
               case "has_any" -> String.valueOf(this.plugin.effectiveTag(var5, true) != null || this.plugin.effectiveTag(var5, false) != null);
               case "prefix_expires_at" -> String.valueOf(var5.getPrefixExpire());
               case "suffix_expires_at" -> String.valueOf(var5.getSuffixExpire());
               case "prefix_remaining_seconds" -> String.valueOf(this.remainingSeconds(var5.getPrefixExpire()));
               case "suffix_remaining_seconds" -> String.valueOf(this.remainingSeconds(var5.getSuffixExpire()));
               case "prefix_remaining" -> this.remainingText(var5.getPrefixExpire());
               case "suffix_remaining" -> this.remainingText(var5.getSuffixExpire());
               case "prefix_permanent" -> String.valueOf(
                  this.plugin.effectiveTag(var5, true) != null && (var5.getPrefix() == null || var5.isPrefixExpired() || var5.getPrefixExpire() == 0L)
               );
               case "suffix_permanent" -> String.valueOf(
                  this.plugin.effectiveTag(var5, false) != null && (var5.getSuffix() == null || var5.isSuffixExpired() || var5.getSuffixExpire() == 0L)
               );
               case "name_color" -> TagColorUtil.colorTagForMiniMessage(this.render(this.plugin.effectiveTag(var5, true)));
               case "last_seen" -> String.valueOf(var5.getLastSeen());
               case "last_seen_iso" -> var5.getLastSeen() > 0L ? Instant.ofEpochMilli(var5.getLastSeen()).toString() : "";
               case "custom_prefix_cooldown_seconds" -> String.valueOf(this.customCooldownSeconds(var5.getLastCustomPrefixChange()));
               case "custom_suffix_cooldown_seconds" -> String.valueOf(this.customCooldownSeconds(var5.getLastCustomSuffixChange()));
               default -> null;
            };
         }
      }
   }

   private String serverPlaceholder(String var1) {
      return switch (var1) {
         case "active_prefixes" -> String.valueOf(this.plugin.getAllPlayerData().stream().filter(var0 -> var0.getPrefix() != null).count());
         case "active_suffixes" -> String.valueOf(this.plugin.getAllPlayerData().stream().filter(var0 -> var0.getSuffix() != null).count());
         case "active_players" -> String.valueOf(this.plugin.getAllPlayerData().stream().filter(var0 -> !var0.isEmpty()).count());
         case "animated_players" -> String.valueOf(this.plugin.getAllPlayerData().stream().filter(this::hasAnimation).count());
         case "animations_loaded" -> String.valueOf(this.plugin.getAnimations().size());
         case "animations_running" -> String.valueOf(this.plugin.getAnimations().values().stream().filter(var0 -> var0.getFrameCount() > 1).count());
         case "cached_players" -> String.valueOf(this.plugin.getAllPlayerData().size());
         case "display_mode" -> this.plugin.getDisplayModeName();
         case "database_enabled" -> String.valueOf(this.plugin.isDatabaseEnabled());
         default -> null;
      };
   }

   private String render(String var1) {
      return this.plugin.renderStoredRaw(var1);
   }

   private String nullToEmpty(String var1) {
      return var1 == null ? "" : var1;
   }

   private String valueOrNone(String var1) {
      return var1 != null && !MiniMessageSanitizer.plainText(var1).isBlank() ? var1 : "<red>None</red>";
   }

   private String displayValue(OfflinePlayer var1, String var2, boolean var3) {
      String var4 = this.plugin.effectiveTag(this.plugin.getData(var1.getUniqueId()), var3);
      if (var4 != null) {
         return this.render(var4);
      } else {
         if (var1 instanceof Player var5) {
            String var6 = var3 ? this.plugin.getGroupTagManager().getPrefix(var5) : this.plugin.getGroupTagManager().getSuffix(var5);
            if (var6 != null) {
               return var6;
            }
         }

         String var8 = var3 ? "%luckperms_prefix%" : "%luckperms_suffix%";
         String var9 = PlaceholderAPI.setPlaceholders(var1, var8);
         if (var9 != null && !var9.equalsIgnoreCase(var8)) {
            if (var9.indexOf(37) >= 0) {
               String var7 = PlaceholderAPI.setPlaceholders(var1, var9);
               if (var7 != null) {
                  var9 = var7;
               }
            }

            return var9;
         } else {
            return "";
         }
      }
   }

   private String plain(String var1) {
      return MiniMessageSanitizer.plainText(var1);
   }

   private long remainingSeconds(long var1) {
      return var1 <= 0L ? 0L : Math.max(0L, (var1 - System.currentTimeMillis() + 999L) / 1000L);
   }

   private String remainingText(long var1) {
      long var3 = this.remainingSeconds(var1);
      return var3 <= 0L ? "" : DurationParser.describe(Duration.ofSeconds(var3));
   }

   private long customCooldownSeconds(long var1) {
      if (var1 <= 0L) {
         return 0L;
      } else {
         long var3 = var1 + this.plugin.getCustomTagPolicy().getCooldownSeconds() * 1000L;
         return Math.max(0L, (var3 - System.currentTimeMillis() + 999L) / 1000L);
      }
   }

   private boolean hasAnimation(PlayerTagData var1) {
      return this.startsWithAnim(var1.getPrefix()) || this.startsWithAnim(var1.getSuffix());
   }

   private boolean startsWithAnim(String var1) {
      return AnimationSpec.parse(var1) != null;
   }
}
