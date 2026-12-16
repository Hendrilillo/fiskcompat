package com.hendrilillo.fiskcompat.client.effect;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.beam.PropertyBinding;
import com.hendrilillo.fiskcompat.js.JsFunction;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor.ARGB32;

public final class TintOverlayEffects {
   private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

   private TintOverlayEffects() {
   }

   public static final class Glowerlay extends TintOverlayEffects.Tinted {
      public Glowerlay(String type, HeroRendererScript renderer) {
         super(type, renderer, 16777215);
      }

      @Override
      protected void render(RenderContext ctx) {
         if (!(this.opacity <= 0.001)) {
            int c = this.color.rgb;
            int col = ARGB32.colorFromFloat(
               (float)Math.min(this.opacity, 1.0), (float)(c >> 16 & 0xFF) / 255.0F, (float)(c >> 8 & 0xFF) / 255.0F, (float)(c & 0xFF) / 255.0F
            );
            ctx.model
               .renderToBuffer(
                  ctx.poseStack,
                  ctx.buffers.getBuffer(RenderType.entityTranslucentEmissive(TintOverlayEffects.WHITE)),
                  15728880,
                  OverlayTexture.NO_OVERLAY,
                  col
               );
         }
      }
   }

   public static final class MetalHeat extends TintOverlayEffects.Tinted {
      public MetalHeat(String type, HeroRendererScript renderer) {
         super(type, renderer, 16760703);
      }

      @Override
      protected void render(RenderContext ctx) {
         if (!(this.opacity <= 0.001)) {
            ResourceLocation tex = this.tex(ctx, this.texture.normal);
            if (tex != null) {
               float o = (float)Math.min(this.opacity, 1.0);
               int c = this.color.rgb;
               int col = ARGB32.colorFromFloat(1.0F, (float)(c >> 16 & 0xFF) / 255.0F * o, (float)(c >> 8 & 0xFF) / 255.0F * o, (float)(c & 0xFF) / 255.0F * o);
               ctx.model.renderToBuffer(ctx.poseStack, ctx.buffers.getBuffer(RenderType.eyes(tex)), 15728880, OverlayTexture.NO_OVERLAY, col);
            }
         }
      }
   }

   abstract static class Tinted extends EffectObject {
      final PropertyBinding.ColorRef color = new PropertyBinding.ColorRef();

      Tinted(String type, HeroRendererScript renderer, int def) {
         super(type, renderer);
         this.color.rgb = def;
      }

      @Override
      public Object getMember(String name) {
         if (name.equals("color")) {
            return this.color;
         } else {
            return name.equals("includeEffects") ? new JsFunction(name, a -> null) : super.getMember(name);
         }
      }
   }

   public static final class Vibration extends TintOverlayEffects.Tinted {
      public Vibration(String type, HeroRendererScript renderer) {
         super(type, renderer, 16777215);
      }

      @Override
      protected void render(RenderContext ctx) {
         ResourceLocation tex = this.tex(ctx, this.renderer.textureKey(ctx.jsEntity, ctx.slot));
         if (tex != null) {
            int q = 2;
            int layers = 10 * q;
            float smear = 0.03F / (float)q;
            float spread = 0.075F;
            float a = 1.0F / (float)layers;
            float t = 18.0F;
            float ticks = (float)ctx.entity.tickCount + JSEntity.partialTicks;
            VertexConsumer vc = ctx.buffers.getBuffer(RenderType.entityTranslucent(tex));
            int col = ARGB32.colorFromFloat(a, 1.0F, 1.0F, 1.0F);

            for (int i = 0; i < layers; i++) {
               double d = Math.sin((double)((ticks - (float)i * smear) * t)) * (double)spread;
               double d1 = Math.cos((double)((ticks - (float)i * smear) * t * 2.0F)) * (double)spread;
               ctx.poseStack.pushPose();
               ctx.poseStack.translate(d, 0.0, -d1 / 2.0);
               ctx.model.renderToBuffer(ctx.poseStack, vc, ctx.light, OverlayTexture.NO_OVERLAY, col);
               ctx.poseStack.popPose();
            }
         }
      }
   }
}
