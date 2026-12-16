package com.hendrilillo.fiskcompat.client.fiskmodel;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelPart.Cube;
import net.minecraft.core.Direction;
import org.objectweb.asm.Type;

public final class Part {
   public float texW;
   public float texH;
   public int texU;
   public int texV;
   public float rpX;
   public float rpY;
   public float rpZ;
   public float rotX;
   public float rotY;
   public float rotZ;
   public float offX;
   public float offY;
   public float offZ;
   public boolean mirror;
   public boolean showModel = true;
   public boolean isHidden;
   public final List<Part.Box> boxes = new ArrayList<>();
   public final List<Part> children = new ArrayList<>();
   private final FiskVM.JList cubeList = new FiskVM.JList();
   private ModelPart compiled;
   private int compiledSize = -1;

   public static Part of(ModelPart m) {
      Part p = new Part(64.0F, 32.0F);
      p.rpX = m.x;
      p.rpY = m.y;
      p.rpZ = m.z;
      p.rotX = m.xRot;
      p.rotY = m.yRot;
      p.rotZ = m.zRot;
      p.showModel = m.visible;
      return p;
   }

   Part(float texW, float texH) {
      this.texW = texW;
      this.texH = texH;
   }

   Object get(String name, String desc) {
      return switch (name) {
         case "field_78795_f" -> this.rotX;
         case "field_78796_g" -> this.rotY;
         case "field_78808_h" -> this.rotZ;
         case "field_78800_c" -> this.rpX;
         case "field_78797_d" -> this.rpY;
         case "field_78798_e" -> this.rpZ;
         case "field_82906_o" -> this.offX;
         case "field_82908_p" -> this.offY;
         case "field_82907_q" -> this.offZ;
         case "field_78809_i" -> this.mirror ? 1 : 0;
         case "field_78806_j" -> this.showModel ? 1 : 0;
         case "field_78807_k" -> this.isHidden ? 1 : 0;
         case "field_78801_a" -> this.texW;
         case "field_78799_b" -> this.texH;
         case "field_78804_l" -> this.cubeList;
         default -> FiskVM.defaultFor(Type.getType(desc));
      };
   }

   void set(String name, Object v) {
      switch (name) {
         case "field_78795_f":
            this.rotX = FiskVM.f(v);
            break;
         case "field_78796_g":
            this.rotY = FiskVM.f(v);
            break;
         case "field_78808_h":
            this.rotZ = FiskVM.f(v);
            break;
         case "field_78800_c":
            this.rpX = FiskVM.f(v);
            break;
         case "field_78797_d":
            this.rpY = FiskVM.f(v);
            break;
         case "field_78798_e":
            this.rpZ = FiskVM.f(v);
            break;
         case "field_82906_o":
            this.offX = FiskVM.f(v);
            break;
         case "field_82908_p":
            this.offY = FiskVM.f(v);
            break;
         case "field_82907_q":
            this.offZ = FiskVM.f(v);
            break;
         case "field_78809_i":
            this.mirror = FiskVM.i(v) != 0;
            break;
         case "field_78806_j":
            this.showModel = FiskVM.i(v) != 0;
            break;
         case "field_78807_k":
            this.isHidden = FiskVM.i(v) != 0;
            break;
         case "field_78801_a":
            this.texW = FiskVM.f(v);
            break;
         case "field_78799_b":
            this.texH = FiskVM.f(v);
      }
   }

   Object call(String name, String desc, Object[] a, FiskVM.Canvas canvas) {
      switch (name) {
         case "func_78793_a":
            this.rpX = FiskVM.f(a[0]);
            this.rpY = FiskVM.f(a[1]);
            this.rpZ = FiskVM.f(a[2]);
            break;
         case "func_78790_a":
            this.boxes
               .add(
                  new Part.Box(
                     this.texU,
                     this.texV,
                     FiskVM.f(a[0]),
                     FiskVM.f(a[1]),
                     FiskVM.f(a[2]),
                     FiskVM.i(a[3]),
                     FiskVM.i(a[4]),
                     FiskVM.i(a[5]),
                     FiskVM.f(a[6]),
                     this.mirror
                  )
               );
            break;
         case "func_78789_a":
            this.boxes
               .add(
                  new Part.Box(
                     this.texU, this.texV, FiskVM.f(a[0]), FiskVM.f(a[1]), FiskVM.f(a[2]), FiskVM.i(a[3]), FiskVM.i(a[4]), FiskVM.i(a[5]), 0.0F, this.mirror
                  )
               );
            return this;
         case "func_78786_a":
            this.boxes
               .add(
                  new Part.Box(
                     this.texU, this.texV, FiskVM.f(a[1]), FiskVM.f(a[2]), FiskVM.f(a[3]), FiskVM.i(a[4]), FiskVM.i(a[5]), FiskVM.i(a[6]), 0.0F, this.mirror
                  )
               );
            return this;
         case "func_78784_a":
            this.texU = FiskVM.i(a[0]);
            this.texV = FiskVM.i(a[1]);
            return this;
         case "func_78787_b":
            this.texW = (float)FiskVM.i(a[0]);
            this.texH = (float)FiskVM.i(a[1]);
            return this;
         case "func_78792_a":
            if (a[0] instanceof Part p) {
               this.children.add(p);
            }
            break;
         case "func_78785_a":
         case "func_78791_b":
            if (canvas != null) {
               canvas.renderPart(this, FiskVM.f(a[0]));
            }
            break;
         case "func_78794_c":
            if (canvas != null) {
               this.applyTransform(canvas, FiskVM.f(a[0]));
            }
      }

      return null;
   }

   public void applyTransform(FiskVM.Canvas c, float scale) {
      if (!this.isHidden && this.showModel) {
         c.translate(this.rpX * scale, this.rpY * scale, this.rpZ * scale);
         if (this.rotZ != 0.0F) {
            c.rotate((float)Math.toDegrees((double)this.rotZ), 0.0F, 0.0F, 1.0F);
         }

         if (this.rotY != 0.0F) {
            c.rotate((float)Math.toDegrees((double)this.rotY), 0.0F, 1.0F, 0.0F);
         }

         if (this.rotX != 0.0F) {
            c.rotate((float)Math.toDegrees((double)this.rotX), 1.0F, 0.0F, 0.0F);
         }
      }
   }

   public ModelPart cubes() {
      List<Part.Box> all = new ArrayList<>(this.boxes);

      for (Object o : this.cubeList.items) {
         if (o instanceof Part.Box b) {
            all.add(b);
         }
      }

      if (this.compiled == null || this.compiledSize != all.size()) {
         List<Cube> cubes = new ArrayList<>();

         for (Part.Box b : all) {
            cubes.add(
               new Cube(
                  b.u(),
                  b.v(),
                  b.x(),
                  b.y(),
                  b.z(),
                  (float)b.w(),
                  (float)b.h(),
                  (float)b.d(),
                  b.inflate(),
                  b.inflate(),
                  b.inflate(),
                  b.mirror(),
                  this.texW,
                  this.texH,
                  EnumSet.allOf(Direction.class)
               )
            );
         }

         this.compiled = new ModelPart(cubes, Map.of());
         this.compiledSize = all.size();
      }

      return this.compiled;
   }

   public static record Box(int u, int v, float x, float y, float z, int w, int h, int d, float inflate, boolean mirror) {
   }
}
