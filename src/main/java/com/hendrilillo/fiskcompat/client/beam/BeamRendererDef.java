package com.hendrilillo.fiskcompat.client.beam;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.js.Dummy;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import com.hendrilillo.fiskcompat.util.LenientJson;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.openjdk.nashorn.api.scripting.AbstractJSObject;

public final class BeamRendererDef extends AbstractJSObject {
   public final String id;
   public final List<BeamRendererDef.Aspect> aspects;
   private static final Map<String, BeamRendererDef> CACHE = new ConcurrentHashMap<>();

   private BeamRendererDef(String id, List<BeamRendererDef.Aspect> aspects) {
      this.id = id;
      this.aspects = aspects;
   }

   public static void clearCache() {
      CACHE.clear();
   }

   public static BeamRendererDef get(String id) {
      return CACHE.computeIfAbsent(id, BeamRendererDef::load);
   }

   private static BeamRendererDef load(String id) {
      String ns = id.contains(":") ? id.substring(0, id.indexOf(58)) : "fiskheroes";
      String path = id.substring(id.indexOf(58) + 1);
      List<BeamRendererDef.Aspect> aspects = new ArrayList<>();

      try {
         String text = HeroPackManager.readAsset(ns, "models/beams/" + path + ".json").orElse(null);
         if (text == null) {
            FiskCompat.LOGGER.warn("[FiskCompat] No existe el rayo {}", id);
         } else {
            JsonObject root = LenientJson.read(text).getAsJsonObject();
            if (root.has("aspects")) {
               for (JsonElement e : root.getAsJsonArray("aspects")) {
                  aspects.add(aspect(e.getAsJsonObject()));
               }
            }
         }
      } catch (Exception var8) {
         FiskCompat.LOGGER.warn("[FiskCompat] Error leyendo el rayo {}: {}", id, var8.toString());
      }

      if (aspects.isEmpty()) {
         aspects.add(new BeamRendererDef.Aspect("LASER", 1.0F, 1.0F, 0.0F, null, 16777215, new BeamRendererDef.Bloom(0.75F, 7.5F, 2.0F, 1.0F, false)));
      }

      return new BeamRendererDef(id, aspects);
   }

   private static float f(JsonObject o, String k, float def) {
      JsonElement e = o == null ? null : o.get(k);
      return e != null && e.isJsonPrimitive() ? e.getAsFloat() : def;
   }

   static int color(JsonElement e, int def) {
      if (e == null || !e.isJsonPrimitive()) {
         return def;
      } else if (e.getAsJsonPrimitive().isNumber()) {
         return e.getAsInt() & 16777215;
      } else {
         String s = e.getAsString().trim();

         try {
            if (s.startsWith("0x") || s.startsWith("0X")) {
               return Integer.parseInt(s.substring(2), 16);
            } else {
               return s.startsWith("#") ? Integer.parseInt(s.substring(1), 16) : Integer.parseInt(s);
            }
         } catch (NumberFormatException var4) {
            return def;
         }
      }
   }

   private static BeamRendererDef.Aspect aspect(JsonObject o) {
      String type = o.has("type") ? o.get("type").getAsString() : "LASER";
      BeamRendererDef.Pulse pulse = null;
      if (o.has("pulse") && o.get("pulse").isJsonObject()) {
         JsonObject p = o.getAsJsonObject("pulse");
         pulse = new BeamRendererDef.Pulse(f(p, "length", 1.0F), f(p, "size", 0.0F), f(p, "frequency", 1.0F));
      }

      int core = -1;
      if (o.has("core") && o.get("core").isJsonObject()) {
         core = color(o.getAsJsonObject("core").get("color"), 16777215);
      } else if ("LINE".equals(type)) {
         core = 16777215;
      }

      BeamRendererDef.Bloom bloom = null;
      if (o.has("bloom") && o.get("bloom").isJsonObject()) {
         JsonObject b = o.getAsJsonObject("bloom");
         bloom = new BeamRendererDef.Bloom(
            f(b, "strength", 1.0F),
            f(b, "spread", 5.0F),
            f(b, "dropoff", 2.0F),
            f(b, "quality", 1.0F),
            b.has("scaleToSize") && b.get("scaleToSize").getAsBoolean()
         );
      }

      return new BeamRendererDef.Aspect(type, f(o, "opacity", 1.0F), f(o, "scale", 1.0F), f(o, "spin", 0.0F), pulse, core, bloom);
   }

   public Object getMember(String name) {
      return new Dummy("beam[" + this.id + "]." + name);
   }

   public static record Aspect(String type, float opacity, float scale, float spin, BeamRendererDef.Pulse pulse, int coreColor, BeamRendererDef.Bloom bloom) {
   }

   public static record Bloom(float strength, float spread, float dropoff, float quality, boolean scaleToSize) {
   }

   public static record Pulse(float length, float size, float frequency) {
   }
}
