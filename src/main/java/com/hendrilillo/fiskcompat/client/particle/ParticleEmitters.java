package com.hendrilillo.fiskcompat.client.particle;

import com.hendrilillo.fiskcompat.FiskCompat;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.ClientHeroes;
import com.hendrilillo.fiskcompat.client.beam.PropertyBinding;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.dev.AutoTest;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.item.ModParticles;
import com.hendrilillo.fiskcompat.js.Unimplemented;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.hendrilillo.fiskcompat.util.EntityMap;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent.Pre;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "fiskcompat",
   value = {Dist.CLIENT}
)
public final class ParticleEmitters {
   private static final String[] PARTS = new String[]{"head", "body", "rightArm", "leftArm", "rightLeg", "leftLeg"};
   private static final EntityMap<Entity, ParticleEmitters.Frames> FRAMES = new EntityMap<>();
   private static final Map<String, ParticleEmitters.Kind> KINDS = new HashMap<>();

   private ParticleEmitters() {
   }

   public static void capture(LivingEntity e, HumanoidModel<?> model, PoseStack pose, float pt) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
         double ex = ParticleEmitters.Mth.lerp(pt, e.xo, e.getX());
         double ey = ParticleEmitters.Mth.lerp(pt, e.yo, e.getY());
         double ez = ParticleEmitters.Mth.lerp(pt, e.zo, e.getZ());
         Matrix4f[] m = new Matrix4f[PARTS.length];
         // Si el dibujo usa otro punto de referencia (Earth Platform, Sable...), se corrige como en los rayos
         org.joml.Vector3f fix = com.hendrilillo.fiskcompat.client.beam.BeamRender.originFix(e, pose, pt);
         ModelPart[] parts = new ModelPart[]{model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};

         for (int i = 0; i < parts.length; i++) {
            pose.pushPose();
            parts[i].translateAndRotate(pose);
            m[i] = new Matrix4f(pose.last().pose()).translateLocal((float)(cam.x - ex) + fix.x, (float)(cam.y - ey) + fix.y, (float)(cam.z - ez) + fix.z);
            pose.popPose();
         }

         FRAMES.put(e, new ParticleEmitters.Frames(m, mc.level.getGameTime()));
      }
   }

   public static Vector3f debugPoint(Entity e, String anchor, float x, float y, float z) {
      ParticleEmitters.Frames f = FRAMES.get(e);
      int i = partIndex(anchor);
      return f != null && i >= 0 ? f.parts()[i].transformPosition(x, y, z, new Vector3f()) : null;
   }

   private static int partIndex(String anchor) {
      if (anchor == null) {
         return -1;
      } else {
         for (int i = 0; i < PARTS.length; i++) {
            if (PARTS[i].equals(anchor)) {
               return i;
            }
         }

         return -1;
      }
   }

   private static String opposite(String anchor) {
      if (anchor == null) {
         return null;
      } else {
         return switch (anchor) {
            case "rightArm" -> "leftArm";
            case "leftArm" -> "rightArm";
            case "rightLeg" -> "leftLeg";
            case "leftLeg" -> "rightLeg";
            default -> anchor;
         };
      }
   }

   @SubscribeEvent
   public static void tick(Pre event) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.player != null && !mc.isPaused()) {
         long now = mc.level.getGameTime();

         for (Entity en : mc.level.entitiesForRendering()) {
            if (en instanceof LivingEntity) {
               LivingEntity e = (LivingEntity)en;
               if (e.isAlive()) {
                  ActiveHero hero = ActiveHero.of(e);
                  if (hero != null) {
                     HeroRendererScript r = ClientHeroes.renderer(hero.suitId);
                     if (r != null) {
                        JSEntity js = null;

                        for (Object o : r.properties()) {
                           if (o instanceof PropertyBinding) {
                              PropertyBinding pb = (PropertyBinding)o;
                              if (pb.type.equals("fiskheroes:particles")) {
                                 if (pb.particles instanceof ParticleEmitterDef.Ref ref) {
                                    ParticleEmitterDef def = ref.get();
                                    if (def != null) {
                                       if (js == null) {
                                          js = JSEntity.of(e);
                                       }

                                       JSEntity.partialTicks = 1.0F;
                                       if (pb.test(js)) {
                                          try {
                                             emit(mc, e, js, def, now);
                                          } catch (Throwable var16) {
                                             if (AutoTest.ENABLED) {
                                                FiskCompat.LOGGER.error("[autotest] partículas", var16);
                                             }
                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void emit(Minecraft mc, LivingEntity e, JSEntity js, ParticleEmitterDef def, long now) {
      boolean fp;
      float var10000;
      label109: {
         boolean self = e == mc.player;
         fp = self && mc.options.getCameraType().isFirstPerson();
         if (DataStore.get(e, "fiskheroes:scale") instanceof Number n && n.floatValue() > 0.0F) {
            var10000 = n.floatValue();
            break label109;
         }

         var10000 = 1.0F;
      }

      float scale = var10000;
      if (!fp || !(scale < 1.0F)) {
         ParticleEmitters.Frames frames = null;
         if (!fp) {
            frames = FRAMES.get(e);
            if (frames == null || now - frames.tick() > 20L) {
               return;
            }
         }

         for (ParticleEmitterDef.Emitter em : def.emitters) {
            if (em.condition.test(js, fp)) {
               int amount = em.amount.get(fp);
               int sides = em.mirror.test(js, fp) ? 2 : 1;
               float[] off = em.offset.get(fp);
               float[] mot = em.motion.get(fp);
               float[] rOff = em.randOffset.get(fp);
               float[] rMot = em.randMotion.get(fp);
               float yaw = e.yBodyRot;
               String anchor = em.anchor;
               ParticleEmitters.Kind kind = kind(em.type);
               if (kind != null) {
                  float unit = anchor != null ? 0.0625F : scale;
                  double ox = (double)(off[0] * unit);
                  double oy = (double)(off[1] * unit);
                  double oz = (double)(off[2] * unit);
                  double mx = (double)mot[0];
                  double my = (double)mot[1];
                  double mz = (double)mot[2];
                  if (fp) {
                     oy = -oy;
                     oz = -oz;
                     if (em.lockFPYaw.test(js, fp)) {
                        yaw = e.getYRot();
                     }
                  }

                  for (int side = 0; side < sides; side++) {
                     float scalem = 1.0F;
                     if (!kind.rgb) {
                        mx = -mx;
                        scalem = scale;
                     }

                     ox = -ox;
                     Vec3 p;
                     if (fp) {
                        double k = anchor != null ? (double)scale : 1.0;
                        p = new Vec3(e.getX(), e.getEyeY(), e.getZ()).add(new Vec3(ox * k, oy * k, oz * k).yRot((float)Math.toRadians((double)(-yaw))));
                     } else {
                        p = thirdPerson(e, frames, anchor, ox, oy, oz, yaw, scale);
                     }

                     Vec3 m1 = kind.rgb ? new Vec3(mx, my, mz) : new Vec3(mx, my, mz).yRot((float)Math.toRadians((double)(-yaw)));

                     for (int i = 0; i < amount; i++) {
                        spawn(
                           mc,
                           kind,
                           em,
                           p.x + rnd() * (double)rOff[0] * (double)scale,
                           p.y + rnd() * (double)rOff[1] * (double)scale,
                           p.z + rnd() * (double)rOff[2] * (double)scale,
                           (m1.x + rnd() * (double)rMot[0]) * (double)scalem,
                           (m1.y + rnd() * (double)rMot[1]) * (double)scalem,
                           (m1.z + rnd() * (double)rMot[2]) * (double)scalem,
                           scale
                        );
                     }

                     anchor = opposite(anchor);
                  }
               }
            }
         }
      }
   }

   private static double rnd() {
      return Math.random() * 2.0 - 1.0;
   }

   private static Vec3 thirdPerson(LivingEntity e, ParticleEmitters.Frames frames, String anchor, double ox, double oy, double oz, float yaw, float scale) {
      int i = partIndex(anchor);
      if (i >= 0) {
         Vector3f v = frames.parts()[i].transformPosition((float)ox, (float)oy, (float)oz, new Vector3f());
         return e.position().add((double)v.x, (double)v.y, (double)v.z);
      } else {
         Vec3 v = new Vec3(ox, -oy, -oz).yRot((float)Math.toRadians((double)(-yaw)));
         return e.position().add(0.0, 1.41 * (double)e.getBbHeight() / 1.8, 0.0).add(v);
      }
   }

   private static ParticleEmitters.Kind kind(String type) {
      return KINDS.computeIfAbsent(type, ParticleEmitters::resolve);
   }

   private static ParticleEmitters.Kind resolve(String type) {
      if (type.startsWith("minecraft:")) {
         String n = type.substring(10);
         if (n.equals("reddust")) {
            return new ParticleEmitters.Kind(null, true, n);
         } else if (n.matches("^mobSpell(?:|Ambient)(_(\\d*\\.\\d+|\\d+))?$")) {
            return new ParticleEmitters.Kind(null, true, n);
         } else {
            ParticleOptions o = switch (n) {
               case "largesmoke" -> ParticleTypes.LARGE_SMOKE;
               case "smoke" -> ParticleTypes.SMOKE;
               case "bubble" -> ParticleTypes.BUBBLE;
               case "largeexplode" -> ParticleTypes.EXPLOSION;
               case "hugeexplosion" -> ParticleTypes.EXPLOSION_EMITTER;
               case "explode" -> ParticleTypes.POOF;
               case "crit" -> ParticleTypes.CRIT;
               case "magicCrit" -> ParticleTypes.ENCHANTED_HIT;
               case "flame" -> ParticleTypes.FLAME;
               case "lava" -> ParticleTypes.LAVA;
               case "cloud" -> ParticleTypes.CLOUD;
               case "fireworksSpark" -> ParticleTypes.FIREWORK;
               case "spell" -> ParticleTypes.EFFECT;
               case "instantSpell" -> ParticleTypes.INSTANT_EFFECT;
               case "witchMagic" -> ParticleTypes.WITCH;
               case "note" -> ParticleTypes.NOTE;
               case "portal" -> ParticleTypes.PORTAL;
               case "enchantmenttable" -> ParticleTypes.ENCHANT;
               case "splash" -> ParticleTypes.SPLASH;
               case "dripWater" -> ParticleTypes.DRIPPING_WATER;
               case "dripLava" -> ParticleTypes.DRIPPING_LAVA;
               case "snowballpoof" -> ParticleTypes.ITEM_SNOWBALL;
               case "slime" -> ParticleTypes.ITEM_SLIME;
               case "heart" -> ParticleTypes.HEART;
               case "happyVillager" -> ParticleTypes.HAPPY_VILLAGER;
               case "angryVillager" -> ParticleTypes.ANGRY_VILLAGER;
               case "suspended", "depthsuspend" -> ParticleTypes.UNDERWATER;
               case "townaura" -> ParticleTypes.MYCELIUM;
               case "snowshovel" -> ParticleTypes.SNOWFLAKE;
               case "wake" -> ParticleTypes.FISHING;
               default -> null;
            };
            if (o == null) {
               Unimplemented.report("partícula " + type);
               return null;
            } else {
               return new ParticleEmitters.Kind(o, false, null);
            }
         }
      } else {
         ParticleOptions o = switch (type) {
            case "SMOKE" -> (SimpleParticleType)ModParticles.FLIGHT_SMOKE.get();
            case "SMOKE_SMALL" -> (SimpleParticleType)ModParticles.FLIGHT_SMOKE_SMALL.get();
            case "BIG_SMOKE" -> (SimpleParticleType)ModParticles.BIG_SMOKE.get();
            case "FLAME_BALL" -> (SimpleParticleType)ModParticles.FLAME_BALL.get();
            case "FLAME" -> (SimpleParticleType)ModParticles.FLAME.get();
            case "SHORT_FLAME" -> (SimpleParticleType)ModParticles.SHORT_FLAME.get();
            case "BLUE_FLAME" -> (SimpleParticleType)ModParticles.BLUE_FLAME.get();
            default -> null;
         };
         if (o == null) {
            Unimplemented.report("partícula " + type);
            return null;
         } else {
            return new ParticleEmitters.Kind(o, false, null);
         }
      }
   }

   private static void spawn(
      Minecraft mc, ParticleEmitters.Kind kind, ParticleEmitterDef.Emitter em, double x, double y, double z, double mx, double my, double mz, float scale
   ) {
      ParticleStatus status = (ParticleStatus)mc.options.particles().get();
      if (status != ParticleStatus.MINIMAL) {
         if (status != ParticleStatus.DECREASED || mc.level.random.nextInt(3) != 0) {
            Entity cam = mc.getCameraEntity();
            if (cam != null) {
               double max = Math.min((double)(mc.options.getEffectiveRenderDistance() * 16), em.maxDistance);
               if (cam.distanceToSqr(x, y, z) > max * max) {
                  return;
               }
            }

            ParticleOptions o = kind.options;
            if (kind.legacy != null) {
               float r = (float)mx;
               float g = (float)my;
               float b = (float)mz;
               if (kind.legacy.equals("reddust")) {
                  if (r == 0.0F) {
                     r = 1.0F;
                  }

                  o = new DustParticleOptions(new Vector3f(r, g, b), 1.0F);
               } else {
                  o = ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, r, g, b);
               }

               mz = 0.0;
               my = 0.0;
               mx = 0.0;
            }

            Particle p = mc.particleEngine.createParticle(o, x, y, z, mx, my, mz);
            if (p != null && scale != 1.0F) {
               p.scale(scale);
            }
         }
      }
   }

   private static record Frames(Matrix4f[] parts, long tick) {
   }

   private static record Kind(ParticleOptions options, boolean rgb, String legacy) {
   }

   private static final class Mth {
      private Mth() {
      }

      static double lerp(float t, double a, double b) {
         return a + (b - a) * (double)t;
      }
   }
}
