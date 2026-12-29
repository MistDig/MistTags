package com.mistdig.misttags;

import com.mistdig.misttags.tags.TagType;
import com.mistdig.misttags.tags.PlayerTagData;
import com.mistdig.misttags.format.MiniMessageSanitizer;

import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class TagsMenu implements CommandExecutor, TabCompleter, Listener {
   public static final int PAGE_SIZE = 8;
   private final MistTagsRuntime plugin;

   public TagsMenu(MistTagsRuntime var1) {
      this.plugin = var1;
   }

   public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
      if (var1 instanceof Player var5) {
         if (!var5.hasPermission("misttags.tags")) {
            this.plugin.messages().send(var5, "no-permission");
            return true;
         } else if (var4.length == 2 && var4[0].equals("equip")) {
            TagPresetManager.Preset var11 = this.plugin.getTagPresets().get(var4[1]);
            if (var11 != null && this.plugin.getTagPresets().permitted(var5, var11)) {
               PlayerTagData var12 = this.plugin.getOrCreate(var5.getUniqueId(), var5.getName());
               plugin.tags().select(var12, TagType.fromLabel(var11.type()), var11.id());
               this.plugin.getTagPresets().refresh(var5);
               boolean var8 = var11.type().equals("prefix")
                  ? var12.getPrefix() != null && !var12.isPrefixExpired()
                  : var12.getSuffix() != null && !var12.isSuffixExpired();
               this.plugin.messages().send(var5, var8 ? "tags-queued" : "tags-equipped", Map.of("tag", var11.id()));
               this.open(var5, var11.type(), 0);
               return true;
            } else {
               this.plugin.messages().send(var5, "tags-unavailable");
               return true;
            }
         } else if (var4.length == 2 && var4[0].equals("clear") && TagPresetManager.validType(var4[1])) {
            PlayerTagData var10 = this.plugin.getOrCreate(var5.getUniqueId(), var5.getName());
            plugin.tags().select(var10, TagType.fromLabel(var4[1]), null);
            this.plugin.getTagPresets().refresh(var5);
            this.plugin.messages().send(var5, "tags-cleared", Map.of("type", var4[1]));
            this.open(var5, var4[1], 0);
            return true;
         } else {
            String var6 = var4.length == 0 ? "prefix" : var4[0];
            if (!TagPresetManager.validType(var6)) {
               this.plugin.messages().send(var5, "tags-usage");
               return true;
            } else {
               int var7 = 0;
               if (var4.length > 1) {
                  try {
                     var7 = Integer.parseInt(var4[1]);
                  } catch (NumberFormatException var9) {
                     this.plugin.messages().send(var5, "tags-usage");
                     return true;
                  }
               }

               this.open(var5, var6, var7);
               return true;
            }
         }
      } else {
         this.plugin.messages().send(var1, "check-player-only");
         return true;
      }
   }

   public void open(Player var1, String var2, int var3) {
      this.plugin.animatedDialogs().stop(var1, true);
      if (!var1.hasPermission("misttags.tags")) {
         this.plugin.messages().send(var1, "no-permission");
      } else {
         List var4 = this.plugin.getTagPresets().list(var1, var2);
         int var5 = Math.max(0, Math.min(var3, Math.max(0, (var4.size() - 1) / 8)));
         List var6 = List.copyOf(var4.subList(var5 * 8, Math.min(var4.size(), (var5 + 1) * 8)));
         boolean var7 = (var5 + 1) * 8 < var4.size();
         if (!PaperDialogUtil.showTagsDialog(this.plugin, var1, var2, var5, var6, var7)) {
            TagsMenu.Holder var8 = new TagsMenu.Holder(var2, var5, var6, var7);
            Inventory var9 = Bukkit.createInventory(var8, 54, this.label("tags-title", var2, var5));

            for (int var10 = 0; var10 < var6.size(); var10++) {
               var9.setItem(
                  var10,
                  this.item(Material.NAME_TAG, MiniMessageSanitizer.toLegacy(this.plugin.renderStoredRaw(((TagPresetManager.Preset)var6.get(var10)).text())))
               );
            }

            var9.setItem(45, this.item(Material.BARRIER, this.plugin.messages().raw("tags-none-button", Map.of())));
            PlayerTagData var11 = this.plugin.getData(var1.getUniqueId());
            var9.setItem(46, this.item(Material.NAME_TAG, this.selectionLabel(var1, var11, true)));
            var9.setItem(47, this.item(Material.NAME_TAG, this.selectionLabel(var1, var11, false)));
            if (var5 > 0) {
               var9.setItem(48, this.item(Material.ARROW, this.plugin.messages().raw("tags-previous", Map.of())));
            }

            if (var7) {
               var9.setItem(50, this.item(Material.ARROW, this.plugin.messages().raw("tags-next", Map.of())));
            }

            var1.openInventory(var9);
         }
      }
   }

   public String label(String var1, String var2, int var3) {
      return this.plugin.messages().raw(var1, Map.of("type", var2, "page", String.valueOf(var3 + 1)));
   }

   private String selectionLabel(Player var1, PlayerTagData var2, boolean var3) {
      TagPresetManager.Preset var4 = this.plugin.getTagPresets().selected(var1, var2, var3);
      String var5 = var4 == null ? this.plugin.messages().raw("tags-none-value", Map.of()) : this.plugin.renderStoredRaw(var4.text());
      return MiniMessageSanitizer.toLegacy(this.plugin.messages().raw("tags-selected-" + (var3 ? "prefix" : "suffix"), Map.of("tag", var5)));
   }

   private ItemStack item(Material var1, String var2) {
      ItemStack var3 = new ItemStack(var1);
      ItemMeta var4 = var3.getItemMeta();
      if (var4 != null) {
         var4.setDisplayName(var2);
         var3.setItemMeta(var4);
      }

      return var3;
   }

   @EventHandler
   public void click(InventoryClickEvent var1) {
      if (var1.getView().getTopInventory().getHolder() instanceof TagsMenu.Holder var2) {
         var1.setCancelled(true);
         if (var1.getWhoClicked() instanceof Player var6) {
            int var7 = var1.getRawSlot();
            String[] var5;
            if (var7 >= 0 && var7 < var2.items().size()) {
               var5 = new String[]{"equip", var2.items().get(var7).id()};
            } else if (var7 == 45) {
               var5 = new String[]{"clear", var2.type()};
            } else if (var7 == 46) {
               var5 = new String[]{"prefix"};
            } else if (var7 == 47) {
               var5 = new String[]{"suffix"};
            } else if (var7 == 48 && var2.page() > 0) {
               var5 = new String[]{var2.type(), var2.page() - 1 + ""};
            } else {
               if (var7 != 50 || !var2.next()) {
                  return;
               }

               var5 = new String[]{var2.type(), var2.page() + 1 + ""};
            }

            this.plugin.getScheduler().runForPlayer(var6, () -> this.onCommand(var6, this.plugin.getCommand("tags"), "tags", var5));
         }
      }
   }

   @EventHandler
   public void drag(InventoryDragEvent var1) {
      if (var1.getView().getTopInventory().getHolder() instanceof TagsMenu.Holder) {
         var1.setCancelled(true);
      }
   }

   public List<String> onTabComplete(CommandSender var1, Command var2, String var3, String[] var4) {
      return var1.hasPermission("misttags.tags") && var4.length == 1
         ? List.of("prefix", "suffix").stream().filter(var1x -> var1x.startsWith(var4[0])).toList()
         : List.of();
   }

   private record Holder(String type, int page, List<TagPresetManager.Preset> items, boolean next) implements InventoryHolder {
      public Inventory getInventory() {
         return null;
      }
   }
}
