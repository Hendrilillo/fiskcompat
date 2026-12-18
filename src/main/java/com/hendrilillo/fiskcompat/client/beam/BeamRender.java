package com.hendrilillo.fiskcompat.client.beam;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.ClientHeroes;
import com.hendrilillo.fiskcompat.client.SuitModel;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.dev.AutoTest;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.BeamCast;
import com.hendrilillo.fiskcompat.power.ModifierEntry;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "fiskcompat",
   value = {Dist.CLIENT}
)
public final class BeamRender {
   public static final String CHARGED_BEAM = "fiskheroes:charged_beam";
   public static final String ENERGY_PROJECTION = "fiskheroes:energy_projection";
   public static final String HEAT_VISION = "fiskheroes:heat_vision";
   public static final String REPULSOR = "fiskheroes:repulsor_blast";
   public static final String LIGHTNING = "fiskheroes:lightning_cast";
   private static final Map<LivingEntity, List<BeamRender.Start>> CAPTURED = new WeakHashMap<>();
   private static final Map<LivingEntity, Vec3> REPULSOR_HAND = new WeakHashMap<>();
   private static boolean inWorld;
   private static final int STEPS = 6;
   private static final int FLASH_TICKS = 6;
   private static final List<BeamRender.Flash> FLASHES = new ArrayList<>();
   private static final List<BeamRender.Shot> SHOTS = new ArrayList<>();
   private static final int TRAIL = 3;

   private BeamRender() {
   }

   public static void init() {
   }

   private static String timerVar(String type) {
      return switch (type) {
         case "fiskheroes:charged_beam" -> "fiskheroes:beam_shooting_timer";
         case "fiskheroes:energy_projection" -> "fiskheroes:energy_projection_timer";
         case "fiskheroes:heat_vision" -> "fiskheroes:heat_vision_timer";
         case "fiskheroes:repulsor_blast" -> "fiskheroes:aiming_timer";
         case "fiskheroes:lightning_cast" -> "";
         default -> null;
      };
   }

   static float timer(Entity e, String type, float pt) {
      if (type.equals("fiskheroes:lightning_cast")) {
         return flashAlpha(e, pt);
      } else {
         String var = timerVar(type);
         if (var == null) {
            return 0.0F;
         } else {
            return DataStore.getInterpolated(e, var, pt) instanceof Number n ? n.floatValue() : 0.0F;
         }
      }
   }

   static ModelPart part(SuitModel<?> model, String anchor) {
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

   public static boolean inWorld() {
      return inWorld;
   }

   /**
    * Dónde está el personaje respecto a la cámara según lo que se está dibujando. Normalmente es su posición menos la de
    * la cámara, pero algunos mods (Earth Platform, Sable...) dibujan respecto a otro punto de referencia para no perder
    * precisión lejos del centro del mapa. Los pies del modelo están siempre en el punto (0, 1.501, 0) del modelo, así que
    * se mira ahí. Devuelve cuánto hay que sumar a lo capturado para tenerlo respecto a la cámara (casi siempre cero).
    */
   public static Vector3f originFix(LivingEntity e, PoseStack pose, float pt) {
      Vector3f feet = pose.last().pose().transformPosition(0.0F, 1.501F, 0.0F, new Vector3f());
      Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
      Vector3f rel = new Vector3f(
         (float)(Mth.lerp((double)pt, e.xo, e.getX()) - cam.x), (float)(Mth.lerp((double)pt, e.yo, e.getY()) - cam.y), (float)(Mth.lerp((double)pt, e.zo, e.getZ()) - cam.z)
      );
      Vector3f delta = rel.sub(feet, new Vector3f());
      if (Boolean.getBoolean("fiskcompat.debugStages")) {
         FiskCompat.LOGGER.info("[stage] originFix {} feet={} delta={}", e.getName().getString(), feet, delta);
      }

      // Diferencias pequeñas son del propio modelo (agacharse, tamaño...): solo se corrige un desplazamiento de verdad
      return delta.lengthSquared() > 2.25F ? delta : new Vector3f();
   }

   public static void capture(LivingEntity e, JSEntity js, HeroRendererScript r, SuitModel<?> model, PoseStack pose, float pt) {
      if (Boolean.getBoolean("fiskcompat.debugStages")) {
         FiskCompat.LOGGER.info("[stage] capture {} inWorld={} ya={}", e.getName().getString(), inWorld, CAPTURED.containsKey(e));
      }

      if (inWorld && !CAPTURED.containsKey(e)) {
         List<BeamRender.Start> list = new ArrayList<>();
         Vector3f fix = originFix(e, pose, pt);

         for (Object o : r.properties()) {
            if (o instanceof PropertyBinding) {
               PropertyBinding pb = (PropertyBinding)o;
               if (pb.constellation != null && timerVar(pb.type) != null && !(timer(e, pb.type, pt) <= 0.0F) && pb.test(js)) {
                  for (BeamConstellation.Entry entry : pb.constellation.entries) {
                     pose.pushPose();
                     ModelPart p = part(model, entry.anchor() != null ? entry.anchor() : pb.anchor);
                     if (p != null) {
                        p.translateAndRotate(pose);
                     }

                     if (entry.offset() != null) {
                        pose.translate(entry.offset()[0] / 16.0F, entry.offset()[1] / 16.0F, entry.offset()[2] / 16.0F);
                     }

                     Vector3f pos = pose.last().pose().transformPosition(0.0F, 0.0F, 0.0F, new Vector3f()).add(fix);
                     pose.popPose();
                     list.add(new BeamRender.Start(pb, entry, pos));
                  }
               }
            }
         }

         CAPTURED.put(e, list);
      }
   }

   private static List<BeamRender.Start> firstPerson(LivingEntity e, JSEntity js, HeroRendererScript r, Camera cam, float pt) {
      List<BeamRender.Start> list = new ArrayList<>();

      for (Object o : r.properties()) {
         if (o instanceof PropertyBinding) {
            PropertyBinding pb = (PropertyBinding)o;
            if (pb.constellation != null && timerVar(pb.type) != null && !(timer(e, pb.type, pt) <= 0.0F) && pb.test(js)) {
               for (BeamConstellation.Entry entry : pb.constellation.entries) {
                  float[] fp = entry.firstPerson();
                  Vector3f v;
                  if (fp != null) {
                     v = new Vector3f(-fp[0] / 16.0F, -fp[1] / 16.0F, fp[2] / 16.0F);
                  } else {
                     // Sin posición de primera persona, Fisk usa la de tercera
                     float[] of = entry.offset() != null ? entry.offset() : new float[3];
                     v = pb.anchor != null || entry.anchor() != null
                        ? new Vector3f(-of[0] / 16.0F, -of[1] / 16.0F, of[2] / 16.0F)
                        : new Vector3f(-of[0] / 16.0F, of[1] / 16.0F - 0.2F, -(of[2] / 16.0F - 0.2F));
                     // ...pero nunca pegado a la cámara ni detrás: el rayo taparía toda la pantalla
                     v.z = Math.min(v.z, -0.6F);
                  }

                  cam.rotation().transform(v);
                  list.add(new BeamRender.Start(pb, entry, v));
               }
            }
         }
      }

      return list;
   }

   @SubscribeEvent
   public static void stage(RenderLevelStageEvent event) {
      if (Boolean.getBoolean("fiskcompat.debugStages") && Minecraft.getInstance().level != null && (event.getStage() == Stage.AFTER_ENTITIES || event.getStage() == Stage.AFTER_CUTOUT_BLOCKS)) {
         FiskCompat.LOGGER.info("[stage] {} capturados={} inWorld={}", event.getStage(), CAPTURED.size(), inWorld);
      }

      if (event.getStage() == Stage.AFTER_CUTOUT_BLOCKS) {
         CAPTURED.clear();
         inWorld = true;
      } else if (event.getStage() == Stage.AFTER_ENTITIES) {
         inWorld = false;
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            float pt = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            Camera cam = event.getCamera();
            Vec3 camPos = cam.getPosition();
            // En double: con mucho tiempo de mundo, un float salta de varios ticks en ticks y el pulso del rayo "tiembla"
            double ticks = (double)(mc.level.getGameTime() % 1000000L) + (double)pt;
            Map<LivingEntity, List<BeamRender.Start>> all = new IdentityHashMap<>(CAPTURED);
            LivingEntity self = mc.player;
            if (self != null && !all.containsKey(self) && mc.options.getCameraType().isFirstPerson() && cam.getEntity() == self) {
               ActiveHero hero = ActiveHero.of(self);
               HeroRendererScript r = hero != null ? ClientHeroes.renderer(hero.suitId) : null;
               if (r != null) {
                  all.put(self, firstPerson(self, JSEntity.of(self), r, cam, pt));
               }
            }

            BufferSource buffers = mc.renderBuffers().bufferSource();
            VertexConsumer vc = buffers.getBuffer(BeamRender.Types.BEAM);
            boolean drew = false;

            for (Entry<LivingEntity, List<BeamRender.Start>> en : all.entrySet()) {
               LivingEntity e = en.getKey();
               ActiveHero hero = ActiveHero.of(e);
               if (hero != null) {
                  JSEntity js = JSEntity.of(e);
                  Map<String, Vector3f> ends = new HashMap<>();

                  for (BeamRender.Start s : en.getValue()) {
                     String type = s.prop.type;
                     if (type.equals("fiskheroes:repulsor_blast")) {
                        REPULSOR_HAND.put(e, new Vec3((double)s.pos.x + camPos.x, (double)s.pos.y + camPos.y, (double)s.pos.z + camPos.z));
                     } else if (type.equals("fiskheroes:lightning_cast")) {
                        drew |= drawFlashes(vc, e, s, camPos, pt, ticks);
                     } else if (hero.hasModifier(type)) {
                        float t = timer(e, type, pt);
                        Vector3f end = ends.computeIfAbsent(type, k -> {
                           ModifierEntry m;
                           double var10000;
                           label22: {
                              m = hero.enabledModifier(js, k);
                              if (DataStore.get(e, "fiskheroes:scale") instanceof Number n && n.doubleValue() > 0.0) {
                                 var10000 = n.doubleValue();
                                 break label22;
                              }

                              var10000 = 1.0;
                           }

                           double scale = var10000;
                           double range = (m != null ? m.num("range", 16.0) : 16.0) * scale;
                           double radius = (m != null ? m.num("radius", 0.1) : 0.1) * scale;
                           Vec3 hit = BeamCast.fromEyes(e, range, radius, pt).end();
                           return new Vector3f((float)(hit.x - camPos.x), (float)(hit.y - camPos.y), (float)(hit.z - camPos.z));
                        });
                        float[] size = s.entry.size() != null ? s.entry.size() : new float[]{1.0F, 1.0F};
                        drawBeam(vc, s.pos, end, size[0] / 16.0F * t, size[1] / 16.0F * t, s.prop.beam, s.prop.color.rgb, 1.0F, ticks);
                        drew = true;
                     }
                  }
               }
            }

            drew |= drawShots(vc, camPos, pt, ticks);
            if (drew) {
               buffers.endBatch(BeamRender.Types.BEAM);
            }
         }
      }
   }

   public static void drawBeam(VertexConsumer vc, Vector3f a, Vector3f b, float w, float h, BeamRendererDef def, int color, float alpha, double ticks) {
      if (!(w <= 0.0F) || !(h <= 0.0F)) {
         Vector3f axis = new Vector3f(b).sub(a);
         if (!(axis.lengthSquared() < 1.0E-6F)) {
            axis.normalize();
            if (def == null) {
               def = BeamRendererDef.get("fiskheroes:energy_projection");
            }

            float half = (w + h) / 4.0F;

            for (BeamRendererDef.Aspect asp : def.aspects) {
               float sc = asp.scale();
               if (asp.pulse() != null) {
                  sc *= 1.0F + asp.pulse().size() * (float)Math.sin(ticks * (double)asp.pulse().frequency() * Math.PI);
               }

               float hw = Math.max(half * sc, 0.004F);
               float op = asp.opacity() * alpha;
               if ("LINE".equals(asp.type())) {
                  ribbon(vc, a, b, axis, 0.01F, color, op, 0.0F);
               } else {
                  BeamRendererDef.Bloom bloom = asp.bloom();
                  if (bloom != null && bloom.strength() > 0.0F) {
                     float extra = bloom.scaleToSize() ? bloom.spread() * hw * 0.6F : bloom.spread() / 16.0F * 0.25F;
                     ribbon(vc, a, b, axis, hw + extra, color, Math.min(1.0F, bloom.strength() * op), Math.max(0.5F, bloom.dropoff()));
                  }

                  if (asp.coreColor() >= 0) {
                     ribbon(vc, a, b, axis, hw, asp.coreColor(), op, 0.15F);
                  }
               }
            }
         }
      }
   }

   private static void ribbon(VertexConsumer vc, Vector3f a, Vector3f b, Vector3f axis, float hw, int rgb, float op, float dropoff) {
      if (!(op <= 0.003F)) {
         Vector3f sa = side(axis, a);
         Vector3f sb = side(axis, b);
         // Pegado a la cámara (primera persona) el resplandor llenaría la pantalla: se estrecha con la distancia
         float hwA = Math.min(hw, 0.05F * a.length());
         float hwB = Math.min(hw, 0.05F * b.length());
         int cr = rgb >> 16 & 0xFF;
         int cg = rgb >> 8 & 0xFF;
         int cb = rgb & 0xFF;

         for (int i = -6; i < 6; i++) {
            float t0 = (float)i / 6.0F;
            float t1 = (float)(i + 1) / 6.0F;
            int a0 = (int)((double)(255.0F * op) * Math.pow((double)(1.0F - Math.abs(t0)), (double)dropoff));
            int a1 = (int)((double)(255.0F * op) * Math.pow((double)(1.0F - Math.abs(t1)), (double)dropoff));
            if (a0 > 0 || a1 > 0) {
               vertex(vc, a, sa, t0 * hwA, cr, cg, cb, a0);
               vertex(vc, a, sa, t1 * hwA, cr, cg, cb, a1);
               vertex(vc, b, sb, t1 * hwB, cr, cg, cb, a1);
               vertex(vc, b, sb, t0 * hwB, cr, cg, cb, a0);
            }
         }
      }
   }

   private static void vertex(VertexConsumer vc, Vector3f p, Vector3f side, float d, int r, int g, int b, int a) {
      vc.addVertex(p.x + side.x * d, p.y + side.y * d, p.z + side.z * d).setColor(r, g, b, Math.min(255, a));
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

   static float flashAlpha(Entity e, float pt) {
      float best = 0.0F;

      for (BeamRender.Flash f : FLASHES) {
         if (f.shooter == e) {
            best = Math.max(best, 1.0F - ((float)f.age + pt) / 6.0F);
         }
      }

      return best;
   }

   private static void onLightning(Net.LightningCast m) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.level.getEntity(m.shooter()) instanceof LivingEntity le) {
         ArrayList var5 = new ArrayList();

         for (byte i = 0; i + 2 < m.chain().length; i += 3) {
            var5.add(new Vec3(m.chain()[i], m.chain()[i + 1], m.chain()[i + 2]));
         }

         FLASHES.add(new BeamRender.Flash(le, new Vec3(m.x(), m.y(), m.z()), var5));
         if (le == mc.player) {
            mc.player.swing(InteractionHand.MAIN_HAND);
         }
      }
   }

   private static boolean drawFlashes(VertexConsumer vc, LivingEntity e, BeamRender.Start s, Vec3 camPos, float pt, double ticks) {
      boolean drew = false;
      float[] size = s.entry.size() != null ? s.entry.size() : new float[]{1.0F, 1.0F};

      for (BeamRender.Flash f : FLASHES) {
         if (f.shooter == e) {
            float alpha = Math.max(0.0F, 1.0F - ((float)f.age + pt) / 6.0F);
            if (!(alpha <= 0.0F)) {
               Vector3f end = rel(f.end, camPos);
               drawBeam(vc, s.pos, end, size[0] / 16.0F, size[1] / 16.0F, s.prop.beam, s.prop.color.rgb, alpha, ticks);

               for (Vec3 c : f.chain) {
                  drawBeam(vc, end, rel(c, camPos), size[0] / 16.0F, size[1] / 16.0F, s.prop.beam, s.prop.color.rgb, alpha, ticks);
               }

               drew = true;
            }
         }
      }

      return drew;
   }

   private static Vector3f rel(Vec3 v, Vec3 camPos) {
      return new Vector3f((float)(v.x - camPos.x), (float)(v.y - camPos.y), (float)(v.z - camPos.z));
   }

   private static void onRepulsorShot(Net.RepulsorShot m) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         Entity shooter = mc.level.getEntity(m.shooter());
         Vec3 origin = new Vec3(m.x(), m.y(), m.z());
         Vec3 dir = new Vec3((double)m.dx(), (double)m.dy(), (double)m.dz());
         BeamCast.Hit hit = BeamCast.cast(mc.level, shooter, origin, dir, (double)m.range(), (double)m.radius());
         double dist = hit.distance(origin);
         int color = 16761954;
         BeamRendererDef def = null;
         float w = 0.09375F;
         float h = 0.09375F;
         Vec3 hand = null;
         float[] fp = new float[]{-4.5F, 3.75F, -7.0F};
         if (shooter instanceof LivingEntity le) {
            ActiveHero hero = ActiveHero.of(le);
            HeroRendererScript r = hero != null ? ClientHeroes.renderer(hero.suitId) : null;
            if (r != null) {
               JSEntity js = JSEntity.of(le);

               for (Object o : r.properties()) {
                  if (o instanceof PropertyBinding pb && pb.type.equals("fiskheroes:repulsor_blast") && pb.test(js)) {
                     color = pb.color.rgb;
                     def = pb.beam;
                     if (pb.constellation != null && !pb.constellation.entries.isEmpty()) {
                        BeamConstellation.Entry en = pb.constellation.entries.get(0);
                        if (en.size() != null) {
                           w = en.size()[0] / 16.0F;
                           h = en.size()[1] / 16.0F;
                        }

                        if (en.firstPerson() != null) {
                           fp = en.firstPerson();
                        }
                     }
                     break;
                  }
               }
            }

            if (le == mc.player && mc.options.getCameraType().isFirstPerson()) {
               Camera cam = mc.gameRenderer.getMainCamera();
               Vector3f v = new Vector3f(-fp[0] / 16.0F, -fp[1] / 16.0F, fp[2] / 16.0F);
               cam.rotation().transform(v);
               hand = cam.getPosition().add((double)v.x, (double)v.y, (double)v.z);
            } else {
               hand = REPULSOR_HAND.get(le);
               if (hand == null || hand.distanceTo(origin) > 4.0) {
                  double yaw = Math.toRadians((double)le.getYRot());
                  Vec3 right = new Vec3(-Math.cos(yaw), 0.0, -Math.sin(yaw));
                  hand = origin.add(right.scale(0.35)).add(0.0, -0.3, 0.0).add(dir.scale(0.6));
               }
            }
         }

         if (def == null) {
            def = BeamRendererDef.get("fiskheroes:repulsor_blast");
         }

         SHOTS.add(new BeamRender.Shot(origin, dir, hand != null ? hand : origin, hit.end(), (double)m.speed(), dist, w, h, color, def));
         if (AutoTest.ENABLED) {
            FiskCompat.LOGGER
               .info("[autotest] repulsor shot t={} dist={} hand={} color={}", new Object[]{mc.level.getGameTime(), dist, hand, Integer.toHexString(color)});
         }
      }
   }

   private static boolean drawShots(VertexConsumer vc, Vec3 camPos, float pt, double ticks) {
      boolean drew = false;

      for (BeamRender.Shot s : SHOTS) {
         double t = (double)((float)s.age + pt);
         double head = Math.min(s.dist, t * s.speed);
         double tail = Math.max(0.0, (t - 3.0) * s.speed);
         if (!(tail >= s.dist) && !(s.dist <= 0.0)) {
            Vec3 a = s.hand.lerp(s.end, tail / s.dist);
            Vec3 b = s.hand.lerp(s.end, head / s.dist);
            Vector3f va = new Vector3f((float)(a.x - camPos.x), (float)(a.y - camPos.y), (float)(a.z - camPos.z));
            Vector3f vb = new Vector3f((float)(b.x - camPos.x), (float)(b.y - camPos.y), (float)(b.z - camPos.z));
            drawBeam(vc, va, vb, s.w, s.h, s.def, s.color, 1.0F, ticks);
            drew = true;
         }
      }

      return drew;
   }

   @SubscribeEvent
   public static void clientTick(Post event) {
      Iterator<BeamRender.Shot> it = SHOTS.iterator();

      while (it.hasNext()) {
         BeamRender.Shot s = it.next();
         if (!AutoTest.ENABLED || ++s.slow % 8 == 0) {
            s.age++;
            if ((double)(s.age - 3) * s.speed >= s.dist || s.age > 200) {
               it.remove();
            }
         }
      }

      Iterator<BeamRender.Flash> itf = FLASHES.iterator();

      while (itf.hasNext()) {
         BeamRender.Flash f = itf.next();
         if ((!AutoTest.ENABLED || ++f.slow % 8 == 0) && (++f.age >= 6 || f.shooter.isRemoved())) {
            itf.remove();
         }
      }

      if (Minecraft.getInstance().level == null) {
         SHOTS.clear();
         FLASHES.clear();
      }
   }

   static {
      Net.onRepulsorShot = BeamRender::onRepulsorShot;
      Net.onLightningCast = BeamRender::onLightning;
   }

   private static final class Flash {
      final LivingEntity shooter;
      final Vec3 end;
      final List<Vec3> chain;
      int age;
      int slow;

      Flash(LivingEntity shooter, Vec3 end, List<Vec3> chain) {
         this.shooter = shooter;
         this.end = end;
         this.chain = chain;
      }
   }

   private static final class Shot {
      final Vec3 origin;
      final Vec3 dir;
      final Vec3 hand;
      final Vec3 end;
      final double speed;
      final double dist;
      final float w;
      final float h;
      final int color;
      final BeamRendererDef def;
      int age;
      int slow;

      Shot(Vec3 origin, Vec3 dir, Vec3 hand, Vec3 end, double speed, double dist, float w, float h, int color, BeamRendererDef def) {
         this.origin = origin;
         this.dir = dir;
         this.hand = hand;
         this.end = end;
         this.speed = speed;
         this.dist = dist;
         this.w = w;
         this.h = h;
         this.color = color;
         this.def = def;
      }
   }

   static record Start(PropertyBinding prop, BeamConstellation.Entry entry, Vector3f pos) {
   }

   public static final class Types extends RenderType {
      public static final RenderType BEAM = create(
         "fiskcompat_beam",
         DefaultVertexFormat.POSITION_COLOR,
         Mode.QUADS,
         8192,
         false,
         true,
         CompositeState.builder()
            .setShaderState(RENDERTYPE_LIGHTNING_SHADER)
            .setWriteMaskState(COLOR_WRITE)
            .setTransparencyState(LIGHTNING_TRANSPARENCY)
            .setCullState(NO_CULL)
            .createCompositeState(false)
      );

      private Types() {
         super("fiskcompat_dummy", DefaultVertexFormat.POSITION_COLOR, Mode.QUADS, 256, false, false, () -> {
         }, () -> {
         });
      }
   }
}
