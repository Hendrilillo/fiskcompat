package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.anim.PlayerAnim;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.beam.PropertyBinding;
import com.hendrilillo.fiskcompat.client.particle.ParticleEmitters;
import com.hendrilillo.fiskcompat.compat.Sable;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.entity.WebRopeEntity;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.power.WebSwinging;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class WebRopeRenderer extends EntityRenderer<WebRopeEntity> {
   public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath("fiskheroes", "textures/models/web.png");
   public static final ResourceLocation TEXTURE_ROPE = ResourceLocation.fromNamespaceAndPath("fiskheroes", "textures/models/web_rope.png");

   public WebRopeRenderer(Context ctx) {
      super(ctx);
   }

   public ResourceLocation getTextureLocation(WebRopeEntity e) {
      return TEXTURE;
   }

   public boolean shouldRender(WebRopeEntity e, Frustum frustum, double x, double y, double z) {
      return true;
   }

   public void render(WebRopeEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
      if (e.getShooter() != null) {
         light = this.entityRenderDispatcher.getPackedLightCoords(e.getShooter(), pt);
      }

      float alpha = e.isDetached() ? 1.0F - ((float)e.ticksDetached + pt) / 60.0F : 1.0F;
      if (!(alpha <= 0.0F)) {
         ResourceLocation base = TEXTURE;
         ResourceLocation ropeTex = TEXTURE_ROPE;
         Entity shooter = e.getShooter();
         float yawOffset = 0.0F;
         Vec3 lerpPos = new Vec3(Mth.lerp((double)pt, e.xo, e.getX()), Mth.lerp((double)pt, e.yo, e.getY()), Mth.lerp((double)pt, e.zo, e.getZ()));
         Vec3 plot = e.inGround() ? e.plotAnchor() : null;
         Vec3 anchorPos = plot == null ? lerpPos : Sable.toWorldRender(e.level(), plot, pt);
         if (shooter instanceof LivingEntity ls) {
            ActiveHero hero = ActiveHero.of(ls);
            HeroRendererScript r = hero == null ? null : ClientHeroes.renderer(hero.suitId);
            if (r != null) {
               for (Object o : r.properties()) {
                  if (o instanceof PropertyBinding) {
                     PropertyBinding pb = (PropertyBinding)o;
                     if (pb.type.equals("fiskheroes:webs")) {
                        JSEntity js = JSEntity.of(ls);
                        ResourceLocation a = pb.texture("textureRopeBase", r, js);
                        ResourceLocation b = pb.texture("textureRope", r, js);
                        if (a != null) {
                           base = a;
                        }

                        if (b != null) {
                           ropeTex = b;
                        }
                     }
                  }
               }
            }

            Vec3 src = anchorPos.add(0.0, (double)(e.getBbHeight() / 2.0F), 0.0);
            Entity hooked = e.hooked();
            Vec3 target = handPosition(ls, pt);
            if (hooked != null) {
               Vec3 hp = hooked.getPosition(pt);
               double dx = target.x - hp.x;
               double dz = target.z - hp.z;
               yawOffset = -((float)(Math.atan2(dz, dx) + (Math.PI / 2)));
               Vec3 v = new Vec3(0.0, 0.0, (double)(-(hooked.getBbWidth() + e.getBbWidth()) / 3.0F)).yRot(yawOffset);
               src = hp.add(v).add(0.0, (double)(hooked.getBbHeight() / 2.0F), 0.0);
            }

            if (e.isDetached()) {
               if (e.ticksDetached <= 1) {
                  e.endX = e.prevEndX = target.x;
                  e.endY = e.prevEndY = target.y;
                  e.endZ = e.prevEndZ = target.z;
               }

               target = new Vec3(Mth.lerp((double)pt, e.prevEndX, e.endX), Mth.lerp((double)pt, e.prevEndY, e.endY), Mth.lerp((double)pt, e.prevEndZ, e.endZ));
            }

            pose.pushPose();
            // Todo relativo a la cuerda (en double): lejos del centro del mapa los float pierden precisión y la cuerda
            // salía a trozos
            renderRope(e, pose, buffers.getBuffer(RenderType.entityTranslucent(ropeTex)), src.subtract(lerpPos), target.subtract(lerpPos), alpha, pt, light);
            pose.popPose();
         }

         if (e.inGround() || e.hooked() != null) {
            pose.pushPose();
            Direction dir = Direction.from3DDataValue(e.blockSide());
            if (plot != null) {
               pose.translate(anchorPos.x - lerpPos.x, anchorPos.y - lerpPos.y, anchorPos.z - lerpPos.z);
               Quaternionf q = Sable.renderRotation(e.level(), plot, pt);
               if (q != null) {
                  pose.translate(0.0F, e.getBbHeight() / 2.0F, 0.0F);
                  pose.mulPose(q);
                  pose.translate(0.0F, -e.getBbHeight() / 2.0F, 0.0F);
               }
            }

            if (e.hooked() != null) {
               pose.mulPose(Axis.YP.rotationDegrees((float)Math.toDegrees((double)yawOffset) + 180.0F));
            } else if (dir.getStepY() != 0) {
               pose.mulPose(Axis.XP.rotationDegrees((float)(-90 * dir.getStepY())));
            } else {
               pose.mulPose(Axis.YP.rotationDegrees((float)(90 * new int[]{0, 0, 2, 0, 3, 1}[dir.ordinal()])));
            }

            float grapple = Mth.lerp(pt, e.prevGrappleTimer, e.grappleTimer);
            float in = Mth.lerp(grapple, 6.0F, e.hooked() != null ? -5.0F : -2.0F) * 0.0625F;
            float w = Mth.lerp(grapple, 0.125F, 0.25F);
            renderBase(pose, buffers.getBuffer(RenderType.entityTranslucent(base)), w, in, alpha, light);
            pose.popPose();
         }
      }
   }

   public static Vec3 handPosition(LivingEntity shooter, float pt) {
      Minecraft mc = Minecraft.getInstance();
      Vec3 pos = shooter.getPosition(pt);
      boolean fp = shooter == mc.player && mc.options.getCameraType().isFirstPerson();
      float yaw = Mth.lerp(pt, shooter.yRotO, shooter.getYRot());
      float pitch = Mth.lerp(pt, shooter.xRotO, shooter.getXRot());
      if (fp) {
         Vec3 p = new Vec3(-0.3, -0.15, 0.4).xRot(-pitch * (float) (Math.PI / 180.0)).yRot(-yaw * (float) (Math.PI / 180.0));
         return shooter.getEyePosition(pt).add(p);
      } else {
         boolean left = false;
         if (shooter instanceof Player) {
            WebRopeEntity r = WebSwinging.rope(shooter);
            left = r != null && r.animation == PlayerAnim.SWING_LEFT;
         }

         Vector3f v = ParticleEmitters.debugPoint(shooter, left ? "leftArm" : "rightArm", left ? 0.0625F : -0.0625F, 0.625F, 0.0F);
         if (v != null) {
            return pos.add((double)v.x, (double)v.y, (double)v.z);
         } else {
            float body = Mth.rotLerp(pt, shooter.yBodyRotO, shooter.yBodyRot);
            Vec3 p = new Vec3(left ? 0.35 : -0.35, (double)shooter.getBbHeight() * 0.7, 0.1).yRot(-body * (float) (Math.PI / 180.0));
            return pos.add(p);
         }
      }
   }

   private static void vertex(VertexConsumer vc, Pose p, float x, float y, float z, float u, float v, int color, int light, Vector3f n) {
      vc.addVertex(p, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, n.x, n.y, n.z);
   }

   private static void renderBase(PoseStack pose, VertexConsumer vc, float w, float in, float alpha, int light) {
      Pose p = pose.last();
      int c = (int)(alpha * 255.0F) << 24 | 16777215;
      Vector3f n = new Vector3f(0.0F, 0.0F, 1.0F);
      float[][] quads = new float[][]{
         {-w, 0.0F, in, 0.0F, 0.5F, 0.0F, 0.0F, 0.0F, 0.5F, 0.5F, 0.0F, w, in, 0.5F, 0.0F, -w, w, in, 0.0F, 0.0F},
         {w, 0.0F, in, 1.0F, 0.5F, w, w, in, 1.0F, 0.0F, 0.0F, w, in, 0.5F, 0.0F, 0.0F, 0.0F, 0.0F, 0.5F, 0.5F},
         {-w, 0.0F, in, 0.0F, 0.5F, -w, -w, in, 0.0F, 1.0F, 0.0F, -w, in, 0.5F, 1.0F, 0.0F, 0.0F, 0.0F, 0.5F, 0.5F},
         {0.0F, -w, in, 0.5F, 1.0F, w, -w, in, 1.0F, 1.0F, w, 0.0F, in, 1.0F, 0.5F, 0.0F, 0.0F, 0.0F, 0.5F, 0.5F}
      };

      for (float[] q : quads) {
         for (int i = 0; i < 4; i++) {
            vertex(vc, p, q[i * 5], q[i * 5 + 1], q[i * 5 + 2], q[i * 5 + 3], q[i * 5 + 4], c, light, n);
         }
      }
   }

   private static Vec3 bez(Vec3 a, Vec3 b, Vec3 c, float t) {
      float u = 1.0F - t;
      return a.scale((double)(u * u)).add(b.scale((double)(2.0F * u * t))).add(c.scale((double)(t * t)));
   }

   private static void renderRope(WebRopeEntity e, PoseStack pose, VertexConsumer vc, Vec3 src, Vec3 dst, float alpha, float pt, int light) {

      float tension = 1.0F - Mth.lerp(pt, e.prevTension, e.tension);
      int segments = (double)tension <= 0.001 ? 1 : 24;
      Vec3 mid = src.y > dst.y
         ? new Vec3(src.x, Mth.lerp((double)(tension * 2.0F), src.y, dst.y), src.z)
         : new Vec3(dst.x, Mth.lerp((double)(tension * 2.0F), dst.y, src.y), dst.z);
      double s = 0.5;
      double w = s / 32.0;
      double o = w - w / 2.0;
      float minV = 0.0F;
      int c = (int)(alpha * 255.0F) << 24 | 16777215;
      Matrix4f m = pose.last().pose();
      Matrix3f nm = pose.last().normal();

      for (int i = 0; i < segments; i++) {
         Vec3 v0 = bez(dst, mid, src, (float)i / (float)segments);
         Vec3 v1 = bez(dst, mid, src, (float)(i + 1) / (float)segments);
         Vec3 d = v1.subtract(v0);
         double len = d.length();
         if (!(len < 1.0E-6)) {
            float maxV = (float)((double)minV + len * 2.0 / s);
            Vec3 f = d.scale(1.0 / len);
            Vec3 up = Math.abs(f.y) > 0.99 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
            Vec3 a = f.cross(up).normalize();
            Vec3 b = f.cross(a).normalize();
            quad(vc, m, nm, v0, d, a.scale(-w), a.scale(w), b.scale(o), 0.0F, 0.25F, minV, maxV, c, light);
            quad(vc, m, nm, v0, d, a.scale(w), a.scale(-w), b.scale(-o), 0.5F, 0.75F, minV, maxV, c, light);
            quad(vc, m, nm, v0, d, b.scale(w), b.scale(-w), a.scale(o), 0.25F, 0.5F, minV, maxV, c, light);
            quad(vc, m, nm, v0, d, b.scale(-w), b.scale(w), a.scale(-o), 0.75F, 1.0F, minV, maxV, c, light);
            minV = maxV;
         }
      }
   }

   private static void quad(
      VertexConsumer vc, Matrix4f m, Matrix3f nm, Vec3 p, Vec3 d, Vec3 e0, Vec3 e1, Vec3 off, float u0, float u1, float v0, float v1, int c, int light
   ) {
      Vector3f n = nm.transform(new Vector3f((float)off.x, (float)off.y, (float)off.z).normalize(), new Vector3f());
      Vec3[] pts = new Vec3[]{p.add(e0).add(off), p.add(e0).add(off).add(d), p.add(e1).add(off).add(d), p.add(e1).add(off)};
      float[][] uv = new float[][]{{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};

      for (int i = 0; i < 4; i++) {
         Vector3f q = m.transformPosition((float)pts[i].x, (float)pts[i].y, (float)pts[i].z, new Vector3f());
         vc.addVertex(q.x, q.y, q.z, c, uv[i][0], uv[i][1], OverlayTexture.NO_OVERLAY, light, n.x, n.y, n.z);
      }
   }

   static float swingTimer(Entity e, float pt) {
      float a = DataStore.getInterpolated(e, "fiskheroes:web_swinging_timer", pt) instanceof Number n ? n.floatValue() : 0.0F;
      float b = DataStore.getInterpolated(e, "fiskheroes:web_rappel_timer", pt) instanceof Number nx ? nx.floatValue() : 0.0F;
      return a * (1.0F - b);
   }
}
