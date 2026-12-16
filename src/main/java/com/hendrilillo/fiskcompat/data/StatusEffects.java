package com.hendrilillo.fiskcompat.data;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent.Post;

@EventBusSubscriber(
   modid = "fiskcompat"
)
public final class StatusEffects {
   public static final String TUTRIDIUM = "tutridium";
   public static final String DISABLE_PHASING = "disable_phasing";
   public static final String STEALTH = "stealth";
   public static final String FLASHBANG = "flashbang";
   private static final String[] ALL = new String[]{"tutridium", "disable_phasing", "stealth", "flashbang", "disable_speed", "speed_sickness"};

   private StatusEffects() {
   }

   private static String key(String name) {
      return "fiskheroes:status_" + name;
   }

   public static void add(LivingEntity e, String name, int ticks) {
      if (!e.level().isClientSide) {
         int cur = ticks(e, name);
         if (ticks > cur) {
            DataStore.set(e, key(name), ticks);
         }
      }
   }

   public static int ticks(Entity e, String name) {
      return DataStore.get(e, key(name)) instanceof Number n ? n.intValue() : 0;
   }

   public static boolean has(Entity e, String name) {
      if (name.startsWith("fiskheroes:")) {
         name = name.substring(11);
      }

      return ticks(e, name) > 0;
   }

   @SubscribeEvent
   public static void target(LivingChangeTargetEvent event) {
      if (event.getNewAboutToBeSetTarget() != null && has(event.getNewAboutToBeSetTarget(), "stealth")) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void tick(Post event) {
      if (event.getEntity() instanceof LivingEntity e && !e.level().isClientSide) {
         for (String n : ALL) {
            int t = ticks(e, n);
            if (t > 0) {
               DataStore.set(e, key(n), t - 1);
            }
         }

         return;
      }
   }
}
