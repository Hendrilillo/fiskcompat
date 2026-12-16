package com.hendrilillo.fiskcompat.client.trail;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.ClientHeroes;
import com.hendrilillo.fiskcompat.client.beam.BeamRender;
import com.hendrilillo.fiskcompat.client.beam.PropertyBinding;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.awt.Color;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "fiskcompat",
   value = {Dist.CLIENT}
)
public final class TrailFx {
   private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
   private static final Random RAND = new Random();
   private static final Map<LivingEntity, TrailFx.State> STATES = new WeakHashMap<>();
   private static final int STEPS = 4;
   private static PlayerModel<LivingEntity> ghostModel;

   private TrailFx() {
   }

   private static TrailDef[] active(LivingEntity e, HeroRendererScript r) {
      TrailDef first = null;
      TrailDef on = null;
      JSEntity js = JSEntity.of(e);

      for (Object o : r.properties()) {
         if (o instanceof PropertyBinding) {
            PropertyBinding pb = (PropertyBinding)o;
            if (pb.type.equals("fiskheroes:trail")) {
               TrailDef t = pb.trail != null ? pb.trail : TrailDef.get(null);
               if (first == null) {
                  first = t;
               }

               if (on == null && pb.test(js)) {
                  on = t;
               }
            }
         }
      }

      return first == null ? null : new TrailDef[]{first, on};
   }

   @SubscribeEvent
   public static void tick(Post event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         STATES.clear();
      } else if (!mc.isPaused()) {
         JSEntity.partialTicks = 1.0F;

         for (Entity en : mc.level.entitiesForRendering()) {
            if (en instanceof LivingEntity) {
               LivingEntity e = (LivingEntity)en;
               TrailFx.State st = STATES.get(e);
               ActiveHero hero = ActiveHero.of(e);
               HeroRendererScript r = hero != null ? ClientHeroes.renderer(hero.suitId) : null;
               TrailDef[] t = r != null ? active(e, r) : null;
               if (t != null || st != null) {
                  if (st == null) {
                     STATES.put(e, st = new TrailFx.State());
                  }

                  TrailDef on = t != null ? t[1] : null;
                  if (on == null) {
                     st.lastPos = null;
                  } else {
                     st.last = on;
                     Vec3 pos = e.position();
                     if (st.lastPos != null && !pos.equals(st.lastPos)) {
                        float dist = st.traveled + (float)pos.distanceTo(st.lastPos);
                        if (dist >= e.getBbWidth() * 1.1F) {
                           while (!st.snaps.isEmpty() && st.snaps.size() >= on.life()) {
                              st.snaps.removeFirst();
                           }

                           st.snaps.add(new TrailFx.Snap(e, on));
                           dist = 0.0F;
                        }

                        st.traveled = dist;
                     }

                     st.lastPos = pos;
                  }

                  TrailDef ft = on != null ? on : (t != null ? t[0] : null);
                  if (ft != null && ft.flicker != null && (on != null || !ft.flicker.confined()) && RAND.nextFloat() < ft.flicker.frequency()) {
                     aura(e, st, ft);
                  }

                  st.snaps.removeIf(TrailFx.Snap::tick);
                  st.sparks.removeIf(s -> ++s.age()[0] > 4);
                  if (t == null && st.snaps.isEmpty() && st.sparks.isEmpty()) {
                     STATES.remove(e);
                  }
               }
            }
         }
      }
   }

   private static float scale(LivingEntity e) {
      return e.getBbHeight() / 1.8F;
   }

   private static void aura(LivingEntity e, TrailFx.State st, TrailDef t) {
      TrailDef.Flicker f = t.flicker;
      float scale = scale(e);
      int color = color(t, f.color(), e, 1.0F);

      for (int i = 0; i < f.density(); i++) {
         double d0 = (double)(RAND.nextFloat() * 2.0F - 1.0F);
         double d1 = (double)(RAND.nextFloat() * 2.0F - 1.0F);
         double d2 = (double)(RAND.nextFloat() * 2.0F - 1.0F);
         if (!(d0 * d0 + d1 * d1 + d2 * d2 < 1.0)) {
            double x = d0 * (double)e.getBbWidth() / 4.0 * (double)f.spread();
            double y = (d1 * (double)f.spread() * (double)scale + (double)e.getBbHeight()) / 2.0;
            double z = d2 * (double)e.getBbWidth() / 4.0 * (double)f.spread();
            st.sparks.add(new TrailFx.Spark(branchRoot(f.length() * scale), x, y, z, color, new int[1]));
         }
      }
   }

   private static TrailFx.Branch branchRoot(float length) {
      TrailFx.Branch root = new TrailFx.Branch(
         RAND.nextFloat() * length, RAND.nextFloat() * 360.0F, RAND.nextFloat() * 360.0F, RAND.nextFloat() * 360.0F, new ArrayList<>()
      );
      branch(root, length, 0);
      return root;
   }

   private static void branch(TrailFx.Branch parent, float length, int depth) {
      TrailFx.Branch b = new TrailFx.Branch(
         RAND.nextFloat() * length,
         RAND.nextFloat() * RAND.nextFloat() * 90.0F,
         RAND.nextFloat() * RAND.nextFloat() * 90.0F,
         RAND.nextFloat() * RAND.nextFloat() * 90.0F,
         new ArrayList<>()
      );
      parent.children().add(b);
      if (depth < 10 && RAND.nextDouble() < 1.0 - (double)depth * 0.1) {
         branch(b, length, depth + 1);
      }

      if (RAND.nextDouble() < 0.1) {
         branch(parent, length, 7);
      }
   }

   private static int color(TrailDef t, int base, Entity e, float pt) {
      return t.hueShift == 0.0F ? base : Color.HSBtoRGB(((float)e.tickCount + pt) * t.hueShift % 1.0F, 1.0F, 1.0F) & 16777215;
   }

   @SubscribeEvent
   public static void render(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES && !STATES.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            float pt = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            Camera cam = event.getCamera();
            Vec3 cp = cam.getPosition();
            BufferSource buffers = mc.renderBuffers().bufferSource();
            boolean ghosts = false;

            for (Entry<LivingEntity, TrailFx.State> en : STATES.entrySet()) {
               LivingEntity e = en.getKey();
               if (!isFirstPersonSelf(mc, e, cam)) {
                  for (TrailFx.Snap s : en.getValue().snaps) {
                     if (s.trail.blur != null) {
                        drawGhost(mc, buffers, e, s, cp, pt);
                        ghosts = true;
                     }
                  }
               }
            }

            if (ghosts) {
               buffers.endBatch(RenderType.entityTranslucent(WHITE));
            }

            VertexConsumer vc = buffers.getBuffer(BeamRender.Types.BEAM);
            boolean drew = false;

            for (Entry<LivingEntity, TrailFx.State> enx : STATES.entrySet()) {
               LivingEntity e = enx.getKey();
               TrailFx.State st = enx.getValue();
               boolean fp = isFirstPersonSelf(mc, e, cam);
               drew |= drawLightning(vc, e, st, cp, pt, fp);
               if (!fp) {
                  drew |= drawSparks(vc, e, st, cp, pt);
               }
            }

            if (drew) {
               buffers.endBatch(BeamRender.Types.BEAM);
            }

            for (Entry<LivingEntity, TrailFx.State> enxx : STATES.entrySet()) {
               drawParticles(buffers, enxx.getKey(), enxx.getValue(), cam, pt);
            }
         }
      }
   }

   private static boolean isFirstPersonSelf(Minecraft mc, LivingEntity e, Camera cam) {
      return e == mc.player && mc.options.getCameraType().isFirstPerson() && cam.getEntity() == e;
   }

   private static Vec3 feet(LivingEntity e, float pt) {
      return new Vec3(Mth.lerp((double)pt, e.xo, e.getX()), Mth.lerp((double)pt, e.yo, e.getY()), Mth.lerp((double)pt, e.zo, e.getZ()));
   }

   private static boolean drawLightning(VertexConsumer vc, LivingEntity e, TrailFx.State st, Vec3 cp, float pt, boolean fp) {
      List<TrailFx.Snap> list = new ArrayList<>();

      for (TrailFx.Snap s : st.snaps) {
         if (s.trail.lightning != null) {
            list.add(s);
         }
      }

      if (list.isEmpty()) {
         return false;
      } else {
         TrailDef t = list.get(list.size() - 1).trail;
         TrailDef.Lightning l = t.lightning;
         float scale = scale(e);
         float space = e.getBbHeight() / (float)Math.max(l.density(), 1);
         float differ = l.differ() * scale;
         float opacity = l.opacity();
         int color = color(t, l.color(), e, pt);
         Vec3 now = feet(e, pt);
         float w = e.getBbWidth();
         boolean drew = false;

         for (int i = 0; i < l.density(); i++) {
            float y = (float)i * space;
            if (!fp) {
               TrailFx.Snap last = list.get(list.size() - 1);
               TrailFx.Snap first = list.get(0);
               Vec3 off = last.lightningPos(i, w).subtract(last.pos);
               Vec3 a = last.lightningPos(i, w).add(0.0, (double)(y + first.lightningY(i) * differ), 0.0);
               Vec3 b = now.add(off).add(0.0, (double)(y + last.lightningY(i) * differ), 0.0);
               float a0 = 1.0F - ((float)last.progress + pt) / (float)last.trail.fade;
               float a1 = 1.0F - ((float)(last.progress - 1) + pt) / (float)last.trail.fade;
               drew |= line(vc, rel(a, cp), rel(b, cp), color, scale, a0 * opacity, a1 * opacity);
            }

            for (int j = 0; j < list.size() - 1; j++) {
               TrailFx.Snap p = list.get(j);
               TrailFx.Snap n = list.get(j + 1);
               Vec3 a = p.lightningPos(i, w).add(0.0, (double)(y + p.lightningY(i) * differ), 0.0);
               Vec3 b = n.lightningPos(i, w).add(0.0, (double)(y + n.lightningY(i) * differ), 0.0);
               float a0 = 1.0F - ((float)p.progress + pt) / (float)p.trail.fade;
               float a1 = 1.0F - ((float)n.progress + pt) / (float)n.trail.fade;
               drew |= line(vc, rel(a, cp), rel(b, cp), color, scale, a0 * opacity, a1 * opacity);
            }
         }

         return drew;
      }
   }

   private static boolean drawSparks(VertexConsumer vc, LivingEntity e, TrailFx.State st, Vec3 cp, float pt) {
      if (st.sparks.isEmpty()) {
         return false;
      } else {
         TrailDef t = st.last;
         float opacity = t != null && t.flicker != null ? t.flicker.opacity() : 1.0F;
         float scale = scale(e);
         Vec3 f = feet(e, pt);
         boolean drew = false;

         for (TrailFx.Spark s : st.sparks) {
            float alpha = (1.0F - ((float)s.age()[0] + pt) / 4.0F) * opacity;
            if (!(alpha <= 0.0F)) {
               Matrix4f m = new Matrix4f().translation((float)(f.x + s.x() - cp.x), (float)(f.y + s.y() - cp.y), (float)(f.z + s.z() - cp.z));
               drew |= branch(vc, m, s.root(), s.color(), scale, alpha);
            }
         }

         return drew;
      }
   }

   private static boolean branch(VertexConsumer vc, Matrix4f m, TrailFx.Branch b, int color, float scale, float alpha) {
      m.rotateZ(b.rz() * (float) (Math.PI / 180.0)).rotateY(b.ry() * (float) (Math.PI / 180.0)).rotateX(b.rx() * (float) (Math.PI / 180.0));
      Vector3f a = m.transformPosition(0.0F, 0.0F, 0.0F, new Vector3f());
      Vector3f c = m.transformPosition(0.0F, b.length(), 0.0F, new Vector3f());
      boolean drew = line(vc, a, c, color, scale, alpha, alpha);
      m.translate(0.0F, b.length(), 0.0F);

      for (TrailFx.Branch ch : b.children()) {
         drew |= branch(vc, new Matrix4f(m), ch, color, scale, alpha);
      }

      return drew;
   }

   private static Vector3f rel(Vec3 v, Vec3 cp) {
      return new Vector3f((float)(v.x - cp.x), (float)(v.y - cp.y), (float)(v.z - cp.z));
   }

   static boolean line(VertexConsumer vc, Vector3f a, Vector3f b, int color, float scale, float alphaA, float alphaB) {
      alphaA = Mth.clamp(alphaA, 0.0F, 1.0F);
      alphaB = Mth.clamp(alphaB, 0.0F, 1.0F);
      if (alphaA <= 0.003F && alphaB <= 0.003F) {
         return false;
      } else {
         Vector3f axis = new Vector3f(b).sub(a);
         if (axis.lengthSquared() < 1.0E-8F) {
            return false;
         } else {
            axis.normalize();
            Vector3f sa = side(axis, a);
            Vector3f sb = side(axis, b);
            ribbon(vc, a, b, sa, sb, 0.12F * scale, color, alphaA * 0.6F, alphaB * 0.6F, 2.0F);
            ribbon(vc, a, b, sa, sb, 0.0125F * scale + 0.004F, 16777215, Math.max(alphaA - 0.2F, 0.0F), Math.max(alphaB - 0.2F, 0.0F), 0.0F);
            return true;
         }
      }
   }

   private static void ribbon(VertexConsumer vc, Vector3f a, Vector3f b, Vector3f sa, Vector3f sb, float hw, int rgb, float opA, float opB, float dropoff) {
      if (!(opA <= 0.003F) || !(opB <= 0.003F)) {
         int cr = rgb >> 16 & 0xFF;
         int cg = rgb >> 8 & 0xFF;
         int cb = rgb & 0xFF;

         for (int i = -4; i < 4; i++) {
            float t0 = (float)i / 4.0F;
            float t1 = (float)(i + 1) / 4.0F;
            float f0 = (float)Math.pow((double)(1.0F - Math.abs(t0)), (double)dropoff);
            float f1 = (float)Math.pow((double)(1.0F - Math.abs(t1)), (double)dropoff);
            v(vc, a, sa, t0 * hw, cr, cg, cb, opA * f0);
            v(vc, a, sa, t1 * hw, cr, cg, cb, opA * f1);
            v(vc, b, sb, t1 * hw, cr, cg, cb, opB * f1);
            v(vc, b, sb, t0 * hw, cr, cg, cb, opB * f0);
         }
      }
   }

   private static void v(VertexConsumer vc, Vector3f p, Vector3f side, float d, int r, int g, int b, float a) {
      vc.addVertex(p.x + side.x * d, p.y + side.y * d, p.z + side.z * d).setColor(r, g, b, Mth.clamp((int)(a * 255.0F), 0, 255));
   }

   private static Vector3f side(Vector3f axis, Vector3f p) {
      Vector3f s = new Vector3f(axis).cross(-p.x, -p.y, -p.z);
      if (s.lengthSquared() < 1.0E-8F) {
         s = new Vector3f(axis).cross(0.0F, 1.0F, 0.0F);
      }

      if (s.lengthSquared() < 1.0E-8F) {
         s.set(1.0F, 0.0F, 0.0F);
      }

      return s.normalize();
   }

   private static PlayerModel<LivingEntity> ghostModel(Minecraft mc) {
      if (ghostModel == null) {
         ghostModel = new PlayerModel(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
         ghostModel.hat.visible = false;
         ghostModel.jacket.visible = false;
         ghostModel.leftSleeve.visible = false;
         ghostModel.rightSleeve.visible = false;
         ghostModel.leftPants.visible = false;
         ghostModel.rightPants.visible = false;
      }

      return ghostModel;
   }

   private static void drawGhost(Minecraft mc, MultiBufferSource buffers, LivingEntity e, TrailFx.Snap s, Vec3 cp, float pt) {
      TrailDef.Blur blur = s.trail.blur;
      float progress = 1.0F - ((float)s.progress + pt) / (float)s.trail.fade;
      float alpha = progress * blur.opacity();
      if (!(alpha <= 0.004F)) {
         PlayerModel<LivingEntity> model = ghostModel(mc);
         float scale = s.height / 1.8F * 0.9375F;
         model.attackTime = s.attack;
         model.riding = false;
         model.young = false;
         model.crouching = false;
         model.setupAnim(e, s.limbSwing, s.limbAmount, s.age + 1.0F, Mth.wrapDegrees(s.headYaw - s.bodyYaw), s.pitch);
         PoseStack pose = new PoseStack();
         pose.translate(s.pos.x - cp.x, s.pos.y - cp.y, s.pos.z - cp.z);
         pose.mulPose(Axis.YP.rotationDegrees(180.0F - s.bodyYaw));
         pose.scale(-scale, -scale, scale);
         pose.translate(0.0F, -1.501F, 0.0F);
         int c = color(s.trail, blur.color(), e, pt);
         int argb = Mth.clamp((int)(alpha * 255.0F), 0, 255) << 24 | c;
         model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(WHITE)), 15728880, OverlayTexture.NO_OVERLAY, argb);
      }
   }

   private static void drawParticles(BufferSource buffers, LivingEntity e, TrailFx.State st, Camera cam, float pt) {
      TrailDef.Particles p = null;

      for (TrailFx.Snap s : st.snaps) {
         if (s.trail.particles != null) {
            p = s.trail.particles;
         }
      }

      if (p != null && !p.texture().isEmpty() && p.density() > 0) {
         ResourceLocation tex = ResourceLocation.tryParse(p.texture());
         if (tex != null) {
            Vec3 cp = cam.getPosition();
            float scale = scale(e);
            float space = e.getBbHeight() / (float)p.density();
            float differ = p.differ() * scale;
            float sizeHalf = p.scale() * scale;
            RenderType type = RenderType.entityTranslucentEmissive(tex);
            VertexConsumer vc = buffers.getBuffer(type);
            Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F).rotate(cam.rotation());
            Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F).rotate(cam.rotation());
            Vector3f normal = new Vector3f(0.0F, 0.0F, 1.0F).rotate(cam.rotation());
            boolean drew = false;

            for (TrailFx.Snap sx : st.snaps) {
               if (sx.particle != null) {
                  float k = e.getBbWidth() / 0.6F;
                  float f = p.differ() / 0.435F * k;

                  for (int i = 0; i < p.density(); i++) {
                     float y = (float)i * space + e.getBbHeight() / 2.0F;
                     float ox = Mth.lerp(pt, sx.pPrev[i][0], sx.pOffset[i][0]) * k;
                     float oy = Mth.lerp(pt, sx.pPrev[i][1], sx.pOffset[i][1]) * k;
                     float oz = Mth.lerp(pt, sx.pPrev[i][2], sx.pOffset[i][2]) * k;
                     double x = sx.pos.x + (double)(sx.particle[i % sx.particle.length] * f) + (double)ox;
                     double yy = sx.pos.y + (double)oy + (double)y + (double)(sx.particle[i] * differ);
                     double z = sx.pos.z + (double)(sx.particle[(i + p.density()) % sx.particle.length] * f) + (double)oz;
                     float progress = 1.0F - ((float)sx.progress + pt) / (float)Math.max(sx.trail.fade, p.fade());
                     float a = Mth.clamp(progress * p.opacity(), 0.0F, 1.0F);
                     if (!(a <= 0.004F)) {
                        Vector3f c = new Vector3f((float)(x - cp.x), (float)(yy - cp.y), (float)(z - cp.z));
                        quad(vc, c, right, up, normal, sizeHalf, a);
                        drew = true;
                     }
                  }
               }
            }

            if (drew) {
               buffers.endBatch(type);
            }
         }
      }
   }

   private static void quad(VertexConsumer vc, Vector3f c, Vector3f r, Vector3f u, Vector3f n, float s, float a) {
      int alpha = (int)(a * 255.0F);
      float[][] q = new float[][]{{-1.0F, -1.0F, 0.0F, 1.0F}, {1.0F, -1.0F, 1.0F, 1.0F}, {1.0F, 1.0F, 1.0F, 0.0F}, {-1.0F, 1.0F, 0.0F, 0.0F}};

      for (float[] k : q) {
         vc.addVertex(c.x + (r.x * k[0] + u.x * k[1]) * s, c.y + (r.y * k[0] + u.y * k[1]) * s, c.z + (r.z * k[0] + u.z * k[1]) * s)
            .setColor(255, 255, 255, alpha)
            .setUv(k[2], k[3])
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(n.x, n.y, n.z);
      }
   }

   public static int[] debugCounts(LivingEntity e) {
      TrailFx.State st = STATES.get(e);
      return st == null ? new int[2] : new int[]{st.snaps.size(), st.sparks.size()};
   }

   public static void clear() {
      STATES.clear();
   }

   static record Branch(float length, float rx, float ry, float rz, List<TrailFx.Branch> children) {
   }

   static final class Snap {
      final TrailDef trail;
      final Vec3 pos;
      final float width;
      final float height;
      final float bodyYaw;
      final float headYaw;
      final float pitch;
      final float limbSwing;
      final float limbAmount;
      final float attack;
      final float age;
      final float[] lightning;
      final float[] particle;
      final float[][] pMotion;
      final float[][] pOffset;
      final float[][] pPrev;
      int progress;

      Snap(LivingEntity e, TrailDef t) {
         this.trail = t;
         this.pos = new Vec3(e.xo, e.yo, e.zo);
         this.width = e.getBbWidth();
         this.height = e.getBbHeight();
         this.bodyYaw = e.yBodyRot;
         this.headYaw = e.yHeadRot;
         this.pitch = e.getXRot();
         this.limbSwing = e.walkAnimation.position();
         this.limbAmount = Math.min(e.walkAnimation.speed(), 1.0F);
         this.attack = e.getAttackAnim(1.0F);
         this.age = (float)e.tickCount;
         this.lightning = t.lightning != null ? randoms(t.lightning.density() * 2 + 1, this.width) : null;
         if (t.particles != null) {
            int n = Math.max(t.particles.density(), 0);
            this.particle = randoms(n * 2 + 1, this.width);
            this.pMotion = new float[n][3];
            this.pOffset = new float[n][3];
            this.pPrev = new float[n][3];

            for (float[] m : this.pMotion) {
               for (int j = 0; j < 3; j++) {
                  m[j] = (TrailFx.RAND.nextFloat() * 2.0F - 1.0F) * t.particles.motion();
               }
            }
         } else {
            this.particle = null;
            this.pMotion = this.pOffset = this.pPrev = null;
         }
      }

      private static float[] randoms(int n, float width) {
         float[] f = new float[n];

         for (int i = 0; i < n; i++) {
            f[i] = (TrailFx.RAND.nextFloat() * 2.0F - 1.0F) / 2.0F * width;
         }

         return f;
      }

      Vec3 lightningPos(int i, float anchorWidth) {
         float f = this.trail.lightning.differ() / 0.435F * anchorWidth / 0.6F;
         int d = this.trail.lightning.density();
         return new Vec3(
            this.pos.x + (double)(this.lightning[i % this.lightning.length] * f),
            this.pos.y,
            this.pos.z + (double)(this.lightning[(i + d) % this.lightning.length] * f)
         );
      }

      float lightningY(int i) {
         return this.lightning[Math.min(i, this.lightning.length - 1)];
      }

      boolean tick() {
         if (this.pMotion != null) {
            for (int i = 0; i < this.pMotion.length; i++) {
               for (int j = 0; j < 3; j++) {
                  this.pPrev[i][j] = this.pOffset[i][j];
                  this.pOffset[i][j] = this.pOffset[i][j] + this.pMotion[i][j];
                  this.pMotion[i][j] = this.pMotion[i][j] * this.trail.particles.speed();
               }
            }
         }

         return ++this.progress > this.trail.life();
      }
   }

   static record Spark(TrailFx.Branch root, double x, double y, double z, int color, int[] age) {
   }

   static final class State {
      final LinkedList<TrailFx.Snap> snaps = new LinkedList<>();
      final List<TrailFx.Spark> sparks = new ArrayList<>();
      Vec3 lastPos;
      float traveled;
      TrailDef last;

      State() {
      }
   }
}
