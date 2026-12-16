package com.hendrilillo.fiskcompat.client.effect;

import com.hendrilillo.fiskcompat.client.ClientHeroes;
import com.hendrilillo.fiskcompat.client.LightsRender;
import com.hendrilillo.fiskcompat.client.SuitModel;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class WingsuitEffect extends EffectObject {
   public double unfold = 1.0;

   public WingsuitEffect(String type, HeroRendererScript renderer) {
      super(type, renderer);
   }

   @Override
   public Object getMember(String name) {
      return name.equals("unfold") ? this.unfold : super.getMember(name);
   }

   @Override
   public void setMember(String name, Object value) {
      if (name.equals("unfold")) {
         this.unfold = num(value);
      } else {
         super.setMember(name, value);
      }
   }

   @Override
   protected void render(RenderContext ctx) {
      if (!(this.unfold <= 0.0) && !(this.opacity <= 0.0) && !ctx.firstPerson) {
         ResourceLocation normal = ClientHeroes.heroTexture(this.renderer.texturePath(this.texture.normal), ctx.jsEntity);
         ResourceLocation lights = ClientHeroes.heroTexture(this.renderer.texturePath(this.texture.lights), ctx.jsEntity);
         float a = (float)Math.min(1.0, this.opacity);
         if (normal != null) {
            this.draw(ctx, ctx.buffers.getBuffer(RenderType.entityTranslucent(normal)), (int)(a * 255.0F) << 24 | 16777215, ctx.light);
         }

         if (lights != null) {
            int c = (int)(a * 255.0F);
            this.draw(ctx, ctx.buffers.getBuffer(LightsRender.type(lights)), c << 24 | 16777215, ctx.light);
         }
      }
   }

   private static Vector3f point(ModelPart part, float x, float y, float z) {
      PoseStack p = new PoseStack();
      part.translateAndRotate(p);
      return p.last().pose().transformPosition(x / 16.0F, y / 16.0F, z / 16.0F, new Vector3f());
   }

   private void draw(RenderContext ctx, VertexConsumer vc, int color, int light) {
      SuitModel<?> model = ctx.model;
      float texW = 0.390625F;
      float texH = 0.5F;
      float f = texW;
      float u = 0.0F;
      Vector3f[] p = new Vector3f[]{point(model.body, -4.0F, 17.0F, 0.0F), point(model.body, 4.0F, 17.0F, 0.0F)};
      ModelPart[] arms = new ModelPart[]{model.rightArm, model.leftArm};
      Pose pose = ctx.poseStack.last();
      Matrix4f m = pose.pose();

      for (int i = 0; i < 2; i++) {
         int j = 1 - i * 2;
         Vector3f r1 = point(arms[i], (float)j, -1.0F, 0.0F);
         Vector3f r2 = point(arms[i], (float)j, 8.0F, 0.0F);
         Vector3f n = new Vector3f(r2).sub(r1).cross(new Vector3f(p[i]).sub(r1)).normalize();
         if (!Float.isFinite(n.x)) {
            n.set(0.0F, 0.0F, 1.0F);
         }

         Vector3f nn = pose.normal().transform(new Vector3f(n));
         Vector3f nb = new Vector3f(nn).negate();
         if (this.unfold < 1.0) {
            Vector3f avg = new Vector3f(r2).add(p[i]).mul(0.5F);
            Vector3f rm = new Vector3f(r1).lerp(avg, (float)this.unfold);
            tri(vc, m, nn, color, light, r1, u, 0.0F, r2, u, texH, rm, u + texW / 2.0F, texH);
            tri(vc, m, nn, color, light, rm, u + texW / 2.0F, texH, p[i], u + texW, texH, r1, u, 0.0F);
            u += f;
            tri(vc, m, nb, color, light, rm, u + texW / 2.0F, texH, r2, u, texH, r1, u, 0.0F);
            tri(vc, m, nb, color, light, r1, u, 0.0F, p[i], u + texW, texH, rm, u + texW / 2.0F, texH);
         } else {
            tri(vc, m, nn, color, light, r1, u, 0.0F, r2, u, texH, p[i], u + texW, texH);
            u += f;
            tri(vc, m, nb, color, light, p[i], u + texW, texH, r2, u, texH, r1, u, 0.0F);
         }

         u = texW;
         f *= -1.0F;
      }
   }

   private static void tri(
      VertexConsumer vc,
      Matrix4f m,
      Vector3f n,
      int c,
      int light,
      Vector3f a,
      float ua,
      float va,
      Vector3f b,
      float ub,
      float vb,
      Vector3f d,
      float ud,
      float vd
   ) {
      v(vc, m, a, ua, va, c, light, n);
      v(vc, m, b, ub, vb, c, light, n);
      v(vc, m, d, ud, vd, c, light, n);
      v(vc, m, d, ud, vd, c, light, n);
   }

   private static void v(VertexConsumer vc, Matrix4f m, Vector3f p, float u, float v, int c, int light, Vector3f n) {
      Vector3f q = m.transformPosition(p, new Vector3f());
      vc.addVertex(q.x, q.y, q.z, c, u, v, OverlayTexture.NO_OVERLAY, light, n.x, n.y, n.z);
   }
}
