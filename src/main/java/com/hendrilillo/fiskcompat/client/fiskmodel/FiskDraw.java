package com.hendrilillo.fiskcompat.client.fiskmodel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class FiskDraw implements FiskVM.Canvas {
   public static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
   public final PoseStack pose;
   protected final MultiBufferSource buffers;
   private final VertexConsumer fixed;
   public int light;
   public int overlay = OverlayTexture.NO_OVERLAY;
   public int baseColor = -1;
   public float r = 1.0F;
   public float g = 1.0F;
   public float b = 1.0F;
   public float a = 1.0F;
   public ResourceLocation texture;
   public boolean blend;
   public boolean textured = true;
   public boolean lighting = true;
   public boolean glint;
   public boolean additive;
   int depth;
   private float lineWidth = 1.0F;
   private int tessMode = 7;
   private final List<Shape.Vertex> tess = new ArrayList<>();
   private final List<Integer> tessColors = new ArrayList<>();
   private int tessColor = -1;
   private double tessU;
   private double tessV;
   private double tx;
   private double ty;
   private double tz;
   private boolean tessHasColor;

   public FiskDraw(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture, int light) {
      this.pose = pose;
      this.buffers = buffers;
      this.fixed = null;
      this.texture = texture;
      this.light = light;
   }

   public FiskDraw(PoseStack pose, VertexConsumer vc, int light, int color) {
      this.pose = pose;
      this.buffers = null;
      this.fixed = vc;
      this.light = light;
      this.baseColor = color;
   }

   protected RenderType renderType() {
      ResourceLocation tex = this.textured && this.texture != null ? this.texture : WHITE;
      if (this.additive) {
         return RenderType.entityTranslucentEmissive(tex);
      } else {
         return !this.blend && !(this.a < 0.999F) ? RenderType.entityCutoutNoCull(tex) : RenderType.entityTranslucent(tex);
      }
   }

   public MultiBufferSource buffers() {
      return this.buffers;
   }

   public VertexConsumer vc() {
      if (this.buffers == null) {
         return this.fixed;
      } else {
         VertexConsumer base = this.buffers.getBuffer(this.renderType());
         return this.glint && this.textured ? VertexMultiConsumer.create(this.buffers.getBuffer(RenderType.entityGlint()), base) : base;
      }
   }

   public int color() {
      int ba = this.baseColor >>> 24;
      int br = this.baseColor >> 16 & 0xFF;
      int bg = this.baseColor >> 8 & 0xFF;
      int bb = this.baseColor & 0xFF;
      return Math.round((float)ba * clamp(this.a)) << 24
         | Math.round((float)br * clamp(this.r)) << 16
         | Math.round((float)bg * clamp(this.g)) << 8
         | Math.round((float)bb * clamp(this.b));
   }

   private static float clamp(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   protected int lightNow() {
      return this.lighting ? this.light : this.light;
   }

   @Override
   public void push() {
      this.pose.pushPose();
      this.depth++;
   }

   @Override
   public void pop() {
      if (this.depth > 0) {
         this.pose.popPose();
         this.depth--;
      }
   }

   public void popAll(int to) {
      while (this.depth > to) {
         this.pop();
      }
   }

   public int depth() {
      return this.depth;
   }

   @Override
   public void translate(float x, float y, float z) {
      this.pose.translate(x, y, z);
   }

   @Override
   public void rotate(float degrees, float x, float y, float z) {
      if (degrees != 0.0F) {
         Vector3f axis = new Vector3f(x, y, z);
         if (!(axis.lengthSquared() < 1.0E-8F)) {
            axis.normalize();
            this.pose.mulPose(new Quaternionf().rotateAxis((float)Math.toRadians((double)degrees), axis.x, axis.y, axis.z));
         }
      }
   }

   @Override
   public void scale(float x, float y, float z) {
      this.pose.scale(x, y, z);
   }

   @Override
   public void renderPart(Part p, float scale) {
      if (!p.isHidden && p.showModel) {
         this.pose.pushPose();
         this.pose.translate(p.offX, p.offY, p.offZ);
         this.pose.translate(p.rpX * scale, p.rpY * scale, p.rpZ * scale);
         if (p.rotZ != 0.0F) {
            this.pose.mulPose(new Quaternionf().rotationZ(p.rotZ));
         }

         if (p.rotY != 0.0F) {
            this.pose.mulPose(new Quaternionf().rotationY(p.rotY));
         }

         if (p.rotX != 0.0F) {
            this.pose.mulPose(new Quaternionf().rotationX(p.rotX));
         }

         if (scale != 0.0625F) {
            this.pose.scale(scale * 16.0F, scale * 16.0F, scale * 16.0F);
         }

         p.cubes().render(this.pose, this.vc(), this.lightNow(), this.overlay, this.color());
         if (scale != 0.0625F) {
            this.pose.scale(1.0F / (scale * 16.0F), 1.0F / (scale * 16.0F), 1.0F / (scale * 16.0F));
         }

         for (Part c : p.children) {
            this.renderPart(c, scale);
         }

         this.pose.popPose();
      }
   }

   @Override
   public void renderShape(Shape s, float scale) {
      if (!s.isHidden && s.showModel) {
         this.pose.pushPose();
         this.pose.translate(s.offX, s.offY, s.offZ);
         this.pose.translate(s.rpX * scale, s.rpY * scale, s.rpZ * scale);
         if (s.rotZ != 0.0F) {
            this.pose.mulPose(new Quaternionf().rotationZ(s.rotZ));
         }

         if (s.rotY != 0.0F) {
            this.pose.mulPose(new Quaternionf().rotationY(s.rotY));
         }

         if (s.rotX != 0.0F) {
            this.pose.mulPose(new Quaternionf().rotationX(s.rotX));
         }

         VertexConsumer vc = this.vc();

         for (Shape.Poly poly : s.polys) {
            this.drawPoly(vc, poly.mode(), poly.vertices(), scale, null);
         }

         for (Shape c : s.children) {
            this.renderShape(c, scale);
         }

         this.pose.popPose();
      }
   }

   public void drawPoly(VertexConsumer vc, int glMode, List<Shape.Vertex> vs, float scale, int[] colors) {
      Pose last = this.pose.last();
      Matrix4f m = last.pose();
      switch (glMode) {
         case 1:
            for (int i = 0; i + 1 < vs.size(); i += 2) {
               this.line(vc, vs, colors, i, i + 1, m, last, scale);
            }
            break;
         case 2:
         case 3:
            for (int i = 0; i + 1 < vs.size(); i++) {
               this.line(vc, vs, colors, i, i + 1, m, last, scale);
            }

            if (glMode == 2 && vs.size() > 2) {
               this.line(vc, vs, colors, vs.size() - 1, 0, m, last, scale);
            }
            break;
         case 4:
            for (int ix = 0; ix + 2 < vs.size(); ix += 3) {
               this.quad(vc, vs, colors, ix, ix + 1, ix + 2, ix + 2, m, last, scale);
            }
            break;
         case 5:
            for (int i = 0; i + 2 < vs.size(); i++) {
               if (i % 2 == 0) {
                  this.quad(vc, vs, colors, i, i + 1, i + 2, i + 2, m, last, scale);
               } else {
                  this.quad(vc, vs, colors, i + 1, i, i + 2, i + 2, m, last, scale);
               }
            }
            break;
         case 6:
         default:
            for (int i = 1; i + 1 < vs.size(); i++) {
               this.quad(vc, vs, colors, 0, i, i + 1, i + 1, m, last, scale);
            }
            break;
         case 7:
            for (int ix = 0; ix + 3 < vs.size(); ix += 4) {
               this.quad(vc, vs, colors, ix, ix + 1, ix + 2, ix + 3, m, last, scale);
            }
            break;
         case 8:
            for (int i = 0; i + 3 < vs.size(); i += 2) {
               this.quad(vc, vs, colors, i, i + 1, i + 3, i + 2, m, last, scale);
            }
      }
   }

   private void line(VertexConsumer vc, List<Shape.Vertex> vs, int[] colors, int ia, int ib, Matrix4f m, Pose last, float scale) {
      Shape.Vertex a = vs.get(ia);
      Shape.Vertex b = vs.get(ib);
      Vector3f d = new Vector3f(b.x() - a.x(), b.y() - a.y(), b.z() - a.z());
      if (!(d.lengthSquared() < 1.0E-12F)) {
         d.normalize();
         Vector3f sc = m.getScale(new Vector3f());
         float world = Math.max(1.0E-6F, (sc.x + sc.y + sc.z) / 3.0F * scale);
         float h = this.lineWidth * 0.0025F / world;
         Vector3f p1 = d.cross(Math.abs(d.y) < 0.9F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F), new Vector3f()).normalize().mul(h);
         Vector3f p2 = d.cross(p1, new Vector3f()).normalize().mul(h);

         for (Vector3f p : new Vector3f[]{p1, p2}) {
            List<Shape.Vertex> q = List.of(
               new Shape.Vertex(a.x() - p.x, a.y() - p.y, a.z() - p.z, a.u(), a.v()),
               new Shape.Vertex(a.x() + p.x, a.y() + p.y, a.z() + p.z, a.u(), a.v()),
               new Shape.Vertex(b.x() + p.x, b.y() + p.y, b.z() + p.z, b.u(), b.v()),
               new Shape.Vertex(b.x() - p.x, b.y() - p.y, b.z() - p.z, b.u(), b.v())
            );
            int[] c = colors == null ? null : new int[]{colors[ia], colors[ia], colors[ib], colors[ib]};
            this.quad(vc, q, c, 0, 1, 2, 3, m, last, scale);
            this.quad(vc, q, c, 3, 2, 1, 0, m, last, scale);
         }
      }
   }

   private void quad(VertexConsumer vc, List<Shape.Vertex> vs, int[] colors, int ia, int ib, int ic, int id, Matrix4f m, Pose last, float scale) {
      Shape.Vertex a = vs.get(ia);
      Shape.Vertex b = vs.get(ib);
      Shape.Vertex c = vs.get(ic);
      Vector3f ab = new Vector3f(b.x() - a.x(), b.y() - a.y(), b.z() - a.z());
      Vector3f cb = new Vector3f(b.x() - c.x(), b.y() - c.y(), b.z() - c.z());
      Vector3f n = cb.cross(ab);
      if (n.lengthSquared() < 1.0E-12F) {
         n.set(0.0F, 1.0F, 0.0F);
      }

      n.normalize();
      Matrix3f nm = last.normal();
      Vector3f tn = nm.transform(new Vector3f(n));
      int col = this.color();
      int lt = this.lightNow();

      for (int k : new int[]{ia, ib, ic, id}) {
         Shape.Vertex v = vs.get(k);
         vc.addVertex(m, v.x() * scale, v.y() * scale, v.z() * scale)
            .setColor(colors != null ? colors[k] : col)
            .setUv(v.u(), v.v())
            .setOverlay(this.overlay)
            .setLight(lt)
            .setNormal(tn.x, tn.y, tn.z);
      }
   }

   @Override
   public Object gl(String name, Object[] args) {
      switch (name) {
         case "glColor4f":
         case "glColor4d":
            this.r = FiskVM.f(args[0]);
            this.g = FiskVM.f(args[1]);
            this.b = FiskVM.f(args[2]);
            this.a = FiskVM.f(args[3]);
            break;
         case "glColor3f":
         case "glColor3d":
            this.r = FiskVM.f(args[0]);
            this.g = FiskVM.f(args[1]);
            this.b = FiskVM.f(args[2]);
            this.a = 1.0F;
            break;
         case "glEnable":
         case "glDisable":
            boolean on = name.equals("glEnable");
            switch (FiskVM.i(args[0])) {
               case 2896:
                  this.lighting = on;
                  return null;
               case 3042:
                  this.blend = on;
                  return null;
               case 3553:
                  this.textured = on;
                  return null;
               default:
                  return null;
            }
         case "glBlendFunc":
            this.additive = FiskVM.i(args[1]) == 1;
            break;
         case "glLineWidth":
            this.lineWidth = Math.max(0.5F, FiskVM.f(args[0]));
            break;
         case "glGetFloat":
            return FiskVM.i(args[0]) == 2849 ? this.lineWidth : 0.0F;
      }

      return null;
   }

   public Object tessellator(String name, Object[] a) {
      switch (name) {
         case "func_78382_b":
            this.startTess(7);
            break;
         case "func_78371_b":
            this.startTess(FiskVM.i(a[0]));
            break;
         case "func_78369_a":
            this.tessColor = argb(FiskVM.f(a[0]), FiskVM.f(a[1]), FiskVM.f(a[2]), FiskVM.f(a[3]));
            this.tessHasColor = true;
            break;
         case "func_78386_a":
            this.tessColor = argb(FiskVM.f(a[0]), FiskVM.f(a[1]), FiskVM.f(a[2]), 1.0F);
            this.tessHasColor = true;
            break;
         case "func_78378_d":
            this.tessColor = 0xFF000000 | FiskVM.i(a[0]);
            this.tessHasColor = true;
            break;
         case "func_78384_a":
            this.tessColor = FiskVM.i(a[1]) << 24 | FiskVM.i(a[0]) & 16777215;
            this.tessHasColor = true;
            break;
         case "func_78370_a":
            this.tessColor = FiskVM.i(a[3]) << 24 | FiskVM.i(a[0]) << 16 | FiskVM.i(a[1]) << 8 | FiskVM.i(a[2]);
            this.tessHasColor = true;
            break;
         case "func_78385_a":
            this.tessU = FiskVM.d(a[0]);
            this.tessV = FiskVM.d(a[1]);
            break;
         case "func_78373_b":
            this.tx = FiskVM.d(a[0]);
            this.ty = FiskVM.d(a[1]);
            this.tz = FiskVM.d(a[2]);
            break;
         case "func_78377_a":
            this.addTess(FiskVM.d(a[0]), FiskVM.d(a[1]), FiskVM.d(a[2]), this.tessU, this.tessV);
            break;
         case "func_78374_a":
            this.addTess(FiskVM.d(a[0]), FiskVM.d(a[1]), FiskVM.d(a[2]), FiskVM.d(a[3]), FiskVM.d(a[4]));
            break;
         case "func_78381_a":
            int[] cols = null;
            if (this.tessHasColor) {
               cols = new int[this.tessColors.size()];
               int mul = this.color();

               for (int i = 0; i < cols.length; i++) {
                  cols[i] = mulColor(this.tessColors.get(i), mul);
               }
            }

            this.drawPoly(this.vc(), this.tessMode, new ArrayList<>(this.tess), 1.0F, cols);
            this.tess.clear();
            this.tessColors.clear();
            return 0;
         case "func_78375_b":
         case "func_78380_c":
      }

      return null;
   }

   private void startTess(int mode) {
      this.tessMode = mode;
      this.tess.clear();
      this.tessColors.clear();
      this.tessHasColor = false;
      this.tessColor = -1;
   }

   private void addTess(double x, double y, double z, double u, double v) {
      this.tess.add(new Shape.Vertex((float)(x + this.tx), (float)(y + this.ty), (float)(z + this.tz), (float)u, (float)v));
      this.tessColors.add(this.tessColor);
   }

   private static int argb(float r, float g, float b, float a) {
      return Math.round(clamp(a) * 255.0F) << 24 | Math.round(clamp(r) * 255.0F) << 16 | Math.round(clamp(g) * 255.0F) << 8 | Math.round(clamp(b) * 255.0F);
   }

   private static int mulColor(int c1, int c2) {
      int a = (c1 >>> 24) * (c2 >>> 24) / 255;
      int r = (c1 >> 16 & 0xFF) * (c2 >> 16 & 0xFF) / 255;
      int g = (c1 >> 8 & 0xFF) * (c2 >> 8 & 0xFF) / 255;
      int b = (c1 & 0xFF) * (c2 & 0xFF) / 255;
      return a << 24 | r << 16 | g << 8 | b;
   }
}
