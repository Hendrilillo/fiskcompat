package com.hendrilillo.fiskcompat.pack;

import java.util.HashMap;
import java.util.Map;

public final class PackLang {
   private static Map<String, String> table;
   public static String preferred = "en_US";

   private PackLang() {
   }

   public static synchronized void clear() {
      table = null;
   }

   private static void load(Map<String, String> into, String locale) {
      for (HeroPack pack : HeroPackManager.packs()) {
         for (String ns : pack.namespaces()) {
            String rel = "assets/" + ns + "/lang/" + locale + ".lang";
            if (pack.has(rel)) {
               try {
                  for (String line : pack.readString(rel).split("\\r?\\n")) {
                     int eq = line.indexOf(61);
                     if (eq > 0 && !line.startsWith("#")) {
                        into.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
                     }
                  }
               } catch (Exception var12) {
               }
            }
         }
      }
   }

   public static synchronized String get(String key) {
      if (table == null) {
         table = new HashMap<>();
         load(table, "en_US");
         if (!preferred.equals("en_US")) {
            load(table, preferred);
         }
      }

      return table.getOrDefault(key, key);
   }
}
