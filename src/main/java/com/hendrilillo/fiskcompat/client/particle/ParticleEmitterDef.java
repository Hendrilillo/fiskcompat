package com.hendrilillo.fiskcompat.client.particle;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.js.ScriptEngines;
import com.hendrilillo.fiskcompat.util.LenientJson;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

public final class ParticleEmitterDef {
   public final String id;
   public final List<ParticleEmitterDef.Emitter> emitters;
   private static final Map<String, Optional<ParticleEmitterDef>> CACHE = new HashMap<>();
   private static final Set<String> REPORTED = new HashSet<>();
   private static ScriptObjectMirror global;

   private ParticleEmitterDef(String id, List<ParticleEmitterDef.Emitter> emitters) {
      this.id = id;
      this.emitters = emitters;
   }

   public static synchronized void clearCache() {
      CACHE.clear();
   }

   public static synchronized ParticleEmitterDef get(String id) {
      Optional<ParticleEmitterDef> c = CACHE.get(id);
      if (c != null) {
         return c.orElse(null);
      } else {
         ParticleEmitterDef def = null;

         try {
            List<ParticleEmitterDef.Emitter> list = load(id, 0);
            if (list != null && !list.isEmpty()) {
               def = new ParticleEmitterDef(id, list);
            }
         } catch (Exception var4) {
            if (REPORTED.add(id)) {
               FiskCompat.LOGGER.warn("Emisor de part\u00edculas {} no v\u00e1lido: {}", id, var4.toString());
            }
         }

         CACHE.put(id, Optional.ofNullable(def));
         return def;
      }
   }

   private static List<ParticleEmitterDef.Emitter> load(String id, int depth) throws Exception {
      if (depth > 16) {
         throw new Exception("herencia circular");
      } else {
         ResourceLocation rl = ResourceLocation.tryParse(id);
         if (rl == null) {
            return null;
         } else {
            Optional<Resource> res = Minecraft.getInstance()
               .getResourceManager()
               .getResource(rl.withPath("models/particles/emitters/" + rl.getPath() + ".json"));
            if (res.isEmpty()) {
               if (REPORTED.add(id)) {
                  FiskCompat.LOGGER.warn("No existe el emisor de part\u00edculas {}", id);
               }

               return null;
            } else {
               JsonObject json;
               try (Reader r = res.get().openAsReader()) {
                  json = LenientJson.read(r).getAsJsonObject();
               }

               List<ParticleEmitterDef.Emitter> own = new ArrayList<>();
               if (json.has("particles") && json.get("particles").isJsonArray()) {
                  for (JsonElement e : json.getAsJsonArray("particles")) {
                     if (e.isJsonObject()) {
                        try {
                           own.add(new ParticleEmitterDef.Emitter(e.getAsJsonObject()));
                        } catch (Exception var11) {
                           if (REPORTED.add(id + var11.getMessage())) {
                              FiskCompat.LOGGER.warn("Emisor {}: {}", id, var11.getMessage());
                           }
                        }
                     }
                  }
               }

               if (json.has("parent") && json.get("parent").isJsonPrimitive()) {
                  List<ParticleEmitterDef.Emitter> parent = load(json.get("parent").getAsString(), depth + 1);
                  if (parent != null && !parent.isEmpty()) {
                     List<ParticleEmitterDef.Emitter> all = new ArrayList<>(parent);
                     all.addAll(own);
                     return all;
                  }
               }

               return own;
            }
         }
      }
   }

   private static synchronized ScriptObjectMirror compile(String expr) {
      try {
         if (global == null) {
            global = ScriptEngines.newGlobal();
         }

         if (ScriptEngines.eval("(function(entity, firstPerson) { return (\n" + expr + "\n); })", "particle_condition", global) instanceof ScriptObjectMirror m
            && m.isFunction()) {
            return m;
         }
      } catch (Throwable var3) {
         FiskCompat.LOGGER.warn("No se pudo compilar la condici\u00f3n de part\u00edculas '{}': {}", expr, var3.toString());
      }

      return null;
   }

   private static float[] vec3(JsonElement e) {
      float[] out = new float[3];
      if (e != null && e.isJsonArray()) {
         JsonArray a = e.getAsJsonArray();

         for (int i = 0; i < 3 && i < a.size(); i++) {
            out[i] = a.get(i).getAsFloat();
         }
      }

      return out;
   }

   public static final class Emitter {
      public final String type;
      public final String anchor;
      public final double maxDistance;
      public final ParticleEmitterDef.PArg<Integer> amount;
      public final ParticleEmitterDef.PArg<float[]> offset;
      public final ParticleEmitterDef.PArg<float[]> motion;
      public final ParticleEmitterDef.PArg<float[]> randOffset;
      public final ParticleEmitterDef.PArg<float[]> randMotion;
      public final ParticleEmitterDef.PBool condition;
      public final ParticleEmitterDef.PBool mirror;
      public final ParticleEmitterDef.PBool lockFPYaw;

      Emitter(JsonObject o) throws Exception {
         this.type = o.has("type") ? o.get("type").getAsString() : null;
         if (this.type == null) {
            throw new Exception("part\u00edcula sin tipo");
         } else {
            this.anchor = o.has("anchor") && o.get("anchor").isJsonPrimitive() ? o.get("anchor").getAsString() : null;
            this.maxDistance = o.has("maxDistance") ? o.get("maxDistance").getAsDouble() : 64.0;
            this.amount = ParticleEmitterDef.PArg.read(o.get("amount"), 1, JsonElement::getAsInt);
            this.offset = ParticleEmitterDef.PArg.read(o.get("offset"), new float[3], ParticleEmitterDef::vec3);
            this.motion = ParticleEmitterDef.PArg.read(o.get("motion"), new float[3], ParticleEmitterDef::vec3);
            this.randOffset = ParticleEmitterDef.PArg.read(o.get("randOffset"), new float[3], ParticleEmitterDef::vec3);
            this.randMotion = ParticleEmitterDef.PArg.read(o.get("randMotion"), new float[3], ParticleEmitterDef::vec3);
            this.condition = ParticleEmitterDef.PBool.read(o.get("condition"), true);
            this.mirror = ParticleEmitterDef.PBool.read(o.get("mirror"), false);
            this.lockFPYaw = ParticleEmitterDef.PBool.read(o.get("lockFPYaw"), false);
         }
      }
   }

   public static record PArg<T>(T tp, T fp) {
      public T get(boolean firstPerson) {
         return firstPerson ? this.fp : this.tp;
      }

      static <T> ParticleEmitterDef.PArg<T> read(JsonElement e, T def, Function<JsonElement, T> reader) {
         if (e == null) {
            return new ParticleEmitterDef.PArg<>(def, def);
         } else if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            return o.has("fp") && o.has("tp")
               ? new ParticleEmitterDef.PArg<>(reader.apply(o.get("tp")), reader.apply(o.get("fp")))
               : new ParticleEmitterDef.PArg<>(def, def);
         } else {
            T v = reader.apply(e);
            return new ParticleEmitterDef.PArg<>(v, v);
         }
      }
   }

   public interface PBool {
      boolean test(JSEntity var1, boolean var2);

      static ParticleEmitterDef.PBool read(JsonElement e, boolean def) {
         if (e != null && e.isJsonPrimitive()) {
            JsonPrimitive p = e.getAsJsonPrimitive();
            if (p.isBoolean()) {
               boolean b = p.getAsBoolean();
               return (en, fp) -> b;
            } else {
               String s = p.getAsString();
               if (!s.equals("true") && !s.equals("false")) {
                  ScriptObjectMirror fn = ParticleEmitterDef.compile(s);
                  return fn == null ? (en, fp) -> false : (en, fp) -> {
                     try {
                        Object o = fn.call(null, new Object[]{en, fp});
                        boolean var10000;
                        if (o instanceof Boolean b) {
                           var10000 = b;
                        } else {
                           if (o instanceof Number n && n.doubleValue() != 0.0) {
                              return true;
                           }

                           var10000 = false;
                        }

                        return var10000;
                     } catch (Throwable var7) {
                        if (ParticleEmitterDef.REPORTED.add(s)) {
                           FiskCompat.LOGGER.warn("Error en la condici\u00f3n de part\u00edculas '{}': {}", s, var7.toString());
                        }

                        return false;
                     }
                  };
               } else {
                  boolean b = s.equals("true");
                  return (en, fp) -> b;
               }
            }
         } else {
            return (en, fp) -> def;
         }
      }
   }

   public static record Ref(String id) {
      public ParticleEmitterDef get() {
         return ParticleEmitterDef.get(this.id);
      }
   }
}
