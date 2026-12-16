package com.hendrilillo.fiskcompat.client.effect;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.js.Dummy;
import com.hendrilillo.fiskcompat.js.JsFunction;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import com.hendrilillo.fiskcompat.util.LenientJson;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.openjdk.nashorn.api.scripting.AbstractJSObject;
import org.openjdk.nashorn.api.scripting.JSObject;

public final class ShapeRef extends AbstractJSObject {
   public ShapeRef.Format format = ShapeRef.Format.LINES;
   public float maxAngle = 360.0F;
   public final List<ShapeRef.Entry> entries = new ArrayList<>();
   public final List<ShapeRef.Line> lines = new ArrayList<>();

   public ShapeRef(String id) {
      if (id != null && !id.equals("null")) {
         int c = id.indexOf(58);
         String ns = c < 0 ? "fiskheroes" : id.substring(0, c);
         String path = id.substring(c + 1);
         String text = HeroPackManager.readAsset(ns, "models/shapes/" + path + ".json").orElse(null);
         if (text != null) {
            try {
               JsonObject o = LenientJson.read(text).getAsJsonObject();
               if (o.has("dataFormat")) {
                  this.format = ShapeRef.Format.valueOf(o.get("dataFormat").getAsString());
               }

               if (o.has("maxAngle")) {
                  this.maxAngle = o.get("maxAngle").getAsFloat();
               }

               Random rand = new Random();

               for (JsonElement e : o.getAsJsonArray("shapes")) {
                  if (e.isJsonArray()) {
                     this.entries.add(new ShapeRef.Entry(floats(e.getAsJsonArray()), new float[3], rand.nextLong(), null, new float[]{0.5F, 0.5F}));
                  } else if (e.isJsonObject()) {
                     JsonObject s = e.getAsJsonObject();
                     if (s.has("data")) {
                        float[] rot = new float[3];
                        if (s.has("rotation")) {
                           float[] r = floats(s.getAsJsonArray("rotation"));

                           for (int i = 0; i < 3 && i < r.length; i++) {
                              rot[i] = (float)Math.toRadians((double)r[i]);
                           }
                        }

                        Float spin = null;
                        if (s.has("rotIndex")) {
                           spin = (float)Math.sin((double)(1 + s.get("rotIndex").getAsInt()));
                        }

                        if (s.has("spin")) {
                           spin = s.get("spin").getAsFloat();
                        }

                        long seed = s.has("seed") ? s.get("seed").getAsLong() : rand.nextLong();
                        float[] size = s.has("size") ? floats(s.getAsJsonArray("size")) : new float[]{0.5F, 0.5F};
                        this.entries.add(new ShapeRef.Entry(floats(s.getAsJsonArray("data")), rot, seed, spin, size));
                     }
                  }
               }
            } catch (Exception var16) {
            }
         }
      }
   }

   private static float[] floats(JsonArray a) {
      float[] out = new float[a.size()];

      for (int i = 0; i < out.length; i++) {
         out[i] = a.get(i).getAsFloat();
      }

      return out;
   }

   private static float[] vec(Object o, int n, float def) {
      float[] out = new float[n];
      Arrays.fill(out, def);
      if (o instanceof JSObject a) {
         for (int i = 0; i < n; i++) {
            if (a.getSlot(i) instanceof Number x) {
               out[i] = x.floatValue();
            }
         }
      }

      return out;
   }

   public Object getMember(String name) {
      return name.equals("bindLine")
         ? new JsFunction(
            name,
            a -> {
               if (a.length != 0 && a[0] instanceof JSObject o) {
                  ShapeRef.Line l = new ShapeRef.Line(
                     vec(o.getMember("start"), 3, 0.0F),
                     vec(o.getMember("end"), 3, 0.0F),
                     vec(o.getMember("size"), 2, 1.0F),
                     o.getMember("seed") instanceof Number n ? n.longValue() : new Random().nextLong()
                  );
                  this.lines.add(l);
                  return new Dummy("line");
               } else {
                  return null;
               }
            }
         )
         : new Dummy("shape." + name);
   }

   public static record Entry(float[] data, float[] rotation, long seed, Float spin, float[] size) {
   }

   public static enum Format {
      CIRCLES,
      LINES,
      WIREFRAME;

      private Format() {
      }
   }

   public static record Line(float[] start, float[] end, float[] size, long seed) {
   }
}
