package com.hendrilillo.fiskcompat.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.pack.HeroPack;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import com.hendrilillo.fiskcompat.util.LenientJson;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public final class DataVars {
   private static final Map<String, DataVars.Var> VARS = new HashMap<>();

   private DataVars() {
   }

   public static synchronized void load() {
      VARS.clear();

      try (InputStream in = DataVars.class.getResourceAsStream("/data/fiskcompat/fiskheroes_vars.json")) {
         JsonObject json = LenientJson.read(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();

         for (String key : json.keySet()) {
            JsonObject o = json.getAsJsonObject(key);
            DataVars.Type type = DataVars.Type.valueOf(o.get("type").getAsString());
            Object def = convert(type, o.get("default"));
            VARS.put("fiskheroes:" + key, new DataVars.Var("fiskheroes:" + key, type, def, o.get("interp").getAsBoolean(), false));
         }
      } catch (Exception var16) {
         FiskCompat.LOGGER.error("No se pudo leer la tabla de variables de Fisk", var16);
      }

      VARS.put("fiskcompat:crawl_side", new DataVars.Var("fiskcompat:crawl_side", DataVars.Type.BYTE, (byte)1, false, true));
      VARS.put("fiskcompat:tentacles_anchored", new DataVars.Var("fiskcompat:tentacles_anchored", DataVars.Type.INTEGER, 0, false, true));
      VARS.put("fiskcompat:eternium_weakness", new DataVars.Var("fiskcompat:eternium_weakness", DataVars.Type.INTEGER, 0, false, false));
      VARS.put("fiskcompat:suit_locked", new DataVars.Var("fiskcompat:suit_locked", DataVars.Type.BOOLEAN, false, false, false));

      for (HeroPack pack : HeroPackManager.packs()) {
         if (pack.info().has("dataVars")) {
            JsonObject vars = pack.info().getAsJsonObject("dataVars");

            for (String key : vars.keySet()) {
               JsonElement e = vars.get(key);
               boolean reset = false;
               String typeName;
               if (e.isJsonObject()) {
                  typeName = e.getAsJsonObject().get("type").getAsString();
                  reset = e.getAsJsonObject().has("resetWithoutSuit") && e.getAsJsonObject().get("resetWithoutSuit").getAsBoolean();
               } else {
                  typeName = e.getAsString();
               }

               boolean interp = typeName.endsWith("_INTERP");

               DataVars.Type type;
               try {
                  type = DataVars.Type.valueOf(typeName.replace("_INTERP", ""));
               } catch (IllegalArgumentException var13) {
                  type = DataVars.Type.FLOAT;
               }

               String name = pack.domain() + ":dyn/" + key;
               JsonElement def = e.isJsonObject() ? e.getAsJsonObject().get("default") : null;
               Object defVal = def != null ? convert(type, def) : (type == DataVars.Type.STRING ? null : convert(type, null));
               VARS.put(name, new DataVars.Var(name, type, defVal, interp, reset));
            }
         }
      }
   }

   private static Object convert(DataVars.Type type, JsonElement e) {
      boolean n = e == null || e.isJsonNull();

      return switch (type) {
         case BOOLEAN -> !n && e.getAsBoolean();
         case BYTE -> n ? 0 : e.getAsByte();
         case SHORT -> n ? 0 : e.getAsShort();
         case INTEGER -> n ? 0 : e.getAsInt();
         case LONG -> n ? 0L : e.getAsLong();
         case FLOAT -> n ? 0.0F : e.getAsFloat();
         case DOUBLE -> n ? 0.0 : e.getAsDouble();
         case STRING -> n ? "" : e.getAsString();
         case OBJECT -> null;
      };
   }

   public static Object coerce(String name, Object value) {
      DataVars.Var var = VARS.get(name);
      DataVars.Type type = var != null ? var.type() : null;
      if (value instanceof Boolean b && type == null) {
         return b;
      }

      if (type == null) {
         if (!(value instanceof Number n)) {
            if (value instanceof CharSequence) {
               return value.toString();
            } else {
               return value instanceof Boolean ? value : null;
            }
         } else {
            return n.doubleValue() == Math.rint(n.doubleValue()) && !(value instanceof Float) && !(value instanceof Double)
               ? (double)n.intValue()
               : n.doubleValue();
         }
      } else {
         double d = value instanceof Number n ? n.doubleValue() : (value instanceof Boolean b ? (double)(b ? 1 : 0) : 0.0);

         return switch (type) {
            case BOOLEAN -> value instanceof Boolean b ? b : d != 0.0;
            case BYTE -> (byte)((int)d);
            case SHORT -> (short)((int)d);
            case INTEGER -> (int)d;
            case LONG -> (long)d;
            case FLOAT -> (float)d;
            case DOUBLE -> d;
            case STRING -> value == null ? "" : value.toString();
            case OBJECT -> value;
         };
      }
   }

   public static DataVars.Var get(String name) {
      return VARS.get(name);
   }

   public static boolean isNullable(String name) {
      DataVars.Var v = VARS.get(name);
      return v != null && (v.type == DataVars.Type.OBJECT || v.type == DataVars.Type.STRING);
   }

   public static boolean isObject(String name) {
      DataVars.Var v = VARS.get(name);
      return v != null && v.type == DataVars.Type.OBJECT;
   }

   public static Object defaultValue(String name) {
      DataVars.Var v = VARS.get(name);
      if (v == null) {
         return 0;
      } else if (v.type != DataVars.Type.OBJECT && v.type != DataVars.Type.STRING) {
         return v.defaultValue == null ? 0 : v.defaultValue;
      } else {
         return v.defaultValue;
      }
   }

   public static enum Type {
      BOOLEAN,
      BYTE,
      SHORT,
      INTEGER,
      LONG,
      FLOAT,
      DOUBLE,
      STRING,
      OBJECT;

      private Type() {
      }
   }

   public static record Var(String name, DataVars.Type type, Object defaultValue, boolean interpolated, boolean resetWithoutSuit) {
   }
}
