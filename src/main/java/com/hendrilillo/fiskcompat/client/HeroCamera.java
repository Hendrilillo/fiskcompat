package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.beam.PropertyBinding;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.power.HeroMovement;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.FluidTags;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent.Pre;
import net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles;

@EventBusSubscriber(
   modid = "fiskcompat",
   value = {Dist.CLIENT}
)
public final class HeroCamera {
   public static float nightVision = -1.0F;
   public static float nightVisionFog = 1.0F;

   private HeroCamera() {
   }

   private static HeroRendererScript renderer(LocalPlayer p) {
      ActiveHero hero = ActiveHero.of(p);
      return hero == null ? null : ClientHeroes.renderer(hero.suitId);
   }

   @SubscribeEvent
   public static void frame(Pre event) {
      nightVision = -1.0F;
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer p = mc.player;
      if (p != null && mc.level != null) {
         HeroRendererScript r = renderer(p);
         if (r != null) {
            JSEntity js = JSEntity.of(p);
            JSEntity.partialTicks = event.getPartialTick().getGameTimeDeltaPartialTick(false);

            for (Object o : r.properties()) {
               if (o instanceof PropertyBinding pb && pb.type.equals("fiskheroes:night_vision") && pb.test(js)) {
                  if (pb.bool("firstPersonOnly", false) && !mc.options.getCameraType().isFirstPerson()) {
                     return;
                  }

                  if (pb.bool("underwaterOnly", false) && !p.isEyeInFluid(FluidTags.WATER)) {
                     return;
                  }

                  nightVision = (float)pb.num("factor", 1.0);
                  nightVisionFog = (float)pb.num("fogStrength", 1.0);
                  return;
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void upsideDown(ComputeCameraAngles event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && event.getCamera().getEntity() == mc.player) {
         float roll = HeroMovement.cameraRoll(mc.player, (float)event.getPartialTick());
         if (roll != 0.0F) {
            event.setRoll(event.getRoll() + roll);
         }
      }
   }

   @SubscribeEvent
   public static void shake(ComputeCameraAngles event) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer p = mc.player;
      if (p != null && event.getCamera().getEntity() == p) {
         HeroRendererScript r = renderer(p);
         if (r != null) {
            JSEntity js = JSEntity.of(p);

            for (Object o : r.properties()) {
               if (o instanceof PropertyBinding) {
                  PropertyBinding pb = (PropertyBinding)o;
                  if (pb.type.equals("fiskheroes:camera_shake") && pb.test(js)) {
                     double factor = pb.num("factor", 0.0);
                     if (!(factor <= 0.0)) {
                        double vel = p.getDeltaMovement().length();
                        float f = (float)(factor * Math.pow(vel, pb.num("intensity", 0.0)));
                        Random rand = new Random((long)p.tickCount);
                        event.setRoll(event.getRoll() + (1.0F - rand.nextFloat() * 2.0F) * f);
                        event.setYaw(event.getYaw() + (1.0F - rand.nextFloat() * 2.0F) * f);
                        event.setPitch(event.getPitch() + (1.0F - rand.nextFloat() * 2.0F) * f);
                     }
                  }
               }
            }
         }
      }
   }
}
