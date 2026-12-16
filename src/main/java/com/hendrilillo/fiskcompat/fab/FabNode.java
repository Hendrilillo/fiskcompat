package com.hendrilillo.fiskcompat.fab;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.hero.HeroDefinition;
import com.hendrilillo.fiskcompat.hero.HeroRegistry;
import com.hendrilillo.fiskcompat.pack.PackLang;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public final class FabNode {
   public final String id;
   public final String suit;
   public final JsonElement name;
   public final JsonElement description;
   public final String iconItem;
   public final String iconTexture;
   public final String iconText;
   public final boolean hideUntilAvailable;
   public final boolean autoUnlock;
   public final boolean levelable;
   public final Set<String> requirements = new TreeSet<>();
   public final int[] price = new int[FabNode.Price.values().length];
   public final List<FabCondition> conditions = new ArrayList<>();

   FabNode(String id, JsonObject o) {
      this.id = id;
      this.suit = o.has("suit") ? o.get("suit").getAsString() : null;
      JsonObject d = o.has("display") && o.get("display").isJsonObject() ? o.getAsJsonObject("display") : new JsonObject();
      this.name = d.get("name");
      this.description = d.get("description");
      JsonObject icon = d.has("icon") && d.get("icon").isJsonObject() ? d.getAsJsonObject("icon") : new JsonObject();
      this.iconItem = str(icon, "item");
      this.iconTexture = str(icon, "texture");
      this.iconText = str(icon, "text");
      this.hideUntilAvailable = bool(d, "hideUntilAvailable");
      this.levelable = bool(d, "isLevelable");
      this.autoUnlock = bool(o, "autoUnlock");
      if (o.has("requirements")) {
         o.getAsJsonArray("requirements").forEach(e -> this.requirements.add(e.getAsString()));
      }

      if (o.has("price")) {
         JsonObject p = o.getAsJsonObject("price");

         for (String k : p.keySet()) {
            try {
               this.price[FabNode.Price.valueOf(k).ordinal()] = p.get(k).getAsInt();
            } catch (IllegalArgumentException var9) {
            }
         }
      }

      if (o.has("criteria")) {
         JsonObject c = o.getAsJsonObject("criteria");

         for (String k : c.keySet()) {
            FabCondition cond = FabCondition.read(id, k, c.get(k));
            if (cond != null) {
               this.conditions.add(cond);
            }
         }
      }

      HeroDefinition hero = this.hero();
      if (hero != null && this.price[0] == 0 && this.price[1] == 0 && this.price[2] == 0) {
         int[][] table = new int[][]{{1, 10}, {1, 10}, {2, 15}, {3, 15}, {4, 20}, {5, 30}};
         int[] row = table[Math.max(0, Math.min(5, hero.tier() / 2))];
         this.price[FabNode.Price.IRID_GOLD.ordinal()] = row[0];
         this.price[FabNode.Price.XP_LEVELS.ordinal()] = row[1];
      }
   }

   public HeroDefinition hero() {
      return this.suit == null ? null : HeroRegistry.get(this.suit);
   }

   public int price(FabNode.Price p) {
      return this.price[p.ordinal()];
   }

   public FabCondition condition(String key) {
      for (FabCondition c : this.conditions) {
         if (c.key.equals(key)) {
            return c;
         }
      }

      return null;
   }

   public String displayName() {
      HeroDefinition hero = this.hero();
      if (hero != null) {
         return PackLang.get(hero.name());
      } else {
         String s = text(this.name);
         return s == null ? "Unnamed" : s;
      }
   }

   public String displayDescription() {
      return text(this.description);
   }

   public static String text(JsonElement e) {
      if (e == null || e.isJsonNull()) {
         return null;
      } else if (e.isJsonPrimitive()) {
         return e.getAsString();
      } else {
         if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            if (o.has("translate")) {
               return PackLang.get(o.get("translate").getAsString());
            }

            if (o.has("text")) {
               return o.get("text").getAsString();
            }
         }

         return null;
      }
   }

   private static String str(JsonObject o, String k) {
      return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : null;
   }

   private static boolean bool(JsonObject o, String k) {
      return o.has(k) && o.get(k).isJsonPrimitive() && o.get(k).getAsBoolean();
   }

   public static enum Price {
      IRID_GOLD,
      TUTRIDIUM,
      XP_LEVELS;

      private Price() {
      }
   }
}
