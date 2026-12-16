package com.hendrilillo.fiskcompat.client.cape;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.ClientHeroes;
import com.hendrilillo.fiskcompat.client.effect.EffectObject;
import com.hendrilillo.fiskcompat.client.effect.RenderContext;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.js.JsFunction;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class CapeEffect extends EffectObject {
   private CapeMesh mesh;
   public double rigid;
   public double length = 24.0;
   public double width = 14.0;

   public CapeEffect(String type, HeroRendererScript renderer) {
      super(type, renderer);
      this.anchor.part = "body";
   }

   @Override
   public Object getMember(String name) {
      return switch (name) {
         case "setMesh" -> new JsFunction(name, a -> {
         this.mesh = a.length > 0 && a[0] instanceof CapeMesh m ? m : null;
         return this;
      });
         case "setAnchor" -> new JsFunction(name, a -> {
         this.anchor.part = a.length > 0 ? String.valueOf(a[0]) : "body";
         return this;
      });
         case "rigid" -> this.rigid;
         case "length" -> this.length;
         case "width" -> this.width;
         default -> super.getMember(name);
      };
   }

   @Override
   public void setMember(String name, Object value) {
      switch (name) {
         case "rigid":
            this.rigid = num(value);
            break;
         case "length":
            this.length = num(value);
            break;
         case "width":
            this.width = num(value);
            break;
         default:
            super.setMember(name, value);
      }
   }

   @Override
   protected void render(RenderContext ctx) {
      if (this.mesh != null && !(this.opacity <= 0.0)) {
         if (!ctx.firstPerson || "rightArm".equals(this.anchor.part)) {
            ResourceLocation tex = this.tex(ctx, this.texture.normal);
            if (tex != null) {
               LivingEntity e = ctx.entity;
               float pt = JSEntity.partialTicks;
               float texLength = (float)this.length;
               float texWidth = (float)this.width;
               float maxV = texLength / 32.0F;
               float maxU = texWidth / 64.0F;
               CapeMesh.Resolution res = new CapeMesh.Resolution();
               this.mesh.loadData(ctx.jsEntity, texWidth, texLength, res);
               float divs = res.widthSegs > 0.0F ? res.widthSegs : texWidth / 2.0F;
               float segs = res.lengthSegs > 0.0F ? res.lengthSegs : texLength;
               PoseStack pose = ctx.poseStack;
               pose.pushPose();
               pose.translate(-this.offset[0] / 16.0F, this.offset[1] / 16.0F, this.offset[2] / 16.0F);
               ModelPart part = anchorPart(ctx.model, this.anchor.part);
               if (part != null) {
                  part.translateAndRotate(pose);
               }

               pose.translate(0.0F, -0.02F, 0.1575F);
               CapePhysics.State st = CapePhysics.state(e);
               float angle = st.angle(pt);
               float flare = st.flare(pt);
               float curve = 0.0F;
               if (this.rigid < 1.0) {
                  curve = (float)Math.toRadians((double)((Mth.cos(st.curve(pt) * 1.5F) - 1.0F) / segs * 40.0F)) * (float)(1.0 - this.rigid);
                  angle = Mth.clamp(angle, 0.0F, 160.0F);
                  angle += Mth.sin(e.walkAnimation.speed(pt) * 10.0F);
                  angle -= flare * flare * 10.0F - 6.0F;
                  angle += Mth.wrapDegrees(6.0F - angle) * (float)this.rigid;
                  if (angle != 0.0F) {
                     pose.mulPose(Axis.XP.rotationDegrees(angle));
                  }
               } else {
                  pose.mulPose(Axis.XP.rotationDegrees(6.0F));
               }

               float w = texWidth / 16.0F / 2.0F;
               float l = texLength / 16.0F;
               float a = (float)Math.min(this.opacity, 1.0);
               VertexConsumer vc = ctx.buffers.getBuffer(a < 1.0F ? RenderType.entityTranslucentCull(tex) : RenderType.entityCutout(tex));
               Matrix4f m = pose.last().pose();
               Pose n = pose.last();
               int color = (int)(a * 255.0F) << 24 | 16777215;

               for (float div = -divs; div < divs; div++) {
                  float xp0 = div / divs;
                  float xp1 = (div + 1.0F) / divs;
                  CapeMesh.Vertex p00 = this.mesh.evaluate(xp0, 0.0F, w, l);
                  CapeMesh.Vertex p10 = this.mesh.evaluate(xp1, 0.0F, w, l);
                  float ang = 0.0F;

                  for (int seg = 0; (float)seg < segs; seg++) {
                     float yp1 = ((float)seg + Math.min(segs - (float)seg, 1.0F)) / segs;
                     CapeMesh.Vertex p01 = this.mesh.evaluate(xp0, yp1, w, l);
                     CapeMesh.Vertex p11 = this.mesh.evaluate(xp1, yp1, w, l);
                     ang += curve;
                     float c = Mth.cos(ang);
                     float s = Mth.sin(ang);
                     bend(p01, c, s);
                     bend(p11, c, s);
                     float u0 = maxU * (xp0 + 1.0F) / 2.0F;
                     float u1 = maxU * (xp1 + 1.0F) / 2.0F;
                     float v0 = maxV * (float)seg / segs;
                     float v1 = maxV * yp1;
                     float[][] q = new float[][]{
                        {(float)(-p00.vertX), (float)p00.vertY, (float)p00.vertZ, u0, v0},
                        {(float)(-p01.vertX), (float)p01.vertY, (float)p01.vertZ, u0, v1},
                        {(float)(-p11.vertX), (float)p11.vertY, (float)p11.vertZ, u1, v1},
                        {(float)(-p10.vertX), (float)p10.vertY, (float)p10.vertZ, u1, v0}
                     };
                     quad(vc, m, n, q, 0.0F, false, color, ctx.light);
                     quad(vc, m, n, q, maxU, true, color, ctx.light);
                     p00 = p01;
                     p10 = p11;
                  }
               }

               pose.popPose();
            }
         }
      }
   }

   private static void bend(CapeMesh.Vertex v, float c, float s) {
      double y = v.vertY * (double)c + v.vertZ * (double)s;
      v.vertZ = v.vertZ * (double)c - v.vertY * (double)s;
      v.vertY = y;
   }

   private static void quad(VertexConsumer vc, Matrix4f m, Pose n, float[][] q, float du, boolean flip, int color, int light) {
      Vector3f a = new Vector3f(q[1][0] - q[0][0], q[1][1] - q[0][1], q[1][2] - q[0][2]);
      Vector3f b = new Vector3f(q[3][0] - q[0][0], q[3][1] - q[0][1], q[3][2] - q[0][2]);
      Vector3f nor = a.cross(b);
      if (nor.lengthSquared() > 0.0F) {
         nor.normalize();
      }

      if (flip) {
         nor.negate();
      }

      for (int k = 0; k < 4; k++) {
         float[] p = q[flip ? 3 - k : k];
         vc.addVertex(m, p[0], p[1], p[2])
            .setColor(color)
            .setUv(p[3] + du, p[4])
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(n, nor.x, nor.y, nor.z);
      }
   }

   @EventBusSubscriber(
      modid = "fiskcompat",
      value = {Dist.CLIENT}
   )
   public static final class Ticker {
      public Ticker() {
      }

      @SubscribeEvent
      public static void tick(Post event) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && !mc.isPaused()) {
            for (Entity en : mc.level.entitiesForRendering()) {
               if (en instanceof LivingEntity) {
                  LivingEntity e = (LivingEntity)en;
                  ActiveHero hero = ActiveHero.of(e);
                  if (hero != null) {
                     HeroRendererScript r = ClientHeroes.renderer(hero.suitId);
                     List<CapePhysics> list = r == null ? null : CapePhysics.BY_RENDERER.get(r);
                     if (list != null) {
                        for (CapePhysics p : list) {
                           p.tick(e);
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
