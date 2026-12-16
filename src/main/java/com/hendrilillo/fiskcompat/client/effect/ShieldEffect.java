package com.hendrilillo.fiskcompat.client.effect;

import com.hendrilillo.fiskcompat.client.ClientHeroes;
import com.hendrilillo.fiskcompat.client.LightsRender;
import com.hendrilillo.fiskcompat.js.JsFunction;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class ShieldEffect extends EffectObject {
   public double unfold = 1.0;
   public boolean large;
   public boolean mirror;
   private float curveX;
   private float curveY;
   private static ShieldEffect.Model small;
   private static ShieldEffect.Model big;

   public ShieldEffect(String type, HeroRendererScript renderer) {
      super(type, renderer);
   }

   @Override
   public Object getMember(String name) {
      return switch (name) {
         case "unfold" -> this.unfold;
         case "large" -> this.large;
         case "mirror" -> this.mirror;
         case "setCurve" -> new JsFunction(name, a -> {
         this.curveX = (float)Math.toRadians(arg(a, 0, 0.0));
         this.curveY = (float)Math.toRadians(arg(a, 1, 0.0));
         return this;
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
         case "large":
            boolean var7;
            label59: {
               label46:
               if (!Boolean.TRUE.equals(value)) {
                  if (value instanceof Number n && n.doubleValue() != 0.0) {
                     break label46;
                  }

                  var7 = false;
                  break label59;
               }

               var7 = true;
            }

            this.large = var7;
            break;
         case "mirror":
            boolean var10001;
            label58: {
               label37:
               if (!Boolean.TRUE.equals(value)) {
                  if (value instanceof Number n && n.doubleValue() != 0.0) {
                     break label37;
                  }

                  var10001 = false;
                  break label58;
               }

               var10001 = true;
            }

            this.mirror = var10001;
            break;
         default:
            super.setMember(name, value);
      }
   }

   private ShieldEffect.Model model() {
      if (this.large) {
         if (big == null) {
            big = new ShieldEffect.Model(3, 11, 6);
         }

         return big;
      } else {
         if (small == null) {
            small = new ShieldEffect.Model(2, 6, 2);
         }

         return small;
      }
   }

   @Override
   protected void render(RenderContext ctx) {
      if (!(this.unfold <= 0.0) && !(this.opacity <= 0.0)) {
         ResourceLocation normal = ClientHeroes.heroTexture(this.renderer.texturePath(this.texture.normal), ctx.jsEntity);
         ResourceLocation lights = ClientHeroes.heroTexture(this.renderer.texturePath(this.texture.lights), ctx.jsEntity);
         if (normal != null || lights != null) {
            ShieldEffect.Model m = this.model();
            m.setAngles((float)this.unfold, this.curveX / (float)(m.spine.length - 2), this.curveY / (float)m.segments);
            String opposite = opposite(this.anchor.part);
            if (this.legacy) {
               this.renderLegacy(ctx, m, normal, lights, opposite);
            } else {
               boolean hasMirror = opposite != null && !opposite.equals(this.anchor.part);
               if (!ctx.firstPerson || "rightArm".equals(this.anchor.part)) {
                  this.draw(ctx, m, normal, lights, this.anchor.part, false);
               }

               if (this.mirror && hasMirror && (!ctx.firstPerson || "leftArm".equals(opposite))) {
                  this.draw(ctx, m, normal, lights, opposite, true);
               }
            }
         }
      }
   }

   private void renderLegacy(RenderContext ctx, ShieldEffect.Model m, ResourceLocation normal, ResourceLocation lights, String opposite) {
      float f = (float)Math.min(this.unfold * 5.0, 1.0);
      float ox = this.offset[0];
      float oy = this.offset[1];
      float oz = this.offset[2];
      float lx = 2.9F + (ox - 2.9F) * f;
      float ly = 5.0F + (oy - 5.0F) * f;
      String part = this.anchor.part == null ? "rightArm" : this.anchor.part;
      boolean same = opposite == null || opposite.equals(part);
      if (!ctx.firstPerson && this.mirror && same) {
         this.legacyDraw(ctx, m, normal, lights, part, pose -> {
            pose.translate(-lx / 16.0F, ly / 16.0F, oz * f / 16.0F);
            rot(pose, this.rotation[0], this.rotation[1], this.rotation[2]);
         });
         this.legacyDraw(ctx, m, normal, lights, part, pose -> {
            pose.translate(lx / 16.0F, ly / 16.0F, oz * f / 16.0F);
            pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
            rot(pose, this.rotation[0], -this.rotation[1], this.rotation[2]);
         });
      } else {
         if (!ctx.firstPerson || "rightArm".equals(part)) {
            this.legacyDraw(ctx, m, normal, lights, part, pose -> {
               pose.translate(-lx / 16.0F, ly / 16.0F, oz * f / 16.0F);
               rot(pose, this.rotation[0] * f, this.rotation[1] * f, this.rotation[2] * f);
            });
         }

         if (this.mirror && !same && (!ctx.firstPerson || "leftArm".equals(opposite))) {
            this.legacyDraw(ctx, m, normal, lights, opposite, pose -> {
               pose.translate(-2.9F * (1.0F - f) / 16.0F, 0.0F, 0.0F);
               pose.mulPose(Axis.YP.rotationDegrees(180.0F));
               pose.translate(-ox * f / 16.0F, ly / 16.0F, oz * f / 16.0F);
               rot(pose, this.rotation[0] * f, this.rotation[1] * f, this.rotation[2] * f);
            });
         }
      }
   }

   private static void rot(PoseStack pose, float x, float y, float z) {
      if (x != 0.0F) {
         pose.mulPose(Axis.XP.rotationDegrees(x));
      }

      if (y != 0.0F) {
         pose.mulPose(Axis.YP.rotationDegrees(y));
      }

      if (z != 0.0F) {
         pose.mulPose(Axis.ZP.rotationDegrees(z));
      }
   }

   private void legacyDraw(RenderContext ctx, ShieldEffect.Model m, ResourceLocation normal, ResourceLocation lights, String part, Consumer<PoseStack> place) {
      PoseStack pose = ctx.poseStack;
      pose.pushPose();
      ModelPart p = anchorPart(ctx.model, part);
      if (p != null) {
         p.translateAndRotate(pose);
      }

      place.accept(pose);
      float a = (float)Math.min(1.0, this.opacity);
      int color = (int)(a * 255.0F) << 24 | 16777215;
      if (normal != null) {
         RenderType type = a < 1.0F ? RenderType.entityTranslucentCull(normal) : RenderType.entityCutout(normal);
         m.render(pose, ctx.buffers.getBuffer(type), ctx.light, color);
      }

      if (lights != null) {
         int c = (int)(a * 255.0F);
         m.render(pose, ctx.buffers.getBuffer(LightsRender.type(lights)), ctx.light, c << 24 | 16777215);
      }

      pose.popPose();
   }

   private static String opposite(String part) {
      if (part == null) {
         return null;
      } else {
         return switch (part) {
            case "rightArm" -> "leftArm";
            case "leftArm" -> "rightArm";
            case "rightLeg" -> "leftLeg";
            case "leftLeg" -> "rightLeg";
            default -> part;
         };
      }
   }

   private void draw(RenderContext ctx, ShieldEffect.Model m, ResourceLocation normal, ResourceLocation lights, String part, boolean mirrored) {
      PoseStack pose = ctx.poseStack;
      pose.pushPose();
      ModelPart p = this.anchor.ignore ? null : anchorPart(ctx.model, part);
      if (p != null) {
         p.translateAndRotate(pose);
      }

      float sx = mirrored ? 1.0F : -1.0F;
      float sr = mirrored ? -1.0F : 1.0F;
      pose.translate(sx * this.offset[0] / 16.0F, this.offset[1] / 16.0F, this.offset[2] / 16.0F);
      if (this.rotation[0] != 0.0F) {
         pose.mulPose(Axis.XP.rotationDegrees(this.rotation[0]));
      }

      if (this.rotation[1] != 0.0F) {
         pose.mulPose(Axis.YP.rotationDegrees(sr * this.rotation[1]));
      }

      if (this.rotation[2] != 0.0F) {
         pose.mulPose(Axis.ZP.rotationDegrees(sr * this.rotation[2]));
      }

      if (mirrored) {
         pose.mulPose(Axis.YP.rotationDegrees(180.0F));
      }

      pose.scale(this.scale[0], this.scale[1], this.scale[2]);
      float a = (float)Math.min(1.0, this.opacity);
      int color = (int)(a * 255.0F) << 24 | 16777215;
      if (normal != null) {
         RenderType type = a < 1.0F ? RenderType.entityTranslucentCull(normal) : RenderType.entityCutout(normal);
         m.render(pose, ctx.buffers.getBuffer(type), ctx.light, color);
      }

      if (lights != null) {
         int c = (int)(a * 255.0F);
         m.render(pose, ctx.buffers.getBuffer(LightsRender.type(lights)), ctx.light, c << 24 | 16777215);
      }

      pose.popPose();
   }

   private static final class Model {
      final int segments;
      final int center;
      final int width;
      final ShieldEffect.Shape[] spine;
      final ShieldEffect.Shape[][][] sides;
      float tw = 32.0F;
      float th = 16.0F;

      Model(int sideSegments, int spineLength, int spineCenter) {
         this.segments = sideSegments;
         this.center = spineCenter - 1;
         this.width = this.segments * 4 + 2;
         this.spine = new ShieldEffect.Shape[spineLength];
         this.sides = new ShieldEffect.Shape[spineLength][2][this.segments];

         while (this.tw < (float)(this.width * 2)) {
            this.tw *= 2.0F;
         }

         while (this.th < (float)(spineLength * 2)) {
            this.th *= 2.0F;
         }

         for (int i = 0; i < this.spine.length; i++) {
            int y = i < this.center ? -2 : 0;
            this.spine[i] = this.shape(-1, y, 2, 2, this.segments * 2, i * 2);
            if (i > this.center) {
               this.spine[i - 1].children.add(this.spine[i]);
            } else if (i > 0) {
               this.spine[i].children.add(this.spine[i - 1]);
            }

            for (int side = 0; side < 2; side++) {
               ShieldEffect.Shape prev = this.spine[i];
               int j = side * 2 - 1;

               for (int s = 0; s < this.segments; s++) {
                  ShieldEffect.Shape sh = this.shape(-side * 2, y, 2, 2, this.segments * 2 + j * (s + 1) * 2, i * 2);
                  prev.children.add(sh);
                  prev = sh;
                  this.sides[i][side][s] = sh;
               }
            }
         }
      }

      private ShieldEffect.Shape shape(int x, int y, int w, int h, int u, int v) {
         ShieldEffect.Shape s = new ShieldEffect.Shape();
         s.quads
            .add(
               new float[]{
                  0.0F,
                  (float)y,
                  (float)(x + w),
                  (float)u,
                  (float)v,
                  0.0F,
                  (float)(y + h),
                  (float)(x + w),
                  (float)u,
                  (float)(v + h),
                  0.0F,
                  (float)(y + h),
                  (float)x,
                  (float)(u + w),
                  (float)(v + h),
                  0.0F,
                  (float)y,
                  (float)x,
                  (float)(u + w),
                  (float)v
               }
            );
         int u2 = u + this.width;
         s.quads
            .add(
               new float[]{
                  0.0F,
                  (float)(y + h),
                  (float)x,
                  (float)(u2 + w),
                  (float)(v + h),
                  0.0F,
                  (float)(y + h),
                  (float)(x + w),
                  (float)u2,
                  (float)(v + h),
                  0.0F,
                  (float)y,
                  (float)(x + w),
                  (float)u2,
                  (float)v,
                  0.0F,
                  (float)y,
                  (float)x,
                  (float)(u2 + w),
                  (float)v
               }
            );
         return s;
      }

      void setAngles(float mult, float curveX, float curveZ) {
         int max = Math.max(this.spine.length - this.center, this.center);

         for (int i = 0; i < this.spine.length; i++) {
            float f = Mth.clamp(
               i < this.center ? mult * (float)max - (float)this.center + (float)i + 1.0F : mult * (float)max - (float)i + (float)this.center, 0.0F, 1.0F
            );
            float f1 = 1.0F - f;
            if (i != this.center) {
               int j = i < this.center ? -1 : 1;
               this.spine[i].rpY = (float)(2 * j) * f + (float)(i == this.center - 1 ? 2 : 0);
               this.spine[i].rotX = 0.0F;
               if (i != this.center - 1) {
                  this.spine[i].rotZ = -curveX * (float)j * f;
               }
            }

            for (int side = 0; side < 2; side++) {
               int j = side * 2 - 1;

               for (int s = 0; s < this.segments; s++) {
                  ShieldEffect.Shape sh = this.sides[i][side][s];
                  sh.rpZ = (float)(s == 0 ? j : 0) - (float)(2 * j) * f;
                  sh.rpX = 0.1F * f1;
                  sh.rotY = -curveZ * (float)j * f;
               }
            }
         }
      }

      void render(PoseStack pose, VertexConsumer vc, int light, int color) {
         this.spine[this.center].render(pose, vc, light, color, this.tw, this.th);
      }
   }

   private static final class Shape {
      float rpX;
      float rpY;
      float rpZ;
      float rotX;
      float rotY;
      float rotZ;
      final List<float[]> quads = new ArrayList<>();
      final List<ShieldEffect.Shape> children = new ArrayList<>();

      private Shape() {
      }

      void render(PoseStack pose, VertexConsumer vc, int light, int color, float tw, float th) {
         pose.pushPose();
         pose.translate(this.rpX / 16.0F, this.rpY / 16.0F, this.rpZ / 16.0F);
         if (this.rotZ != 0.0F) {
            pose.mulPose(Axis.ZP.rotation(this.rotZ));
         }

         if (this.rotY != 0.0F) {
            pose.mulPose(Axis.YP.rotation(this.rotY));
         }

         if (this.rotX != 0.0F) {
            pose.mulPose(Axis.XP.rotation(this.rotX));
         }

         Matrix4f mat = pose.last().pose();
         Matrix3f nm = pose.last().normal();

         for (float[] q : this.quads) {
            Vector3f p0 = new Vector3f(q[0], q[1], q[2]);
            Vector3f p1 = new Vector3f(q[5], q[6], q[7]);
            Vector3f p2 = new Vector3f(q[10], q[11], q[12]);
            Vector3f n = new Vector3f(p1).sub(p0).cross(new Vector3f(p2).sub(p1)).normalize();
            if (!Float.isFinite(n.x)) {
               n.set(1.0F, 0.0F, 0.0F);
            }

            nm.transform(n);

            for (int i = 0; i < 4; i++) {
               int o = i * 5;
               Vector3f v = mat.transformPosition(q[o] / 16.0F, q[o + 1] / 16.0F, q[o + 2] / 16.0F, new Vector3f());
               vc.addVertex(v.x, v.y, v.z, color, q[o + 3] / tw, q[o + 4] / th, OverlayTexture.NO_OVERLAY, light, n.x, n.y, n.z);
            }
         }

         for (ShieldEffect.Shape c : this.children) {
            c.render(pose, vc, light, color, tw, th);
         }

         pose.popPose();
      }
   }
}
