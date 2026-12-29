package com.mistdig.misttags.tags;

import java.util.List;

public class AnimationData {
   private final List<String> frames;
   private final int updateTicks;
   private final String defaultText;
   private int tickCounter = 0;
   private int currentFrameIndex = 0;

   public AnimationData(List<String> var1, int var2) {
      this(var1, var2, "");
   }

   public AnimationData(List<String> var1, int var2, String var3) {
      this.frames = List.copyOf(var1);
      this.updateTicks = Math.max(1, var2);
      this.defaultText = var3 == null ? "" : var3;
   }

   public boolean tick() {
      if (this.frames.size() <= 1) {
         return false;
      } else {
         this.tickCounter++;
         if (this.tickCounter >= this.updateTicks) {
            this.tickCounter = 0;
            this.currentFrameIndex = (this.currentFrameIndex + 1) % this.frames.size();
            return true;
         } else {
            return false;
         }
      }
   }

   public String getCurrentFrame() {
      return this.getCurrentFrame(null);
   }

   public String getCurrentFrame(String var1) {
      if (this.frames.isEmpty()) {
         return "";
      } else {
         String var2 = this.frames.get(this.currentFrameIndex);
         var1 = var1 != null && !var1.isEmpty() ? var1 : this.defaultText;
         return var2.replace("{text}", var1).replace("{tag}", var1).replace("{value}", var1);
      }
   }

   public int getFrameCount() {
      return this.frames.size();
   }

   public boolean supportsCustomText() {
      return !this.frames.isEmpty()
         && this.frames.stream().anyMatch(AnimationData::hasTextPlaceholder)
         && this.frames.stream().allMatch(var0 -> var0.isBlank() || hasTextPlaceholder(var0));
   }

   private static boolean hasTextPlaceholder(String var0) {
      return var0.contains("{text}") || var0.contains("{tag}") || var0.contains("{value}");
   }
}
