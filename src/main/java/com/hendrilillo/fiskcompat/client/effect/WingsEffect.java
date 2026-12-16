package com.hendrilillo.fiskcompat.client.effect;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.LightsRender;
import com.hendrilillo.fiskcompat.client.anim.BipedAnimation;
import com.hendrilillo.fiskcompat.client.anim.BodyAnimator;
import com.hendrilillo.fiskcompat.fsk.FskScript;
import com.hendrilillo.fiskcompat.js.JsFunction;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class WingsEffect extends EffectObject {
   public double unfold = 1.0;
   public double shieldUnfold;
   private float yOffset;
   private BipedAnimation animation;
   private WingsEffect.Seg[] right;
   private WingsEffect.Seg[] left;

   public WingsEffect(String type, HeroRendererScript renderer) {
      super(type, renderer);
      this.anchor.part = "body";
      this.build();
   }

   @Override
   public Object getMember(String name) {
      return switch (name) {
         case "unfold" -> this.unfold;
         case "shieldUnfold" -> this.shieldUnfold;
         case "setYOffset" -> new JsFunction(name, a -> {
         this.yOffset = (float)arg(a, 0, 0.0);
         this.build();
         return this;
      });
         case "bindAnimation" -> new JsFunction(name, a -> {
         this.animation = new BipedAnimation(a.length > 0 ? String.valueOf(a[0]) : "");
         return this.animation;
      });
         default -> super.getMember(name);
      };
   }

   @Override
   public void setMember(String name, Object value) {
      switch (name) {
         case "unfold":
            this.unfold = num(value);
            break;
         case "shieldUnfold":
            this.shieldUnfold = num(value);
            break;
         default:
            super.setMember(name, value);
      }
   }

   private void build() {
      this.right = new WingsEffect.Seg[16];
      this.left = new WingsEffect.Seg[16];

      for (int side = 0; side < 2; side++) {
         WingsEffect.Seg[] shapes = side == 0 ? this.right : this.left;
         int prog = side == 0 ? 26 : 0;
         int i = side * 2 - 1;

         for (int seg = 0; seg < 8; seg++) {
            int width = (seg != 0 && seg != 7 ? 3 : 4) * i;
            float y = seg == 0 ? this.yOffset - 2.0F : 0.0F;
            prog += width;
            WingsEffect.Seg top = new WingsEffect.Seg(
               new float[][]{
                  {0.0F, y + 4.0F, 0.0F, (float)(prog - width), (float)(8 * side + 4)},
                  {(float)width, y + 4.0F, 0.0F, (float)prog, (float)(8 * side + 4)},
                  {(float)width, y, 0.0F, (float)prog, (float)(8 * side)},
                  {0.0F, y, 0.0F, (float)(prog - width), (float)(8 * side)}
               }
            );
            WingsEffect.Seg bottom = new WingsEffect.Seg(
               new float[][]{
                  {0.0F, 4.0F, 0.0F, (float)prog, (float)(8 * side + 8)},
                  {(float)(-width), 4.0F, 0.0F, (float)(prog - width), (float)(8 * side + 8)},
                  {(float)(-width), 0.0F, 0.0F, (float)(prog - width), (float)(8 * side + 4)},
                  {0.0F, 0.0F, 0.0F, (float)prog, (float)(8 * side + 4)}
               }
            );
            top.children.add(bottom);
            shapes[seg] = top;
            shapes[seg + 8] = bottom;
            if (seg > 0) {
               shapes[seg - 1].children.add(top);
            }
         }
      }

      this.resetAngles();
   }

   private static void rot(WingsEffect.Seg s, float x, float y, float z) {
      s.rx = x;
      s.ry = y;
      s.rz = z;
   }

   private static void point(WingsEffect.Seg s, float x, float y, float z) {
      s.px = x;
      s.py = y;
      s.pz = z;
   }

   private void resetAngles() {
      for (int side = 0; side < 2; side++) {
         WingsEffect.Seg[] s = side == 0 ? this.right : this.left;
         int i = side * 2 - 1;
         rot(s[0], 0.0F, 0.0F, (float) (Math.PI / 2) * (float)i);
         rot(s[1], 0.0F, 0.0F, (float) (Math.PI / 5) * (float)i);
         rot(s[2], 0.0F, 0.0F, 1.0821041F * (float)i);
         rot(s[3], 0.0F, 0.0F, 1.1693707F * (float)i);
         rot(s[4], 0.0F, 0.0F, 1.012291F * (float)i);
         rot(s[5], 0.0F, 0.0F, 1.1868238F * (float)i);
         rot(s[6], 0.0F, 0.0F, 1.2740904F * (float)i);
         rot(s[7], 0.0F, 0.0F, (float) (Math.PI * 2.0 / 5.0) * (float)i);

         for (int j = 0; j < 8; j++) {
            rot(s[j + 8], 0.1F, 0.0F, 0.0F);
            s[j].rx -= 0.01F;
            if (j > 0) {
               point(s[j], (float)(3 * i), 0.0F, 0.0F);
               point(s[j + 8], (float)(3 * i), 0.0F, 0.0F);
            }
         }

         point(s[0], (this.yOffset + 2.0F) * (float)i, 2.0F, 1.8F);
         point(s[8], (float)(4 * i), this.yOffset - 2.0F, 0.0F);
         point(s[1], (float)(4 * i), this.yOffset - 2.0F, 0.0F);
         s[15].px += (float)i;
      }
   }

   private void setAngles(WingsEffect.Wing[] pair, float wings, float shield) {
      this.resetAngles();
      float unf = wings * wings;

      for (int side = 0; side < 2; side++) {
         WingsEffect.Seg[] s = side == 0 ? this.right : this.left;
         WingsEffect.Wing w = pair[side];
         int i = side * 2 - 1;
         float flexY = w.flexY() / 8.0F * 1.8F * unf * (float)i;
         float flexZ = w.flexZ() / 8.0F * 1.8F;

         for (int seg = 0; seg < 8; seg++) {
            s[seg].rx *= 1.0F - unf;
            s[seg].rz *= 1.0F - unf;
            s[seg + 8].py += 4.0F * unf;
            if (seg > 0) {
               float prog = 1.0F - (float)seg / 8.0F;
               if (flexZ < 0.0F) {
                  s[seg].px = s[seg].px + Mth.sin(flexZ * (float) Math.PI) * 3.5F * prog * unf * (float)i;
               }

               prog = Mth.sin(prog * (float) Math.PI / 2.0F);
               s[seg].ry += flexY * prog;
               s[seg].rz += flexZ * prog * unf * (float)i;
               s[seg].rx += flexZ * prog * unf * 0.04F;
            }
         }

         WingsEffect.Seg root = s[0];
         root.px = root.px + (this.yOffset + 1.5F) * wings * (float)i;
         root.py -= 1.5F * (1.0F - wings);
         root.pz += 1.5F * wings;
         root.rx = w.rotX() * wings;
         root.ry = w.rotY() * unf * (float)i;
         root.rz = Mth.lerp(wings, (float) (Math.PI / 2), w.rotZ()) * (float)i;
      }

      if (shield > 0.0F) {
         shield = curve(shield);
         float f = 1.0F - shield;

         for (int segx = 0; segx < 8; segx++) {
            this.right[segx].rz *= f;
            this.right[segx].rx *= f;
            this.right[segx + 8].rx *= f;
            this.right[segx + 8].py = this.right[segx + 8].py + ((float)(segx == 0 ? 2 : 4) - this.right[segx + 8].py) * (1.0F - f);
         }

         WingsEffect.Seg root = this.right[0];
         root.px -= 0.5F * shield;
         root.py += 2.0F * shield;
         root.pz += shield;
         root.rz += 0.3F * shield;
         root.rx -= 0.1F * shield;
         root.ry = root.ry + 0.1F * shield + 0.8F * Mth.sin(shield * (float) Math.PI);
         float[] dy = new float[]{0.0F, 1.2F, 1.1F, 0.4F, 0.3F, 0.1F, 0.1F, 0.1F};

         for (int k = 1; k < 8; k++) {
            this.right[k].ry = this.right[k].ry - dy[k] * shield;
         }
      }
   }

   private static float curve(float f) {
      return (Mth.sin((f * 2.0F - 1.0F) * (float) (Math.PI / 2)) + 1.0F) / 2.0F;
   }

   private WingsEffect.Wing[] pose(RenderContext ctx, float pt) {
      LivingEntity e = ctx.entity;
      FskScript s = this.animation != null ? this.animation.script() : null;
      if (s != null) {
         try {
            double[] vars = BodyAnimator.evaluate(s, e, pt, this.animation.data(ctx.jsEntity));
            WingsEffect.Wing[] out = new WingsEffect.Wing[2];
            String[] sides = new String[]{"right", "left"};

            for (int k = 0; k < 2; k++) {
               out[k] = new WingsEffect.Wing(
                  var(s, vars, sides[k] + "_rotX"),
                  var(s, vars, sides[k] + "_rotY"),
                  var(s, vars, sides[k] + "_rotZ"),
                  var(s, vars, sides[k] + "_flexY"),
                  var(s, vars, sides[k] + "_flexZ")
               );
            }

            return out;
         } catch (Throwable var9) {
         }
      }

      return this.defaultPose(e, pt);
   }

   private static float var(FskScript s, double[] vars, String name) {
      Integer i = s.find(name);
      return i != null && i < vars.length ? (float)vars[i] : 0.0F;
   }

   private WingsEffect.Wing[] defaultPose(LivingEntity e, float pt) {
      Vec3 motion = new Vec3(e.getX() - e.xo, e.getY() - e.yo, e.getZ() - e.zo);
      float differential = Mth.lerp(pt, e.yRotO - e.yBodyRotO, e.getYRot() - e.yBodyRot) / 180.0F;
      float boost = 1.0F;
      float dive = 1.0F;
      float descent = 0.0F;
      float drag = 0.0F;
      if (motion.y < 0.0 && motion.lengthSqr() > 0.0) {
         dive -= (float)Math.pow(-motion.normalize().y, 1.5) * boost;
      }

      float rotX = Mth.lerp(boost, 0.2F + Math.abs(descent) * 0.8F, -0.2F);
      float rotZ = (float) (Math.PI / 2) * (1.0F - dive) - Mth.lerp(boost, 0.15F - descent * 0.9F, 0.4F);
      float swing = e.getAttackAnim(pt);
      swing = Mth.sin(Mth.sqrt(swing) * (float) Math.PI * 2.0F) * 0.18F;
      float ry = ((boost - 1.0F) * drag * 5.0F - 1.0F) * 0.1F;
      WingsEffect.Wing r = new WingsEffect.Wing(
         rotX,
         ry - differential * 0.2F + swing,
         rotZ,
         Mth.lerp(boost, 0.22222F + descent * 1.33333F + drag * 0.88888F, -0.333333F + differential * 0.88888F),
         Mth.lerp(boost, Math.max(descent * 4.44444F, 0.0F) - 0.333333F, 0.444444F)
      );
      WingsEffect.Wing l = new WingsEffect.Wing(
         rotX,
         ry + differential * 0.2F - swing,
         rotZ,
         Mth.lerp(boost, 0.22222F + descent * 1.33333F + drag * 0.88888F, -0.333333F - differential * 0.88888F),
         r.flexZ()
      );
      return new WingsEffect.Wing[]{r, l};
   }

   @Override
   protected void render(RenderContext ctx) {
      if (!(this.opacity <= 0.0) && !ctx.firstPerson) {
         ResourceLocation normal = this.tex(ctx, this.texture.normal);
         ResourceLocation lights = this.tex(ctx, this.texture.lights);
         if (normal != null || lights != null) {
            float pt = JSEntity.partialTicks;
            float wings = (float)Mth.clamp(this.unfold, 0.0, 1.0);
            float shield = (float)Mth.clamp(this.shieldUnfold, 0.0, 1.0);
            this.setAngles(this.pose(ctx, pt), wings, shield);
            float s = 1.0F + wings * 0.5F;
            float a = (float)Math.min(this.opacity, 1.0);
            PoseStack pose = ctx.poseStack;
            pose.pushPose();
            ModelPart part = anchorPart(ctx.model, this.anchor.part);
            if (part != null) {
               part.translateAndRotate(pose);
            }

            if (normal != null) {
               RenderType type = a < 1.0F ? RenderType.entityTranslucent(normal) : RenderType.entityCutoutNoCull(normal);
               int color = (int)(a * 255.0F) << 24 | 16777215;
               drawSide(ctx.buffers.getBuffer(type), pose, this.left[0], s, ctx.light, color);
               drawSide(ctx.buffers.getBuffer(type), pose, this.right[0], Math.max(s, 1.0F + shield * 0.5F), ctx.light, color);
            }

            if (lights != null) {
               int c = (int)(a * 255.0F);
               int color = c << 24 | 16777215;
               VertexConsumer vc = ctx.buffers.getBuffer(LightsRender.type(lights));
               drawSide(vc, pose, this.left[0], s, ctx.light, color);
               drawSide(vc, pose, this.right[0], Math.max(s, 1.0F + shield * 0.5F), ctx.light, color);
            }

            pose.popPose();
         }
      }
   }

   private static void drawSide(VertexConsumer vc, PoseStack pose, WingsEffect.Seg root, float s, int light, int color) {
      float px = 0.0625F;
      pose.pushPose();
      pose.translate(root.px * px, root.py * px, root.pz * px);
      pose.scale(s, s, s);
      pose.translate(-root.px * px, -root.py * px, -root.pz * px);
      drawSeg(vc, pose, root, light, color);
      pose.popPose();
   }

   private static void drawSeg(VertexConsumer vc, PoseStack pose, WingsEffect.Seg seg, int light, int color) {
      float px = 0.0625F;
      pose.pushPose();
      pose.translate(seg.px * px, seg.py * px, seg.pz * px);
      if (seg.rz != 0.0F) {
         pose.mulPose(Axis.ZP.rotation(seg.rz));
      }

      if (seg.ry != 0.0F) {
         pose.mulPose(Axis.YP.rotation(seg.ry));
      }

      if (seg.rx != 0.0F) {
         pose.mulPose(Axis.XP.rotation(seg.rx));
      }

      Pose last = pose.last();
      Matrix4f m = last.pose();
      Vector3f n = last.normal().transform(new Vector3f(0.0F, 0.0F, -1.0F));

      for (float[] v : seg.quad) {
         vc.addVertex(m, v[0] * px, v[1] * px, v[2] * px)
            .setColor(color)
            .setUv(v[3] / 32.0F, v[4] / 16.0F)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(n.x, n.y, n.z);
      }

      for (WingsEffect.Seg c : seg.children) {
         drawSeg(vc, pose, c, light, color);
      }

      pose.popPose();
   }

   private static final class Seg {
      float px;
      float py;
      float pz;
      float rx;
      float ry;
      float rz;
      final float[][] quad;
      final List<WingsEffect.Seg> children = new ArrayList<>();

      Seg(float[][] quad) {
         this.quad = quad;
      }
   }

   private static record Wing(float rotX, float rotY, float rotZ, float flexY, float flexZ) {
   }
}
