package com.hendrilillo.fiskcompat.client.trail;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import com.hendrilillo.fiskcompat.util.LenientJson;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;

public final class TrailDef {
   public final String id;
   public int fade = 10;
   public TrailDef.Lightning lightning;
   public TrailDef.Flicker flicker;
   public TrailDef.Blur blur;
   public TrailDef.Particles particles;
   public float hueShift;
   private static final Map<String, TrailDef> CACHE = new ConcurrentHashMap<>();

   public static TrailDef get(String id) {
      if (id == null || id.equals("null")) {
         id = "fiskheroes:velocity_nine";
      }

      return CACHE.computeIfAbsent(id, TrailDef::new);
   }

   public static void clearCache() {
      CACHE.clear();
   }

   private TrailDef(String id) {
      this.id = id;
      JsonObject o;
      if (id.startsWith("builtin/lightning_rgb_")) {
         int step = 1;

         try {
            step = Integer.parseInt(id.substring("builtin/lightning_rgb_".length()));
         } catch (NumberFormatException var6) {
         }

         this.hueShift = (float)step / 360.0F;
         o = resolve("fiskheroes:velocity_nine", 0);
      } else {
         o = resolve(id, 0);
      }

      if (o == null) {
         o = new JsonObject();
      }

      Map<String, JsonElement> constants = new HashMap<>();
      if (o.has("constants") && o.get("constants").isJsonObject()) {
         for (Entry<String, JsonElement> e : o.getAsJsonObject("constants").entrySet()) {
            constants.put(e.getKey(), e.getValue());
         }
      }

      if (o.has("fade")) {
         this.fade = o.get("fade").getAsInt();
      }

      if (o.get("lightning") instanceof JsonObject l) {
         this.lightning = new TrailDef.Lightning(
            color(l, "color", constants), integer(l, "density", 6, constants), num(l, "differ", 0.435F, constants), num(l, "opacity", 1.0F, constants)
         );
      }

      if (o.get("flicker") instanceof JsonObject f) {
         this.flicker = new TrailDef.Flicker(
            color(f, "color", constants),
            integer(f, "density", 16, constants),
            num(f, "frequency", 0.4F, constants),
            num(f, "length", 0.1F, constants),
            num(f, "spread", 1.0F, constants),
            num(f, "opacity", 1.0F, constants),
            bool(f, "confined", false, constants)
         );
      }

      if (o.get("blur") instanceof JsonObject b) {
         this.blur = new TrailDef.Blur(color(b, "color", constants), num(b, "opacity", 0.5F, constants));
      }

      if (o.get("particles") instanceof JsonObject p) {
         JsonElement tex = value(p, "texture", constants);
         this.particles = new TrailDef.Particles(
            tex != null ? tex.getAsString() : "",
            num(p, "motion", 0.0F, constants),
            num(p, "speed", 1.0F, constants),
            integer(p, "fade", 10, constants),
            integer(p, "density", 6, constants),
            num(p, "differ", 0.435F, constants),
            num(p, "opacity", 1.0F, constants),
            num(p, "scale", 1.0F, constants)
         );
      }
   }

   public int life() {
      return this.particles != null ? Math.max(this.fade, this.particles.fade()) : this.fade;
   }

   private static JsonObject resolve(String id, int depth) {
      if (depth > 8) {
         return null;
      } else {
         int c = id.indexOf(58);
         String ns = c < 0 ? "fiskheroes" : id.substring(0, c);
         String path = id.substring(c + 1);
         String text = HeroPackManager.readAsset(ns, "models/trails/" + path + ".json").orElse(null);
         if (text == null) {
            return null;
         } else {
            JsonObject o;
            try {
               o = LenientJson.read(text).getAsJsonObject();
            } catch (Exception var14) {
               return null;
            }

            if (!o.has("parent")) {
               return o;
            } else {
               JsonObject parent = resolve(o.get("parent").getAsString(), depth + 1);
               if (parent == null) {
                  return o;
               } else {
                  JsonObject out = parent.deepCopy();
                  out.remove("parent");

                  for (Entry<String, JsonElement> e : o.entrySet()) {
                     if (!e.getKey().equals("parent")) {
                        if (e.getValue().isJsonObject()) {
                           JsonElement var12 = out.get(e.getKey());
                           if (var12 instanceof JsonObject) {
                              JsonObject base = (JsonObject)var12;

                              for (Entry<String, JsonElement> f : e.getValue().getAsJsonObject().entrySet()) {
                                 base.add(f.getKey(), f.getValue());
                              }
                              continue;
                           }
                        }

                        out.add(e.getKey(), e.getValue());
                     }
                  }

                  return out;
               }
            }
         }
      }
   }

   private static JsonElement value(JsonObject o, String key, Map<String, JsonElement> constants) {
      JsonElement e = o.get(key);
      if (e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isString() && e.getAsString().startsWith("@")) {
         e = constants.get(e.getAsString().substring(1));
      }

      return e;
   }

   private static int color(JsonObject o, String key, Map<String, JsonElement> constants) {
      JsonElement e = value(o, key, constants);
      if (e != null && e.isJsonPrimitive()) {
         try {
            if (e.getAsJsonPrimitive().isNumber()) {
               return e.getAsInt() & 16777215;
            } else {
               String s = e.getAsString().trim();
               if (s.startsWith("0x") || s.startsWith("0X")) {
                  return (int)Long.parseLong(s.substring(2), 16) & 16777215;
               } else {
                  return s.startsWith("#") ? (int)Long.parseLong(s.substring(1), 16) & 16777215 : (int)Long.parseLong(s) & 16777215;
               }
            }
         } catch (Exception var5) {
            return 16777215;
         }
      } else {
         return 16777215;
      }
   }

   private static float num(JsonObject o, String key, float def, Map<String, JsonElement> constants) {
      JsonElement e = value(o, key, constants);

      try {
         return e == null ? def : e.getAsFloat();
      } catch (Exception var6) {
         return def;
      }
   }

   private static int integer(JsonObject o, String key, int def, Map<String, JsonElement> constants) {
      return Math.round(num(o, key, (float)def, constants));
   }

   private static boolean bool(JsonObject o, String key, boolean def, Map<String, JsonElement> constants) {
      JsonElement e = value(o, key, constants);

      try {
         return e == null ? def : e.getAsBoolean();
      } catch (Exception var6) {
         return def;
      }
   }

   public static record Blur(int color, float opacity) {
   }

   public static record Flicker(int color, int density, float frequency, float length, float spread, float opacity, boolean confined) {
   }

   public static record Lightning(int color, int density, float differ, float opacity) {
   }

   public static record Particles(String texture, float motion, float speed, int fade, int density, float differ, float opacity, float scale) {
   }
}
