package com.hendrilillo.fiskcompat.client.effect;

import com.hendrilillo.fiskcompat.client.LightsRender;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class OpeningMaskEffect extends EffectObject {
   public OpeningMaskEffect(String type, HeroRendererScript renderer) {
      super(type, renderer);
   }

   @Override
   protected void render(RenderContext ctx) {
      if (!(this.opacity <= 0.001)) {
         ResourceLocation normal = this.tex(ctx, this.texture.normal);
         ResourceLocation lights = this.tex(ctx, this.texture.lights);
         if (normal != null || lights != null) {
            ModelPart head = ctx.model.head;
            PartPose saved = head.storePose();
            boolean visible = head.visible;
            boolean skip = head.skipDraw;
            boolean overlayVisible = ctx.model.headOverlay.visible;
            ctx.poseStack.pushPose();
            ModelPart anchorPart = this.anchor.ignore ? null : anchorPart(ctx.model, this.anchor.part == null ? "head" : this.anchor.part);
            if (anchorPart != null) {
               anchorPart.translateAndRotate(ctx.poseStack);
            }

            float p = (float)Math.max(0.0, Math.min(1.0, this.progress));
            if (this.legacy) {
               float x = (float)Math.sin((double)p * Math.PI / 2.0);
               float y = 1.0F - (float)Math.cos((double)p * Math.PI / 2.0);
               float sc = 1.0F + 0.002F * p;
               ctx.poseStack.translate(x * this.offset[0] / 16.0F, y * this.offset[1] / 16.0F, x * this.offset[2] / 16.0F);
               if (this.rotation[2] != 0.0F) {
                  ctx.poseStack.mulPose(Axis.ZP.rotationDegrees(-this.rotation[2] * p));
               }

               if (this.rotation[1] != 0.0F) {
                  ctx.poseStack.mulPose(Axis.YP.rotationDegrees(-this.rotation[1] * p));
               }

               if (this.rotation[0] != 0.0F) {
                  ctx.poseStack.mulPose(Axis.XP.rotationDegrees(this.rotation[0] * p));
               }

               ctx.poseStack.scale(sc, sc, sc);
            } else {
               ctx.poseStack.translate(this.offset[0] * p / 16.0F, this.offset[1] * p / 16.0F, this.offset[2] * p / 16.0F);
               if (this.rotation[0] != 0.0F) {
                  ctx.poseStack.mulPose(Axis.XP.rotationDegrees(this.rotation[0] * p));
               }

               if (this.rotation[1] != 0.0F) {
                  ctx.poseStack.mulPose(Axis.YP.rotationDegrees(-this.rotation[1] * p));
               }

               if (this.rotation[2] != 0.0F) {
                  ctx.poseStack.mulPose(Axis.ZP.rotationDegrees(-this.rotation[2] * p));
               }
            }

            head.loadPose(PartPose.ZERO);
            head.visible = true;
            head.skipDraw = false;
            ctx.model.headOverlay.visible = true;
            int color = (int)(Math.min(1.0, this.opacity) * 255.0) << 24 | 16777215;
            if (normal != null) {
               RenderType type = this.opacity < 1.0 ? RenderType.entityTranslucent(normal) : RenderType.armorCutoutNoCull(normal);
               head.render(ctx.poseStack, ctx.buffers.getBuffer(type), ctx.light, OverlayTexture.NO_OVERLAY, color);
            }

            if (lights != null) {
               head.render(ctx.poseStack, ctx.buffers.getBuffer(LightsRender.type(lights)), ctx.light, OverlayTexture.NO_OVERLAY, color);
            }

            ctx.poseStack.popPose();
            head.loadPose(saved);
            head.visible = visible;
            head.skipDraw = skip;
            ctx.model.headOverlay.visible = overlayVisible;
         }
      }
   }
}
