package com.mistdig.misttags;

import com.mistdig.misttags.tags.PlayerTagData;
import com.mistdig.misttags.format.MiniMessageSanitizer;
import com.mistdig.misttags.format.TagColorUtil;
import com.mistdig.misttags.format.TagSpacingUtil;

import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public class ChatListener implements Listener {
   private final MistTagsRuntime plugin;

   public ChatListener(MistTagsRuntime var1) {
      this.plugin = var1;
   }

   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
   public void onChat(AsyncPlayerChatEvent var1) {
      Player var2 = var1.getPlayer();
      PlayerTagData var3 = this.plugin.getData(var2.getUniqueId());
      String var4 = this.plugin.effectiveTag(var3, true);
      String var5 = this.plugin.effectiveTag(var3, false);
      if (var4 != null || var5 != null) {
         String var6 = TagSpacingUtil.prefix(this.renderStored(var4));
         String var7 = TagSpacingUtil.suffix(this.renderStored(var5));
         ChatColor var8 = TagColorUtil.deriveLastColor(this.renderRaw(var4));
         String var9 = (var8 == null ? "" : var8.toString()) + "%1$s";
         var1.setFormat(this.escapeFormat(var6 + var9 + var7 + ChatColor.RESET + ": %2$s"));
      }
   }

   private String renderStored(String var1) {
      return MiniMessageSanitizer.toLegacy(this.renderRaw(var1));
   }

   private String renderRaw(String var1) {
      return this.plugin.renderStoredRaw(var1);
   }

   private String escapeFormat(String var1) {
      return var1.replace("%", "%%").replace("%%1$s", "%1$s").replace("%%2$s", "%2$s");
   }
}
