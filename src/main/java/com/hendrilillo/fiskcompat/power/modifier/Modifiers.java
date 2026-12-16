package com.hendrilillo.fiskcompat.power.modifier;

import com.google.gson.JsonObject;
import com.hendrilillo.fiskcompat.api.DataManagerApi;
import com.hendrilillo.fiskcompat.js.Unimplemented;
import com.hendrilillo.fiskcompat.power.Attacks;
import com.hendrilillo.fiskcompat.power.Cosmic;
import com.hendrilillo.fiskcompat.power.Equipment;
import com.hendrilillo.fiskcompat.power.Flight;
import com.hendrilillo.fiskcompat.power.Gliding;
import com.hendrilillo.fiskcompat.power.Intangibility;
import com.hendrilillo.fiskcompat.power.ModifierEntry;
import com.hendrilillo.fiskcompat.power.Shadows;
import com.hendrilillo.fiskcompat.power.ShapeShift;
import com.hendrilillo.fiskcompat.power.ShieldBlock;
import com.hendrilillo.fiskcompat.power.Size;
import com.hendrilillo.fiskcompat.power.Spells;
import com.hendrilillo.fiskcompat.power.SpiderEvents;
import com.hendrilillo.fiskcompat.power.Stealth;
import com.hendrilillo.fiskcompat.power.SuperSpeed;
import com.hendrilillo.fiskcompat.power.Tentacles;
import com.hendrilillo.fiskcompat.power.WallCrawling;
import com.hendrilillo.fiskcompat.power.Weaknesses;
import com.hendrilillo.fiskcompat.power.WebSwinging;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class Modifiers {
   private static final Map<String, Modifiers.Modifier> TICKING = new HashMap<>();
   private static final Set<String> PASSIVE = Set.of(
      "fiskheroes:fire_immunity",
      "fiskheroes:projectile_immunity",
      "fiskheroes:damage_immunity",
      "fiskheroes:water_breathing",
      "fiskheroes:fire_resistance",
      "fiskheroes:damage_resistance",
      "fiskheroes:repulsor_blast",
      "fiskheroes:lightning_cast",
      "fiskheroes:regeneration",
      "fiskheroes:arrow_catching",
      "fiskheroes:leaping",
      "fiskheroes:web_zip",
      "fiskheroes:damage_weakness",
      "fiskheroes:fireball",
      "fiskheroes:cryoball",
      "fiskheroes:icicles",
      "fiskheroes:spike_burst",
      "fiskheroes:energy_bolt",
      "fiskheroes:energy_blast",
      "fiskheroes:cactus_recruitment",
      "fiskheroes:ground_smash",
      "fiskheroes:earthquake",
      "fiskheroes:damage_bonus",
      "fiskheroes:thorns"
   );

   private Modifiers() {
   }

   public static void tick(ModifierContext c, ModifierEntry m, boolean enabled) {
      Modifiers.Modifier mod = TICKING.get(m.type);
      if (mod != null) {
         mod.tick(c, m, enabled);
      } else if (!PASSIVE.contains(m.type)) {
         Unimplemented.report("modifier " + m.type);
      }
   }

   /** ¿Este mod tiene programado ese modificador? */
   public static boolean isKnown(String type) {
      return TICKING.containsKey(type) || PASSIVE.contains(type);
   }

   public static boolean isPassive(String type) {
      return PASSIVE.contains(type);
   }

   static void transformation(ModifierContext c, ModifierEntry m, boolean enabled) {
      JsonObject t = m.obj("transformation");
      if (t != null && t.has("toggleData") && t.has("timerData")) {
         String toggle = t.get("toggleData").getAsString();
         String timer = t.get("timerData").getAsString();
         double time = t.has("time") ? Math.max(1.0, t.get("time").getAsDouble()) : 20.0;
         boolean on = c.bool(toggle);
         DataManagerApi.incr(c.entity, timer, time, time, on, !on);
         if (c.local && enabled && !m.isToggle() && m.key() != null) {
            c.setLocal(toggle, c.keyPressed(m.key()));
         }
      }
   }

   static void cooldown(ModifierContext c, ModifierEntry m, boolean enabled) {
      if (enabled) {
         JsonObject cd = m.obj("cooldown");
         if (cd != null && cd.has("cooldownData") && cd.has("toggleData")) {
            String cooldown = cd.get("cooldownData").getAsString();
            String toggle = cd.get("toggleData").getAsString();
            double duration = cd.has("duration") ? cd.get("duration").getAsDouble() : 0.0;
            double recovery = cd.has("recovery") ? cd.get("recovery").getAsDouble() : 1.0;
            if (duration <= 0.0) {
               c.set(cooldown, 0.0F);
            } else {
               boolean on = c.bool(toggle);
               double v = c.num(cooldown);
               if (on && v < 1.0) {
                  v += 1.0 / duration;
                  if (v >= 1.0) {
                     c.set(toggle, false);
                  }
               } else if (!on && v > 0.0) {
                  v -= 1.0 / duration * recovery;
               }

               c.set(cooldown, (float)Math.max(0.0, Math.min(1.0, v)));
            }
         }
      }
   }

   static void blade(ModifierContext c, ModifierEntry m, boolean enabled) {
      boolean on = c.bool("fiskheroes:blade");
      if (on && (!enabled || !c.entity.getMainHandItem().isEmpty())) {
         c.set("fiskheroes:blade", false);
         c.setLocal("fiskheroes:blade", false);
         on = false;
      }

      DataManagerApi.incr(c.entity, "fiskheroes:blade_timer", 8.0, 8.0, on, !on);
      if (c.local && enabled && !m.isToggle()) {
         c.setLocal("fiskheroes:blade", c.keyPressed("BLADE"));
      }
   }

   static void shield(ModifierContext c, ModifierEntry m, boolean enabled) {
      if (c.bool("fiskheroes:shield") && (!enabled || !c.entity.getMainHandItem().isEmpty())) {
         c.set("fiskheroes:shield", false);
         c.setLocal("fiskheroes:shield", false);
      }

      if (enabled && c.local) {
         boolean block = (c.keys & 32) != 0;
         if (!m.isToggle()) {
            block = c.keyPressed("SHIELD");
            c.setLocal("fiskheroes:shield", block);
         }

         c.setLocal("fiskheroes:shield_blocking", block);
      }

      int cooldown = (int)c.num("fiskheroes:shield_cooldown");
      if (c.bool("fiskheroes:shield_blocking") && (!c.bool("fiskheroes:shield") || cooldown > 0)) {
         c.set("fiskheroes:shield_blocking", false);
      }

      boolean shield = c.bool("fiskheroes:shield");
      boolean blocking = c.bool("fiskheroes:shield_blocking");
      DataManagerApi.incr(c.entity, "fiskheroes:shield_timer", 10.0, 10.0, shield, !shield);
      DataManagerApi.incr(c.entity, "fiskheroes:shield_blocking_timer", 5.0, 5.0, blocking, !blocking);
      if (!c.entity.level().isClientSide && enabled) {
         ShieldBlock.tick(c.entity, m);
      }
   }

   static {
      TICKING.put("fiskheroes:transformation", Modifiers::transformation);
      TICKING.put("fiskheroes:cooldown", Modifiers::cooldown);
      TICKING.put("fiskheroes:shield", Modifiers::shield);
      TICKING.put("fiskheroes:controlled_flight", ControlledFlight::tick);
      TICKING.put("fiskheroes:charged_beam", Beams::chargedBeam);
      TICKING.put("fiskheroes:energy_projection", Beams::energyProjection);
      TICKING.put("fiskheroes:heat_vision", Beams::heatVision);
      TICKING.put("fiskheroes:sentry_mode", SentryMode::tick);
      TICKING.put("fiskheroes:blade", Modifiers::blade);
      TICKING.put("fiskheroes:wall_crawling", WallCrawling::modifierTick);
      TICKING.put("fiskheroes:gliding", Gliding::tick);
      TICKING.put("fiskheroes:potion_immunity", SpiderEvents::potionImmunity);
      TICKING.put("fiskheroes:slow_motion", SpiderEvents::slowMotion);
      TICKING.put("fiskheroes:web_swinging", WebSwinging::tick);
      TICKING.put("fiskheroes:tentacles", Tentacles::tick);
      TICKING.put("fiskheroes:equipment", Equipment::tick);
      TICKING.put("fiskheroes:super_speed", SuperSpeed::tick);
      TICKING.put("fiskheroes:flight", Flight::flight);
      TICKING.put("fiskheroes:hover", Flight::hover);
      TICKING.put("fiskheroes:propelled_flight", Flight::propelled);
      TICKING.put("fiskheroes:size_manipulation", Size::tick);
      TICKING.put("fiskheroes:intangibility", Intangibility::tick);
      TICKING.put("fiskheroes:invisibility", Stealth::invisibility);
      TICKING.put("fiskheroes:teleportation", Stealth::teleportation);
      TICKING.put("fiskheroes:fire_weakness", Weaknesses::fireWeakness);
      TICKING.put("fiskheroes:eternium_weakness", Weaknesses::eterniumWeakness);
      TICKING.put("fiskheroes:healing_factor", Weaknesses::healingFactor);
      TICKING.put("fiskheroes:gravity_manipulation", Cosmic::gravityManipulation);
      TICKING.put("fiskheroes:shape_shifting", ShapeShift::tick);
      TICKING.put("fiskheroes:spellcasting", Spells::tick);
      TICKING.put("fiskheroes:shadowform", Shadows::shadowform);
      TICKING.put("fiskheroes:shadowdome", Shadows::shadowdome);
      TICKING.put("fiskheroes:telekinesis", Cosmic::telekinesis);
      TICKING.put("fiskheroes:cryo_charge", Attacks::cryoCharge);
      TICKING.put("fiskheroes:charged_punch", Attacks::chargedPunch);
      TICKING.put("fiskheroes:flame_blast", Attacks::flameBlast);
      TICKING.put("fiskheroes:sonic_waves", Attacks::sonicWaves);
      TICKING.put("fiskheroes:energy_manipulation", Attacks::energyManipulation);
      TICKING.put("fiskheroes:speed_disintegration", Attacks::speedDisintegration);
      TICKING.put("fiskheroes:metal_skin", Weaknesses::metalSkin);
      TICKING.put("fiskheroes:frost_walking", Weaknesses::frostWalking);
   }

   public interface Modifier {
      void tick(ModifierContext var1, ModifierEntry var2, boolean var3);
   }
}
