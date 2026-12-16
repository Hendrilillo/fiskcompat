package com.hendrilillo.fiskcompat.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.util.regex.Pattern;

public final class LenientJson {
   private static final Pattern TRAILING_COMMA = Pattern.compile(",(\\s*[}\\]])");
   private static final Pattern MISSING_COMMA = Pattern.compile("([}\\]\"])(\\s*\\n\\s*)(\")");

   private LenientJson() {
   }

   public static JsonElement parse(String text) {
      try {
         JsonReader r = new JsonReader(new StringReader(text));
         r.setLenient(true);
         return JsonParser.parseReader(r);
      } catch (Exception var4) {
         try {
            return read(text);
         } catch (Exception var3) {
            return JsonNull.INSTANCE;
         }
      }
   }

   public static JsonElement read(String text) {
      try {
         return JsonParser.parseString(text);
      } catch (RuntimeException var7) {
         String fixed = text.replace("\ufeff", "");
         fixed = TRAILING_COMMA.matcher(fixed).replaceAll("$1");

         try {
            return JsonParser.parseString(fixed);
         } catch (RuntimeException var6) {
            fixed = MISSING_COMMA.matcher(fixed).replaceAll("$1,$2$3");

            try {
               return JsonParser.parseString(fixed);
            } catch (RuntimeException var5) {
               throw var7;
            }
         }
      }
   }

   public static JsonElement read(Reader reader) throws IOException {
      StringBuilder sb = new StringBuilder();
      char[] buf = new char[8192];

      int n;
      while ((n = reader.read(buf)) > 0) {
         sb.append(buf, 0, n);
      }

      return read(sb.toString());
   }

   public static int readInt(JsonElement e, int def) {
      if (e != null && e.isJsonPrimitive()) {
         try {
            if (e.getAsJsonPrimitive().isNumber()) {
               return (int)e.getAsLong();
            } else {
               String s = e.getAsString().trim();
               if (s.startsWith("0x") || s.startsWith("0X")) {
                  return (int)Long.parseLong(s.substring(2), 16);
               } else {
                  return s.startsWith("#") ? (int)Long.parseLong(s.substring(1), 16) : (int)Double.parseDouble(s);
               }
            }
         } catch (Exception var3) {
            return def;
         }
      } else {
         return def;
      }
   }
}
