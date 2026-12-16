package com.hendrilillo.fiskcompat.client.particle;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import com.hendrilillo.fiskcompat.util.LenientJson;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.util.RandomSource;

public final class CloudDef {
   private static final Pattern EXPR = Pattern.compile("(red|green|blue) *([+\\-*/]) *(.+)");
   private static final Map<String, CloudDef> CACHE = new HashMap<>();
   final float[][] data = new float[3][4];
   final int[] link = new int[]{0, 1, 2};
   final int[] from = new int[]{-1, -1, -1};
   final char[] op = new char[3];
   final float[] operand = new float[3];
   public int fade = 10;

   public CloudDef() {
   }

   public static synchronized CloudDef get(String id) {
      return CACHE.computeIfAbsent(id, CloudDef::load);
   }

   private static CloudDef load(String id) {
      CloudDef d = new CloudDef();
      String ns = id.contains(":") ? id.substring(0, id.indexOf(58)) : "fiskheroes";
      String path = id.substring(id.indexOf(58) + 1);

      try {
         String text = HeroPackManager.readAsset(ns, "models/clouds/" + path + ".json").orElse(null);
         if (text == null) {
            for (int i = 0; i < 3; i++) {
               d.data[i] = new float[]{1.0F, 0.0F, 1.0F, 0.0F};
            }

            return d;
         }

         JsonObject o = LenientJson.read(text).getAsJsonObject();
         if (o.has("parent")) {
            CloudDef parent = get(o.get("parent").getAsString());

            for (int i = 0; i < 3; i++) {
               d.data[i] = (float[])parent.data[i].clone();
               d.link[i] = parent.link[i];
               d.from[i] = parent.from[i];
               d.op[i] = parent.op[i];
               d.operand[i] = parent.operand[i];
            }

            d.fade = parent.fade;
         }

         if (o.has("fade")) {
            d.fade = o.get("fade").getAsInt();
         }

         if (o.has("color") && o.get("color").isJsonObject()) {
            d.readColor(o.getAsJsonObject("color"));
         }
      } catch (Exception var8) {
         FiskCompat.LOGGER.warn("Nube de part\u00edculas {} mal escrita: {}", id, var8.toString());
      }

      return d;
   }

   private static float[] hex(JsonElement e) {
      if (e.isJsonArray()) {
         JsonArray a = e.getAsJsonArray();
         return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
      } else {
         String s = e.getAsString();
         int v = Integer.decode(s.startsWith("#") ? "0x" + s.substring(1) : s);
         return new float[]{(float)(v >> 16 & 0xFF) / 255.0F, (float)(v >> 8 & 0xFF) / 255.0F, (float)(v & 0xFF) / 255.0F};
      }
   }

   private void readColor(JsonObject c) {
      if (c.has("start") || c.has("end")) {
         float[] s = c.has("start") ? hex(c.get("start")) : hex(c.get("end"));
         float[] e = c.has("end") ? hex(c.get("end")) : s;

         for (int i = 0; i < 3; i++) {
            this.data[i] = new float[]{s[i], 0.0F, e[i], 0.0F};
         }
      }

      if (c.has("base") || c.has("rand")) {
         float[] b = c.has("base") ? hex(c.get("base")) : new float[3];
         float[] r = c.has("rand") ? hex(c.get("rand")) : new float[3];

         for (int i = 0; i < 3; i++) {
            this.data[i] = new float[]{b[i], r[i], b[i], r[i]};
         }
      }

      for (Entry<String, JsonElement> en : c.entrySet()) {
         String k = en.getKey();
         if (!k.matches("start|end|base|rand")) {
            int mask = 0;

            for (String ch : k.split(",")) {
               String var10 = ch.trim();

               mask |= switch (var10) {
                  case "red" -> 1;
                  case "green" -> 2;
                  case "blue" -> 4;
                  default -> 0;
               };
            }

            int l = mask == 6 ? 1 : (mask == 7 || mask == 5 || mask == 3 ? 0 : (mask == 4 ? 2 : Integer.highestOneBit(Math.max(mask, 1)) - 1));

            for (int i = 0; i < 3; i++) {
               if ((mask >> i & 1) != 0) {
                  this.readChannel(i, en.getValue());
                  this.link[i] = l;
               }
            }
         }
      }
   }

   private void readChannel(int i, JsonElement v) {
      this.from[i] = -1;
      if (v.isJsonPrimitive() && v.getAsJsonPrimitive().isNumber()) {
         float f = v.getAsFloat();
         this.data[i] = new float[]{f, 0.0F, f, 0.0F};
      } else if (v.isJsonPrimitive()) {
         Matcher m = EXPR.matcher(v.getAsString().trim());
         if (m.matches()) {
            int[] var10000 = this.from;
            String b = m.group(1);

            var10000[i] = switch (b) {
               case "green" -> 1;
               case "blue" -> 2;
               default -> 0;
            };
            this.op[i] = m.group(2).charAt(0);
            this.operand[i] = Float.parseFloat(m.group(3).trim());
         }
      } else if (v.isJsonObject()) {
         JsonObject o = v.getAsJsonObject();
         if (!o.has("start") && !o.has("end")) {
            float b = o.has("base") ? o.get("base").getAsFloat() : 0.0F;
            float r = o.has("rand") ? o.get("rand").getAsFloat() : 0.0F;
            this.data[i] = new float[]{b, r, b, r};
         } else {
            float[] s = pair(o.has("start") ? o.get("start") : o.get("end"));
            float[] e = pair(o.has("end") ? o.get("end") : o.get("start"));
            this.data[i] = new float[]{s[0], s[1], e[0], e[1]};
         }
      }
   }

   private static float[] pair(JsonElement e) {
      if (e.isJsonPrimitive()) {
         return new float[]{e.getAsFloat(), 0.0F};
      } else {
         JsonObject o = e.getAsJsonObject();
         return new float[]{o.has("base") ? o.get("base").getAsFloat() : 0.0F, o.has("rand") ? o.get("rand").getAsFloat() : 0.0F};
      }
   }

   public float[][] roll(RandomSource rand) {
      float[] r = new float[]{rand.nextFloat(), rand.nextFloat(), rand.nextFloat()};
      float[][] out = new float[2][3];

      for (int i = 0; i < 3; i++) {
         int src = this.from[i] >= 0 ? this.from[i] : i;

         for (int j = 0; j < 2; j++) {
            float v = this.data[src][j * 2] + this.data[src][j * 2 + 1] * r[this.link[src]];
            if (this.from[i] >= 0) {
               v = switch (this.op[i]) {
                  case '*' -> v * this.operand[i];
                  case '-' -> v - this.operand[i];
                  case '/' -> v / this.operand[i];
                  default -> v + this.operand[i];
               };
            }

            out[j][i] = Math.max(0.0F, Math.min(1.0F, v));
         }
      }

      return out;
   }

   public static CloudDef ref(String id) {
      return get(id);
   }

   static float curveCrests(float f) {
      return (float)Math.sin((double)f * Math.PI / 2.0);
   }

   static RandomSource random() {
      return RandomSource.create();
   }
}
