package com.hendrilillo.fiskcompat.js;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ArrowFunctionConverter {
   private static final Pattern ARROW = Pattern.compile("(?:\\(\\s*((?:[\\w$]+\\s*(?:,\\s*[\\w$]+\\s*)*)?)\\)|(?<![\\w$.])([A-Za-z_$][\\w$]*))\\s*=>");

   private ArrowFunctionConverter() {
   }

   public static String convert(String src) {
      if (!src.contains("=>")) {
         return src;
      } else {
         int from = 0;

         while (true) {
            Matcher m = ARROW.matcher(src);

            int start;
            for (start = -1; m.find(from); from = m.end()) {
               if (isCode(src, m.start())) {
                  start = m.start();
                  break;
               }
            }

            if (start < 0) {
               return src;
            }

            String params = (m.group(1) != null ? m.group(1) : m.group(2)).trim();
            int after = m.end();
            int bodyStart = skipWs(src, after);
            if (bodyStart < src.length() && src.charAt(bodyStart) == '{') {
               src = src.substring(0, start) + "function(" + params + ") " + src.substring(bodyStart);
            } else {
               int end = expressionEnd(src, bodyStart);
               String expr = src.substring(bodyStart, end).trim();
               src = src.substring(0, start) + "function(" + params + ") { return " + expr + "; }" + src.substring(end);
            }

            from = start;
         }
      }
   }

   private static int skipWs(String s, int i) {
      while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
         i++;
      }

      return i;
   }

   private static boolean isCode(String s, int pos) {
      int i = 0;

      while (i < pos) {
         char c = s.charAt(i);
         if (c != '"' && c != '\'' && c != '`') {
            if (c == '/' && i + 1 < s.length()) {
               char n = s.charAt(i + 1);
               if (n == '/') {
                  int e = s.indexOf(10, i);
                  if (e < 0) {
                     e = s.length();
                  }

                  if (e > pos) {
                     return false;
                  }

                  i = e;
                  continue;
               }

               if (n == '*') {
                  int ex = s.indexOf("*/", i + 2);
                  ex = ex < 0 ? s.length() : ex + 2;
                  if (ex > pos) {
                     return false;
                  }

                  i = ex;
                  continue;
               }
            }

            i++;
         } else {
            i = skipString(s, i);
            if (i > pos) {
               return false;
            }
         }
      }

      return true;
   }

   private static int skipString(String s, int i) {
      char q = s.charAt(i++);

      while (i < s.length()) {
         char c = s.charAt(i);
         if (c == '\\') {
            i += 2;
         } else {
            i++;
            if (c == q) {
               break;
            }
         }
      }

      return i;
   }

   private static boolean isOperatorChar(char c) {
      return "+-*/%&|^!=<>?:.,(".indexOf(c) >= 0;
   }

   private static int expressionEnd(String s, int i) {
      int depth = 0;

      while (i < s.length()) {
         char c = s.charAt(i);
         if (c == '"' || c == '\'' || c == '`') {
            i = skipString(s, i);
         } else if (c != '/' || i + 1 >= s.length() || s.charAt(i + 1) != '/' && s.charAt(i + 1) != '*') {
            if (c == '(' || c == '[' || c == '{') {
               depth++;
            } else if (c != ')' && c != ']' && c != '}') {
               if (depth == 0 && (c == ',' || c == ';')) {
                  return i;
               }

               if (depth == 0 && c == '\n') {
                  int prev = i - 1;

                  while (prev >= 0 && Character.isWhitespace(s.charAt(prev))) {
                     prev--;
                  }

                  int next = skipWs(s, i);
                  boolean continues = prev >= 0 && isOperatorChar(s.charAt(prev))
                     || next < s.length() && isOperatorChar(s.charAt(next)) && s.charAt(next) != '(';
                  if (!continues) {
                     return i;
                  }
               }
            } else {
               if (depth == 0) {
                  return i;
               }

               depth--;
            }

            i++;
         } else {
            if (depth == 0) {
               return i;
            }

            if (s.charAt(i + 1) == '/') {
               int e = s.indexOf(10, i);
               i = e < 0 ? s.length() : e;
            } else {
               int e = s.indexOf("*/", i + 2);
               i = e < 0 ? s.length() : e + 2;
            }
         }
      }

      return i;
   }
}
