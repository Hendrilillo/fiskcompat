package com.hendrilillo.fiskcompat.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
   public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, "fiskcompat");
   public static final DeferredHolder<EntityType<?>, EntityType<SentryEntity>> SENTRY = ENTITIES.register(
      "iron_man", () -> Builder.of(SentryEntity::new, MobCategory.MISC).sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(10).build("iron_man")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<HeroNpcEntity>> HERO_NPC = ENTITIES.register(
      "hero_npc", () -> Builder.of(HeroNpcEntity::new, MobCategory.MONSTER).sized(0.6F, 1.8F).eyeHeight(1.62F).clientTrackingRange(10).build("hero_npc")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<WebRopeEntity>> WEB_ROPE = ENTITIES.register(
      "web_rope", () -> Builder.of(WebRopeEntity::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(10).updateInterval(1).noSave().build("web_rope")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<WebShotEntity>> WEB_SHOT = ENTITIES.register(
      "web_shot", () -> Builder.of(WebShotEntity::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(2).noSave().build("web_shot")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<TentacleEntity>> TENTACLE = ENTITIES.register(
      "tentacle",
      () -> Builder.of(TentacleEntity::new, MobCategory.MISC)
            .sized(0.4F, 0.4F)
            .clientTrackingRange(10)
            .updateInterval(1)
            .noSave()
            .fireImmune()
            .build("tentacle")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<PowerProjectile>> POWER_PROJECTILE = ENTITIES.register(
      "power_projectile",
      () -> Builder.of(PowerProjectile::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(6).updateInterval(1).noSave().build("power_projectile")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<GravityWaveEntity>> GRAVITY_WAVE = ENTITIES.register(
      "gravity_wave",
      () -> Builder.of(GravityWaveEntity::new, MobCategory.MISC)
            .sized(0.5F, 0.5F)
            .clientTrackingRange(8)
            .updateInterval(20)
            .noSave()
            .fireImmune()
            .build("gravity_wave")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<ShadowDomeEntity>> SHADOW_DOME = ENTITIES.register(
      "shadow_dome",
      () -> Builder.of(ShadowDomeEntity::new, MobCategory.MISC)
            .sized(1.0F, 1.0F)
            .clientTrackingRange(16)
            .updateInterval(5)
            .noSave()
            .fireImmune()
            .build("shadow_dome")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<CactusEntity>> CACTUS = ENTITIES.register(
      "cactus", () -> Builder.of(CactusEntity::new, MobCategory.MISC).sized(0.98F, 1.0F).clientTrackingRange(10).build("cactus")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<SpellWhipEntity>> SPELL_WHIP = ENTITIES.register(
      "spell_whip",
      () -> Builder.of(SpellWhipEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(1).noSave().build("spell_whip")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<EarthCrackEntity>> EARTH_CRACK = ENTITIES.register(
      "earth_crack",
      () -> Builder.of(EarthCrackEntity::new, MobCategory.MISC)
            .sized(0.1F, 0.1F)
            .clientTrackingRange(10)
            .updateInterval(20)
            .noSave()
            .fireImmune()
            .build("earth_crack")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<SpellDuplicateEntity>> SPELL_DUPLICATE = ENTITIES.register(
      "spell_duplicate",
      () -> Builder.of(SpellDuplicateEntity::new, MobCategory.MISC)
            .sized(0.6F, 1.8F)
            .eyeHeight(1.62F)
            .clientTrackingRange(10)
            .updateInterval(1)
            .noSave()
            .build("spell_duplicate")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<IllusionDroneEntity>> ILLUSION_DRONE = ENTITIES.register(
      "illusion_drone",
      () -> Builder.of(IllusionDroneEntity::new, MobCategory.MISC).sized(1.0F, 0.75F).clientTrackingRange(10).noSave().fireImmune().build("illusion_drone")
   );
   public static final DeferredHolder<EntityType<?>, EntityType<ThrownShieldEntity>> THROWN_SHIELD = ENTITIES.register(
      "thrown_shield",
      () -> Builder.<ThrownShieldEntity>of(ThrownShieldEntity::new, MobCategory.MISC).sized(0.8F, 0.09375F).clientTrackingRange(8).updateInterval(1).build("thrown_shield")
   );

   private ModEntities() {
   }

   public static void register(IEventBus modBus) {
      ENTITIES.register(modBus);
      modBus.addListener(ModEntities::attributes);
   }

   private static void attributes(EntityAttributeCreationEvent event) {
      event.put((EntityType)SENTRY.get(), SentryEntity.createAttributes().build());
      event.put((EntityType)HERO_NPC.get(), HeroNpcEntity.createAttributes().build());
      event.put((EntityType)CACTUS.get(), CactusEntity.createAttributes().build());
      event.put((EntityType)SPELL_DUPLICATE.get(), SpellDuplicateEntity.createAttributes().build());
      event.put((EntityType)ILLUSION_DRONE.get(), IllusionDroneEntity.createAttributes().build());
   }
}
