package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.client.anim.AnimationEvent;
import com.hendrilillo.fiskcompat.client.anim.BipedAnimation;
import com.hendrilillo.fiskcompat.client.beam.BeamConstellation;
import com.hendrilillo.fiskcompat.client.beam.BeamRender;
import com.hendrilillo.fiskcompat.client.beam.BeamRendererDef;
import com.hendrilillo.fiskcompat.client.beam.PropertyBinding;
import com.hendrilillo.fiskcompat.client.cape.CapeEffect;
import com.hendrilillo.fiskcompat.client.cape.CapeMesh;
import com.hendrilillo.fiskcompat.client.cape.CapePhysics;
import com.hendrilillo.fiskcompat.client.effect.BodyShapeEffects;
import com.hendrilillo.fiskcompat.client.effect.BoosterEffect;
import com.hendrilillo.fiskcompat.client.effect.EffectObject;
import com.hendrilillo.fiskcompat.client.effect.IconRef;
import com.hendrilillo.fiskcompat.client.effect.LegacyBeamEffect;
import com.hendrilillo.fiskcompat.client.effect.LinesEffect;
import com.hendrilillo.fiskcompat.client.effect.ModelEffect;
import com.hendrilillo.fiskcompat.client.effect.OpeningMaskEffect;
import com.hendrilillo.fiskcompat.client.effect.OverlayEffect;
import com.hendrilillo.fiskcompat.client.effect.ShapeRef;
import com.hendrilillo.fiskcompat.client.effect.ShieldEffect;
import com.hendrilillo.fiskcompat.client.effect.TintOverlayEffects;
import com.hendrilillo.fiskcompat.client.effect.WingsEffect;
import com.hendrilillo.fiskcompat.client.effect.WingsuitEffect;
import com.hendrilillo.fiskcompat.client.fiskmodel.FiskModel;
import com.hendrilillo.fiskcompat.client.model.ModelResource;
import com.hendrilillo.fiskcompat.client.model.TabulaModel;
import com.hendrilillo.fiskcompat.client.particle.CloudDef;
import com.hendrilillo.fiskcompat.client.particle.CloudEffects;
import com.hendrilillo.fiskcompat.client.particle.ParticleEmitterDef;
import com.hendrilillo.fiskcompat.client.power.PowerScreens;
import com.hendrilillo.fiskcompat.client.power.SpellClient;
import com.hendrilillo.fiskcompat.client.sound.HeroSounds;
import com.hendrilillo.fiskcompat.client.sound.SoundPacks;
import com.hendrilillo.fiskcompat.client.spell.EarthCrackRenderer;
import com.hendrilillo.fiskcompat.client.spell.IllusionDroneRenderer;
import com.hendrilillo.fiskcompat.client.spell.SpellDuplicateRenderer;
import com.hendrilillo.fiskcompat.client.spell.SpellWhipRenderer;
import com.hendrilillo.fiskcompat.client.trail.TrailDef;
import com.hendrilillo.fiskcompat.client.weapon.FiskItemRenderer;
import com.hendrilillo.fiskcompat.client.weapon.SuitWeapons;
import com.hendrilillo.fiskcompat.client.weapon.WeaponClient;
import com.hendrilillo.fiskcompat.entity.ModEntities;
import com.hendrilillo.fiskcompat.item.ModItems;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.resources.PlayerSkin.Model;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.Pack.Position;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.AddLayers;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.neoforged.neoforge.client.event.ModelEvent.ModifyBakingResult;
import net.neoforged.neoforge.client.event.ModelEvent.RegisterAdditional;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.event.AddPackFindersEvent;

@EventBusSubscriber(
   modid = "fiskcompat",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public final class FiskCompatClient {
   private FiskCompatClient() {
   }

   private static void initSounds() {
      SoundPacks.ensureStarted();
      Net.onSoundTrigger = m -> {
         ClientLevel level = Minecraft.getInstance().level;
         Entity e = level == null ? null : level.getEntity(m.entity());
         if (e != null) {
            if (m.modifier().contains("#")) {
               String[] parts = m.modifier().split("#", 2);
               HeroSounds.fireGadget(e, parts[0], parts[1], m.trigger());
            } else if (!m.suit().isEmpty()) {
               HeroSounds.fireForSuit(e, m.suit(), m.modifier(), m.trigger());
            } else if (m.modifier().isEmpty()) {
               HeroSounds.fireHero(e, m.trigger());
            } else {
               HeroSounds.fireModifier(e, m.modifier(), m.trigger());
            }
         }
      };
      Consumer<Net.RepulsorShot> repulsor = Net.onRepulsorShot;
      Net.onRepulsorShot = m -> {
         repulsor.accept(m);
         ClientLevel level = Minecraft.getInstance().level;
         Entity e = level == null ? null : level.getEntity(m.shooter());
         if (e != null) {
            HeroSounds.fireModifier(e, "fiskheroes:repulsor_blast", "SHOOT");
         }
      };
      Consumer<Net.LightningCast> lightning = Net.onLightningCast;
      Net.onLightningCast = m -> {
         lightning.accept(m);
         ClientLevel level = Minecraft.getInstance().level;
         Entity e = level == null ? null : level.getEntity(m.shooter());
         if (e != null) {
            HeroSounds.fireModifier(e, "fiskheroes:lightning_cast", "SHOOT");
         }
      };
   }

   @SubscribeEvent
   public static void addPacks(AddPackFindersEvent event) {
      if (event.getPackType() == PackType.CLIENT_RESOURCES) {
         AutoFiskItemsClient.generate();
         event.addRepositorySource(
            consumer -> {
               Pack pack = Pack.readMetaAndCreate(
                  HeroPackResources.locationInfo(), HeroPackResources.supplier(), PackType.CLIENT_RESOURCES, new PackSelectionConfig(true, Position.TOP, false)
               );
               if (pack != null) {
                  consumer.accept(pack);
               }
            }
         );
      }
   }

   @SubscribeEvent
   public static void registerRenderers(RegisterRenderers event) {
      event.registerEntityRenderer((EntityType)ModEntities.SENTRY.get(), SentryRenderer::new);
      event.registerEntityRenderer((EntityType)ModEntities.HERO_NPC.get(), HeroNpcRenderer::new);
      event.registerEntityRenderer((EntityType)ModEntities.WEB_ROPE.get(), WebRopeRenderer::new);
      event.registerEntityRenderer((EntityType)ModEntities.WEB_SHOT.get(), WebShotRenderer::new);
      event.registerEntityRenderer((EntityType)ModEntities.TENTACLE.get(), TentacleRenderer::new);
      event.registerEntityRenderer((EntityType)ModEntities.POWER_PROJECTILE.get(), PowerProjectileRenderer::new);
      event.registerEntityRenderer((EntityType)ModEntities.GRAVITY_WAVE.get(), GravityWaveRenderer::new);
      event.registerEntityRenderer((EntityType)ModEntities.SHADOW_DOME.get(), ShadowDomeRenderer::new);
      event.registerEntityRenderer((EntityType)ModEntities.CACTUS.get(), CactusRenderer::new);
      event.registerEntityRenderer((EntityType)ModEntities.SPELL_WHIP.get(), SpellWhipRenderer::new);
      event.registerEntityRenderer((EntityType)ModEntities.EARTH_CRACK.get(), EarthCrackRenderer::new);
      event.registerEntityRenderer((EntityType)ModEntities.SPELL_DUPLICATE.get(), SpellDuplicateRenderer::new);
      event.registerEntityRenderer((EntityType)ModEntities.ILLUSION_DRONE.get(), IllusionDroneRenderer::new);
      WeaponClient.registerRenderers(event);
   }

   @SubscribeEvent
   public static void registerLayers(RegisterLayerDefinitions event) {
      event.registerLayerDefinition(SuitModel.LAYER, SuitModel::create);
   }

   @SubscribeEvent
   public static void addLayers(AddLayers event) {
      for (Model skin : event.getSkins()) {
         if (event.getSkin(skin) instanceof LivingEntityRenderer lr) {
            addTo(lr, event);
         }
      }

      for (EntityType<?> type : event.getEntityTypes()) {
         EntityRenderer<?> r = event.getRenderer(type);
         if (r instanceof LivingEntityRenderer) {
            LivingEntityRenderer lr = (LivingEntityRenderer)r;
            if (lr.getModel() instanceof HumanoidModel) {
               addTo(lr, event);
            }
         }
      }
   }

   private static void addTo(LivingEntityRenderer renderer, AddLayers event) {
      if (renderer.getModel() instanceof HumanoidModel) {
         renderer.addLayer(new SuitLayer(renderer, new SuitModel(event.getEntityModels().bakeLayer(SuitModel.LAYER))));
      }
   }

   @SubscribeEvent
   public static void clientExtensions(RegisterClientExtensionsEvent event) {
      final net.minecraft.client.model.Model empty = new net.minecraft.client.model.Model(RenderType::entityCutoutNoCull) {
         public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
         }
      };
      event.registerItem(
         new IClientItemExtensions() {
            public net.minecraft.client.model.Model getGenericArmorModel(
               LivingEntity livingEntity, ItemStack itemStack, EquipmentSlot equipmentSlot, HumanoidModel<?> original
            ) {
               return empty;
            }
         },
         new Item[]{
            (Item)ModItems.SUIT_HELMET.get(), (Item)ModItems.SUIT_CHESTPLATE.get(), (Item)ModItems.SUIT_LEGGINGS.get(), (Item)ModItems.SUIT_BOOTS.get()
         }
      );
      WeaponClient.registerExtensions(event);
      SuitWeapons.init();
   }

   @SubscribeEvent
   public static void registerModels(RegisterAdditional event) {
      SuitIcons.registerModels(event);
      event.register(FiskItemRenderer.BOW_ICON);
   }

   @SubscribeEvent
   public static void modifyModels(ModifyBakingResult event) {
      SuitIcons.wrapModels(event);
   }

   @SubscribeEvent
   public static void reloadListeners(RegisterClientReloadListenersEvent event) {
      event.registerReloadListener((ResourceManagerReloadListener)manager -> {
         ClientHeroes.clearTextures();
         TabulaModel.clearCache();
         ModelResource.clearCache();
         BipedAnimation.clearCache();
         BeamRendererDef.clearCache();
         HeroSounds.clearCaches();
         ParticleEmitterDef.clearCache();
         FiskModel.clearCache();
      });
   }

   static {
      HeroRendererScript.effectFactory = (type, renderer) -> {
         return switch (type) {
            case "fiskheroes:overlay" -> new OverlayEffect(type, renderer);
            case "fiskheroes:opening_mask" -> new OpeningMaskEffect(type, renderer);
            case "fiskheroes:model" -> new ModelEffect(type, renderer);
            case "fiskheroes:shield" -> new ShieldEffect(type, renderer);
            case "fiskheroes:wingsuit" -> new WingsuitEffect(type, renderer);
            case "fiskheroes:wings" -> new WingsEffect(type, renderer);
            case "fiskcompat:legacy_beam" -> new LegacyBeamEffect(type, renderer);
            case "fiskheroes:cape" -> new CapeEffect(type, renderer);
            case "fiskheroes:lines" -> new LinesEffect(type, renderer);
            case "fiskheroes:booster" -> new BoosterEffect(type, renderer);
            case "fiskheroes:metal_heat" -> new TintOverlayEffects.MetalHeat(type, renderer);
            case "fiskheroes:glowerlay" -> new TintOverlayEffects.Glowerlay(type, renderer);
            case "fiskheroes:vibration" -> new TintOverlayEffects.Vibration(type, renderer);
            case "fiskheroes:ears" -> new BodyShapeEffects.Ears(type, renderer);
            case "fiskheroes:chest" -> new BodyShapeEffects.Chest(type, renderer);
            case "fiskheroes:antennae" -> new BodyShapeEffects.Antennae(type, renderer);
            case "fiskheroes:arm_overlay" -> new BodyShapeEffects.ArmOverlay(type, renderer);
            default -> new EffectObject(type, renderer);
         };
      };
      HeroRendererScript.propertyFactory = (type, renderer) -> new PropertyBinding(type);
      BeamRender.init();
      initSounds();
      CloudEffects.init();
      PowerScreens.init();
      SpellClient.init();
      HeroRendererScript.resourceFactory = (spec, renderer) -> {
         int bar = spec.indexOf(124);
         String type = spec.substring(0, bar);
         String path = spec.substring(bar + 1);

         return switch (type) {
            case "MODEL" -> new ModelResource(path);
            case "ANIMATION" -> new BipedAnimation(path);
            case "ANIMATION_EVENT" -> new AnimationEvent();
            case "BEAM_CONSTELLATION" -> new BeamConstellation();
            case "BEAM_RENDERER" -> BeamRendererDef.get(path);
            case "PARTICLE_EMITTER" -> new ParticleEmitterDef.Ref(path);
            case "PARTICLE_CLOUD" -> CloudDef.get(path);
            case "ICON" -> new IconRef(path);
            case "SHAPE" -> new ShapeRef(path);
            case "MESH" -> new CapeMesh(path);
            case "CAPE_PHYSICS" -> new CapePhysics(renderer);
            case "TRAIL" -> TrailDef.get(path);
            default -> null;
         };
      };
   }
}
