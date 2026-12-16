package com.hendrilillo.fiskcompat.power;

import com.hendrilillo.fiskcompat.api.DataManagerApi;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.power.modifier.ModifierContext;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class ShapeShift {
   public static final String TYPE = "fiskheroes:shape_shifting";
   public static final String DISGUISE = "fiskheroes:disguise";
   public static final String TIMER = "fiskheroes:shape_shift_timer";
   public static final String FROM = "fiskheroes:shape_shifting_from";
   public static final String TO = "fiskheroes:shape_shifting_to";

   private ShapeShift() {
   }

   private static String str(LivingEntity e, String var) {
      Object o = DataStore.get(e, var);
      return o == null ? null : String.valueOf(o);
   }

   private static boolean blank(String s) {
      return s == null || s.isBlank();
   }

   public static boolean active(LivingEntity e) {
      ActiveHero h = ActiveHero.of(e);
      return h != null && h.enabledModifier(JSEntity.of(e), "fiskheroes:shape_shifting") != null;
   }

   public static String disguise(LivingEntity e) {
      String d = str(e, "fiskheroes:disguise");
      return !blank(d) && active(e) ? d : null;
   }

   public static float timer(LivingEntity e) {
      return DataStore.get(e, "fiskheroes:shape_shift_timer") instanceof Number n ? n.floatValue() : 0.0F;
   }

   public static void tick(ModifierContext c, ModifierEntry m, boolean enabled) {
      if (enabled) {
         LivingEntity e = c.entity;
         float before = timer(e);
         DataManagerApi.incr(e, "fiskheroes:shape_shift_timer", 50.0, 50.0, false, true);
         float after = timer(e);
         if (before > 0.5F && after <= 0.5F) {
            String next = str(e, "fiskheroes:shape_shifting_to");
            DataStore.set(e, "fiskheroes:disguise", blank(next) ? null : next);
         }

         if (str(e, "fiskheroes:disguise") != null && str(e, "fiskheroes:disguise").isEmpty()) {
            DataStore.set(e, "fiskheroes:disguise", null);
         }
      }
   }

   public static void startDisguise(Player p, String name) {
      if (!blank(name)) {
         set(p, "fiskheroes:shape_shift_timer", 1.0F);
         set(p, "fiskheroes:shape_shifting_from", str(p, "fiskheroes:disguise"));
         set(p, "fiskheroes:shape_shifting_to", name.trim());
      }
   }

   public static void reset(LivingEntity e) {
      if (active(e) && str(e, "fiskheroes:disguise") != null && timer(e) == 0.0F) {
         DataStore.set(e, "fiskheroes:shape_shift_timer", 1.0F);
         DataStore.set(e, "fiskheroes:shape_shifting_from", str(e, "fiskheroes:disguise"));
         DataStore.set(e, "fiskheroes:shape_shifting_to", null);
      }
   }

   private static void set(Player p, String var, Object v) {
      DataStore.set(p, var, v);
      Sync.setLocal(p, var, v);
   }

   public static float defaultScale(LivingEntity e, float def) {
      if (!active(e)) {
         return def;
      } else {
         float f = timer(e);
         String disguise = str(e, "fiskheroes:disguise");
         String from = str(e, "fiskheroes:shape_shifting_from");
         String to = str(e, "fiskheroes:shape_shifting_to");
         if (blank(from) && blank(to) && blank(disguise)) {
            return def;
         } else if (!blank(from) && !blank(to)) {
            return 1.0F;
         } else {
            if (!blank(from) && blank(to)) {
               f = 1.0F - f;
            }

            return Mth.lerp(f, 1.0F, def);
         }
      }
   }

   public static float suitOpacity(LivingEntity e) {
      if (!active(e)) {
         return 1.0F;
      } else {
         float t = timer(e);
         float o = t > 0.0F ? 1.0F - (float)Math.sin((double)t * Math.PI) : 1.0F;
         String disguise = str(e, "fiskheroes:disguise");
         String from = str(e, "fiskheroes:shape_shifting_from");
         String to = str(e, "fiskheroes:shape_shifting_to");
         return blank(disguise) || (blank(from) || blank(to)) && (blank(from) || !blank(to) || !(t > 0.5F)) && !(t < 0.5F) ? o : 0.0F;
      }
   }
}
