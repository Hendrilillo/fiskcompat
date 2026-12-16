package com.hendrilillo.fiskcompat.power;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.hero.HeroAttributes;
import com.hendrilillo.fiskcompat.power.modifier.ModifierContext;
import com.hendrilillo.fiskcompat.util.EntityMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FluidState;

public final class SuperSpeed {
   public static final String TYPE = "fiskheroes:super_speed";
   public static final String KEY = "SUPER_SPEED";
   public static final String SPEEDING = "fiskheroes:speeding";
   public static final String SPEED = "fiskheroes:speed";
   public static final String SPRINTING = "fiskheroes:speed_sprinting";
   private static final ResourceLocation SPEED_MOD = ResourceLocation.fromNamespaceAndPath("fiskcompat", "speedster");
   private static final ResourceLocation STEP_MOD = ResourceLocation.fromNamespaceAndPath("fiskcompat", "speedster_step");
   private static final EntityMap<LivingEntity, SuperSpeed.State> STATES = new EntityMap<>();

   private SuperSpeed() {
   }

   public static boolean speeding(LivingEntity e) {
      if (DataStore.get(e, "fiskheroes:speeding") instanceof Boolean b && b) {
         return true;
      }

      return false;
   }

   public static int speed(LivingEntity e) {
      return DataStore.get(e, "fiskheroes:speed") instanceof Number n ? n.intValue() : 0;
   }

   public static int maxSpeed(LivingEntity e, ActiveHero hero) {
      int levels = (int)Math.floor(HeroAttributes.value(e, hero, JSEntity.of(e), "BASE_SPEED_LEVELS", 0.0));
      if (DataStore.get(e, "fiskheroes:speed_experience_level") instanceof Number n) {
         levels += n.intValue();
      }

      return Math.max(levels, 0);
   }

   public static float topSpeed(LivingEntity e) {
      return Math.max((float)speed(e) * 50.0F, 20.0F);
   }

   public static boolean active(LivingEntity e) {
      ActiveHero hero = ActiveHero.of(e);
      return hero == null ? false : hero.enabledModifier(JSEntity.of(e), "fiskheroes:super_speed") != null;
   }

   public static void tick(ModifierContext c, ModifierEntry m, boolean enabled) {
      LivingEntity e = c.entity;
      SuperSpeed.State st = STATES.computeIfAbsent(e, k -> new SuperSpeed.State());
      int max = maxSpeed(e, c.hero);
      int speed = speed(e);
      if (speed < 1 || speed > max) {
         speed = Math.max(Math.min(speed < 1 ? max : speed, max), 0);
         c.set("fiskheroes:speed", (byte)speed);
         c.setLocal("fiskheroes:speed", (byte)speed);
      }

      if (e.isSprinting()) {
         st.ticksSinceSprint = 0;
         c.set("fiskheroes:speed_sprinting", true);
      } else if (++st.ticksSinceSprint > 4) {
         c.set("fiskheroes:speed_sprinting", false);
      }

      if (!enabled) {
         if (speeding(e)) {
            c.set("fiskheroes:speeding", false);
            c.setLocal("fiskheroes:speeding", false);
         }

         st.prevKey = false;
      } else if (c.local) {
         boolean key = c.keyPressed("SUPER_SPEED");
         if (st.prevKey && !key) {
            if (!st.changed) {
               boolean now = !speeding(e);
               c.set("fiskheroes:speeding", now);
               c.setLocal("fiskheroes:speeding", now);
            }

            st.changed = false;
         }

         st.prevKey = key;
      }

      applyAttributes(e, enabled && speeding(e) && speed >= 1);
   }

   public static void applyAttributes(LivingEntity e, boolean on) {
      AttributeInstance move = e.getAttribute(Attributes.MOVEMENT_SPEED);
      AttributeInstance step = e.getAttribute(Attributes.STEP_HEIGHT);
      if (move != null && step != null) {
         if (on) {
            double amount = 0.0049467960817423 * (double)(topSpeed(e) - 20.0F);
            AttributeModifier cur = move.getModifier(SPEED_MOD);
            if (cur == null || cur.amount() != amount) {
               move.removeModifier(SPEED_MOD);
               move.addTransientModifier(new AttributeModifier(SPEED_MOD, amount, Operation.ADD_VALUE));
            }

            if (step.getModifier(STEP_MOD) == null) {
               step.addTransientModifier(new AttributeModifier(STEP_MOD, 0.4, Operation.ADD_VALUE));
            }
         } else {
            move.removeModifier(SPEED_MOD);
            step.removeModifier(STEP_MOD);
         }
      }
   }

   public static boolean scroll(Player p, int dir) {
      ActiveHero hero = ActiveHero.of(p);
      if (hero != null && speeding(p)) {
         JSEntity js = JSEntity.of(p);
         if (hero.enabledModifier(js, "fiskheroes:super_speed") == null) {
            return false;
         } else {
            SuperSpeed.State st = STATES.get(p);
            if (st != null && st.prevKey) {
               int max = maxSpeed(p, hero);
               int now = Mth.clamp(speed(p) + dir, 1, Math.max(1, max));
               DataStore.set(p, "fiskheroes:speed", (byte)now);
               Sync.setLocal(p, "fiskheroes:speed", (byte)now);
               st.changed = true;
               return true;
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   public static boolean canRunOnWater(LivingEntity e, FluidState fluid) {
      return fluid.is(FluidTags.WATER)
         && speeding(e)
         && speed(e) >= 4
         && !e.isUnderWater()
         && (e.isSprinting() || e.getDeltaMovement().horizontalDistanceSqr() > 0.09)
         && active(e);
   }

   public static boolean dodges(LivingEntity e, DamageSource source) {
      if (!(e instanceof Player) || !speeding(e) || speed(e) <= 1 || !(DataStore.get(e, "fiskheroes:moving") instanceof Boolean b) || !b) {
         return false;
      } else if (source.getEntity() instanceof Player || source.getDirectEntity() != source.getEntity() || source.getEntity() == null) {
         return false;
      } else {
         return !active(e) ? false : e.getRandom().nextInt(3) != 0;
      }
   }

   private static final class State {
      boolean prevKey;
      boolean changed;
      int ticksSinceSprint = 100;

      private State() {
      }
   }
}
