package com.hendrilillo.fiskcompat.client.effect;

import com.hendrilillo.fiskcompat.client.LightsRender;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class OverlayEffect extends EffectObject {
   public OverlayEffect(String type, HeroRendererScript renderer) {
      super(type, renderer);
   }

   @Override
   protected void render(RenderContext ctx) {
      if (!(this.opacity <= 0.001)) {
         float alpha = (float)Math.min(1.0, this.opacity);
         int color = (int)(alpha * 255.0F) << 24 | 16777215;
         ResourceLocation normal = this.tex(ctx, this.texture.normal);
         if (ctx.firstPerson && ctx.firstPersonArmPose != null) {
            ResourceLocation lights = this.tex(ctx, this.texture.lights);

            for (String part : ctx.parts) {
               ModelPart arm = part.equals("rightArm") ? ctx.model.rightArm : (part.equals("leftArm") ? ctx.model.leftArm : null);
               if (arm != null) {
                  PartPose saved = arm.storePose();
                  arm.loadPose(ctx.firstPersonArmPose);
                  if (normal != null) {
                     RenderType type = alpha < 1.0F ? RenderType.entityTranslucent(normal) : RenderType.armorCutoutNoCull(normal);
                     arm.render(ctx.poseStack, ctx.buffers.getBuffer(type), ctx.light, OverlayTexture.NO_OVERLAY, color);
                  }

                  if (lights != null) {
                     arm.render(ctx.poseStack, ctx.buffers.getBuffer(LightsRender.type(lights)), ctx.light, OverlayTexture.NO_OVERLAY, color);
                  }

                  arm.loadPose(saved);
               }
            }
         } else {
            if (normal != null) {
               RenderType type = alpha < 1.0F ? RenderType.entityTranslucent(normal) : RenderType.armorCutoutNoCull(normal);
               ctx.model.renderToBuffer(ctx.poseStack, ctx.buffers.getBuffer(type), ctx.light, OverlayTexture.NO_OVERLAY, color);
            }

            ResourceLocation lights = this.tex(ctx, this.texture.lights);
            if (lights != null) {
               ctx.model.renderToBuffer(ctx.poseStack, ctx.buffers.getBuffer(LightsRender.type(lights)), ctx.light, OverlayTexture.NO_OVERLAY, color);
            }
         }
      }
   }
}
