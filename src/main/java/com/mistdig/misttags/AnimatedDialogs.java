package com.mistdig.misttags;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;

final class AnimatedDialogs implements Listener {
   private final MistTagsRuntime plugin;
   private final Map<UUID, AnimatedDialogs.Active> active = new ConcurrentHashMap<>();

   AnimatedDialogs(MistTagsRuntime var1) {
      this.plugin = var1;
   }

   boolean start(Player var1, BooleanSupplier var2, BooleanSupplier var3) {
      this.stop(var1, true);
      if (var2.getAsBoolean() && var3.getAsBoolean()) {
         AnimatedDialogs.Active var4 = new AnimatedDialogs.Active();
         this.active.put(var1.getUniqueId(), var4);
         var4.task = this.plugin.getScheduler().runForPlayerTimer(var1, () -> {
            if (this.active.get(var1.getUniqueId()) != var4) {
               this.plugin.getScheduler().cancel(var4.task);
            } else if (!var1.isOnline() || !var2.getAsBoolean()) {
               this.stop(var1, var1.isOnline());
            } else if (!var4.nextFrame(System.nanoTime())) {
               this.stop(var1, false);
            } else {
               try {
                  if (!var3.getAsBoolean()) {
                     this.stop(var1, false);
                  }
               } catch (RuntimeException var6) {
                  this.stop(var1, true);
                  this.plugin.getLogger().warning("Animated dialog stopped: " + var6.getMessage());
               }
            }
         }, 2L, 2L);
         return true;
      } else {
         return false;
      }
   }

   void stop(Player var1, boolean var2) {
      AnimatedDialogs.Active var3 = this.active.remove(var1.getUniqueId());
      if (var3 != null) {
         this.plugin.getScheduler().cancel(var3.task);
         if (var2) {
            PaperDialogUtil.closeDialog(this.plugin, var1);
         }
      }
   }

   void stopAll() {
      this.active.values().forEach(var1 -> this.plugin.getScheduler().cancel(var1.task));
      this.active.clear();
   }

   @EventHandler
   public void quit(PlayerQuitEvent var1) {
      this.stop(var1.getPlayer(), false);
   }

   @EventHandler(ignoreCancelled = true)
   public void command(PlayerCommandPreprocessEvent var1) {
      this.stop(var1.getPlayer(), true);
   }

   @EventHandler(ignoreCancelled = true)
   public void inventory(InventoryOpenEvent var1) {
      if (var1.getPlayer() instanceof Player var2) {
         this.stop(var2, true);
      }
   }

   static final class Active {
      final long started;
      int frames;
      volatile MistTagsScheduler.Handle task;

      Active() {
         this(System.nanoTime());
      }

      Active(long var1) {
         this.started = var1;
      }

      boolean nextFrame(long var1) {
         return var1 - this.started < 120000000000L && ++this.frames < 1200;
      }
   }
}
