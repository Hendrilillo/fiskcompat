package com.hendrilillo.fiskcompat.client;

import com.google.gson.JsonPrimitive;
import com.hendrilillo.fiskcompat.content.AutoFiskItems;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;

public final class AutoFiskItemsClient {
   private static boolean done;

   private AutoFiskItemsClient() {
   }

   public static synchronized void generate() {
      if (!done && !AutoFiskItems.CREATED.isEmpty()) {
         done = true;
         StringBuilder en = new StringBuilder("{");
         StringBuilder es = new StringBuilder("{");
         AutoFiskItems.CREATED
            .forEach(
               (name, block) -> {
                  String key = (block ? "block" : "item") + ".fiskheroes." + name;
                  if (en.length() > 1) {
                     en.append(',');
                     es.append(',');
                  }

                  en.append(q(key)).append(':').append(q(AutoFiskItems.NAMES_EN.getOrDefault(name, name)));
                  es.append(q(key)).append(':').append(q(AutoFiskItems.NAMES_ES.getOrDefault(name, name)));
                  if (block) {
                     String tex = "fiskheroes:blocks/" + name;
                     String model;
                     if (HeroPackManager.findAsset("fiskheroes", "textures/blocks/" + name + ".png").isPresent()) {
                        model = "{\"parent\":\"minecraft:block/cube_all\",\"textures\":{\"all\":" + q(tex) + "}}";
                     } else {
                        boolean side = HeroPackManager.findAsset("fiskheroes", "textures/blocks/" + name + "_side.png").isPresent();
                        boolean top = HeroPackManager.findAsset("fiskheroes", "textures/blocks/" + name + "_top.png").isPresent();
                        String s = side ? tex + "_side" : tex + "_top";
                        String t = top ? tex + "_top" : s;
                        model = "{\"parent\":\"minecraft:block/cube_column\",\"textures\":{\"side\":" + q(s) + ",\"end\":" + q(t) + "}}";
                     }

                     HeroPackResources.putGenerated("fiskheroes", "models/block/" + name + ".json", model);
                     HeroPackResources.putGenerated(
                        "fiskheroes", "blockstates/" + name + ".json", "{\"variants\":{\"\":{\"model\":\"fiskheroes:block/" + name + "\"}}}"
                     );
                     HeroPackResources.putGenerated("fiskheroes", "models/item/" + name + ".json", "{\"parent\":\"fiskheroes:block/" + name + "\"}");
                  } else {
                     HeroPackResources.putGenerated(
                        "fiskheroes",
                        "models/item/" + name + ".json",
                        "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"fiskheroes:items/" + name + "\"}}"
                     );
                  }
               }
            );
         HeroPackResources.putGenerated("fiskheroes", "lang/en_us.json", en.append('}').toString());
         HeroPackResources.putGenerated("fiskheroes", "lang/es_es.json", es.append('}').toString());
      }
   }

   private static String q(String s) {
      return new JsonPrimitive(s).toString();
   }
}
