package com.hendrilillo.fiskcompat.power;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class JSModifier {
   private final ModifierEntry entry;

   public JSModifier(ModifierEntry entry) {
      this.entry = entry;
   }

   public String name() {
      return this.entry.type;
   }

   public String id() {
      return this.entry.id;
   }

   public String power() {
      return this.entry.power;
   }

   public Object getProperty(String name) {
      JsonElement e = this.entry.json.get(name);
      if (e != null && e.isJsonPrimitive()) {
         JsonPrimitive p = e.getAsJsonPrimitive();
         return p.isBoolean() ? p.getAsBoolean() : (p.isNumber() ? p.getAsDouble() : p.getAsString());
      } else {
         return null;
      }
   }

   @Override
   public String toString() {
      return this.entry.toString();
   }
}
