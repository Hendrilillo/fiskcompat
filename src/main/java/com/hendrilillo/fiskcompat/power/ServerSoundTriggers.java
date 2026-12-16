package com.hendrilillo.fiskcompat.power;

import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.net.Net;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

@EventBusSubscriber(
   modid = "fiskcompat"
)
public final class ServerSoundTriggers {
   private ServerSoundTriggers() {
   }

   private static void heroTrigger(Entity e, String trigger) {
      if (!e.level().isClientSide && e instanceof LivingEntity le) {
         ActiveHero hero = ActiveHero.of(le);
         if (hero != null) {
            List<String> ids = hero.def.soundEvents(trigger);
            if (ids != null && !ids.isEmpty()) {
               Net.soundTrigger(e, null, trigger);
            }
         }
      }
   }

   public static void onStep(Entity e) {
      if (!e.isInWater() && !e.isInLava()) {
         heroTrigger(e, "STEP");
      }
   }

   @SubscribeEvent
   public static void onFall(LivingFallEvent event) {
      if (event.getDistance() > 0.0F) {
         heroTrigger(event.getEntity(), "LAND");
      }
   }

   @SubscribeEvent
   public static void onAttack(AttackEntityEvent event) {
      if (event.getEntity().getMainHandItem().isEmpty()) {
         heroTrigger(event.getEntity(), "PUNCH");
      }
   }
}
