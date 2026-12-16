package com.hendrilillo.fiskcompat.js;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.dev.AutoTest;
import java.util.ArrayList;
import java.util.List;
import javax.script.Compilable;
import javax.script.ScriptException;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

public final class ScriptRepair {
   private static final int MAX_FIXES = 40;

   private ScriptRepair() {
   }

   public static Object eval(String src, String fileName, ScriptObjectMirror global) throws ScriptException {
      try {
         return ScriptEngines.eval(ScriptGuard.apply(src, fileName, global), fileName, global);
      } catch (ScriptException var9) {
         if (!isSyntaxError(src)) {
            throw var9;
         } else {
            List<String> applied = new ArrayList<>();
            String fixed = normalize(src);
            if (!fixed.equals(src)) {
               applied.add("caracteres raros");
            }

            for (int i = 0; i < 40; i++) {
               ScriptException err = syntaxError(fixed);
               if (err == null) {
                  Object r = ScriptEngines.eval(ScriptGuard.apply(fixed, fileName, global), fileName, global);
                  FiskCompat.LOGGER.info("[FiskCompat] {} arreglado automáticamente ({})", fileName, String.join(", ", applied));
                  AutoFix.note(AutoFix.Kind.SYNTAX_FIXED, fileName + ": " + String.join(", ", applied), AutoFix.current(fileName));
                  return r;
               }

               String next = fixOnce(fixed, err, applied);
               if (next == null || next.equals(fixed)) {
                  FiskCompat.LOGGER.debug("[FiskCompat] No se pudo arreglar {} ({}): {}", new Object[]{fileName, applied, err.getMessage()});
                  if (AutoTest.ENABLED) {
                     FiskCompat.LOGGER.info("[autotest] reparación de {} parada en: {} tras {}", new Object[]{fileName, err.getMessage(), applied});
                  }
                  break;
               }

               fixed = next;
            }

            throw var9;
         }
      }
   }

   private static boolean isSyntaxError(String src) {
      return syntaxError(src) != null;
   }

   private static ScriptException syntaxError(String src) {
      try {
         ((Compilable)ScriptEngines.get()).compile(src);
         return null;
      } catch (ScriptException var2) {
         return var2;
      }
   }

   private static String normalize(String s) {
      StringBuilder out = new StringBuilder(s.length());
      char quote = 0;
      boolean lineComment = false;
      boolean blockComment = false;

      for (int i = 0; i < s.length(); i++) {
         char c = s.charAt(i);
         char n = i + 1 < s.length() ? s.charAt(i + 1) : 0;
         if (c != '\ufeff' && c != 8203) {
            if (c == 160 || c == 8199 || c == 8239) {
               c = ' ';
            }

            if (lineComment) {
               if (c == '\n') {
                  lineComment = false;
               }
            } else if (blockComment) {
               if (c == '*' && n == '/') {
                  out.append("*/");
                  i++;
                  blockComment = false;
                  continue;
               }
            } else if (quote != 0) {
               if (c == '\\' && n != 0) {
                  out.append(c).append(n);
                  i++;
                  continue;
               }

               if (quote != '"' || c != 8220 && c != 8221) {
                  if (quote == '\'' && (c == 8216 || c == 8217)) {
                     c = '\'';
                  }
               } else {
                  c = '"';
               }

               if (c == quote) {
                  quote = 0;
               }
            } else if (c == '/' && n == '/') {
               lineComment = true;
            } else if (c == '/' && n == '*') {
               blockComment = true;
            } else if (c == '"' || c == '\'') {
               quote = c;
            } else if (c == 8220 || c == 8221) {
               c = '"';
               quote = c;
            } else if (c == 8216 || c == 8217) {
               c = '\'';
               quote = c;
            }

            out.append(c);
         }
      }

      return out.toString();
   }

   private static String fixOnce(String src, ScriptException e, List<String> applied) {
      String msg = e.getMessage() == null ? "" : e.getMessage();
      if (!msg.contains("<eof>") && !msg.contains("found eof")) {
         int pos = offset(src, e.getLineNumber(), e.getColumnNumber());
         if (pos >= 0 && pos < src.length()) {
            char c = src.charAt(pos);
            int prev = prevCode(src, pos - 1);
            if (c != ',' || prev >= 0 && ",;{(".indexOf(src.charAt(prev)) < 0) {
               if ((c == ')' || c == ']') && prev >= 0 && src.charAt(prev) == ',') {
                  applied.add("coma final (línea " + e.getLineNumber() + ")");
                  return src.substring(0, prev) + " " + src.substring(prev + 1);
               } else if (c == ';' && prev >= 0 && src.charAt(prev) == ',') {
                  applied.add("coma antes de ; (línea " + e.getLineNumber() + ")");
                  return src.substring(0, prev) + " " + src.substring(prev + 1);
               } else if (c == ';' && prev >= 0 && "{[(".indexOf(src.charAt(prev)) >= 0) {
                  applied.add("punto y coma de más (línea " + e.getLineNumber() + ")");
                  return src.substring(0, pos) + " " + src.substring(pos + 1);
               } else if (c == '}' && msg.contains("Expected") && nextCode(src, pos + 1) < 0) {
                  applied.add("llave de más al final");
                  return src.substring(0, pos) + " " + src.substring(pos + 1);
               } else {
                  return null;
               }
            } else {
               applied.add("coma de más (línea " + e.getLineNumber() + ")");
               return src.substring(0, pos) + " " + src.substring(pos + 1);
            }
         } else {
            return null;
         }
      } else {
         int open = 0;

         for (char ch : stripStrings(src).toCharArray()) {
            if (ch == '{') {
               open++;
            } else if (ch == '}') {
               open--;
            }
         }

         if (open > 0 && open < 5) {
            applied.add("faltaban " + open + " llaves al final");
            return src + "\n" + "}".repeat(open) + "\n";
         } else {
            return null;
         }
      }
   }

   private static int offset(String src, int line, int col) {
      if (line < 1) {
         return -1;
      } else {
         int p = 0;

         for (int l = 1; l < line; l++) {
            p = src.indexOf(10, p);
            if (p < 0) {
               return -1;
            }

            p++;
         }

         return p + Math.max(col, 0);
      }
   }

   private static int prevCode(String s, int i) {
      while (i >= 0 && Character.isWhitespace(s.charAt(i))) {
         i--;
      }

      return i;
   }

   private static int nextCode(String s, int i) {
      while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
         i++;
      }

      return i < s.length() ? i : -1;
   }

   private static String stripStrings(String s) {
      StringBuilder out = new StringBuilder();
      char quote = 0;
      boolean line = false;
      boolean block = false;

      for (int i = 0; i < s.length(); i++) {
         char c = s.charAt(i);
         char n = i + 1 < s.length() ? s.charAt(i + 1) : 0;
         if (line) {
            if (c == '\n') {
               line = false;
            }
         } else if (block) {
            if (c == '*' && n == '/') {
               block = false;
               i++;
            }
         } else if (quote != 0) {
            if (c == '\\') {
               i++;
            } else if (c == quote) {
               quote = 0;
            }
         } else if (c == '/' && n == '/') {
            line = true;
         } else if (c == '/' && n == '*') {
            block = true;
         } else if (c != '"' && c != '\'' && c != '`') {
            out.append(c);
         } else {
            quote = c;
         }
      }

      return out.toString();
   }
}
