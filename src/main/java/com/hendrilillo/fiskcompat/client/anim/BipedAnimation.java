package com.hendrilillo.fiskcompat.client.anim;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.effect.EffectObject;
import com.hendrilillo.fiskcompat.client.model.ModelResource;
import com.hendrilillo.fiskcompat.fsk.FskScript;
import com.hendrilillo.fiskcompat.js.Dummy;
import com.hendrilillo.fiskcompat.js.JsFunction;
import com.hendrilillo.fiskcompat.util.LenientJson;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.openjdk.nashorn.api.scripting.AbstractJSObject;
import org.openjdk.nashorn.api.scripting.JSObject;

public final class BipedAnimation extends AbstractJSObject {
   private static final Map<String, Optional<FskScript>> CACHE = new ConcurrentHashMap<>();
   public final String path;
   Object dataFunc;
   Object condition;
   public double priority;

   public BipedAnimation(String path) {
      this.path = path;
   }

   public static void clearCache() {
      CACHE.clear();
   }

   public Object getMember(String name) {
      return switch (name) {
         case "setData" -> new JsFunction("setData", a -> {
         this.dataFunc = a[0];
         return this;
      });
         case "setCondition" -> new JsFunction("setCondition", a -> {
         this.condition = a[0];
         return this;
      });
         case "priority" -> this.priority;
         default -> new Dummy("animation." + name);
      };
   }

   public void setMember(String name, Object value) {
      if (name.equals("priority")) {
         this.priority = EffectObject.num(value);
      }
   }

   public double[] data(JSEntity js) {
      double[] data = new double[32];
      if (this.dataFunc instanceof JSObject f && f.isFunction()) {
         try {
            f.call(null, new Object[]{js, new ModelResource.DataLoader(data)});
         } catch (Throwable var5) {
         }
      }

      return data;
   }

   public FskScript script() {
      return CACHE.computeIfAbsent(this.path, p -> Optional.ofNullable(load(p))).orElse(null);
   }

   private static String read(String id, String ext) {
      int c = id.indexOf(58);
      String ns = c < 0 ? "fiskheroes" : id.substring(0, c);
      String p = c < 0 ? id : id.substring(c + 1);
      if (!p.endsWith(ext)) {
         p = p + ext;
      }

      ResourceLocation rl = ResourceLocation.tryBuild(ns, "models/animations/" + p);
      if (rl == null) {
         return null;
      } else {
         Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(rl);
         if (res.isEmpty()) {
            return null;
         } else {
            try {
               String var8;
               try (InputStream in = res.get().open()) {
                  var8 = new String(in.readAllBytes(), StandardCharsets.UTF_8);
               }

               return var8;
            } catch (Exception var12) {
               return null;
            }
         }
      }
   }

   public static FskScript load(String id) {
      if (id.endsWith(".anim.json")) {
         String json = read(id, "");
         if (json == null) {
            return null;
         } else {
            StringBuilder sb = new StringBuilder();
            JsonObject o = LenientJson.read(json).getAsJsonObject();

            for (JsonElement in : o.getAsJsonArray("inputs")) {
               String src = read(in.getAsString(), ".fsk");
               if (src != null) {
                  sb.append(src).append('\n');
               }
            }

            return FskScript.compile(sb.toString());
         }
      } else {
         String src = read(id, ".fsk");
         return src == null ? null : FskScript.compile(src);
      }
   }
}
