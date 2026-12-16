package com.hendrilillo.fiskcompat.client.anim;

import com.hendrilillo.fiskcompat.anim.AnimState;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.ClientHeroes;
import com.hendrilillo.fiskcompat.client.model.ModelResource;
import com.hendrilillo.fiskcompat.fsk.FskScript;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

public final class BodyAnimator {
   private static final String[] PARTS = new String[]{"head", "body", "rightArm", "leftArm", "rightLeg", "leftLeg"};
   private static final String[] CHANNELS = new String[]{"rotX", "rotY", "rotZ", "posX", "posY", "posZ"};
   private static final String[] BUILTINS = new String[]{
      "motX", "motY", "motZ", "lookX", "lookY", "lookZ", "limbSwing", "limbSwingAmount", "ticks", "bodyYaw", "yaw", "pitch"
   };

   private BodyAnimator() {
   }

   private static ModelPart part(HumanoidModel<?> m, int i) {
      return switch (i) {
         case 0 -> m.head;
         case 1 -> m.body;
         case 2 -> m.rightArm;
         case 3 -> m.leftArm;
         case 4 -> m.rightLeg;
         default -> m.leftLeg;
      };
   }

   private static double get(ModelPart p, int ch) {
      return switch (ch) {
         case 0 -> (double)p.xRot;
         case 1 -> (double)p.yRot;
         case 2 -> (double)p.zRot;
         case 3 -> (double)p.x;
         case 4 -> (double)p.y;
         default -> (double)p.z;
      };
   }

   private static void set(ModelPart p, int ch, float v) {
      switch (ch) {
         case 0:
            p.xRot = v;
            break;
         case 1:
            p.yRot = v;
            break;
         case 2:
            p.zRot = v;
            break;
         case 3:
            p.x = v;
            break;
         case 4:
            p.y = v;
            break;
         default:
            p.z = v;
      }
   }

   public static void apply(LivingEntity entity, HumanoidModel<?> model, PoseStack pose, float pt) {
      List<FskScript.Output> outputs = run(entity, model, pt, builtins(entity, pt));
      if (outputs != null) {
         model.hat.copyFrom(model.head);
         if (model instanceof PlayerModel<?> pm) {
            pm.jacket.copyFrom(pm.body);
            pm.leftSleeve.copyFrom(pm.leftArm);
            pm.rightSleeve.copyFrom(pm.rightArm);
            pm.leftPants.copyFrom(pm.leftLeg);
            pm.rightPants.copyFrom(pm.rightLeg);
         }

         if (!outputs.stream().allMatch(o -> o.channel().equals("firstPerson"))) {
            float scale = 0.9375F;
            pose.translate(0.0F, 1.501F, 0.0F);
            pose.scale(1.0F / scale, 1.0F / scale, 1.0F / scale);
            pose.scale(-1.0F, -1.0F, 1.0F);
            applyOutputs(outputs, pose, false, false);
            pose.scale(-1.0F, -1.0F, 1.0F);
            pose.scale(scale, scale, scale);
            pose.translate(0.0F, -1.501F, 0.0F);
         }
      }
   }

   public static void applyFirstPerson(LivingEntity entity, PoseStack pose, float pt) {
      BodyAnimator.FirstPerson fp = firstPerson(entity, null, pt);
      if (fp != null) {
         applyOutputs(fp.outputs, pose, true, false);
      }
   }

   public static BodyAnimator.FirstPerson firstPerson(LivingEntity entity, HumanoidModel<?> probe, float pt) {
      Vec3 look = entity.getViewVector(pt);
      double[] b = new double[]{
         entity.getX() - entity.xo,
         entity.getY() - entity.yo,
         entity.getZ() - entity.zo,
         look.x,
         look.y,
         look.z,
         0.0,
         0.0,
         (double)((float)entity.tickCount + pt),
         0.0,
         0.0,
         0.0
      };
      if (probe != null) {
         for (int i = 0; i < PARTS.length; i++) {
            ModelPart p = part(probe, i);
            p.xRot = p.yRot = p.zRot = 0.0F;
         }
      }

      List<FskScript.Output> outputs = run(entity, probe, pt, b);
      if (outputs == null) {
         return null;
      } else {
         boolean fpOutputs = false;
         boolean fp = false;

         for (FskScript.Output o : outputs) {
            if (o.channel().equals("firstPerson")) {
               fp = o.args().length > 0 && o.args()[0] == 1.0;
            } else if (fp) {
               fpOutputs = true;
            }
         }

         boolean both = probe != null && fpOutputs && probe.leftArm.xRot < -0.6F;
         return new BodyAnimator.FirstPerson(outputs, both);
      }
   }

   private static List<FskScript.Output> run(LivingEntity entity, HumanoidModel<?> model, float pt, double[] builtins) {
      if (!(entity instanceof net.minecraft.world.entity.decoration.ArmorStand) && ActiveHero.of(entity) != null) {
         ActiveHero hero = ActiveHero.of(entity);
         HeroRendererScript r = ClientHeroes.renderer(hero.suitId);
         if (r == null) {
            return null;
         } else {
            AnimState state = AnimState.peek(entity);
            boolean events = state != null && !r.animationEvents().isEmpty() && state.iterator().hasNext();
            if (r.customAnimations().isEmpty() && !events) {
               return null;
            } else {
               JSEntity.partialTicks = pt;
               JSEntity js = JSEntity.of(entity);

               record Run(double priority, BipedAnimation anim, double[] data) {
               }

               List<Run> runs = new ArrayList<>();

               for (Object o : r.customAnimations().values()) {
                  if (o instanceof BipedAnimation) {
                     BipedAnimation a = (BipedAnimation)o;

                     try {
                        if ((!(a.condition instanceof ScriptObjectMirror c) || !c.isFunction() || c.call(null, new Object[]{js}) instanceof Boolean b && b)
                           && a.dataFunc instanceof ScriptObjectMirror f
                           && f.isFunction()) {
                           double[] data = new double[32];
                           f.call(null, new Object[]{js, new ModelResource.DataLoader(data)});
                           boolean any = false;
                           double[] names = data;
                           int map = data.length;
                           int i = 0;

                           while (true) {
                              if (i < map) {
                                 double d = names[i];
                                 if (d == 0.0) {
                                    i++;
                                    continue;
                                 }

                                 any = true;
                              }

                              if (any) {
                                 runs.add(new Run(a.priority, a, data));
                              }
                              break;
                           }
                        }
                     } catch (Throwable var28) {
                     }
                  }
               }

               if (events) {
                  for (AnimState.Entry e : state.entries()) {
                     float t = e.timer(entity, pt);
                     if (t != 0.0F) {
                        Object var41 = r.animationEvents().get(e.anim.key);
                        if (var41 instanceof AnimationEvent) {
                           AnimationEvent ev = (AnimationEvent)var41;
                           if (e.chosenFor != r) {
                              e.chosenFor = r;
                              e.chosen = ev.random(js, entity.getRandom());
                           }

                           if (e.chosen instanceof BipedAnimation a) {
                              double[] data = new double[32];
                              data[0] = (double)t;
                              runs.add(new Run(ev.priority, a, data));
                           }
                        }
                     }
                  }
               }

               runs.sort((a, b) -> Double.compare(a.priority(), b.priority()));
               List<FskScript.Output> outputs = new ArrayList<>();

               for (Run run : runs) {
                  FskScript s = run.anim().script();
                  if (s != null) {
                     double[] data = run.data();

                     try {
                        double[] vars = new double[s.size()];
                        List<String> names = s.names();
                        int[] map = new int[vars.length];

                        for (int i = 0; i < vars.length; i++) {
                           String n = names.get(i);
                           map[i] = -1;
                           if (n.equals("data")) {
                              vars[i] = data[0];
                           } else if (n.startsWith("data_")) {
                              try {
                                 vars[i] = data[Integer.parseInt(n.substring(5))];
                              } catch (Exception var26) {
                              }
                           } else {
                              boolean done = false;

                              for (int k = 0; k < BUILTINS.length && !done; k++) {
                                 if (BUILTINS[k].equals(n)) {
                                    vars[i] = builtins[k];
                                    done = true;
                                 }
                              }

                              if (!done) {
                                 int u = n.lastIndexOf(95);
                                 if (u > 0) {
                                    String pn = n.substring(0, u);
                                    String ch = n.substring(u + 1);

                                    for (int p = 0; p < PARTS.length; p++) {
                                       if (PARTS[p].equals(pn)) {
                                          for (int c = 0; c < CHANNELS.length; c++) {
                                             if (CHANNELS[c].equals(ch)) {
                                                map[i] = p * 6 + c;
                                                vars[i] = model != null ? get(part(model, p), c) : 0.0;
                                             }
                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        }

                        outputs.add(new FskScript.Output("firstPerson", new double[]{0.0}));
                        s.run(vars, outputs);
                        if (model != null) {
                           for (int ix = 0; ix < vars.length; ix++) {
                              if (map[ix] >= 0) {
                                 set(part(model, map[ix] / 6), map[ix] % 6, (float)vars[ix]);
                              }
                           }
                        }
                     } catch (Throwable var27) {
                     }
                  }
               }

               return outputs;
            }
         }
      } else {
         return null;
      }
   }

   private static void applyOutputs(List<FskScript.Output> outputs, PoseStack pose, boolean firstPersonView, boolean mirror) {
      double m = mirror ? -1.0 : 1.0;
      double[] pivot = null;
      boolean firstPerson = false;

      for (FskScript.Output o : outputs) {
         double[] a = o.args();
         if (o.channel().equals("firstPerson")) {
            firstPerson = a.length > 0 && a[0] == 1.0;
         } else if (firstPerson == firstPersonView) {
            String var11 = o.channel();
            switch (var11) {
               case "pivot":
                  pivot = new double[]{a.length > 0 ? m * a[0] : 0.0, a.length > 1 ? a[1] : 0.0, a.length > 2 ? a[2] : 0.0};
                  break;
               case "translate":
                  if (a.length >= 3) {
                     pose.translate(m * a[0], a[1], a[2]);
                  }
                  break;
               case "rotate":
                  if (a.length >= 4 && a[0] != 0.0 && (a[1] != 0.0 || a[2] != 0.0 || a[3] != 0.0)) {
                     if (pivot != null) {
                        pose.translate(pivot[0] * 0.6, pivot[1] * 1.8, pivot[2] * 0.6);
                     }

                     pose.mulPose(new Quaternionf().rotationAxis((float)Math.toRadians(a[0]), (float)a[1], (float)(m * a[2]), (float)(m * a[3])));
                     if (pivot != null) {
                        pose.translate(-pivot[0] * 0.6, -pivot[1] * 1.8, -pivot[2] * 0.6);
                     }
                  }
            }
         }
      }
   }

   public static double[] evaluate(FskScript s, LivingEntity e, float pt, double[] data) {
      double[] b = builtins(e, pt);
      double[] vars = new double[s.size()];
      List<String> names = s.names();

      for (int i = 0; i < vars.length; i++) {
         String n = names.get(i);
         if (n.equals("data")) {
            vars[i] = data[0];
         } else if (n.startsWith("data_")) {
            try {
               vars[i] = data[Integer.parseInt(n.substring(5))];
            } catch (Exception var10) {
            }
         } else {
            for (int k = 0; k < BUILTINS.length; k++) {
               if (BUILTINS[k].equals(n)) {
                  vars[i] = b[k];
                  break;
               }
            }
         }
      }

      s.run(vars, new ArrayList<>());
      return vars;
   }

   private static double[] builtins(Entity e, float pt) {
      double[] b = builtins0(null, (LivingEntity)e, pt);
      if (e instanceof LivingEntity l && l.isSleeping()) {
         b[10] = b[9];
         b[11] = 0.0;
         return b;
      }

      b[10] = b[9] + Mth.wrapDegrees(b[10] - b[9]);
      return b;
   }

   private static double[] builtins0(LivingEntity unused, LivingEntity e, float pt) {
      Vec3 look = e.getViewVector(pt);
      return new double[]{
         e.getX() - e.xo,
         e.getY() - e.yo,
         e.getZ() - e.zo,
         look.x,
         look.y,
         look.z,
         (double)e.walkAnimation.position(pt),
         (double)e.walkAnimation.speed(pt),
         (double)((float)e.tickCount + pt),
         (double)Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot),
         (double)e.getViewYRot(pt),
         (double)e.getViewXRot(pt)
      };
   }

   public static record FirstPerson(List<FskScript.Output> outputs, boolean bothArms) {
      public void applyRight(PoseStack pose) {
         BodyAnimator.applyOutputs(this.outputs, pose, true, false);
      }

      public void applyLeft(PoseStack pose) {
         BodyAnimator.applyOutputs(this.outputs, pose, true, true);
      }
   }
}
