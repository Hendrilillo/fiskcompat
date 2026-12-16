package com.hendrilillo.fiskcompat.hero;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.Attacks;
import com.hendrilillo.fiskcompat.power.Intangibility;
import com.hendrilillo.fiskcompat.power.ModifierEntry;
import com.hendrilillo.fiskcompat.power.Shadows;
import com.hendrilillo.fiskcompat.power.Size;
import com.hendrilillo.fiskcompat.power.SuperSpeed;
import com.hendrilillo.fiskcompat.power.Weaknesses;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.BreakSpeed;

@EventBusSubscriber(
   modid = "fiskcompat"
)
public final class HeroEvents {
   private HeroEvents() {
   }

   private static boolean has(ActiveHero h, JSEntity js, String type) {
      for (ModifierEntry m : h.modifiers) {
         if (m.type.equals(type) && h.isModifierEnabled(js, m)) {
            return true;
         }
      }

      return false;
   }

   static boolean matches(String fiskType, DamageSource s) {
      return switch (fiskType) {
         case "FIRE" -> s.is(DamageTypeTags.IS_FIRE);
         case "CACTUS" -> s.is(DamageTypes.CACTUS) || s.is(DamageTypes.SWEET_BERRY_BUSH);
         case "EXPLOSION" -> s.is(DamageTypeTags.IS_EXPLOSION);
         case "MAGIC" -> s.is(DamageTypes.MAGIC) || s.is(DamageTypes.INDIRECT_MAGIC);
         case "COLD" -> s.is(DamageTypeTags.IS_FREEZING);
         case "ELECTRICITY" -> s.is(DamageTypeTags.IS_LIGHTNING);
         case "ETERNIUM" -> false;
         case "THORNS" -> s.is(DamageTypes.THORNS);
         case "BULLET", "SHARP" -> s.is(DamageTypeTags.IS_PROJECTILE);
         case "BLUNT" -> s.is(DamageTypes.FALLING_BLOCK) || s.is(DamageTypes.FALLING_ANVIL);
         default -> false;
      };
   }

   @SubscribeEvent
   public static void incomingDamage(LivingIncomingDamageEvent event) {
      LivingEntity e = event.getEntity();
      DamageSource src = event.getSource();
      if (src.getEntity() instanceof LivingEntity attacker && src.getDirectEntity() == attacker && ActiveHero.of(attacker) != null) {
         if (Intangibility.cannotHit(attacker) || Shadows.cannotHit(attacker)) {
            event.setCanceled(true);
            return;
         }

         event.setAmount(Size.damageDealt(attacker, event.getAmount()));
         event.setAmount(Attacks.meleeDealt(attacker, e, event.getAmount()));
      }

      ActiveHero h = ActiveHero.of(e);
      if (h != null) {
         if (!Intangibility.immune(e, src) && !Shadows.immune(e, src) && !SuperSpeed.dodges(e, src) && !Size.dodges(e, src)) {
            JSEntity js = JSEntity.of(e);
            DamageSource s = event.getSource();

            for (ModifierEntry m : h.modifiers) {
               if (h.isModifierEnabled(js, m)) {
                  String l = m.type;
                  switch (l) {
                     case "fiskheroes:fire_immunity":
                        if (s.is(DamageTypeTags.IS_FIRE) && !Weaknesses.overheated(e)) {
                           event.setCanceled(true);
                           e.clearFire();
                           return;
                        }
                        break;
                     case "fiskheroes:projectile_immunity":
                        if (s.is(DamageTypeTags.IS_PROJECTILE)) {
                           event.setCanceled(true);
                           return;
                        }
                        break;
                     case "fiskheroes:damage_immunity":
                        if (matches(m.str("damageType", ""), s)) {
                           event.setCanceled(true);
                           return;
                        }
                        break;
                     case "fiskheroes:fire_resistance":
                        if (s.is(DamageTypeTags.IS_FIRE)) {
                           event.setAmount(event.getAmount() * 0.5F);
                        }
                        break;
                     case "fiskheroes:damage_resistance":
                        if (!s.is(DamageTypeTags.BYPASSES_ARMOR) && matches(m.str("damageType", ""), s)) {
                           event.setAmount((float)((double)event.getAmount() * (1.0 - m.num("factor", 0.5))));
                           Net.soundTrigger(e, m.type, "APPLY");
                        }
                        break;
                     case "fiskheroes:damage_weakness":
                        if (matches(m.str("damageType", ""), s)) {
                           event.setAmount((float)((double)event.getAmount() * m.num("factor", 2.0)));
                           Net.soundTrigger(e, m.type, "APPLY");
                        }
                  }
               }
            }

            event.setAmount(Shadows.damageTaken(e, s, event.getAmount()));
            Attacks.thorns(e, s, event.getAmount());
            if (DataStore.get(e, "fiskheroes:shield_blocking") instanceof Boolean b && b && blocksFrom(e, s)) {
               event.setCanceled(true);
               if (s.getDirectEntity() instanceof LivingEntity l) {
                  Vec3 push = l.position().subtract(e.position()).normalize().scale(0.5);
                  l.push(push.x, 0.1, push.z);
               }
            }
         } else {
            event.setCanceled(true);
         }
      }
   }

   private static boolean blocksFrom(LivingEntity e, DamageSource s) {
      Vec3 from = s.getSourcePosition();
      if (from != null && !s.is(DamageTypeTags.BYPASSES_SHIELD)) {
         Vec3 look = e.getViewVector(1.0F);
         Vec3 dir = from.subtract(e.position()).normalize();
         return look.x * dir.x + look.z * dir.z > 0.3;
      } else {
         return false;
      }
   }

   @SubscribeEvent
   public static void damaged(Post event) {
      if (event.getNewDamage() > 0.0F) {
         Weaknesses.onDamaged(event.getEntity());
      }
   }

   @SubscribeEvent
   public static void breakSpeed(BreakSpeed event) {
      if (SuperSpeed.speeding(event.getEntity()) && ActiveHero.of(event.getEntity()) != null) {
         event.setNewSpeed(event.getNewSpeed() * 2.0F);
      }
   }

   @SubscribeEvent
   public static void fall(LivingFallEvent event) {
      LivingEntity e = event.getEntity();
      if (ActiveHero.of(e) != null) {
         if (DataStore.get(e, "fiskheroes:flying") instanceof Boolean b && b) {
            event.setCanceled(true);
         }
      }
   }

   @SubscribeEvent
   public static void breathe(LivingBreatheEvent event) {
      LivingEntity e = event.getEntity();
      ActiveHero h = ActiveHero.of(e);
      if (h != null) {
         JSEntity js = JSEntity.of(e);
         if (has(h, js, "fiskheroes:water_breathing")) {
            event.setCanBreathe(true);
         }
      }
   }
}
