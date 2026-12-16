package com.hendrilillo.fiskcompat.fab;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.js.ScriptEngines;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

public final class FabCondition {
   public final String node;
   public final String key;
   public final String trigger;
   public final JsonElement description;
   public final boolean ignoreRequirements;
   public final int minSuccessCount;
   private final String check;
   private final Map<String, String> variables;
   private ScriptObjectMirror function;
   private boolean broken;

   private FabCondition(String node, String key, String trigger, JsonElement desc, boolean ignore, int min, String check, Map<String, String> vars) {
      this.node = node;
      this.key = key;
      this.trigger = trigger;
      this.description = desc;
      this.ignoreRequirements = ignore;
      this.minSuccessCount = min;
      this.check = check;
      this.variables = vars;
   }

   static FabCondition read(String node, String key, JsonElement e) {
      if (!e.isJsonObject()) {
         return null;
      } else {
         JsonObject o = e.getAsJsonObject();
         if (o.has("trigger") && o.has("condition")) {
            JsonObject c = o.getAsJsonObject("condition");
            if (!c.has("check")) {
               return null;
            } else {
               Map<String, String> vars = new LinkedHashMap<>();
               if (c.has("variables")) {
                  JsonObject v = c.getAsJsonObject("variables");

                  for (String k : v.keySet()) {
                     vars.put(k, v.get(k).getAsString());
                  }
               }

               return new FabCondition(
                  node,
                  key,
                  o.get("trigger").getAsString(),
                  o.get("description"),
                  o.has("ignoreRequirements") && o.get("ignoreRequirements").getAsBoolean(),
                  o.has("minSuccessCount") ? o.get("minSuccessCount").getAsInt() : 1,
                  c.get("check").getAsString(),
                  vars
               );
            }
         } else {
            return null;
         }
      }
   }

   public String displayDescription() {
      String s = FabNode.text(this.description);
      return s == null ? "???" : s;
   }

   public synchronized int test(Map<String, Object> event) {
      if (this.broken) {
         return 0;
      } else {
         try {
            if (this.function == null) {
               List<String> names = new ArrayList<>(this.variables.keySet());
               String src = "(function(" + String.join(",", names) + "){ return (" + this.check + "); })";
               this.function = (ScriptObjectMirror)ScriptEngines.eval(src, this.node + "#" + this.key, ScriptEngines.newGlobal());
            }

            Object[] args = new Object[this.variables.size()];
            int i = 0;

            for (String internal : this.variables.values()) {
               args[i++] = event.get(internal);
            }

            Object r = this.function.call(null, args);
            if (r instanceof Number n) {
               return n.intValue();
            } else if (r instanceof Boolean b) {
               return b ? 1 : 0;
            } else {
               return "true".equals(r) ? 1 : 0;
            }
         } catch (Exception var6) {
            this.broken = true;
            FiskCompat.LOGGER.error("[FiskCompat] Error en el objetivo {} de {}: {}", new Object[]{this.key, this.node, var6.getMessage()});
            return 0;
         }
      }
   }
}
