package com.hendrilillo.fiskcompat.client.effect;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.js.JsFunction;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;

public class BoosterEffect extends EffectObject {
   private IconRef icon;
   private float sizeX = 2.0F;
   private float sizeY = 4.0F;
   public double flutter = 1.0;
   public double speedScale = 1.0;

   public BoosterEffect(String type, HeroRendererScript renderer) {
      super(type, renderer);
      this.progress = 1.0;
   }

   @Override
   public Object getMember(String name) {
      return switch (name) {
         case "setIcon" -> new JsFunction(name, a -> {
         this.icon = a.length > 0 && a[0] instanceof IconRef i ? i : null;
         return this;
      });
         case "setSize" -> new JsFunction(name, a -> {
         this.sizeX = (float)arg(a, 0, 2.0);
         this.sizeY = (float)arg(a, 1, 4.0);
         return this;
      });
         case "flutter" -> this.flutter;
         case "speedScale" -> this.speedScale;
         default -> super.getMember(name);
      };
   }

   @Override
   public void setMember(String name, Object value) {
      switch (name) {
         case "flutter":
            this.flutter = num(value);
            break;
         case "speedScale":
            this.speedScale = num(value);
            break;
         default:
            super.setMember(name, value);
      }
   }

   @Override
   protected void render(RenderContext ctx) {
      if (this.icon != null && !(this.progress <= 0.0) && !(this.opacity <= 0.0)) {
         LivingEntity e = ctx.entity;
         float ticks = (float)e.tickCount + JSEntity.partialTicks;
         double d = Math.sin((double)(ticks * 3.0F)) / 15.0;
         double vel = 0.0;
         if (this.speedScale > 0.0) {
            double dx = e.xo - e.getX();
            double dy = e.yo - e.getY();
            double dz = e.zo - e.getZ();
            vel = Mth.clamp(Math.sqrt(dx * dx + dy * dy + dz * dz), 0.0, 8.0) * this.speedScale;
         }

         float p = (float)Math.min(this.progress, 1.0);
         float curve = (float)((Math.sin((double)(p * 2.0F - 1.0F) * Math.PI / 2.0) + 1.0) / 2.0);
         float length = (float)((double)curve * (vel * 2.0 + (double)this.sizeY) - d / 3.0);
         float width = (float)((1.0 + d * this.flutter) * (double)this.sizeX / 16.0);
         float alpha = (float)(Math.min(this.opacity, 1.0) * (double)Math.max(0.6F, 1.0F - (float)vel / 5.0F));
         IconRef.Layer l0 = this.icon.layer(0);
         IconRef.Layer l1 = this.icon.layer(1);
         this.renderAll(ctx, mirrored -> fire(ctx.poseStack, ctx, l0, l1, width, length, alpha, ticks));
      }
   }

   private static void fire(PoseStack pose, RenderContext ctx, IconRef.Layer l0, IconRef.Layer l1, float width, float length, float alpha, float ticks) {
      pose.pushPose();
      pose.scale(width, width, width);
      Matrix4f m = pose.last().pose();
      Pose n = pose.last();
      float x = -0.5F;
      float y = 0.0F;
      float z = -0.5F;
      float[] v0 = l0.v(ticks);
      float[] v1 = l1.v(ticks);
      double d4 = (double)x + 0.5 + 0.2;
      double d5 = (double)x + 0.5 - 0.2;
      double d6 = (double)z + 0.5 + 0.2;
      double d7 = (double)z + 0.5 - 0.2;
      double d8 = (double)x + 0.5 - 0.3;
      double d9 = (double)x + 0.5 + 0.3;
      double d10 = (double)z + 0.5 - 0.3;
      double d11 = (double)z + 0.5 + 0.3;
      double e4 = (double)x + 0.5 - 0.5;
      double e5 = (double)x + 0.5 + 0.5;
      double e6 = (double)z + 0.5 - 0.5;
      double e7 = (double)z + 0.5 + 0.5;
      double e8 = (double)x + 0.5 - 0.4;
      double e9 = (double)x + 0.5 + 0.4;
      double e10 = (double)z + 0.5 - 0.4;
      double e11 = (double)z + 0.5 + 0.4;
      VertexConsumer a = ctx.buffers.getBuffer(Types.fire(l0.texture()));
      quad(
         a,
         m,
         n,
         d8,
         (double)length,
         (double)(z + 1.0F),
         1.0,
         (double)v0[0],
         d4,
         0.0,
         (double)(z + 1.0F),
         1.0,
         (double)v0[1],
         d4,
         0.0,
         (double)z,
         0.0,
         (double)v0[1],
         d8,
         (double)length,
         (double)z,
         0.0,
         (double)v0[0],
         (double)alpha
      );
      quad(
         a,
         m,
         n,
         d9,
         (double)length,
         (double)z,
         1.0,
         (double)v0[0],
         d5,
         0.0,
         (double)z,
         1.0,
         (double)v0[1],
         d5,
         0.0,
         (double)(z + 1.0F),
         0.0,
         (double)v0[1],
         d9,
         (double)length,
         (double)(z + 1.0F),
         0.0,
         (double)v0[0],
         (double)alpha
      );
      quad(
         a,
         m,
         n,
         (double)x,
         (double)length,
         e11,
         0.0,
         (double)v0[0],
         (double)x,
         0.0,
         e7,
         0.0,
         (double)v0[1],
         (double)(x + 1.0F),
         0.0,
         e7,
         1.0,
         (double)v0[1],
         (double)(x + 1.0F),
         (double)length,
         e11,
         1.0,
         (double)v0[0],
         (double)alpha
      );
      quad(
         a,
         m,
         n,
         (double)(x + 1.0F),
         (double)length,
         e10,
         0.0,
         (double)v0[0],
         (double)(x + 1.0F),
         0.0,
         e6,
         0.0,
         (double)v0[1],
         (double)x,
         0.0,
         e6,
         1.0,
         (double)v0[1],
         (double)x,
         (double)length,
         e10,
         1.0,
         (double)v0[0],
         (double)alpha
      );
      VertexConsumer b = ctx.buffers.getBuffer(Types.fire(l1.texture()));
      quad(
         b,
         m,
         n,
         (double)(x + 1.0F),
         (double)length,
         d11,
         1.0,
         (double)v1[0],
         (double)(x + 1.0F),
         0.0,
         d7,
         1.0,
         (double)v1[1],
         (double)x,
         0.0,
         d7,
         0.0,
         (double)v1[1],
         (double)x,
         (double)length,
         d11,
         0.0,
         (double)v1[0],
         (double)alpha
      );
      quad(
         b,
         m,
         n,
         (double)x,
         (double)length,
         d10,
         1.0,
         (double)v1[0],
         (double)x,
         0.0,
         d6,
         1.0,
         (double)v1[1],
         (double)(x + 1.0F),
         0.0,
         d6,
         0.0,
         (double)v1[1],
         (double)(x + 1.0F),
         (double)length,
         d10,
         0.0,
         (double)v1[0],
         (double)alpha
      );
      quad(
         b,
         m,
         n,
         e8,
         (double)length,
         (double)z,
         0.0,
         (double)v1[0],
         e4,
         0.0,
         (double)z,
         0.0,
         (double)v1[1],
         e4,
         0.0,
         (double)(z + 1.0F),
         1.0,
         (double)v1[1],
         e8,
         (double)length,
         (double)(z + 1.0F),
         1.0,
         (double)v1[0],
         (double)alpha
      );
      quad(
         b,
         m,
         n,
         e9,
         (double)length,
         (double)(z + 1.0F),
         0.0,
         (double)v1[0],
         e5,
         0.0,
         (double)(z + 1.0F),
         0.0,
         (double)v1[1],
         e5,
         0.0,
         (double)z,
         1.0,
         (double)v1[1],
         e9,
         (double)length,
         (double)z,
         1.0,
         (double)v1[0],
         (double)alpha
      );
      pose.popPose();
   }

   private static void quad(VertexConsumer vc, Matrix4f m, Pose n, double... q) {
      float alpha = (float)q[20];

      for (int i = 0; i < 4; i++) {
         vc.addVertex(m, (float)q[i * 5], (float)q[i * 5 + 1], (float)q[i * 5 + 2])
            .setColor(1.0F, 1.0F, 1.0F, alpha)
            .setUv((float)q[i * 5 + 3], (float)q[i * 5 + 4])
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(n, 0.0F, 1.0F, 0.0F);
      }
   }

   /**
    * Fuego de los propulsores: como en Fisk, a brillo completo y sin la sombra de la luz del mundo (con la de las
    * entidades normales los dos planos cruzados salían oscuros, como rectángulos marrones o grises).
    */
   public static final class Types extends RenderType {
      private static final java.util.function.Function<net.minecraft.resources.ResourceLocation, RenderType> FIRE = net.minecraft.Util.memoize(
         tex -> create(
            "fiskcompat_booster_fire",
            com.mojang.blaze3d.vertex.DefaultVertexFormat.NEW_ENTITY,
            com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS,
            1536,
            false,
            true,
            CompositeState.builder()
               .setShaderState(RENDERTYPE_EYES_SHADER)
               .setTextureState(new TextureStateShard(tex, false, false))
               .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
               .setCullState(NO_CULL)
               .setWriteMaskState(COLOR_WRITE)
               .createCompositeState(false)
         )
      );

      private Types() {
         super("fiskcompat_dummy", com.mojang.blaze3d.vertex.DefaultVertexFormat.NEW_ENTITY, com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, 256, false, false, () -> {
         }, () -> {
         });
      }

      public static RenderType fire(net.minecraft.resources.ResourceLocation tex) {
         return FIRE.apply(tex);
      }
   }
}
