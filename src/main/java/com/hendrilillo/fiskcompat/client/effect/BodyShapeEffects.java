package com.hendrilillo.fiskcompat.client.effect;

import com.hendrilillo.fiskcompat.js.JsFunction;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class BodyShapeEffects {
   private BodyShapeEffects() {
   }

   static ResourceLocation suitTexture(EffectObject e, RenderContext ctx) {
      return e.tex(ctx, e.renderer.textureKey(ctx.jsEntity, ctx.slot));
   }

   static int color(double opacity) {
      int a = (int)(Math.max(0.0, Math.min(1.0, opacity)) * 255.0);
      return a << 24 | 16777215;
   }

   static RenderType type(ResourceLocation tex, double opacity) {
      return opacity < 1.0 ? RenderType.entityTranslucent(tex) : RenderType.entityCutoutNoCull(tex);
   }

   public static final class Antennae extends EffectObject {
      private int segments = 8;
      public double angle;
      public double offsetZ;

      public Antennae(String type, HeroRendererScript renderer) {
         super(type, renderer);
         this.anchor.part = "head";
      }

      @Override
      public Object getMember(String name) {
         return switch (name) {
            case "setSegments" -> new JsFunction(name, a -> {
            this.segments = (int)arg(a, 0, 8.0);
            return this;
         });
            case "angle" -> this.angle;
            case "offset" -> this.offsetZ;
            default -> super.getMember(name);
         };
      }

      @Override
      public void setMember(String name, Object value) {
         switch (name) {
            case "angle":
               this.angle = num(value);
               break;
            case "offset":
               this.offsetZ = num(value);
               break;
            default:
               super.setMember(name, value);
         }
      }

      @Override
      protected void render(RenderContext ctx) {
         if (this.segments > 0 && !(this.opacity <= 0.0)) {
            ResourceLocation tex = BodyShapeEffects.suitTexture(this, ctx);
            if (tex != null) {
               VertexConsumer vc = ctx.buffers.getBuffer(BodyShapeEffects.type(tex, this.opacity));
               PoseStack pose = ctx.poseStack;
               ModelPart head = anchorPart(ctx.model, this.anchor.part);
               pose.pushPose();
               if (head != null) {
                  head.translateAndRotate(pose);
               }

               pose.translate(0.0F, -0.5F, (float)(-this.offsetZ) / 16.0F);
               float a = (float)Math.toRadians(this.angle / (double)this.segments);
               float f = 8.0F / (float)this.segments;

               for (int i = 0; i < this.segments; i++) {
                  if (i > 0) {
                     pose.translate(0.0F, -f / 16.0F, 0.0F);
                  }

                  pose.mulPose(Axis.XP.rotation(a));
                  float v = 8.0F - f * (float)i;
                  BodyShapeEffects.Quads q = new BodyShapeEffects.Quads();
                  q.add(4.0F, -f, 0.0F, 56.0F, v - f, 4.0F, 0.0F, 0.0F, 56.0F, v, -4.0F, 0.0F, 0.0F, 64.0F, v, -4.0F, -f, 0.0F, 64.0F, v - f);
                  q.render(pose, vc, ctx.light, BodyShapeEffects.color(this.opacity));
               }

               pose.popPose();
            }
         }
      }
   }

   public static final class ArmOverlay extends EffectObject {
      private String side = "RIGHT";

      public ArmOverlay(String type, HeroRendererScript renderer) {
         super(type, renderer);
         this.progress = 1.0;
      }

      @Override
      public Object getMember(String name) {
         return name.equals("setSide") ? new JsFunction(name, a -> {
            this.side = a.length > 0 ? String.valueOf(a[0]) : "RIGHT";
            return this;
         }) : super.getMember(name);
      }

      @Override
      protected void render(RenderContext ctx) {
         if (!(this.opacity <= 0.0)) {
            ResourceLocation tex = this.tex(ctx, this.texture.normal);
            if (tex != null) {
               float mult = (float)this.progress;
               if (mult > 0.0F) {
                  mult = (float)((Math.sin((double)(mult * 2.0F - 1.0F) * Math.PI / 2.0) + 1.0) / 2.0);
               }

               VertexConsumer vc = ctx.buffers.getBuffer(BodyShapeEffects.type(tex, this.opacity));
               boolean right = this.side.equals("RIGHT") || this.side.equals("BOTH");
               boolean left = this.side.equals("LEFT") || this.side.equals("BOTH");
               if (right && (!ctx.firstPerson || ctx.parts.contains("rightArm"))) {
                  this.arm(ctx, vc, ctx.model.rightArm, mult, -1);
               }

               if (left && (!ctx.firstPerson || ctx.parts.contains("leftArm"))) {
                  this.arm(ctx, vc, ctx.model.leftArm, mult, 1);
               }
            }
         }
      }

      private void arm(RenderContext ctx, VertexConsumer vc, ModelPart arm, float mult, int mirrorX) {
         PoseStack pose = ctx.poseStack;
         pose.pushPose();
         arm.translateAndRotate(pose);
         PartPose saved = arm.storePose();
         arm.loadPose(PartPose.ZERO);
         if (mult > 0.0F) {
            pose.translate(this.offset[0] * mult * (float)mirrorX / 16.0F, this.offset[1] * mult / 16.0F, this.offset[2] * mult / 16.0F);
            pose.mulPose(Axis.ZP.rotationDegrees(mult * this.rotation[2]));
            pose.mulPose(Axis.YP.rotationDegrees(mult * this.rotation[1]));
            pose.mulPose(Axis.XP.rotationDegrees(mult * this.rotation[0]));
            float s = 1.0F + mult * 0.01F;
            pose.translate(2.0F * (float)mirrorX / 16.0F, 0.25F, 0.0F);
            pose.scale(s, s, s);
            pose.translate(-2.0F * (float)mirrorX / 16.0F, -0.25F, 0.0F);
         }

         arm.render(pose, vc, ctx.light, OverlayTexture.NO_OVERLAY, BodyShapeEffects.color(this.opacity));
         arm.loadPose(saved);
         pose.popPose();
      }
   }

   public static final class Chest extends EffectObject {
      private float extrude = 1.0F;
      private float yOffset = 1.0F;
      private BodyShapeEffects.Quads base;
      private BodyShapeEffects.Quads overlay;

      public Chest(String type, HeroRendererScript renderer) {
         super(type, renderer);
         this.anchor.part = "body";
      }

      @Override
      public Object getMember(String name) {
         return switch (name) {
            case "setExtrude" -> new JsFunction(name, a -> {
            this.extrude = (float)arg(a, 0, 1.0);
            this.base = null;
            return this;
         });
            case "setYOffset" -> new JsFunction(name, a -> {
            this.yOffset = (float)arg(a, 0, 1.0);
            this.base = null;
            return this;
         });
            case "setAnchor" -> new JsFunction(name, a -> {
            this.anchor.part = a.length > 0 ? String.valueOf(a[0]) : "body";
            return this;
         });
            default -> super.getMember(name);
         };
      }

      private BodyShapeEffects.Quads build(float vBase) {
         BodyShapeEffects.Quads q = new BodyShapeEffects.Quads();
         float cw = 6.0F;
         float cu = 21.0F;
         float sw = 1.0F;
         float h = 2.0F;
         float z0 = -2.0F;
         float z1 = -2.0F - this.extrude;
         float y = this.yOffset;
         float v = vBase + this.yOffset;
         float[][] rows = new float[][]{{z0, z1}, {z1, z1}, {z1, z0}};

         for (float[] r : rows) {
            float top = r[0];
            float bot = r[1];
            q.add(cw / 2.0F, y, top, cu + cw, v, -cw / 2.0F, y, top, cu, v, -cw / 2.0F, y + h, bot, cu, v + h, cw / 2.0F, y + h, bot, cu + cw, v + h);
            float lx = -(sw + cw) / 2.0F;
            float rx = (sw + cw) / 2.0F;
            q.add(
               sw / 2.0F + lx,
               y,
               top,
               20.0F + sw,
               v,
               -sw / 2.0F + lx,
               y,
               z0,
               20.0F,
               v,
               -sw / 2.0F + lx,
               y + h,
               z0,
               20.0F,
               v + h,
               sw / 2.0F + lx,
               y + h,
               bot,
               20.0F + sw,
               v + h
            );
            q.add(
               -sw / 2.0F + rx,
               y,
               top,
               27.0F,
               v,
               -sw / 2.0F + rx,
               y + h,
               bot,
               27.0F,
               v + h,
               sw / 2.0F + rx,
               y + h,
               z0,
               28.0F,
               v + h,
               sw / 2.0F + rx,
               y,
               z0,
               28.0F,
               v
            );
            y += h;
            v += h;
         }

         return q;
      }

      @Override
      protected void render(RenderContext ctx) {
         if (this.extrude != 0.0F && !(this.opacity <= 0.0)) {
            ResourceLocation tex = BodyShapeEffects.suitTexture(this, ctx);
            if (tex != null) {
               if (this.base == null) {
                  this.base = this.build(20.0F);
                  this.overlay = this.build(36.0F);
               }

               ModelPart part = anchorPart(ctx.model, this.anchor.part);
               VertexConsumer vc = ctx.buffers.getBuffer(BodyShapeEffects.type(tex, this.opacity));
               PoseStack pose = ctx.poseStack;
               pose.pushPose();
               if (part != null) {
                  part.translateAndRotate(pose);
               }

               this.base.render(pose, vc, ctx.light, BodyShapeEffects.color(this.opacity));
               pose.scale(1.1F, 1.1F, 1.1F);
               pose.translate(0.0F, -0.03125F, 0.0F);
               this.overlay.render(pose, vc, ctx.light, BodyShapeEffects.color(this.opacity));
               pose.popPose();
            }
         }
      }
   }

   public static final class Ears extends EffectObject {
      private static final BodyShapeEffects.Quads RIGHT = new BodyShapeEffects.Quads();
      private static final BodyShapeEffects.Quads LEFT = new BodyShapeEffects.Quads();
      public double angle;
      public double inset;

      public Ears(String type, HeroRendererScript renderer) {
         super(type, renderer);
         this.anchor.part = "head";
      }

      @Override
      public Object getMember(String name) {
         return switch (name) {
            case "angle" -> this.angle;
            case "inset" -> this.inset;
            default -> super.getMember(name);
         };
      }

      @Override
      public void setMember(String name, Object value) {
         switch (name) {
            case "angle":
               this.angle = num(value);
               break;
            case "inset":
               this.inset = num(value);
               break;
            default:
               super.setMember(name, value);
         }
      }

      @Override
      protected void render(RenderContext ctx) {
         ResourceLocation tex = BodyShapeEffects.suitTexture(this, ctx);
         if (tex != null && !(this.opacity <= 0.0)) {
            VertexConsumer vc = ctx.buffers.getBuffer(BodyShapeEffects.type(tex, this.opacity));
            PoseStack pose = ctx.poseStack;
            ModelPart head = anchorPart(ctx.model, this.anchor.part);
            pose.pushPose();
            if (head != null) {
               head.translateAndRotate(pose);
            }

            pose.pushPose();
            pose.translate(-0.251F + this.inset, -0.5, -0.25);
            pose.mulPose(Axis.YP.rotationDegrees((float)(-this.angle)));
            RIGHT.render(pose, vc, ctx.light, BodyShapeEffects.color(this.opacity));
            pose.popPose();
            pose.translate(0.251F - this.inset, -0.5, -0.25);
            pose.mulPose(Axis.YP.rotationDegrees((float)this.angle));
            LEFT.render(pose, vc, ctx.light, BodyShapeEffects.color(this.opacity));
            pose.popPose();
         }
      }

      static {
         RIGHT.add(0.0F, 0.0F, 8.0F, 24.0F, 0.0F, 0.0F, 8.0F, 8.0F, 24.0F, 8.0F, 0.0F, 8.0F, 0.0F, 32.0F, 8.0F, 0.0F, 0.0F, 0.0F, 32.0F, 0.0F);
         LEFT.add(0.0F, 8.0F, 0.0F, 32.0F, 8.0F, 0.0F, 8.0F, 8.0F, 40.0F, 8.0F, 0.0F, 0.0F, 8.0F, 40.0F, 0.0F, 0.0F, 0.0F, 0.0F, 32.0F, 0.0F);
      }
   }

   static final class Quads {
      final List<float[]> quads = new ArrayList<>();

      Quads() {
      }

      void add(float... q) {
         this.quads.add(q);
      }

      void render(PoseStack pose, VertexConsumer vc, int light, int color) {
         Matrix4f m = pose.last().pose();
         Pose n = pose.last();

         for (float[] q : this.quads) {
            Vector3f a = new Vector3f(q[5] - q[0], q[6] - q[1], q[7] - q[2]);
            Vector3f b = new Vector3f(q[10] - q[0], q[11] - q[1], q[12] - q[2]);
            Vector3f nor = a.cross(b);
            if (nor.lengthSquared() > 0.0F) {
               nor.normalize();
            }

            for (int side = 0; side < 2; side++) {
               for (int k = 0; k < 4; k++) {
                  int i = side == 0 ? k : 3 - k;
                  vc.addVertex(m, q[i * 5] / 16.0F, q[i * 5 + 1] / 16.0F, q[i * 5 + 2] / 16.0F)
                     .setColor(color)
                     .setUv(q[i * 5 + 3] / 64.0F, q[i * 5 + 4] / 64.0F)
                     .setOverlay(OverlayTexture.NO_OVERLAY)
                     .setLight(light)
                     .setNormal(n, side == 0 ? nor.x : -nor.x, side == 0 ? nor.y : -nor.y, side == 0 ? nor.z : -nor.z);
               }
            }
         }
      }
   }
}
