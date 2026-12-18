package com.hendrilillo.fiskcompat.client.effect;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.client.ClientHeroes;
import com.hendrilillo.fiskcompat.client.FirstPersonArm;
import com.hendrilillo.fiskcompat.client.SuitModel;
import com.hendrilillo.fiskcompat.client.model.ModelResource;
import com.hendrilillo.fiskcompat.js.Dummy;
import com.hendrilillo.fiskcompat.js.JsFunction;
import com.hendrilillo.fiskcompat.js.Unimplemented;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.resources.ResourceLocation;
import org.openjdk.nashorn.api.scripting.AbstractJSObject;

public class EffectObject extends AbstractJSObject {
   protected final String type;
   protected final HeroRendererScript renderer;
   protected final Map<String, Object> props = new HashMap<>();
   public final EffectObject.TextureRef texture = new EffectObject.TextureRef();
   public final EffectObject.AnchorRef anchor = new EffectObject.AnchorRef();
   public double opacity = 1.0;
   public double progress = 0.0;
   public final float[] offset = new float[]{0.0F, 0.0F, 0.0F};
   public final float[] rotation = new float[]{0.0F, 0.0F, 0.0F};
   public final float[] scale = new float[]{1.0F, 1.0F, 1.0F};
   public boolean mirror;
   public boolean legacy;
   private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();

   public EffectObject(String type, HeroRendererScript renderer) {
      this.type = type;
      this.renderer = renderer;
   }

   protected boolean zyx;

   public static double num(Object o) {
      if (o instanceof Number n) {
         return n.doubleValue();
      } else {
         return o instanceof Boolean b ? (b ? 1.0 : 0.0) : 0.0;
      }
   }

   static double arg(Object[] a, int i, double def) {
      return i < a.length && a[i] instanceof Number n ? n.doubleValue() : def;
   }

   public Object getMember(String name) {
      switch (name) {
         case "texture":
            return this.texture;
         case "anchor":
            return this.anchor;
         case "opacity":
            return this.opacity;
         case "progress":
            return this.progress;
         case "mirror":
            return this.mirror;
         case "render":
            return new JsFunction("render", a -> {
               this.isolatedRender();
               return null;
            });
         case "setOffset":
            return new JsFunction("setOffset", a -> {
               set(this.offset, a, 0.0);
               return this;
            });
         case "setRotation":
            return new JsFunction("setRotation", a -> {
               set(this.rotation, a, 0.0);
               return this;
            });
         case "setRotationOrder":
            return new JsFunction("setRotationOrder", a -> {
               this.zyx = a.length > 0 && "ZYX".equalsIgnoreCase(String.valueOf(a[0]));
               return this;
            });
         case "setScale":
            return new JsFunction("setScale", a -> {
               if (a.length == 1) {
                  float s = (float)arg(a, 0, 1.0);
                  this.scale[0] = this.scale[1] = this.scale[2] = s;
               } else {
                  set(this.scale, a, 1.0);
               }

               return this;
            });
         default:
            Object v = this.props.get(name);
            if (v != null) {
               return v;
            } else {
               Unimplemented.report("effect[" + this.type + "]." + name);
               Dummy d = new Dummy("effect[" + this.type + "]." + name);
               this.props.put(name, d);
               return d;
            }
      }
   }

   private static void set(float[] target, Object[] a, double def) {
      for (int i = 0; i < 3; i++) {
         target[i] = (float)arg(a, i, def);
      }
   }

   public void setMember(String name, Object value) {
      switch (name) {
         case "opacity":
            this.opacity = num(value);
            break;
         case "progress":
            this.progress = num(value);
            break;
         case "mirror":
            this.mirror = Boolean.TRUE.equals(value) || num(value) != 0.0;
            break;
         case "legacyJson":
            this.legacy = Boolean.TRUE.equals(value) || num(value) != 0.0;
            break;
         default:
            this.props.put(name, value);
      }
   }

   public boolean hasMember(String name) {
      return true;
   }

   public Set<String> keySet() {
      return this.props.keySet();
   }

   private void isolatedRender() {
      RenderContext ctx = RenderContext.current;
      if (ctx != null) {
         ctx.poseStack.pushPose();

         try {
            this.safeRender();
         } catch (Throwable var7) {
            String key = this.renderer.id() + "|" + this.type;
            if (FAILED.add(key)) {
               FiskCompat.LOGGER
                  .warn("[FiskCompat] Efecto {} de {} falló al dibujarse (se salta): {}", new Object[]{this.type, this.renderer.id(), var7.toString()});
            }
         } finally {
            ctx.poseStack.popPose();
         }
      }
   }

   private void safeRender() {
      RenderContext ctx = RenderContext.current;
      if (ctx != null) {
         if (ctx.firstPerson) {
            if (this.anchor.ignore) {
               if (ctx.cameraPose != null) {
                  this.renderInCamera(ctx);
                  if ("leftArm".equals(this.anchor.part) || "rightArm".equals(this.anchor.part)) {
                     FirstPersonArm.packArmDrawn = true;
                  }
               }

               return;
            }

            if (this.anchor.part != null && !ctx.parts.contains(this.anchor.part) && (!this.mirror || !ctx.parts.contains(mirrorOf(this.anchor.part)))) {
               return;
            }
         }

         if (ctx.alpha >= 1.0F) {
            this.render(ctx);
         } else {
            double saved = this.opacity;
            this.opacity = this.opacity * (double)ctx.alpha;

            try {
               this.render(ctx);
            } finally {
               this.opacity = saved;
            }
         }
      }
   }

   private void renderInCamera(RenderContext ctx) {
      PoseStack pose = new PoseStack();
      pose.last().pose().set(ctx.cameraPose);
      pose.last().normal().set(ctx.cameraNormal);
      pose.translate(0.0F, 0.0F, -0.5F);
      pose.mulPose(Axis.XP.rotationDegrees(180.0F));
      pose.mulPose(Axis.YP.rotationDegrees(180.0F));
      this.render(ctx.withPose(pose));
   }

   protected void render(RenderContext ctx) {
      Unimplemented.report("effect[" + this.type + "].render()");
   }

   protected static ModelPart anchorPart(SuitModel<?> model, String anchor) {
      if (anchor == null) {
         return null;
      } else {
         return switch (anchor) {
            case "head", "headwear" -> model.head;
            case "body" -> model.body;
            case "rightArm" -> model.rightArm;
            case "leftArm" -> model.leftArm;
            case "rightLeg" -> model.rightLeg;
            case "leftLeg" -> model.leftLeg;
            default -> null;
         };
      }
   }

   protected void applyTransform(PoseStack pose, SuitModel<?> model, float amount) {
      ModelPart part = this.anchor.ignore ? null : anchorPart(model, this.anchor.part);
      if (part != null) {
         translateAndRotate(part, this.anchor.part, pose);
      }

      if (this.anchor.cube != null) {
         this.anchor.cube.apply(pose, false);
      }

      pose.translate(-this.offset[0] / 16.0F, this.offset[1] / 16.0F, this.offset[2] / 16.0F);
      this.rotate(pose, this.rotation[0] * amount, -this.rotation[1] * amount, -this.rotation[2] * amount);

      pose.scale(this.scale[0], this.scale[1], this.scale[2]);
   }

   /** Giro del efecto en el orden pedido con setRotationOrder (XYZ por defecto, o ZYX). */
   private void rotate(PoseStack pose, float x, float y, float z) {
      if (this.zyx) {
         if (z != 0.0F) {
            pose.mulPose(Axis.ZP.rotationDegrees(z));
         }

         if (y != 0.0F) {
            pose.mulPose(Axis.YP.rotationDegrees(y));
         }

         if (x != 0.0F) {
            pose.mulPose(Axis.XP.rotationDegrees(x));
         }
      } else {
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
   }

   protected static void translateAndRotate(ModelPart p, String name, PoseStack pose) {
      RenderContext ctx = RenderContext.current;
      if (ctx != null && ctx.firstPerson && ctx.firstPersonArmPose != null && ("rightArm".equals(name) || "leftArm".equals(name)) && ctx.parts.contains(name)) {
         PartPose saved = p.storePose();
         p.loadPose(ctx.firstPersonArmPose);
         p.translateAndRotate(pose);
         p.loadPose(saved);
      } else {
         p.translateAndRotate(pose);
      }
   }

   protected static String mirrorOf(String part) {
      if (part == null) {
         return null;
      } else {
         return switch (part) {
            case "rightArm" -> "leftArm";
            case "leftArm" -> "rightArm";
            case "rightLeg" -> "leftLeg";
            case "leftLeg" -> "rightLeg";
            default -> null;
         };
      }
   }

   protected void applyMirroredTransform(PoseStack pose, SuitModel<?> model, String part) {
      ModelPart p = this.anchor.ignore ? null : anchorPart(model, part);
      if (p != null) {
         translateAndRotate(p, part, pose);
      }

      if (this.anchor.cube != null) {
         this.anchor.cube.apply(pose, true);
      }

      pose.translate(this.offset[0] / 16.0F, this.offset[1] / 16.0F, this.offset[2] / 16.0F);
      if (!this.legacy) {
         this.rotate(pose, this.rotation[0], this.rotation[1], this.rotation[2]);

         switch (this.mirrorMode()) {
            case SCALED:
               pose.scale(-this.scale[0], this.scale[1], this.scale[2]);
               break;
            case ROTATED:
               pose.mulPose(Axis.YP.rotationDegrees(180.0F));
               pose.scale(this.scale[0], this.scale[1], this.scale[2]);
               break;
            default:
               pose.scale(this.scale[0], this.scale[1], this.scale[2]);
         }
      } else {
         float sr = part != null && part.equals(this.anchor.part) ? 1.0F : -1.0F;
         if (this.rotation[0] != 0.0F) {
            pose.mulPose(Axis.XP.rotationDegrees(this.rotation[0]));
         }

         if (this.rotation[1] != 0.0F) {
            pose.mulPose(Axis.YP.rotationDegrees(sr * this.rotation[1]));
         }

         if (this.rotation[2] != 0.0F) {
            pose.mulPose(Axis.ZP.rotationDegrees(sr * this.rotation[2]));
         }

         pose.scale(this.scale[0], this.scale[1], this.scale[2]);
      }
   }

   protected EffectObject.MirrorMode mirrorMode() {
      return EffectObject.MirrorMode.ROTATED;
   }

   protected void renderAll(RenderContext ctx, Consumer<Boolean> draw) {
      String other = mirrorOf(this.anchor.part);
      boolean fp = ctx.firstPerson;
      if (!fp || "rightArm".equals(this.anchor.part) || this.anchor.ignore || ctx.parts.contains(this.anchor.part)) {
         ctx.poseStack.pushPose();
         this.applyTransform(ctx.poseStack, ctx.model, 1.0F);
         draw.accept(false);
         ctx.poseStack.popPose();
      }

      if (this.mirror) {
         String part = other != null ? other : this.anchor.part;
         if (fp && other != null && !ctx.parts.contains(other)) {
            return;
         }

         ctx.poseStack.pushPose();
         this.applyMirroredTransform(ctx.poseStack, ctx.model, part);
         draw.accept(true);
         ctx.poseStack.popPose();
      }
   }

   protected ResourceLocation tex(RenderContext ctx, String key) {
      return ClientHeroes.heroTexture(this.renderer.texturePath(key), ctx.jsEntity);
   }

   public static final class AnchorRef extends AbstractJSObject {
      public String part;
      public boolean ignore;
      public ModelResource.CubeOffset cube;

      public AnchorRef() {
      }

      public Object getMember(String name) {
         if (name.equals("set")) {
            return new JsFunction("set", a -> {
               this.part = a.length > 0 ? String.valueOf(a[0]) : null;
               this.cube = a.length > 1 && a[1] instanceof ModelResource.CubeOffset c ? c : null;
               return null;
            });
         } else {
            return name.equals("ignoreAnchor") ? new JsFunction("ignoreAnchor", a -> {
               this.ignore = a.length == 0 || Boolean.TRUE.equals(a[0]);
               return null;
            }) : new Dummy("anchor." + name);
         }
      }
   }

   protected static enum MirrorMode {
      NONE,
      SCALED,
      ROTATED;

      private MirrorMode() {
      }
   }

   public static final class TextureRef extends AbstractJSObject {
      public String normal;
      public String lights;

      public TextureRef() {
      }

      public Object getMember(String name) {
         if (name.equals("set")) {
            return new JsFunction("set", a -> {
               this.normal = a.length > 0 && a[0] != null ? String.valueOf(a[0]) : null;
               this.lights = a.length > 1 && a[1] != null ? String.valueOf(a[1]) : null;
               return null;
            });
         } else if (name.equals("normal")) {
            return this.normal;
         } else {
            return name.equals("lights") ? this.lights : new Dummy("texture." + name);
         }
      }
   }
}
