package com.mistdig.misttags.format;

public final class TagSpacingUtil {
   private TagSpacingUtil() {
   }

   public static String prefix(String var0) {
      if (var0 != null && !var0.isEmpty()) {
         return var0.endsWith(" ") ? var0 : var0 + " ";
      } else {
         return "";
      }
   }

   public static String suffix(String var0) {
      if (var0 != null && !var0.isEmpty()) {
         return var0.startsWith(" ") ? var0 : " " + var0;
      } else {
         return "";
      }
   }
}
