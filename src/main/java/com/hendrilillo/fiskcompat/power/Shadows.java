package com.hendrilillo.fiskcompat.power;

import com.hendrilillo.fiskcompat.api.DataManagerApi;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.entity.ShadowDomeEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.modifier.ModifierContext;
import com.hendrilillo.fiskcompat.util.EntityMap;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

public final class Shadows {
   public static final String SHADOWFORM = "fiskheroes:shadowform";
   private static final EntityMap<LivingEntity, Boolean> MADE_INVISIBLE = new EntityMap<>();

   private Shadows() {
   }

   public static boolean inShadowform(LivingEntity e) {
      if (DataStore.get(e, "fiskheroes:shadowform") instanceof Boolean b
         && b
         && ActiveHero.of(e) != null
         && ActiveHero.of(e).enabledModifier(JSEntity.of(e), "fiskheroes:shadowform") != null) {
         return true;
      }

      return false;
   }

   public static void shadowform(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      boolean on = c.bool("fiskheroes:shadowform");
      if (enabled) {
         if (c.local && !m.isToggle()) {
            boolean key = c.keyPressed("SHADOWFORM");
            if (key != on) {
               c.set("fiskheroes:shadowform", key);
               c.setLocal("fiskheroes:shadowform", key);
               on = key;
            }
         }

         if (on) {
            e.clearFire();
            e.setInvisible(true);
            MADE_INVISIBLE.put(e, true);
         }
      }

      if ((!enabled || !on) && MADE_INVISIBLE.remove(e) != null) {
         boolean var10000;
         label43: {
            if (DataStore.get(e, "fiskheroes:invisible") instanceof Boolean b && b) {
               var10000 = true;
               break label43;
            }

            var10000 = false;
         }

         boolean stillInvisible = var10000;
         e.setInvisible(stillInvisible || e.hasEffect(MobEffects.INVISIBILITY));
      }

      DataManagerApi.incr(e, "fiskheroes:shadowform_timer", 5.0, 5.0, on, !on);
   }

   public static boolean immune(LivingEntity e, DamageSource s) {
      if (!inShadowform(e)) {
         return false;
      } else {
         boolean melee = s.getEntity() != null && s.getDirectEntity() == s.getEntity() && !s.is(DamageTypeTags.IS_EXPLOSION);
         return s.is(DamageTypes.IN_WALL)
            || melee
            || s.is(DamageTypeTags.IS_PROJECTILE)
            || s.is(DamageTypeTags.IS_FIRE)
            || s.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
      }
   }

   public static void reset(LivingEntity e) {
      if (MADE_INVISIBLE.remove(e) != null) {
         e.setInvisible(e.hasEffect(MobEffects.INVISIBILITY));
      }
   }

   public static float damageTaken(LivingEntity e, DamageSource s, float amount) {
      return s.is(DamageTypeTags.IS_EXPLOSION) && inShadowform(e) ? amount * 2.0F : amount;
   }

   public static boolean cannotHit(LivingEntity attacker) {
      return inShadowform(attacker);
   }

   public static void shadowdome(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      if (enabled) {
         boolean flag = c.bool("fiskheroes:lightsout");
         if (!e.level().isClientSide) {
            int id = (int)c.num("fiskheroes:lightsout_id");
            if (id > -1 && !(e.level().getEntity(id) instanceof ShadowDomeEntity)) {
               c.set("fiskheroes:lightsout_id", -1);
            }
         } else {
            if (c.local) {
               boolean now = (int)c.num("fiskheroes:lightsout_id") == -1 && c.keyPressed("SHADOWDOME");
               if (now != flag) {
                  c.set("fiskheroes:lightsout", now);
                  c.setLocal("fiskheroes:lightsout", now);
               }
            }

            float f = (float)c.num("fiskheroes:lightsout_timer");
            if (flag && f > 0.3F) {
               PowerHooks.shadowColumn(e);
            }
         }

         int charge = (int)m.num("chargeTime", 40.0);
         DataManagerApi.incr(e, "fiskheroes:lightsout_timer", (double)charge, (double)charge, flag, false);
         if (!flag || c.num("fiskheroes:lightsout_timer") >= 1.0) {
            DataStore.set(e, "fiskheroes:lightsout_timer", 0.0F);
            if (flag && !e.level().isClientSide) {
               ShadowDomeEntity dome = ShadowDomeEntity.create(e, (float)m.num("radius", 24.0), (int)m.num("duration", 1200.0));
               e.level().addFreshEntity(dome);
               c.set("fiskheroes:lightsout_id", dome.getId());
               c.set("fiskheroes:lightsout", false);
               Net.soundTrigger(e, m.type, "FORM");
            }
         }
      }
   }
}
