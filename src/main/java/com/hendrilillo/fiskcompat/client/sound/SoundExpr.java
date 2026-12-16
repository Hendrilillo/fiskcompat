package com.hendrilillo.fiskcompat.client.sound;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.js.ScriptEngines;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.world.entity.Entity;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

public interface SoundExpr {
   Pattern VAR = Pattern.compile("^\\w+?:\\w+$|^\\w+?:dyn/\\w+$");
   Set<String> REPORTED = new HashSet<>();

   Object eval(Entity var1, Object var2);

   static SoundExpr constant(Object v) {
      return (e, c) -> v;
   }

   static SoundExpr read(JsonElement json, boolean bool) {
      if (json != null && !json.isJsonNull() && json.isJsonPrimitive()) {
         JsonPrimitive p = json.getAsJsonPrimitive();
         if (p.isBoolean()) {
            return constant(p.getAsBoolean());
         } else if (p.isNumber()) {
            return bool ? constant(p.getAsDouble() != 0.0) : constant(p.getAsDouble());
         } else {
            String s = p.getAsString();
            return !bool || !s.equals("true") && !s.equals("false") ? parse(s) : constant(s.equals("true"));
         }
      } else {
         return null;
      }
   }

   static SoundExpr parse(String s) {
      if (VAR.matcher(s).matches()) {
         return (e, c) -> e == null ? null : DataStore.get(e, s);
      } else {
         ScriptObjectMirror fn = compile(s);
         return fn == null ? (e, c) -> null : (e, c) -> {
            try {
               return fn.call(null, new Object[]{e == null ? null : JSEntity.of(e), c});
            } catch (Throwable var8) {
               Throwable t = var8;
               synchronized (REPORTED) {
                  if (REPORTED.add(s)) {
                     FiskCompat.LOGGER.warn("Error en una expresi\u00f3n de sonido '{}': {}", s, t.toString());
                  }

                  return null;
               }
            }
         };
      }
   }

   private static ScriptObjectMirror compile(String expr) {
      try {
         if (ScriptEngines.eval("(function(entity, context) { return (\n" + expr + "\n); })", "sound_expr", SoundExpr.Holder.global()) instanceof ScriptObjectMirror m
            && m.isFunction()) {
            return m;
         }
      } catch (Throwable var6) {
         try {
            String quoted = new Gson().toJson(expr);
            if (ScriptEngines.eval("(function(entity, context) { return eval(" + quoted + "); })", "sound_expr", SoundExpr.Holder.global()) instanceof ScriptObjectMirror m
               && m.isFunction()) {
               return m;
            }
         } catch (Throwable var5) {
            FiskCompat.LOGGER.warn("No se pudo compilar la expresi\u00f3n de sonido '{}': {}", expr, var5.toString());
         }
      }

      return null;
   }

   static boolean asBool(Object o, boolean def) {
      if (o instanceof Boolean b) {
         return b;
      } else if (o instanceof Number n) {
         return n.doubleValue() != 0.0;
      } else {
         return o instanceof String str ? Boolean.parseBoolean(str) : def;
      }
   }

   static float asFloat(Object o, float def) {
      return o instanceof Number n ? n.floatValue() : def;
   }

   public static final class Holder {
      private static ScriptObjectMirror global;

      public Holder() {
      }

      static synchronized ScriptObjectMirror global() {
         if (global == null) {
            global = ScriptEngines.newGlobal();
         }

         return global;
      }
   }
}
