package com.hendrilillo.fiskcompat.client.effect;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.beam.BeamRender;
import com.hendrilillo.fiskcompat.client.beam.BeamRendererDef;
import com.hendrilillo.fiskcompat.client.beam.PropertyBinding;
import com.hendrilillo.fiskcompat.js.JsFunction;
import com.hendrilillo.fiskcompat.render.HeroRendererScript;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class LinesEffect extends EffectObject {
   private ShapeRef shape;
   private BeamRendererDef beam;
   final PropertyBinding.ColorRef color = new PropertyBinding.ColorRef();

   public LinesEffect(String type, HeroRendererScript renderer) {
      super(type, renderer);
      this.anchor.part = "rightArm";
      this.progress = 1.0;
   }

   @Override
   public Object getMember(String name) {
      return switch (name) {
         case "setShape" -> new JsFunction(name, a -> {
         this.shape = a.length > 0 && a[0] instanceof ShapeRef s ? s : null;
         return this;
      });
         case "setRenderer" -> new JsFunction(name, a -> {
         this.beam = a.length > 0 && a[0] instanceof BeamRendererDef b ? b : null;
         return this;
      });
         case "color" -> this.color;
         default -> super.getMember(name);
      };
   }

   @Override
   protected EffectObject.MirrorMode mirrorMode() {
      return EffectObject.MirrorMode.SCALED;
   }

   @Override
   protected void render(RenderContext ctx) {
      if (!(this.opacity <= 0.0) && !(this.progress <= 0.0) && this.shape != null && (!this.shape.entries.isEmpty() || !this.shape.lines.isEmpty())) {
         float ticks = (float)ctx.entity.tickCount + JSEntity.partialTicks;
         float mult = (float)Math.min(this.progress, 1.0);
         float k = this.props.get("legacySpell") != null ? 0.020833334F : Math.abs(this.scale[0] + this.scale[1] + this.scale[2]) / 3.0F / 256.0F;
         BeamRendererDef def = this.beam != null ? this.beam : BeamRendererDef.get("fiskheroes:heat_vision");
         List<LinesEffect.Seg> segs = new ArrayList<>();
         this.renderAll(ctx, mirrored -> this.collect(ctx.poseStack.last().pose(), mult, ticks, k, segs));
         if (!segs.isEmpty()) {
            VertexConsumer vc = ctx.buffers.getBuffer(BeamRender.Types.BEAM);
            float alpha = (float)Math.min(this.opacity, 1.0);
            int c = this.color.rgb == -1 ? 16777215 : this.color.rgb;

            for (LinesEffect.Seg s : segs) {
               BeamRender.drawBeam(vc, s.a, s.b, s.w, s.h, def, c, alpha, (double)ticks);
            }
         }
      }
   }

   private void collect(Matrix4f m, float mult, float ticks, float k, List<LinesEffect.Seg> out) {
      LinesEffect.Adder add = (x0, y0, z0, x1, y1, z1, size) -> {
         Vector3f a = m.transformPosition(x0 / 16.0F, y0 / 16.0F, z0 / 16.0F, new Vector3f());
         Vector3f b = m.transformPosition(x1 / 16.0F, y1 / 16.0F, z1 / 16.0F, new Vector3f());
         out.add(new LinesEffect.Seg(a, b, size[0] * k, size[1] * k));
      };
      int i = 0;
      switch (this.shape.format) {
         case CIRCLES:
            for (ShapeRef.Entry ex : this.shape.entries) {
               float sides = ex.data()[0];
               float radius = ex.data()[1];
               float spin = ex.spin() == null ? Mth.sin((float)(1 + i)) : ex.spin();
               float a = (float)Math.toRadians((double)(this.shape.maxAngle / sides)) * mult;
               double[] v = new double[]{0.0, (double)(Mth.sin((ticks + (float)i) / 5.0F) / 30.0F), (double)radius};
               rotX(v, ex.rotation()[0]);
               rotY(v, ex.rotation()[1] * mult + Mth.sin((float)(1 + i)) * 3.14F * (1.0F - mult) - spin * ticks / 20.0F);
               rotX(v, ex.rotation()[2]);
               double[] prev = null;

               for (int j = 0; (float)j <= sides; j++) {
                  double[] cur = (double[])v.clone();
                  if (prev != null) {
                     add.line((float)prev[0], (float)prev[1], (float)prev[2], (float)cur[0], (float)cur[1], (float)cur[2], ex.size());
                  }

                  prev = cur;
                  rotY(v, a);
               }

               i++;
            }
            break;
         case LINES:
            float f1 = mult / 2.0F;

            for (ShapeRef.Entry ex : this.shape.entries) {
               float f = (float)((double)(ex.data().length * 360) / Math.PI);
               float[] prev = null;

               for (int j = 0; j < ex.data().length - 2; j += 3) {
                  float[] cur = new float[]{
                     Mth.lerp(mult, Mth.sin((float)i * f) * f1, ex.data()[j]),
                     Mth.lerp(mult, Mth.cos((float)i * f) * f1, ex.data()[j + 1]),
                     ex.data()[j + 2] * mult
                  };
                  if (prev != null) {
                     add.line(prev[0], prev[1], prev[2], cur[0], cur[1], cur[2], ex.size());
                  }

                  prev = cur;
                  i++;
               }
            }
            break;
         case WIREFRAME:
            int[][] edges = new int[][]{{0, 1, 3, 2, 0, 4, 6, 2}, {6, 7, 5, 4}, {3, 7}, {1, 5, 0}, {3, 6, 0, 3, 5, 6}};
            float f1_126 = mult / 2.0F;

            for (ShapeRef.Entry e : this.shape.entries) {
               if (e.data().length >= 24) {
                  float f = (float)((double)(e.data().length * 360) / Math.PI);

                  for (int[] path : edges) {
                     float[] prev = null;

                     for (int idx : path) {
                        int q = idx * 3;
                        float[] cur = new float[]{
                           Mth.lerp(mult, Mth.sin((float)i * f) * f1_126, e.data()[q]),
                           Mth.lerp(mult, Mth.cos((float)i * f) * f1_126, e.data()[q + 1]),
                           e.data()[q + 2] * mult
                        };
                        if (prev != null) {
                           add.line(prev[0], prev[1], prev[2], cur[0], cur[1], cur[2], e.size());
                        }

                        prev = cur;
                        i++;
                     }
                  }
               }
            }
      }

      for (ShapeRef.Line l : this.shape.lines) {
         float[] s = l.start();
         float[] ex = l.end();
         float[] d = new float[]{s[0] + (ex[0] - s[0]) * mult, s[1] + (ex[1] - s[1]) * mult, s[2] + (ex[2] - s[2]) * mult};
         add.line(s[0], s[1], s[2], d[0], d[1], d[2], l.size());
      }
   }

   private static void rotX(double[] v, float a) {
      double c = Math.cos((double)a);
      double s = Math.sin((double)a);
      double y = v[1] * c + v[2] * s;
      double z = v[2] * c - v[1] * s;
      v[1] = y;
      v[2] = z;
   }

   private static void rotY(double[] v, float a) {
      double c = Math.cos((double)a);
      double s = Math.sin((double)a);
      double x = v[0] * c + v[2] * s;
      double z = v[2] * c - v[0] * s;
      v[0] = x;
      v[2] = z;
   }

   private interface Adder {
      void line(float var1, float var2, float var3, float var4, float var5, float var6, float[] var7);
   }

   private static record Seg(Vector3f a, Vector3f b, float w, float h) {
   }
}
