package com.hendrilillo.fiskcompat.compat;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.loading.FMLPaths;

/**
 * Qué trajes de heropack aguantan el espacio de Tizio's Space Project.
 *
 * <p>Siempre cuentan los que tienen la propiedad BREATHE_SPACE de Fisk. Además, la lista de
 * config/fiskcompat-espacio.txt añade trajes (por defecto, los Iron Man posteriores al Mark 3). Un traje de la lista
 * da oxígeno solo con el casco cerrado; del frío protege siempre. Con "frio:" delante solo protege del frío, y con "-"
 * delante se excluye.
 */
public final class SpaceSuits {
   private static final String FILE = "fiskcompat-espacio.txt";
   private static final String DEFAULT = """
      # Trajes que aguantan el espacio de Tizio's Space Project (oxígeno, frío y calor).
      # Uno por línea, con el id del traje (dominio:nombre). El asterisco * vale por cualquier texto.
      #   -id      = excluir ese traje (aunque encaje con otra línea)
      #   frio:id  = solo protege del frío, no da oxígeno (ej.: frio:sind:mark3)
      # Para dar oxígeno el casco tiene que estar cerrado. Los trajes que en su heropack ya pueden respirar en el
      # espacio (BREATHE_SPACE) cuentan siempre, aunque no estén aquí.
      # Los cambios se aplican solos al guardar el archivo.

      # Iron Man del Mark 4 en adelante (con todas sus variantes)
      sind:mark*
      -sind:mark1
      -sind:mark1_*
      -sind:mark2
      -sind:mark2_*
      -sind:mark3
      -sind:mark3_*

      # War Machine (menos el Mk1, que es un Mark 2 repintado)
      sind:warmachine_*
      -sind:warmachine_mk1
      -sind:warmachine_mk1_*

      # Iron Spider
      sind:ironspider
      """;

   private static final ThreadLocal<Boolean> IN_TEMPERATURE = ThreadLocal.withInitial(() -> false);
   private static List<Rule> rules = List.of();
   private static long loadedStamp = Long.MIN_VALUE;
   private static long lastCheck;

   private SpaceSuits() {
   }

   public static void enterTemperature(boolean in) {
      IN_TEMPERATURE.set(in);
   }

   /** ¿Cuenta este traje como traje espacial completo en este momento? */
   public static boolean protects(LivingEntity entity) {
      if (entity == null) {
         return false;
      }

      ActiveHero hero = ActiveHero.of(entity);
      if (hero == null) {
         return false;
      }

      try {
         if (hero.hasProperty(JSEntity.of(entity), "BREATHE_SPACE")) {
            return true;
         }
      } catch (Throwable ignored) {
      }

      int level = listed(hero.def.id());
      if (level == 0) {
         return false;
      }

      if (IN_TEMPERATURE.get()) {
         return true;
      }

      return level == 2 && !Boolean.TRUE.equals(DataStore.get(entity, "fiskheroes:mask_open"));
   }

   /** 0 = no está en la lista, 1 = solo frío, 2 = protección completa. */
   static int listed(String id) {
      if (id == null) {
         return 0;
      }

      int level = 0;
      for (Rule r : rules()) {
         if (r.pattern.matcher(id.toLowerCase()).matches()) {
            if (r.exclude) {
               return 0;
            }

            level = Math.max(level, r.coldOnly ? 1 : 2);
         }
      }

      return level;
   }

   private static synchronized List<Rule> rules() {
      long now = System.currentTimeMillis();
      if (now - lastCheck < 2000L && loadedStamp != Long.MIN_VALUE) {
         return rules;
      }

      lastCheck = now;
      Path path = FMLPaths.CONFIGDIR.get().resolve(FILE);
      try {
         if (!Files.exists(path)) {
            Files.writeString(path, DEFAULT, StandardCharsets.UTF_8);
         }

         long stamp = Files.getLastModifiedTime(path).toMillis();
         if (stamp != loadedStamp) {
            rules = parse(Files.readAllLines(path, StandardCharsets.UTF_8));
            loadedStamp = stamp;
         }
      } catch (Exception e) {
         if (loadedStamp == Long.MIN_VALUE) {
            rules = parse(DEFAULT.lines().toList());
            loadedStamp = 0L;
         }

         FiskCompat.LOGGER.warn("[fiskcompat] No se pudo leer {}: {}", FILE, e.toString());
      }

      return rules;
   }

   private static List<Rule> parse(List<String> lines) {
      List<Rule> out = new ArrayList<>();
      for (String raw : lines) {
         String s = raw.strip();
         if (s.isEmpty() || s.startsWith("#")) {
            continue;
         }

         boolean exclude = s.startsWith("-");
         if (exclude) {
            s = s.substring(1).strip();
         }

         boolean cold = s.toLowerCase().startsWith("frio:") || s.toLowerCase().startsWith("frío:");
         if (cold) {
            s = s.substring(s.indexOf(':') + 1).strip();
         }

         if (s.isEmpty()) {
            continue;
         }

         StringBuilder re = new StringBuilder();
         for (String part : s.toLowerCase().split("\\*", -1)) {
            re.append(Pattern.quote(part)).append(".*");
         }

         re.setLength(re.length() - 2);
         out.add(new Rule(Pattern.compile(re.toString()), exclude, cold));
      }

      return out;
   }

   private record Rule(Pattern pattern, boolean exclude, boolean coldOnly) {
   }
}
