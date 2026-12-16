package com.hendrilillo.fiskcompat.power;

import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import com.hendrilillo.fiskcompat.util.LenientJson;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class PowerRegistry {
   private static final Map<String, Optional<PowerRegistry.Power>> CACHE = new HashMap<>();

   private PowerRegistry() {
   }

   public static synchronized void clear() {
      CACHE.clear();
   }

   public static synchronized PowerRegistry.Power get(String id) {
      return CACHE.computeIfAbsent(id, PowerRegistry::load).orElse(null);
   }

   private static Optional<PowerRegistry.Power> load(String id) {
      int c = id.indexOf(58);
      String ns = c < 0 ? "fiskheroes" : id.substring(0, c);
      String path = c < 0 ? id : id.substring(c + 1);
      Optional<String> src = HeroPackManager.readAsset(ns, "data/powers/" + path + ".json");
      if (src.isEmpty()) {
         return Optional.empty();
      } else {
         try {
            JsonObject json = LenientJson.read(src.get()).getAsJsonObject();
            List<ModifierEntry> mods = new ArrayList<>();
            if (json.has("modifiers") && json.get("modifiers").isJsonObject()) {
               JsonObject m = json.getAsJsonObject("modifiers");

               for (String key : m.keySet()) {
                  if (m.get(key).isJsonObject()) {
                     mods.add(new ModifierEntry(id, key, m.getAsJsonObject(key)));
                  }
               }
            }

            String name = json.has("name") ? json.get("name").getAsString() : id;
            return Optional.of(new PowerRegistry.Power(id, name, Collections.unmodifiableList(mods), json));
         } catch (Exception var10) {
            FiskCompat.LOGGER.error("Error leyendo el poder {}: {}", id, var10.toString());
            return Optional.empty();
         }
      }
   }

   public static record Power(String id, String name, List<ModifierEntry> modifiers, JsonObject json) {
   }
}
