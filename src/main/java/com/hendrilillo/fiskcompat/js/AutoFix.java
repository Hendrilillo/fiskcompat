package com.hendrilillo.fiskcompat.js;

import com.hendrilillo.fiskcompat.pack.HeroPack;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Registro de todo lo que el mod ha arreglado solo (y de lo que no ha podido) en los heropacks, por heropack. Lo
 * enseña la pantalla "Informe" del instalador de heropacks.
 */
public final class AutoFix {
   private AutoFix() {
   }

   public enum Kind {
      /** Script con errores de escritura, arreglado al cargar. */
      SYNTAX_FIXED(true),
      /** Script que usa funciones que el mod no conoce: protegidas. */
      GUARDED(true),
      /** Traje o aspecto que falló a medias: se usa lo que cargó. */
      PARTIAL_LOAD(true),
      /** Función aprendida de un error: se protegerá en la siguiente carga. */
      LEARNED(true),
      /** Función que no existe en el mod y un traje ha llamado (no hace nada). */
      MISSING_FUNCTION(false),
      /** Cosa de Fisk sin programar todavía (habilidad, efecto, modificador...). */
      UNIMPLEMENTED(false),
      /** Error de un script durante el juego. */
      RUNTIME_ERROR(false),
      /** Traje o aspecto que no se pudo cargar. */
      LOAD_FAILED(false);

      /** true = arreglado solo; false = pendiente (funciona a medias o no funciona). */
      public final boolean fixed;

      Kind(boolean fixed) {
         this.fixed = fixed;
      }
   }

   public static final String GENERAL = "";
   /** dominio del heropack → tipo → texto → veces */
   private static final Map<String, Map<Kind, Map<String, Integer>>> NOTES = new TreeMap<>();
   private static final int MAX_PER_KIND = 300;

   public static synchronized void note(Kind kind, String text, String pack) {
      Map<String, Integer> m = NOTES.computeIfAbsent(pack == null ? GENERAL : pack, k -> new EnumMap<>(Kind.class)).computeIfAbsent(kind, k -> new LinkedHashMap<>());
      if (m.size() < MAX_PER_KIND || m.containsKey(text)) {
         m.merge(text, 1, Integer::sum);
      }
   }

   /** Al recargar los heropacks se empieza de cero. */
   public static synchronized void clear() {
      NOTES.clear();
   }

   public static synchronized Map<String, Map<Kind, Map<String, Integer>>> snapshot() {
      Map<String, Map<Kind, Map<String, Integer>>> out = new TreeMap<>();
      NOTES.forEach((p, kinds) -> {
         Map<Kind, Map<String, Integer>> k2 = new EnumMap<>(Kind.class);
         kinds.forEach((k, m) -> k2.put(k, new LinkedHashMap<>(m)));
         out.put(p, k2);
      });
      return out;
   }

   public static synchronized int count(String pack, boolean fixed) {
      int n = 0;
      Map<Kind, Map<String, Integer>> kinds = NOTES.get(pack);
      if (kinds != null) {
         for (Map.Entry<Kind, Map<String, Integer>> e : kinds.entrySet()) {
            if (e.getKey().fixed == fixed) {
               n += e.getValue().size();
            }
         }
      }

      return n;
   }

   /** El dominio del heropack de un script ("sind:mark50.js" → "sind"). */
   public static String current(String fileName) {
      return packOf(fileName);
   }

   /** El dominio con el que empieza un texto como "sind:mark50 tickHandler". */
   public static String packOf(String where) {
      if (where == null) {
         return GENERAL;
      } else {
         int c = where.indexOf(':');
         if (c <= 0) {
            return GENERAL;
         } else {
            String d = where.substring(0, c);
            int sp = d.lastIndexOf(' ');
            if (sp >= 0) {
               d = d.substring(sp + 1);
            }

            return d.matches("[a-z0-9_.-]+") ? d : GENERAL;
         }
      }
   }

   /** El nombre de un heropack por su dominio (para enseñarlo). */
   public static String packName(String domain) {
      if (domain.isEmpty()) {
         return "General";
      } else {
         for (HeroPack p : HeroPackManager.packs()) {
            if (p.namespaces().contains(domain) || p.domain().equals(domain)) {
               try {
                  return p.info().has("name") ? p.info().get("name").getAsString().replaceAll("[§&][0-9a-fk-or]", "") : domain;
               } catch (Exception var4) {
                  return domain;
               }
            }
         }

         return domain;
      }
   }

   /** El informe en texto (para guardarlo en un archivo). */
   public static List<String> report() {
      List<String> out = new ArrayList<>();
      Map<String, Map<Kind, Map<String, Integer>>> snap = snapshot();
      if (snap.isEmpty()) {
         out.add("Sin nada que contar: todos los heropacks han cargado sin arreglos.");
         return out;
      } else {
         snap.forEach((pack, kinds) -> {
            out.add("== " + packName(pack) + (pack.isEmpty() ? "" : " [" + pack + "]") + " ==");
            kinds.forEach((kind, texts) -> {
               out.add("  " + title(kind) + " (" + texts.size() + ")");
               List<String> lines = new ArrayList<>(texts.keySet());
               Collections.sort(lines);

               for (String l : lines) {
                  out.add("    - " + l);
               }
            });
            out.add("");
         });
         return out;
      }
   }

   public static String title(Kind k) {
      return switch (k) {
         case SYNTAX_FIXED -> "Scripts mal escritos, arreglados solos";
         case GUARDED -> "Scripts con funciones desconocidas, protegidas";
         case PARTIAL_LOAD -> "Trajes que fallaron a medias (se usa lo que cargó)";
         case LEARNED -> "Funciones aprendidas de un error (se protegen en la siguiente carga)";
         case MISSING_FUNCTION -> "Funciones que el mod no tiene (no hacen nada)";
         case UNIMPLEMENTED -> "Cosas de Fisk sin programar todavía";
         case RUNTIME_ERROR -> "Errores de scripts durante el juego";
         case LOAD_FAILED -> "No se pudo cargar";
      };
   }
}
