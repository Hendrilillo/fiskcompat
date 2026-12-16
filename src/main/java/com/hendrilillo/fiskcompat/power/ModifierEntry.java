package com.hendrilillo.fiskcompat.power;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Set;

public final class ModifierEntry {
   public final String power;
   public final String type;
   public final String id;
   public final JsonObject json;
   private static final Set<String> TOGGLE_BY_DEFAULT = Set.of(
      "fiskheroes:blade",
      "fiskheroes:charged_punch",
      "fiskheroes:hover",
      "fiskheroes:intangibility",
      "fiskheroes:invisibility",
      "fiskheroes:shadowform",
      "fiskheroes:shield",
      "fiskheroes:slow_motion",
      "fiskheroes:transformation",
      "fiskheroes:web_swinging"
   );

   public ModifierEntry(String power, String key, JsonObject json) {
      this.power = power;
      int bar = key.indexOf(124);
      this.type = bar < 0 ? key : key.substring(0, bar);
      this.id = bar < 0 ? key.substring(key.indexOf(58) + 1) : key.substring(bar + 1);
      this.json = json;
   }

   public String key() {
      return this.json.has("key") ? this.json.get("key").getAsString() : null;
   }

   public boolean isToggle() {
      JsonElement e = this.json.get("isToggle");
      return e != null && e.isJsonPrimitive() ? e.getAsBoolean() : TOGGLE_BY_DEFAULT.contains(this.type);
   }

   public JsonObject obj(String name) {
      JsonElement e = this.json.get(name);
      return e != null && e.isJsonObject() ? e.getAsJsonObject() : null;
   }

   public double num(String name, double def) {
      JsonElement e = this.json.get(name);
      return e != null && e.isJsonPrimitive() ? e.getAsDouble() : def;
   }

   public boolean bool(String name, boolean def) {
      JsonElement e = this.json.get(name);
      return e != null && e.isJsonPrimitive() ? e.getAsBoolean() : def;
   }

   public String str(String name, String def) {
      JsonElement e = this.json.get(name);
      return e != null && e.isJsonPrimitive() ? e.getAsString() : def;
   }

   public String toggleVar() {
      for (String k : new String[]{"transformation", "cooldown"}) {
         JsonObject o = this.obj(k);
         if (o != null && o.has("toggleData")) {
            return o.get("toggleData").getAsString();
         }
      }

      return this.json.has("toggleData") ? this.json.get("toggleData").getAsString() : null;
   }

   @Override
   public String toString() {
      return this.type + "|" + this.id;
   }
}
