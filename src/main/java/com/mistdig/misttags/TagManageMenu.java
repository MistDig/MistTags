package com.mistdig.misttags;

import com.mistdig.misttags.tags.TagType;
import com.mistdig.misttags.tags.PlayerTagData;
import com.mistdig.misttags.format.MiniMessageSanitizer;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class TagManageMenu implements Listener {
   private final MistTagsRuntime plugin;
   private final Map<UUID, TagManageMenu.MenuTarget> openMenus = new ConcurrentHashMap<>();

   public TagManageMenu(MistTagsRuntime var1) {
      this.plugin = var1;
   }

   public void open(Player var1, PlayerTagData var2) {
      if (!PaperDialogUtil.showManageDialog(this.plugin, var1, var2)) {
         TagManageMenu.MenuTarget var3 = new TagManageMenu.MenuTarget(var2.getUuid(), var2.getName());
         Inventory var4 = Bukkit.createInventory(new TagManageMenu.Holder(var3), 27, ChatColor.DARK_AQUA + "MistTags: " + var3.name());
         this.fill(var4, var2);
         this.openMenus.put(var1.getUniqueId(), var3);
         var1.openInventory(var4);
      }
   }

   private void fill(Inventory var1, PlayerTagData var2) {
      var1.setItem(4, this.item(Material.NAME_TAG, ChatColor.AQUA + var2.getName(), List.of(ChatColor.GRAY + "Manage this player's active MistTags.")));
      var1.setItem(10, this.tagInfo(Material.PAPER, ChatColor.GREEN + "Prefix", var2.getPrefix(), var2.getPrefixExpire()));
      var1.setItem(11, this.button(Material.BARRIER, ChatColor.RED + "Delete Prefix", "Remove this player's active MistTags prefix."));
      var1.setItem(12, this.button(Material.WRITABLE_BOOK, ChatColor.YELLOW + "Edit Prefix", "Click to paste the edit command into chat."));
      var1.setItem(13, this.button(Material.CLOCK, ChatColor.GOLD + "Prefix Time Left", this.timeLeft(var2.getPrefix(), var2.getPrefixExpire())));
      var1.setItem(15, this.tagInfo(Material.PAPER, ChatColor.GREEN + "Suffix", var2.getSuffix(), var2.getSuffixExpire()));
      var1.setItem(16, this.button(Material.BARRIER, ChatColor.RED + "Delete Suffix", "Remove this player's active MistTags suffix."));
      var1.setItem(17, this.button(Material.WRITABLE_BOOK, ChatColor.YELLOW + "Edit Suffix", "Click to paste the edit command into chat."));
      var1.setItem(22, this.button(Material.CLOCK, ChatColor.GOLD + "Suffix Time Left", this.timeLeft(var2.getSuffix(), var2.getSuffixExpire())));
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void onClick(InventoryClickEvent var1) {
      if (var1.getInventory().getHolder() instanceof TagManageMenu.Holder var2) {
         var1.setCancelled(true);
         if (var1.getWhoClicked() instanceof Player var5) {
            if (!this.hasStaffPermission(var5)) {
               this.plugin.messages().send(var5, "no-permission");
            } else {
               PlayerTagData var6 = this.plugin.getData(var2.target.uuid());
               if (var6 == null) {
                  this.plugin.messages().send(var5, "list-missing", Map.of("player", var2.target.name()));
                  var5.closeInventory();
               } else {
                  switch (var1.getRawSlot()) {
                     case 11:
                        this.deleteTag(var5, var6, "prefix");
                        break;
                     case 12:
                        this.suggestEdit(var5, var6, "prefix");
                        break;
                     case 13:
                        this.showTime(var5, var6, "prefix");
                     case 14:
                     case 15:
                     case 18:
                     case 19:
                     case 20:
                     case 21:
                     default:
                        break;
                     case 16:
                        this.deleteTag(var5, var6, "suffix");
                        break;
                     case 17:
                        this.suggestEdit(var5, var6, "suffix");
                        break;
                     case 22:
                        this.showTime(var5, var6, "suffix");
                  }
               }
            }
         }
      }
   }

   @EventHandler
   public void onClose(InventoryCloseEvent var1) {
      this.openMenus.remove(var1.getPlayer().getUniqueId());
   }

   private void deleteTag(Player var1, PlayerTagData var2, String var3) {
      boolean var4 = "prefix".equals(var3) ? var2.getPrefix() != null : var2.getSuffix() != null;
      if (!var4) {
         this.plugin.messages().send(var1, "no-active-tag", Map.of("player", var2.getName(), "type", var3));
      } else {
         plugin.tags().assign(var2, TagType.fromLabel(var3), null, 0, false);
         this.plugin.messages().send(var1, "removed-tag", Map.of("player", var2.getName(), "type", var3));
         var1.closeInventory();
      }
   }

   private void suggestEdit(Player var1, PlayerTagData var2, String var3) {
      String var4 = "/mt add" + var3 + " " + var2.getName() + " 30m ";
      var1.closeInventory();
      ClickableMessageUtil.sendSuggestCommand(
         var1, this.plugin.messages().prefix() + ChatColor.YELLOW + "Click here to edit " + var2.getName() + "'s " + var3 + ".", var4
      );
   }

   private void showTime(Player var1, PlayerTagData var2, String var3) {
      String var4 = "prefix".equals(var3) ? var2.getPrefix() : var2.getSuffix();
      long var5 = "prefix".equals(var3) ? var2.getPrefixExpire() : var2.getSuffixExpire();
      this.plugin.messages().send(var1, "check-time", Map.of("player", var2.getName(), "type", var3, "time", this.timeLeft(var4, var5)));
   }

   private ItemStack tagInfo(Material var1, String var2, String var3, long var4) {
      ArrayList var6 = new ArrayList();
      var6.add(ChatColor.GRAY + "Rendered: " + this.renderLegacy(var3));
      var6.add(ChatColor.GRAY + "Raw: " + (var3 == null ? "(none)" : var3));
      var6.add(ChatColor.GRAY + "Time: " + this.timeLeft(var3, var4));
      return this.item(var1, var2, var6);
   }

   private ItemStack button(Material var1, String var2, String var3) {
      return this.item(var1, var2, List.of(ChatColor.GRAY + var3));
   }

   private ItemStack item(Material var1, String var2, List<String> var3) {
      ItemStack var4 = new ItemStack(var1);
      ItemMeta var5 = var4.getItemMeta();
      if (var5 != null) {
         var5.setDisplayName(var2);
         var5.setLore(var3);
         var4.setItemMeta(var5);
      }

      return var4;
   }

   private String renderLegacy(String var1) {
      return var1 == null ? ChatColor.GRAY + "(none)" : MiniMessageSanitizer.toLegacy(this.plugin.renderStoredRaw(var1));
   }

   private String timeLeft(String var1, long var2) {
      if (var1 == null) {
         return "no active tag";
      } else if (var2 <= 0L) {
         return "permanent";
      } else {
         long var4 = var2 - System.currentTimeMillis();
         return var4 <= 0L ? "expired" : DurationParser.describe(Duration.ofMillis(var4));
      }
   }

   private void refreshDisplay(PlayerTagData var1) {
      if (this.plugin.getDisplayManager() != null) {
         this.plugin.getDisplayManager().refresh(var1.getUuid());
      }
   }

   private boolean hasStaffPermission(Player var1) {
      return var1.hasPermission("misttags.check")
         || var1.hasPermission("misttags.manage")
         || var1.hasPermission("misttags.admin")
         || var1.hasPermission("misttags.*")
         || var1.hasPermission("*");
   }

   private record Holder(TagManageMenu.MenuTarget target) implements InventoryHolder {
      public Inventory getInventory() {
         return null;
      }
   }

   private record MenuTarget(UUID uuid, String name) {
   }
}
