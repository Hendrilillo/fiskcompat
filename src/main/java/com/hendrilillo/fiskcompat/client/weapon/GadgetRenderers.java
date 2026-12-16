package com.hendrilillo.fiskcompat.client.weapon;

import com.hendrilillo.fiskcompat.client.fiskmodel.FiskModel;
import com.hendrilillo.fiskcompat.content.weapon.gadget.BladeEntity;
import com.hendrilillo.fiskcompat.content.weapon.gadget.ThrownGadgetEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class GadgetRenderers {
   static final ResourceLocation BATARANG = tex("batarang_bvs");
   static final ResourceLocation STAR = tex("throwing_star");
   static final ResourceLocation SMOKE = tex("smoke_pellet");
   static final ResourceLocation FREEZE = tex("freeze_grenade");
   static final ResourceLocation FREEZE_LIGHTS = tex("freeze_grenade_lights");
   static final ResourceLocation GRENADE = tex("grenade");

   private GadgetRenderers() {
   }

   private static ResourceLocation tex(String name) {
      return ResourceLocation.fromNamespaceAndPath("fiskheroes", "textures/models/" + name + ".png");
   }

   public static final class Blade extends EntityRenderer<BladeEntity> {
      public Blade(Context ctx) {
         super(ctx);
      }

      public void render(BladeEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
         boolean star = e.star();
         FiskModel model = FiskModel.get(star ? "ModelThrowingStar" : "ModelBatarangBvS");
         if (model != null) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(pt, e.yRotO, e.getYRot()) - 90.0F));
            pose.translate(0.0, 0.1, 0.0);
            pose.mulPose(Axis.XP.rotationDegrees(180.0F));
            float shake = (float)e.shakeTime - pt;
            if (shake > 0.0F) {
               pose.mulPose(Axis.ZP.rotationDegrees(-Mth.sin(shake * 3.0F) * shake));
            }

            pose.scale(0.25F, 0.25F, 0.25F);
            float spin = Mth.lerp(pt, e.prevSpin, e.spin);
            pose.mulPose(Axis.ZP.rotationDegrees(spin * (float)(star ? 64 : 32)));
            pose.translate(0.0, star ? 0.16 : 0.56, 0.0);
            model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(star ? GadgetRenderers.STAR : GadgetRenderers.BATARANG)), light, -1, "render");
            pose.popPose();
         }

         super.render(e, yaw, pt, pose, buffers, light);
      }

      public ResourceLocation getTextureLocation(BladeEntity e) {
         return e.star() ? GadgetRenderers.STAR : GadgetRenderers.BATARANG;
      }
   }

   public static final class Thrown extends EntityRenderer<ThrownGadgetEntity> {
      public Thrown(Context ctx) {
         super(ctx);
      }

      public void render(ThrownGadgetEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
         ThrownGadgetEntity.Kind k = e.kind();

         FiskModel model = FiskModel.get(switch (k) {
            case SMOKE_PELLET -> "ModelSmokePellet";
            case FREEZE_GRENADE -> "ModelFreezeGrenade";
            case GRENADE -> "ModelGrenade";
         });
         if (model != null) {
            pose.pushPose();
            pose.translate(0.0F, e.getBbHeight() / 2.0F, 0.0F);
            float age = (float)e.tickCount + pt;
            float y = Mth.lerp(pt, e.yRotO, e.getYRot());
            float x = Mth.lerp(pt, e.xRotO, e.getXRot());
            if (k == ThrownGadgetEntity.Kind.GRENADE) {
               pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
               pose.mulPose(Axis.YP.rotationDegrees(y + Mth.lerp(pt, e.prevSpinY, e.spinY) * 20.0F));
               pose.mulPose(Axis.ZP.rotationDegrees(x + Mth.lerp(pt, e.prevSpinX, e.spinX) * 20.0F));
               pose.translate(0.0, 2.8, 0.0);
               pose.scale(2.0F, -2.0F, -2.0F);
            } else {
               pose.mulPose(Axis.YP.rotationDegrees(y - 90.0F));
               pose.mulPose(Axis.ZP.rotationDegrees(x - age * 20.0F));
               float s = k == ThrownGadgetEntity.Kind.SMOKE_PELLET ? 0.3F : 0.5F;
               if (k == ThrownGadgetEntity.Kind.FREEZE_GRENADE) {
                  pose.translate(0.0, 0.025, 0.0);
               }

               pose.scale(s, -s, -s);
            }
            ResourceLocation t = switch (k) {
               case SMOKE_PELLET -> GadgetRenderers.SMOKE;
               case FREEZE_GRENADE -> GadgetRenderers.FREEZE;
               case GRENADE -> GadgetRenderers.GRENADE;
            };
            model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(t)), light, -1, "render");
            if (k == ThrownGadgetEntity.Kind.FREEZE_GRENADE) {
               model.render(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(GadgetRenderers.FREEZE_LIGHTS)), 15728880, -1, "render");
            }

            pose.popPose();
         }

         super.render(e, yaw, pt, pose, buffers, light);
      }

      public ResourceLocation getTextureLocation(ThrownGadgetEntity e) {
         return GadgetRenderers.SMOKE;
      }
   }
}
