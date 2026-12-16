package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.anim.BodyAnimator;
import com.hendrilillo.fiskcompat.client.effect.RenderContext;
import com.hendrilillo.fiskcompat.dev.AutoTest;
import com.hendrilillo.fiskcompat.item.SuitItem;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "fiskcompat",
   value = {Dist.CLIENT}
)
public final class FirstPersonArm {
   private static SuitModel<AbstractClientPlayer> model;
   private static BodyAnimator.FirstPerson pendingLeft;
   public static boolean packArmDrawn;
   private static final Matrix4f CAMERA_POSE = new Matrix4f();
   private static final Matrix3f CAMERA_NORMAL = new Matrix3f();

   private FirstPersonArm() {
   }

   private static SuitModel<AbstractClientPlayer> model() {
      if (model == null) {
         model = new SuitModel(Minecraft.getInstance().getEntityModels().bakeLayer(SuitModel.LAYER));
      }

      return model;
   }

   private static HeroRendererScript renderer(AbstractClientPlayer player) {
      String suitId = SuitItem.heroId(player.getItemBySlot(EquipmentSlot.CHEST));
      return suitId == null ? null : ClientHeroes.renderer(suitId);
   }

   @SubscribeEvent
   public static void renderArm(RenderArmEvent event) {
      pendingLeft = null;
      packArmDrawn = false;
      AbstractClientPlayer player = event.getPlayer();
      HeroRendererScript r = renderer(player);
      if (r != null) {
         boolean right = event.getArm() == HumanoidArm.RIGHT;
         float pt = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
         JSEntity.partialTicks = pt;
         SuitModel<AbstractClientPlayer> m = model();
         BodyAnimator.FirstPerson fp = null;

         try {
            fp = BodyAnimator.firstPerson(player, m, pt);
            if (fp != null) {
               if (right) {
                  fp.applyRight(event.getPoseStack());
               } else {
                  fp.applyLeft(event.getPoseStack());
               }
            }
         } catch (Throwable var8) {
            if (AutoTest.ENABLED) {
               FiskCompat.LOGGER.error("[autotest] fp anim", var8);
            }
         }

         drawSuitArm(player, r, m, event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), right, true);
         if (HeroOpacity.min(player) < 1.0F) {
            event.setCanceled(true);
         }

         if (right && fp != null && fp.bothArms() && player.getOffhandItem().isEmpty()) {
            pendingLeft = fp;
         }
      }
   }

   @SubscribeEvent
   public static void renderHand(RenderHandEvent event) {
      if (event.getHand() == InteractionHand.MAIN_HAND) {
         CAMERA_POSE.set(event.getPoseStack().last().pose());
         CAMERA_NORMAL.set(event.getPoseStack().last().normal());
      } else if (event.getHand() == InteractionHand.OFF_HAND) {
         BodyAnimator.FirstPerson fp = pendingLeft;
         pendingLeft = null;
         Minecraft mc = Minecraft.getInstance();
         AbstractClientPlayer player = mc.player;
         if (fp != null && !packArmDrawn && player != null && event.getItemStack().isEmpty() && !player.isInvisible()) {
            HeroRendererScript r = renderer(player);
            if (r != null) {
               PoseStack pose = event.getPoseStack();
               pose.pushPose();
               float f = -1.0F;
               pose.translate(f * 0.64000005F, -0.6F, -0.71999997F);
               pose.mulPose(Axis.YP.rotationDegrees(f * 45.0F));
               pose.translate(f * -1.0F, 3.6F, 3.5F);
               pose.mulPose(Axis.ZP.rotationDegrees(f * 120.0F));
               pose.mulPose(Axis.XP.rotationDegrees(200.0F));
               pose.mulPose(Axis.YP.rotationDegrees(f * -135.0F));
               pose.translate(f * 5.6F, 0.0F, 0.0F);
               fp.applyLeft(pose);
               if (mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer pr) {
                  pr.renderLeftHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
               }

               drawSuitArm(player, r, model(), pose, event.getMultiBufferSource(), event.getPackedLight(), false, false);
               pose.popPose();
               event.setCanceled(true);
            }
         }
      }
   }

   private static void drawSuitArm(
      AbstractClientPlayer player,
      HeroRendererScript r,
      SuitModel<AbstractClientPlayer> m,
      PoseStack pose,
      MultiBufferSource buffers,
      int light,
      boolean right,
      boolean effects
   ) {
      try {
         JSEntity js = JSEntity.of(player);
         HeroRendererScript.Slot slot = HeroRendererScript.Slot.CHESTPLATE;
         m.attackTime = 0.0F;
         m.crouching = false;
         m.swimAmount = 0.0F;
         m.setupAnim(player, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
         List<String> parts = List.of(right ? "rightArm" : "leftArm");
         m.showParts(parts);
         ModelPart arm = right ? m.rightArm : m.leftArm;
         arm.xRot = 0.0F;
         PartPose armPose = arm.storePose();
         float alpha = HeroOpacity.of(player, r, js, slot);
         ResourceLocation tex = ClientHeroes.heroTexture(r.texturePath(r.textureKey(js, slot)), js);
         if (tex != null && alpha > 0.004F) {
            if (alpha < 1.0F) {
               arm.render(
                  pose, buffers.getBuffer(RenderType.entityTranslucent(tex)), light, OverlayTexture.NO_OVERLAY, ARGB32.colorFromFloat(alpha, 1.0F, 1.0F, 1.0F)
               );
            } else {
               arm.render(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(tex)), light, OverlayTexture.NO_OVERLAY);
            }
         }

         ResourceLocation lights = ClientHeroes.heroTexture(r.texturePath(r.lightsKey(js, slot)), js);
         if (lights != null && alpha > 0.004F) {
            arm.render(pose, buffers.getBuffer(LightsRender.type(lights)), light, OverlayTexture.NO_OVERLAY, LightsRender.fade(alpha));
         }

         if (effects) {
            EquipmentSlot[] slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

            for (int i = 0; i < 4; i++) {
               String id = SuitItem.heroId(player.getItemBySlot(slots[i]));
               HeroRendererScript pr = id == null ? null : ClientHeroes.renderer(id);
               if (pr != null && pr.hasFunction("render")) {
                  HeroRendererScript.Slot ps = HeroRendererScript.Slot.values()[i];
                  RenderContext.current = new RenderContext(pose, buffers, light, m, player, js, ps, pr, parts);
                  RenderContext.current.firstPerson = true;
                  RenderContext.current.firstPersonArmPose = armPose;
                  RenderContext.current.alpha = HeroOpacity.of(player, pr, js, ps);
                  RenderContext.current.cameraPose = CAMERA_POSE;
                  RenderContext.current.cameraNormal = CAMERA_NORMAL;

                  try {
                     pr.call("render", js, ps.name(), true);
                  } catch (Throwable var26) {
                     if (AutoTest.ENABLED) {
                        FiskCompat.LOGGER.error("[autotest] fp render " + ps, var26);
                     }
                  } finally {
                     RenderContext.current = null;
                  }
               }
            }
         }
      } catch (Throwable var28) {
         if (AutoTest.ENABLED) {
            FiskCompat.LOGGER.error("[autotest] fp arm", var28);
         }
      }
   }
}
