package com.hendrilillo.fiskcompat.power;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class PowerHooks {
   public static BiConsumer<Player, String> localKey = (p, k) -> {
   };
   public static BiConsumer<LivingEntity, Entity> telekinesisFx = (a, b) -> {
   };
   public static Consumer<LivingEntity> shadowColumnFx = e -> {
   };

   private PowerHooks() {
   }

   public static void shadowColumn(LivingEntity e) {
      shadowColumnFx.accept(e);
   }

   public static void telekinesisParticles(LivingEntity caster, Entity grabbed) {
      telekinesisFx.accept(caster, grabbed);
   }
}
