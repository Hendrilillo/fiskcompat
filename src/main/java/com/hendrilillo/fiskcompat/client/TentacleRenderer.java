package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.beam.PropertyBinding;
import com.hendrilillo.fiskcompat.client.model.ModelResource;
import com.hendrilillo.fiskcompat.client.model.TabulaModel;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.entity.TentacleEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class TentacleRenderer extends EntityRenderer<TentacleEntity> {
   private static final ResourceLocation NONE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

   public TentacleRenderer(Context ctx) {
      super(ctx);
   }

   public ResourceLocation getTextureLocation(TentacleEntity e) {
      return NONE;
   }

   public boolean shouldRender(TentacleEntity e, Frustum frustum, double x, double y, double z) {
      return true;
   }

   private static PropertyBinding prop(HeroRendererScript r) {
      for (Object o : r.properties()) {
         if (o instanceof PropertyBinding pb && pb.type.equals("fiskheroes:tentacles")) {
            return pb;
         }
      }

      return null;
   }

   private static float curve(float f) {
      return (float)((Math.sin((double)(f * 2.0F - 1.0F) * Math.PI / 2.0) + 1.0) / 2.0);
   }

   private static Vec3 bez(Vec3 a, Vec3 b, Vec3 c, float t) {
      float u = 1.0F - t;
      return a.scale((double)(u * u)).add(b.scale((double)(2.0F * u * t))).add(c.scale((double)(t * t)));
   }

   public void render(TentacleEntity e, float yawIn, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
      LivingEntity caster = e.getCaster();
      if (caster != null) {
         ActiveHero hero = ActiveHero.of(caster);
         HeroRendererScript r = hero == null ? null : ClientHeroes.renderer(hero.suitId);
         PropertyBinding prop = r == null ? null : prop(r);
         if (prop != null && (prop.segmentModel != null || prop.headModel != null) && e.getIndex() < prop.tentacles.size()) {
            PropertyBinding.TentacleDef def;
            boolean fp;
            float var10000;
            label125: {
               def = prop.tentacles.get(e.getIndex());
               Minecraft mc = Minecraft.getInstance();
               fp = caster == mc.player && mc.options.getCameraType().isFirstPerson();
               if (DataStore.get(caster, "fiskheroes:scale") instanceof Number n && n.floatValue() > 0.0F) {
                  var10000 = n.floatValue();
                  break label125;
               }

               var10000 = 1.0F;
            }

            float sc = var10000;
            float scale = (fp ? 1.0F : sc) / 16.0F;
            float yaw = fp ? Mth.lerp(pt, caster.yRotO, caster.getYRot()) : Mth.rotLerp(pt, caster.yBodyRotO, caster.yBodyRot);
            Vec3 base = caster.getPosition(pt);
            float timer = curve(DataStore.getInterpolated(caster, "fiskheroes:tentacle_extend_timer", pt) instanceof Number n ? n.floatValue() : 0.0F);
            if (!(timer <= 0.0F)) {
               Vec3 src;
               if (fp) {
                  float[] p = def.firstPerson() != null ? def.firstPerson() : def.offset();
                  src = new Vec3((double)(p[0] * scale), (double)(p[1] * scale) - 0.2, (double)(p[2] * scale) - 0.2)
                     .yRot(-yaw * (float) (Math.PI / 180.0))
                     .add(base.x, Mth.lerp((double)pt, caster.yo, caster.getY()) + (double)caster.getEyeHeight(), base.z);
               } else {
                  float[] p = def.offset();
                  // prop.anchor.set("rightArm"/"leftArm"): las raíces salen del hombro en vez del centro del cuerpo
                  float side = "rightArm".equals(prop.anchor) ? -5.0F : "leftArm".equals(prop.anchor) ? 5.0F : 0.0F;
                  src = new Vec3((double)((p[0] + side) * scale), (double)(p[1] * scale), (double)(p[2] * scale))
                     .yRot(-yaw * (float) (Math.PI / 180.0))
                     .add(base.x, base.y + 1.4100000000000001 * (double)sc - (caster.isCrouching() ? 0.3 * (double)sc : 0.0), base.z);
               }

               Vec3 dst = e.getPosition(pt);
               float anchorTimer = 0.0F;
               Entity hooked = e.hooked();
               if (hooked != null) {
                  Vec3 o = new Vec3(0.0, 0.0, (double)(-(Math.min(hooked.getBbWidth(), hooked.getBbHeight()) + e.getBbWidth()) / 2.0F))
                     .xRot(-caster.getXRot() * (float) (Math.PI / 180.0))
                     .yRot(-caster.getYRot() * (float) (Math.PI / 180.0));
                  dst = hooked.getPosition(pt).add(o).add(0.0, (double)(hooked.getBbHeight() / 2.0F), 0.0);
               } else if ((anchorTimer = e.anchorTimer(pt)) > 0.0F) {
                  dst = dst.add(e.anchorDir.scale((double)(-3.0F * scale)));
               }

               double dist = src.distanceTo(dst);
               float[] d = def.direction();
               Vec3 mid = new Vec3((double)(d[0] * scale), (double)(d[1] * scale), (double)(d[2] * scale))
                  .scale(Math.max(Math.log(dist * 2.5), 1.5))
                  .yRot(-yaw * (float) (Math.PI / 180.0))
                  .add(src);
               if (timer < 1.0F) {
                  dst = bez(src, mid, dst, timer);
                  float f = Math.min(timer * 1.25F, 1.0F);
                  mid = mid.scale((double)f).add(src.scale((double)(1.0F - f)));
               }

               JSEntity casterJs = JSEntity.of(caster);
               JSEntity tentJs = JSEntity.of(e);
               JSEntity.partialTicks = pt;
               light = this.entityRenderDispatcher.getPackedLightCoords(caster, pt);
               Vec3 here = e.getPosition(pt);
               pose.pushPose();
               // Las posiciones se pasan relativas al tentáculo (en double) para no perder precisión lejos del centro
               // del mapa
               if (prop.segmentModel instanceof ModelResource seg) {
                  float segLen = (float)prop.num("segmentLength", 2.0) / 16.0F;
                  int segments = (int)prop.num("segments", 16.0);
                  Vec3[] v = new Vec3[segments + 1];
                  v[0] = src;

                  for (int i = 1; i <= segments; i++) {
                     v[i] = bez(src, mid, dst, (float)i / (float)segments);
                  }

                  if (seg.model() != null) {
                     seg.animate(seg.model(), tentJs, e, pt);
                  }

                  for (int i = 1; i < v.length; i++) {
                     pose.pushPose();
                     pose.translate(v[i - 1].x - here.x, v[i - 1].y - here.y, v[i - 1].z - here.z);
                     faceVec(pose, v[i - 1], v[i]);
                     pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
                     float segDist = (float)v[i - 1].distanceTo(v[i]);
                     renderModel(r, seg, casterJs, tentJs, e, pose, buffers, light, pt);
                     float f = 0.0F;

                     while ((f += segLen) <= segDist) {
                        pose.translate(0.0F, -Math.min(segLen, segDist - f), 0.0F);
                        renderModel(r, seg, casterJs, tentJs, e, pose, buffers, light, pt);
                     }

                     pose.popPose();
                  }
               }

               if (prop.headModel instanceof ModelResource head) {
                  Vec3 v0 = mid;
                  Vec3 v1 = dst;
                  pose.pushPose();
                  pose.translate(dst.x - here.x, dst.y - here.y, dst.z - here.z);
                  if (hooked != null) {
                     v0 = caster.getPosition(pt);
                  } else if (anchorTimer > 0.0F) {
                     float f = anchorTimer * timer;
                     v0 = mid.scale((double)(1.0F - f));
                     v1 = e.anchorDir.scale((double)f).add(dst.scale((double)(1.0F - f)));
                  }

                  faceVec(pose, v0, v1);
                  pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
                  if (head.model() != null) {
                     head.animate(head.model(), tentJs, e, pt);
                  }

                  renderModel(r, head, casterJs, tentJs, e, pose, buffers, light, pt);
                  pose.popPose();
               }

               pose.popPose();
            }
         }
      }
   }

   private static void faceVec(PoseStack pose, Vec3 src, Vec3 dst) {
      double x = dst.x - src.x;
      double y = dst.y - src.y;
      double z = dst.z - src.z;
      double diff = Math.sqrt(x * x + z * z);
      float yaw = (float)(Math.atan2(z, x) * 180.0 / Math.PI) - 90.0F;
      float pitch = (float)(-(Math.atan2(y, diff) * 180.0 / Math.PI));
      pose.mulPose(Axis.YP.rotationDegrees(-yaw));
      pose.mulPose(Axis.XP.rotationDegrees(pitch));
   }

   private static void renderModel(
      HeroRendererScript r,
      ModelResource m,
      JSEntity casterJs,
      JSEntity tentJs,
      TentacleEntity e,
      PoseStack pose,
      MultiBufferSource buffers,
      int light,
      float pt
   ) {
      TabulaModel tbl = m.model();
      if (tbl != null) {
         ResourceLocation normal = ClientHeroes.heroTexture(r.texturePath(m.texture.normal), casterJs);
         ResourceLocation lights = ClientHeroes.heroTexture(r.texturePath(m.texture.lights), casterJs);

         for (ModelPart root : tbl.roots) {
            if (normal != null) {
               root.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(normal)), light, OverlayTexture.NO_OVERLAY);
            }

            if (lights != null) {
               root.render(pose, buffers.getBuffer(LightsRender.type(lights)), light, OverlayTexture.NO_OVERLAY);
            }
         }
      }
   }
}
