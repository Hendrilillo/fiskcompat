package com.hendrilillo.fiskcompat.fab;

import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.content.LegacyItems;
import com.hendrilillo.fiskcompat.pack.HeroPack;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import com.hendrilillo.fiskcompat.util.LenientJson;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ItemStack;

public final class FabRegistry {
   private static Map<String, FabNode> nodes;
   private static Map<String, FabRegistry.Recipe> recipes;

   private FabRegistry() {
   }

   public static synchronized void clear() {
      nodes = null;
      recipes = null;
   }

   private static synchronized void ensure() {
      if (nodes == null) {
         Map<String, FabNode> n = new LinkedHashMap<>();
         Map<String, FabRegistry.Recipe> r = new LinkedHashMap<>();

         for (HeroPack pack : HeroPackManager.packs()) {
            for (String ns : pack.namespaces()) {
               for (String file : pack.listFiles("assets/" + ns + "/data/fabricator/nodes")) {
                  String id = id(ns, file);
                  if (id != null) {
                     try {
                        JsonObject o = LenientJson.read(pack.readString(file)).getAsJsonObject();
                        n.put(id, new FabNode(id, o));
                     } catch (Exception var15) {
                        FiskCompat.LOGGER.warn("[FiskCompat] Nodo de fabricadora roto {}: {}", file, var15.getMessage());
                     }
                  }
               }

               for (String filex : pack.listFiles("assets/" + ns + "/data/fabricator/recipes")) {
                  String id = id(ns, filex);
                  if (id != null) {
                     try {
                        JsonObject o = LenientJson.read(pack.readString(filex)).getAsJsonObject();
                        List<FabRegistry.Entry> items = new ArrayList<>();
                        if (o.has("items")) {
                           JsonObject it = o.getAsJsonObject("items");

                           for (String k : it.keySet()) {
                              LegacyItems.Ref ref = LegacyItems.parse(k);
                              if (ref == null) {
                                 FiskCompat.LOGGER.warn("[FiskCompat] Objeto desconocido '{}' en la receta {}", k, id);
                              } else {
                                 items.add(new FabRegistry.Entry(k, ref, it.get(k).getAsInt()));
                              }
                           }
                        }

                        r.put(id, new FabRegistry.Recipe(id, items, o.has("isCosmic") && o.get("isCosmic").getAsBoolean()));
                     } catch (Exception var16) {
                        FiskCompat.LOGGER.warn("[FiskCompat] Receta de fabricadora rota {}: {}", filex, var16.getMessage());
                     }
                  }
               }
            }
         }

         nodes = n;
         recipes = r;
         FiskCompat.LOGGER.info("[FiskCompat] Fabricadora: {} nodos, {} recetas", n.size(), r.size());
      }
   }

   private static String id(String ns, String file) {
      if (!file.endsWith(".json")) {
         return null;
      } else {
         String name = file.substring(file.lastIndexOf(47) + 1, file.length() - 5);
         return ns + ":" + name;
      }
   }

   public static Collection<FabNode> nodes() {
      ensure();
      return nodes.values();
   }

   public static FabNode node(String id) {
      ensure();
      return nodes.get(id);
   }

   public static FabNode nodeForSuit(String hero) {
      ensure();

      for (FabNode n : nodes.values()) {
         if (hero.equals(n.suit)) {
            return n;
         }
      }

      return null;
   }

   public static FabRegistry.Recipe recipe(String hero) {
      ensure();
      return recipes.get(hero);
   }

   public static record Entry(String source, LegacyItems.Ref ref, int count) {
      public ItemStack display() {
         return this.ref.display(this.count);
      }
   }

   public static record Recipe(String hero, List<FabRegistry.Entry> items, boolean cosmic) {
   }
}
