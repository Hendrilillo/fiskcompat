package com.hendrilillo.fiskcompat.hero;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.js.JsFunction;
import com.hendrilillo.fiskcompat.js.ScriptLoader;
import com.hendrilillo.fiskcompat.pack.HeroPackManager;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

public final class HeroRegistry {
   public static final ScriptLoader DATA = new ScriptLoader("data/heroes/");
   private static final Map<String, HeroDefinition> HEROES = new LinkedHashMap<>();
   private static final Map<String, String> ERRORS = new LinkedHashMap<>();

   private HeroRegistry() {
   }

   public static synchronized void loadAll() {
      HEROES.clear();
      ERRORS.clear();
      long t = System.currentTimeMillis();

      for (String file : HeroPackManager.listAssets(DATA.dir())) {
         if (file.endsWith(".js")) {
            String id = file.substring(0, file.length() - 3);
            if (!id.contains(":external/")) {
               load(id);
            }
         }
      }

      FiskCompat.LOGGER
         .info("FiskCompat: {} héroes cargados, {} con errores ({} ms)", new Object[]{HEROES.size(), ERRORS.size(), System.currentTimeMillis() - t});
   }

   private static void load(String id) {
      try {
         ScriptObjectMirror global = DATA.load(id, HeroRegistry.PackGlobals::bind);
         HeroDefinition hero = new HeroDefinition(id);
         if (global.get("init") instanceof ScriptObjectMirror f && f.isFunction()) {
            try {
               f.call(null, new Object[]{hero});
            } catch (Throwable var7) {
               if (!hero.hasAnyPiece()) {
                  throw var7;
               }

               String msg = var7.getMessage() != null ? var7.getMessage() : var7.toString();
               ERRORS.put(id, msg);
               FiskCompat.LOGGER.warn("El héroe {} falló a medias al cargar ({}); se usa lo que llegó a cargar", id, msg);
               com.hendrilillo.fiskcompat.js.AutoFix.note(com.hendrilillo.fiskcompat.js.AutoFix.Kind.PARTIAL_LOAD, id + ": " + msg.split("\n")[0], com.hendrilillo.fiskcompat.js.AutoFix.packOf(id));
               com.hendrilillo.fiskcompat.js.ScriptGuard.learn(id + " init", var7);
            }

            hero.setScript(global);
            HEROES.put(id, hero);
            return;
         }

         throw new IllegalStateException("el script no tiene función init(hero)");
      } catch (Throwable var8) {
         String msg = var8.getMessage() != null ? var8.getMessage() : var8.toString();
         ERRORS.put(id, msg);
         FiskCompat.LOGGER.error("Error cargando el héroe {}: {}", id, msg);
         com.hendrilillo.fiskcompat.js.AutoFix.note(com.hendrilillo.fiskcompat.js.AutoFix.Kind.LOAD_FAILED, "traje " + id + ": " + msg.split("\n")[0], com.hendrilillo.fiskcompat.js.AutoFix.packOf(id));
         com.hendrilillo.fiskcompat.js.ScriptGuard.learn(id + " carga", var8);
      }
   }

   public static HeroDefinition get(String id) {
      return HEROES.get(id);
   }

   public static Collection<HeroDefinition> all() {
      return Collections.unmodifiableCollection(HEROES.values());
   }

   public static Map<String, String> errors() {
      return Collections.unmodifiableMap(ERRORS);
   }

   public static final class PackGlobals {
      private PackGlobals() {
      }

      public static void bind(ScriptObjectMirror global, ScriptLoader loader) {
         global.put("PackLoader", new PackLoaderApi());
         global.put("print", new JsFunction("print", a -> {
            FiskCompat.LOGGER.info("[script] {}", a.length > 0 ? a[0] : "");
            return null;
         }));
      }
   }
}
