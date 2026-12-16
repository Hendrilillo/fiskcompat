package com.hendrilillo.fiskcompat.client.sound;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.js.ScriptEngines;
import com.hendrilillo.fiskcompat.util.LenientJson;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.Entity;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

public final class SoundEventDef {
   public final String id;
   String parent;
   String sound;
   SoundExpr start;
   SoundExpr cont;
   SoundExpr volume;
   SoundExpr pitch;
   Boolean loop;
   Boolean scale;
   Integer delay;
   Integer fadeIn;
   Integer fadeOut;
   String overridePath;
   SoundEventDef.Override override;
   private static final Map<String, Optional<SoundEventDef>> CACHE = new HashMap<>();
   private static final Map<String, SoundEventDef.Override> FUNCS = new HashMap<>();
   private static final Set<String> REPORTED = new HashSet<>();

   private SoundEventDef(String id) {
      this.id = id;
   }

   public static synchronized void clearCache() {
      CACHE.clear();
      FUNCS.clear();
   }

   public static synchronized SoundEventDef get(String id) {
      Optional<SoundEventDef> c = CACHE.get(id);
      if (c != null) {
         return c.orElse(null);
      } else {
         SoundEventDef def = null;

         try {
            def = load(id, 0);
            if (def != null) {
               def.init();
            }
         } catch (Exception var4) {
            if (REPORTED.add(id)) {
               FiskCompat.LOGGER.warn("Evento de sonido {} no v\u00e1lido: {}", id, var4.getMessage());
            }

            def = null;
         }

         CACHE.put(id, Optional.ofNullable(def));
         return def;
      }
   }

   private static JsonObject readJson(ResourceLocation rl) throws Exception {
      Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(rl);
      if (res.isEmpty()) {
         return null;
      } else {
         JsonObject var3;
         try (Reader r = res.get().openAsReader()) {
            var3 = LenientJson.read(r).getAsJsonObject();
         }

         return var3;
      }
   }

   private static SoundEventDef load(String id, int depth) throws Exception {
      if (depth > 16) {
         throw new Exception("herencia circular");
      } else {
         ResourceLocation rl = ResourceLocation.tryParse(id);
         if (rl == null) {
            return null;
         } else {
            JsonObject json = readJson(rl.withPath("events/sounds/" + rl.getPath() + ".json"));
            if (json == null) {
               if (REPORTED.add(id)) {
                  FiskCompat.LOGGER.warn("No existe el evento de sonido {}", id);
               }

               return null;
            } else {
               SoundEventDef d = new SoundEventDef(id);
               d.read(json);
               if (d.parent != null) {
                  SoundEventDef p = load(d.parent, depth + 1);
                  if (p != null) {
                     d.inherit(p);
                  }
               }

               return d;
            }
         }
      }
   }

   private void read(JsonObject j) {
      if (j.has("parent") && j.get("parent").isJsonPrimitive()) {
         this.parent = j.get("parent").getAsString();
      }

      if (j.has("sound") && j.get("sound").isJsonPrimitive()) {
         this.sound = j.get("sound").getAsString();
      }

      if (j.has("override") && j.get("override").isJsonPrimitive()) {
         this.overridePath = j.get("override").getAsString();
      }

      if (j.has("condition")) {
         JsonElement c = j.get("condition");
         if (c.isJsonObject()) {
            this.start = c.getAsJsonObject().has("start") ? SoundExpr.read(c.getAsJsonObject().get("start"), true) : null;
            this.cont = c.getAsJsonObject().has("continue") ? SoundExpr.read(c.getAsJsonObject().get("continue"), true) : null;
            if (this.start == null) {
               this.start = SoundExpr.constant(true);
            }

            if (this.cont == null) {
               this.cont = SoundExpr.constant(true);
            }
         } else {
            this.start = this.cont = SoundExpr.read(c, true);
         }
      }

      if (j.has("volume")) {
         this.volume = SoundExpr.read(j.get("volume"), false);
      }

      if (j.has("pitch")) {
         this.pitch = SoundExpr.read(j.get("pitch"), false);
      }

      this.loop = bool(j, "loop");
      this.scale = bool(j, "scale");
      this.delay = integer(j, "delay");
      this.fadeIn = integer(j, "fadeIn");
      this.fadeOut = integer(j, "fadeOut");
   }

   private static Boolean bool(JsonObject j, String k) {
      JsonElement e = j.get(k);
      return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean() ? e.getAsBoolean() : null;
   }

   private static Integer integer(JsonObject j, String k) {
      JsonElement e = j.get(k);
      return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber() ? (int)e.getAsDouble() : null;
   }

   private void inherit(SoundEventDef p) {
      if (this.start == null) {
         this.start = p.start;
      }

      if (this.cont == null) {
         this.cont = p.cont;
      }

      if (this.volume == null) {
         this.volume = p.volume;
      }

      if (this.pitch == null) {
         this.pitch = p.pitch;
      }

      if (this.loop == null) {
         this.loop = p.loop;
      }

      if (this.scale == null) {
         this.scale = p.scale;
      }

      if (this.delay == null) {
         this.delay = p.delay;
      }

      if (this.fadeIn == null) {
         this.fadeIn = p.fadeIn;
      }

      if (this.fadeOut == null) {
         this.fadeOut = p.fadeOut;
      }

      if (this.overridePath == null) {
         this.overridePath = p.overridePath;
      }
   }

   private void init() throws Exception {
      if (this.sound != null && !this.sound.isEmpty()) {
         if (this.loop == null) {
            this.loop = false;
         }

         if (this.scale == null) {
            this.scale = true;
         }

         if (this.delay == null) {
            this.delay = 0;
         }

         if (this.fadeIn == null) {
            this.fadeIn = 0;
         }

         if (this.fadeOut == null) {
            this.fadeOut = 0;
         }

         if (this.overridePath != null) {
            this.override = loadOverride(this.overridePath);
         }
      } else {
         throw new Exception("no tiene sonido");
      }
   }

   public boolean shouldStart(Entity e, Object ctx) {
      return this.start == null || SoundExpr.asBool(this.start.eval(e, ctx), true);
   }

   public boolean shouldContinue(Entity e, Object ctx) {
      return this.cont == null || SoundExpr.asBool(this.cont.eval(e, ctx), true);
   }

   public float volume(Entity e, Object ctx) {
      return this.volume == null ? 1.0F : SoundExpr.asFloat(this.volume.eval(e, ctx), 1.0F);
   }

   public float pitch(Entity e, Object ctx) {
      return this.pitch == null ? 1.0F : SoundExpr.asFloat(this.pitch.eval(e, ctx), 1.0F);
   }

   public String sound() {
      return this.sound;
   }

   public boolean loop() {
      return this.loop;
   }

   public boolean scale() {
      return this.scale;
   }

   public int delay() {
      return this.delay;
   }

   public int fadeIn() {
      return this.fadeIn;
   }

   public int fadeOut() {
      return this.fadeOut;
   }

   public SoundEventDef.Override override() {
      return this.override;
   }

   private static SoundEventDef.Override loadOverride(String path) throws Exception {
      if (FUNCS.containsKey(path)) {
         return FUNCS.get(path);
      } else {
         ResourceLocation rl = ResourceLocation.tryParse(path);
         SoundEventDef.Override o = null;
         if (rl != null) {
            Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(rl.withPath("events/sounds/" + rl.getPath() + ".js"));
            if (res.isPresent()) {
               String src;
               try (InputStream in = res.get().open()) {
                  src = new String(in.readAllBytes(), StandardCharsets.UTF_8);
               }

               ScriptObjectMirror global = ScriptEngines.newGlobal();
               ScriptEngines.eval(src, path, global);
               if (global.get("continuePlaying") instanceof ScriptObjectMirror m && m.isFunction()) {
                  o = new SoundEventDef.Override(path, m);
               }
            }
         }

         if (o == null) {
            throw new Exception("no existe la funci\u00f3n " + path);
         } else {
            FUNCS.put(path, o);
            return o;
         }
      }
   }

   public static final class Override {
      private final String id;
      private final ScriptObjectMirror fn;

      Override(String id, ScriptObjectMirror fn) {
         this.id = id;
         this.fn = fn;
      }

      public boolean continuePlaying(Entity e, Object jsSound) {
         try {
            return SoundExpr.asBool(this.fn.call(null, new Object[]{JSEntity.of(e), jsSound}), false);
         } catch (Throwable var4) {
            if (SoundEventDef.REPORTED.add("func " + this.id)) {
               FiskCompat.LOGGER.warn("Error en {}: {}", this.id, var4.toString());
            }

            return false;
         }
      }
   }
}
