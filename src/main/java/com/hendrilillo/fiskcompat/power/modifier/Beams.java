package com.hendrilillo.fiskcompat.power.modifier;

import com.hendrilillo.fiskcompat.api.DataManagerApi;
import com.hendrilillo.fiskcompat.power.BeamCast;
import com.hendrilillo.fiskcompat.power.DamageProfile;
import com.hendrilillo.fiskcompat.power.Griefing;
import com.hendrilillo.fiskcompat.power.ModifierEntry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class Beams {
   public static final String CHARGING = "fiskheroes:beam_charging";
   public static final String CHARGE = "fiskheroes:beam_charge";
   public static final String SHOOTING = "fiskheroes:beam_shooting";
   public static final String SHOOTING_TIMER = "fiskheroes:beam_shooting_timer";
   public static final String ENERGY = "fiskheroes:energy_projection";
   public static final String ENERGY_TIMER = "fiskheroes:energy_projection_timer";
   public static final String HEAT = "fiskheroes:heat_vision";
   public static final String HEAT_TIMER = "fiskheroes:heat_vision_timer";
   public static final String HEAT_LENGTH = "fiskheroes:heat_vision_length";

   private Beams() {
   }

   static double scale(ModifierContext c) {
      double s = c.num("fiskheroes:scale");
      return s > 0.0 ? s : 1.0;
   }

   static boolean skip(ModifierContext c, ModifierEntry m, boolean enabled) {
      if (enabled) {
         for (ModifierEntry o : c.hero.modifiers) {
            if (o == m) {
               return false;
            }

            if (o.type.equals(m.type) && c.hero.isModifierEnabled(c.js, o)) {
               return true;
            }
         }

         return false;
      } else {
         boolean first = true;

         for (ModifierEntry o : c.hero.modifiers) {
            if (o.type.equals(m.type)) {
               if (o != m && c.hero.isModifierEnabled(c.js, o)) {
                  return true;
               }

               if (o == m) {
                  return !first;
               }

               first = false;
            }
         }

         return false;
      }
   }

   static void chargedBeam(ModifierContext c, ModifierEntry m, boolean enabled) {
      if (!skip(c, m, enabled)) {
         boolean charging = c.bool("fiskheroes:beam_charging");
         double charge = c.num("fiskheroes:beam_charge");
         if (enabled) {
            if (charging && charge >= 1.0) {
               double s = c.num("fiskheroes:beam_shooting");
               if (s < 1.0) {
                  double duration = Math.max(1.0, m.num("duration", 40.0));
                  c.set("fiskheroes:beam_shooting", (float)Math.min(s + 1.0 / duration, 1.0));
                  shoot(c, m, (float)Math.min(s * duration / 7.0, 1.0), 6, true);
               } else {
                  c.set("fiskheroes:beam_charging", false);
                  charging = false;
               }
            }

            DataManagerApi.incr(c.entity, "fiskheroes:beam_charge", m.num("chargeTime", 20.0), m.num("cooldownTime", 20.0), charging, !charging);
            if (c.local && !m.isToggle()) {
               c.setLocal("fiskheroes:beam_charging", charging && c.keyPressed("CHARGED_BEAM"));
            }
         }

         if (!c.bool("fiskheroes:beam_charging") && c.num("fiskheroes:beam_charge") <= 0.0 && c.num("fiskheroes:beam_shooting") != 0.0) {
            c.set("fiskheroes:beam_shooting", 0.0F);
         }

         boolean firing = enabled && c.bool("fiskheroes:beam_charging") && c.num("fiskheroes:beam_charge") >= 1.0 && c.num("fiskheroes:beam_shooting") < 1.0;
         DataManagerApi.incr(c.entity, "fiskheroes:beam_shooting_timer", 4.0, 4.0, firing, !firing);
      }
   }

   static void energyProjection(ModifierContext c, ModifierEntry m, boolean enabled) {
      continuous(c, m, enabled, "fiskheroes:energy_projection", "fiskheroes:energy_projection_timer", "ENERGY_PROJECTION", 4);
   }

   static void heatVision(ModifierContext c, ModifierEntry m, boolean enabled) {
      continuous(c, m, enabled, "fiskheroes:heat_vision", "fiskheroes:heat_vision_timer", "HEAT_VISION", 0);
   }

   private static void continuous(ModifierContext c, ModifierEntry m, boolean enabled, String var, String timer, String key, int resetEvery) {
      if (!skip(c, m, enabled)) {
         boolean on = c.bool(var);
         if (on && enabled) {
            shoot(c, m, 1.0F, resetEvery, false);
         }

         if (c.local && enabled && !m.isToggle()) {
            c.setLocal(var, c.keyPressed(key));
         }

         boolean v = c.bool(var);
         DataManagerApi.incr(c.entity, timer, 4.0, 4.0, v, !v);
      }
   }

   static void shoot(ModifierContext c, ModifierEntry m, float factor, int resetEvery, boolean knock) {
      LivingEntity e = c.entity;
      double scale = scale(c);
      BeamCast.Hit hit = BeamCast.fromEyes(e, m.num("range", 16.0) * scale, m.num("radius", 0.1) * scale, 1.0F);
      if (m.type.equals("fiskheroes:heat_vision")) {
         c.set("fiskheroes:heat_vision_length", (float)hit.distance(e.getEyePosition()));
      }

      if (!e.level().isClientSide) {
         if (hit.block() != null && m.bool("canDoGriefing", false)) {
            boolean heat = m.type.equals("fiskheroes:heat_vision");
            if (heat || m.type.equals("fiskheroes:energy_projection")) {
               Griefing.melt(e.level(), hit.block().getBlockPos(), heat ? 15 : 7);
            }
         }

         if (hit.entity() != null) {
            Entity target = hit.entity();
            if (resetEvery > 0 && e.tickCount % resetEvery == 0) {
               target.invulnerableTime = 0;
            }

            DamageProfile.of(m).apply(target, e, 1.0F);
            if (knock && target instanceof LivingEntity le) {
               Vec3 look = e.getLookAngle();
               float k = (float)(0.2 * (double)factor * Math.sqrt(scale));
               le.push(look.x * (double)k, look.y * (double)k * 0.5, look.z * (double)k);
            }
         }
      }
   }
}
