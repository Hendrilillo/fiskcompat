package com.hendrilillo.fiskcompat.item;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModParticles {
   public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, "fiskcompat");
   public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FLIGHT_SMOKE = PARTICLES.register(
      "flight_smoke", () -> new SimpleParticleType(false)
   );
   public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FLIGHT_SMOKE_SMALL = PARTICLES.register(
      "flight_smoke_small", () -> new SimpleParticleType(false)
   );
   public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BIG_SMOKE = PARTICLES.register("big_smoke", () -> new SimpleParticleType(false));
   public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FLAME = PARTICLES.register("flame", () -> new SimpleParticleType(false));
   public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SHORT_FLAME = PARTICLES.register("short_flame", () -> new SimpleParticleType(false));
   public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLUE_FLAME = PARTICLES.register("blue_flame", () -> new SimpleParticleType(false));
   public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FLAME_BALL = PARTICLES.register("flame_ball", () -> new SimpleParticleType(false));

   private ModParticles() {
   }

   public static void register(IEventBus modBus) {
      PARTICLES.register(modBus);
   }
}
