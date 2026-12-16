package com.hendrilillo.fiskcompat.client.model;

import com.hendrilillo.fiskcompat.client.anim.BipedAnimation;
import com.hendrilillo.fiskcompat.client.effect.EffectObject;
import com.hendrilillo.fiskcompat.fsk.FskScript;
import com.hendrilillo.fiskcompat.js.Dummy;
import com.hendrilillo.fiskcompat.js.JsFunction;
import com.hendrilillo.fiskcompat.js.Unimplemented;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.openjdk.nashorn.api.scripting.AbstractJSObject;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

public final class ModelResource extends AbstractJSObject {
   private static final Map<String, Optional<FskScript>> ANIMATIONS = new ConcurrentHashMap<>();
   public final String modelId;
   public final EffectObject.TextureRef texture = new EffectObject.TextureRef();
   final List<ModelResource.Binding> bindings = new ArrayList<>();
   private final Map<String, Object> props = new HashMap<>();
   public boolean generateMirror;

   public ModelResource(String modelId) {
      this.modelId = modelId;
   }

   public static void clearCache() {
      ANIMATIONS.clear();
   }

   public TabulaModel model() {
      return TabulaModel.get(this.modelId);
   }

   public TabulaModel mirroredModel() {
      return TabulaModel.getMirrored(this.modelId);
   }

   public Object getMember(String name) {
      switch (name) {
         case "texture":
            return this.texture;
         case "generateMirror":
            return new JsFunction(name, a -> {
               this.generateMirror = true;
               return null;
            });
         case "getCubeOffset":
            return new JsFunction(name, a -> new ModelResource.CubeOffset(String.valueOf(a[0]), a.length > 1 && a[1] != null ? String.valueOf(a[1]) : null));
         case "bindAnimation":
            return new JsFunction("bindAnimation", a -> {
               ModelResource.Binding b = new ModelResource.Binding(String.valueOf(a[0]));
               this.bindings.add(b);
               return b;
            });
         default:
            Object v = this.props.get(name);
            if (v != null) {
               return v;
            } else {
               Unimplemented.report("model." + name);
               return new Dummy("model." + name);
            }
      }
   }

   public void setMember(String name, Object value) {
      this.props.put(name, value);
   }

   static FskScript animation(String id) {
      return ANIMATIONS.computeIfAbsent(id, k -> {
         try {
            return Optional.ofNullable(BipedAnimation.load(k));
         } catch (Exception var2) {
            return Optional.empty();
         }
      }).orElse(null);
   }

   public void animate(TabulaModel model, Object jsEntity, Entity entity, float partialTicks) {
      model.reset();

      for (ModelResource.Binding b : this.bindings) {
         b.apply(model, jsEntity, entity, partialTicks);
      }
   }

   public static final class Binding extends AbstractJSObject {
      final String animId;
      Object dataFunc;
      Object condition;
      double priority;
      private final double[] data = new double[32];
      private FskScript script;
      private TabulaModel mappedFor;
      private int[] kind;
      private int[] index;
      private List<ModelPart>[] targets;
      private static final String[] BUILTINS = new String[]{
         "motX", "motY", "motZ", "lookX", "lookY", "lookZ", "limbSwing", "limbSwingAmount", "ticks", "bodyYaw", "yaw", "pitch"
      };
      private static final String[] CHANNELS = new String[]{"rotX", "rotY", "rotZ", "posX", "posY", "posZ"};

      Binding(String animId) {
         this.animId = animId;
      }

      public Object getMember(String name) {
         return switch (name) {
            case "setData" -> new JsFunction("setData", a -> {
            this.dataFunc = a[0];
            return this;
         });
            case "setCondition" -> new JsFunction("setCondition", a -> {
            this.condition = a[0];
            return this;
         });
            case "priority" -> this.priority;
            default -> new Dummy("animation." + name);
         };
      }

      public void setMember(String name, Object value) {
         if (name.equals("priority") && value instanceof Number n) {
            this.priority = n.doubleValue();
         }
      }

      private void map(TabulaModel model) {
         int n = this.script.size();
         this.kind = new int[n];
         this.index = new int[n];
         this.targets = new List[n];
         List<String> names = this.script.names();

         for (int i = 0; i < n; i++) {
            String name = names.get(i);
            if (name.equals("data")) {
               this.kind[i] = 1;
               this.index[i] = 0;
            } else {
               if (name.startsWith("data_")) {
                  try {
                     this.kind[i] = 1;
                     this.index[i] = Integer.parseInt(name.substring(5));
                     continue;
                  } catch (NumberFormatException var11) {
                     this.kind[i] = 0;
                  }
               }

               boolean done = false;

               for (int k = 0; k < BUILTINS.length; k++) {
                  if (BUILTINS[k].equals(name)) {
                     this.kind[i] = 2;
                     this.index[i] = k;
                     done = true;
                  }
               }

               if (!done) {
                  int u = name.lastIndexOf(95);
                  if (u > 0) {
                     String part = name.substring(0, u);
                     String ch = name.substring(u + 1);

                     for (int kx = 0; kx < CHANNELS.length; kx++) {
                        if (CHANNELS[kx].equals(ch) && model.parts.containsKey(part)) {
                           this.kind[i] = 3;
                           this.index[i] = kx;
                           this.targets[i] = model.parts.get(part);
                        }
                     }
                  }
               }
            }
         }

         this.mappedFor = model;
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

      void apply(TabulaModel model, Object jsEntity, Entity entity, float pt) {
         if (this.script == null) {
            this.script = ModelResource.animation(this.animId);
         }

         if (this.script != null) {
            if (this.condition instanceof ScriptObjectMirror c && c.isFunction() && (!(c.call(null, new Object[]{jsEntity}) instanceof Boolean bo) || !bo)) {
               return;
            }

            if (this.mappedFor != model) {
               this.map(model);
            }

            Arrays.fill(this.data, 0.0);
            if (this.dataFunc instanceof ScriptObjectMirror f && f.isFunction()) {
               f.call(null, new Object[]{jsEntity, new ModelResource.DataLoader(this.data)});
            }

            double[] builtins = builtins(entity, pt);
            double[] vars = new double[this.script.size()];

            for (int i = 0; i < vars.length; i++) {
               switch (this.kind[i]) {
                  case 1:
                     vars[i] = this.index[i] < this.data.length ? this.data[this.index[i]] : 0.0;
                     break;
                  case 2:
                     vars[i] = builtins[this.index[i]];
                     break;
                  case 3:
                     vars[i] = get(this.targets[i].get(0), this.index[i]);
                     break;
                  default:
                     vars[i] = 0.0;
               }
            }

            this.script.run(vars, null);

            for (int i = 0; i < vars.length; i++) {
               if (this.kind[i] == 3) {
                  for (ModelPart p : this.targets[i]) {
                     set(p, this.index[i], (float)vars[i]);
                  }
               }
            }
         }
      }

      private static double[] builtins(Entity e, float pt) {
         double[] b = builtins0(e instanceof LivingEntity l ? l : null, e, pt);
         if (e instanceof LivingEntity lx && lx.isSleeping()) {
            b[10] = b[9];
            b[11] = 0.0;
            return b;
         }

         b[10] = b[9] + Mth.wrapDegrees(b[10] - b[9]);
         return b;
      }

      private static double[] builtins0(LivingEntity unused, Entity e, float pt) {
         Vec3 look = e.getViewVector(pt);
         double limbSwing = 0.0;
         double limbAmount = 0.0;
         double bodyYaw = (double)e.getViewYRot(pt);
         if (e instanceof LivingEntity l) {
            limbSwing = (double)l.walkAnimation.position(pt);
            limbAmount = (double)l.walkAnimation.speed(pt);
            bodyYaw = (double)Mth.rotLerp(pt, l.yBodyRotO, l.yBodyRot);
         }

         return new double[]{
            e.getX() - e.xo,
            e.getY() - e.yo,
            e.getZ() - e.zo,
            look.x,
            look.y,
            look.z,
            limbSwing,
            limbAmount,
            (double)((float)e.tickCount + pt),
            bodyYaw,
            (double)e.getViewYRot(pt),
            (double)e.getViewXRot(pt)
         };
      }
   }

   public final class CubeOffset {
      public final String name;
      public final String mirrorName;

      CubeOffset(String name, String mirrorName) {
         this.name = name;
         this.mirrorName = mirrorName;
      }

      public void apply(PoseStack pose, boolean mirrored) {
         TabulaModel m = ModelResource.this.model();
         if (m != null) {
            String n = mirrored && this.mirrorName != null ? this.mirrorName : this.name;
            List<ModelPart> list = m.parts.get(n);
            if (list != null && !list.isEmpty()) {
               ArrayDeque<ModelPart> chain = new ArrayDeque<>();

               for (ModelPart p = list.get(0); p != null; p = m.parent.get(p)) {
                  chain.push(p);
               }

               boolean flip = mirrored && this.mirrorName == null && ModelResource.this.generateMirror;

               for (ModelPart p : chain) {
                  if (!p.visible) {
                     return;
                  }

                  if (flip) {
                     pose.translate(-p.x / 16.0F, p.y / 16.0F, p.z / 16.0F);
                     if (p.zRot != 0.0F) {
                        pose.mulPose(Axis.ZP.rotation(-p.zRot));
                     }

                     if (p.yRot != 0.0F) {
                        pose.mulPose(Axis.YP.rotation(-p.yRot));
                     }

                     if (p.xRot != 0.0F) {
                        pose.mulPose(Axis.XP.rotation(p.xRot));
                     }
                  } else {
                     pose.translate(p.x / 16.0F, p.y / 16.0F, p.z / 16.0F);
                     if (p.zRot != 0.0F) {
                        pose.mulPose(Axis.ZP.rotation(p.zRot));
                     }

                     if (p.yRot != 0.0F) {
                        pose.mulPose(Axis.YP.rotation(p.yRot));
                     }

                     if (p.xRot != 0.0F) {
                        pose.mulPose(Axis.XP.rotation(p.xRot));
                     }
                  }
               }
            }
         }
      }
   }

   public static final class DataLoader extends AbstractJSObject {
      private final double[] data;

      public DataLoader(double[] data) {
         this.data = data;
      }

      public Object getMember(String name) {
         return !name.equals("load") && !name.equals("set") ? new Dummy("data." + name) : new JsFunction("load", a -> {
            if (a.length >= 2) {
               int i = (int)EffectObject.num(a[0]);
               if (i >= 0 && i < this.data.length) {
                  this.data[i] = EffectObject.num(a[1]);
               }
            } else if (a.length == 1) {
               this.data[0] = a[0] instanceof Boolean bo ? (double)(bo ? 1 : 0) : EffectObject.num(a[0]);
            }

            return null;
         });
      }
   }
}
