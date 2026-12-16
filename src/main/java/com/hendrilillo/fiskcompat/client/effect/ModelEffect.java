package com.hendrilillo.fiskcompat.client.effect;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.ClientHeroes;
import com.hendrilillo.fiskcompat.client.LightsRender;
import com.hendrilillo.fiskcompat.client.model.ModelResource;
import com.hendrilillo.fiskcompat.client.model.TabulaModel;
import com.hendrilillo.fiskcompat.js.JsFunction;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class ModelEffect extends EffectObject {
   private ModelResource model;
   public static int rendered;

   public ModelEffect(String type, HeroRendererScript renderer) {
      super(type, renderer);
   }

   @Override
   public Object getMember(String name) {
      if (name.equals("setModel")) {
         return new JsFunction("setModel", a -> {
            this.model = a.length > 0 && a[0] instanceof ModelResource m ? m : null;
            return this;
         });
      } else {
         return name.equals("model") ? this.model : super.getMember(name);
      }
   }

   @Override
   protected void render(RenderContext ctx) {
      if (this.model != null && !(this.opacity <= 0.001)) {
         TabulaModel tbl = this.model.model();
         if (tbl != null) {
            ResourceLocation normal = ClientHeroes.heroTexture(this.renderer.texturePath(this.model.texture.normal), ctx.jsEntity);
            ResourceLocation lights = ClientHeroes.heroTexture(this.renderer.texturePath(this.model.texture.lights), ctx.jsEntity);
            if (normal != null || lights != null) {
               this.model.animate(tbl, ctx.jsEntity, ctx.entity, JSEntity.partialTicks);
               rendered++;
               TabulaModel mirror = this.model.generateMirror && this.mirror ? this.model.mirroredModel() : null;
               if (mirror != null) {
                  TabulaModel.transferMirrored(tbl, mirror);
               }

               this.renderAll(ctx, mirrored -> this.draw(ctx, mirrored && mirror != null ? mirror : tbl, normal, lights));
            }
         }
      }
   }

   @Override
   protected EffectObject.MirrorMode mirrorMode() {
      return this.model != null && this.model.generateMirror ? EffectObject.MirrorMode.NONE : EffectObject.MirrorMode.ROTATED;
   }

   private void draw(RenderContext ctx, TabulaModel tbl, ResourceLocation normal, ResourceLocation lights) {
      float a = (float)Math.min(1.0, this.opacity);
      int color = (int)(a * 255.0F) << 24 | 16777215;
      int c = (int)(a * 255.0F);
      int lightColor = c << 24 | 16777215;
      if (normal != null) {
         RenderType type = this.opacity < 1.0 ? RenderType.entityTranslucent(normal) : RenderType.entityCutoutNoCull(normal);
         VertexConsumer vc = ctx.buffers.getBuffer(type);

         for (ModelPart root : tbl.roots) {
            root.render(ctx.poseStack, vc, ctx.light, OverlayTexture.NO_OVERLAY, color);
         }
      }

      if (lights != null) {
         VertexConsumer vc = ctx.buffers.getBuffer(LightsRender.type(lights));

         for (ModelPart root : tbl.roots) {
            root.render(ctx.poseStack, vc, ctx.light, OverlayTexture.NO_OVERLAY, lightColor);
         }
      }
   }
}
