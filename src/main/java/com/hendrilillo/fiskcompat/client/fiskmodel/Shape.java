package com.hendrilillo.fiskcompat.client.fiskmodel;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.Type;

public final class Shape {
   public float texW;
   public float texH;
   public float rpX;
   public float rpY;
   public float rpZ;
   public float rotX;
   public float rotY;
   public float rotZ;
   public float offX;
   public float offY;
   public float offZ;
   public boolean showModel = true;
   public boolean isHidden;
   public final List<Shape.Poly> polys = new ArrayList<>();
   public final List<Shape> children = new ArrayList<>();
   private List<Shape.Vertex> building = new ArrayList<>();
   private int mode = 7;

   Shape(float texW, float texH) {
      this.texW = texW;
      this.texH = texH;
   }

   Object get(String name, String desc) {
      return switch (name) {
         case "rotationPointX" -> this.rpX;
         case "rotationPointY" -> this.rpY;
         case "rotationPointZ" -> this.rpZ;
         case "rotateAngleX" -> this.rotX;
         case "rotateAngleY" -> this.rotY;
         case "rotateAngleZ" -> this.rotZ;
         case "offsetX" -> this.offX;
         case "offsetY" -> this.offY;
         case "offsetZ" -> this.offZ;
         case "showModel" -> this.showModel ? 1 : 0;
         case "isHidden" -> this.isHidden ? 1 : 0;
         case "textureWidth" -> this.texW;
         case "textureHeight" -> this.texH;
         default -> FiskVM.defaultFor(Type.getType(desc));
      };
   }

   void set(String name, Object v) {
      switch (name) {
         case "rotationPointX":
            this.rpX = FiskVM.f(v);
            break;
         case "rotationPointY":
            this.rpY = FiskVM.f(v);
            break;
         case "rotationPointZ":
            this.rpZ = FiskVM.f(v);
            break;
         case "rotateAngleX":
            this.rotX = FiskVM.f(v);
            break;
         case "rotateAngleY":
            this.rotY = FiskVM.f(v);
            break;
         case "rotateAngleZ":
            this.rotZ = FiskVM.f(v);
            break;
         case "offsetX":
            this.offX = FiskVM.f(v);
            break;
         case "offsetY":
            this.offY = FiskVM.f(v);
            break;
         case "offsetZ":
            this.offZ = FiskVM.f(v);
            break;
         case "showModel":
            this.showModel = FiskVM.i(v) != 0;
            break;
         case "isHidden":
            this.isHidden = FiskVM.i(v) != 0;
            break;
         case "textureWidth":
            this.texW = FiskVM.f(v);
            break;
         case "textureHeight":
            this.texH = FiskVM.f(v);
      }
   }

   Object call(String name, String desc, Object[] a, FiskVM.Canvas canvas) {
      switch (name) {
         case "startBuilding":
            this.building = new ArrayList<>();
            this.mode = FiskVM.i(a[0]);
            break;
         case "startBuildingQuads":
            this.building = new ArrayList<>();
            this.mode = 7;
            break;
         case "addVertex":
            if (a.length == 5) {
               this.building.add(new Shape.Vertex(FiskVM.f(a[0]), FiskVM.f(a[1]), FiskVM.f(a[2]), FiskVM.f(a[3]), FiskVM.f(a[4])));
            } else if (a.length == 3 && a[0] instanceof FiskVM.Vec v) {
               this.building.add(new Shape.Vertex((float)v.x, (float)v.y, (float)v.z, FiskVM.f(a[1]), FiskVM.f(a[2])));
            }
            break;
         case "build":
            List<Shape.Vertex> vs = new ArrayList<>();

            for (Shape.Vertex v : this.building) {
               vs.add(new Shape.Vertex(v.x(), v.y(), v.z(), v.u() / this.texW, v.v() / this.texH));
            }

            this.polys.add(new Shape.Poly(this.mode, vs));
            this.building = new ArrayList<>();
            break;
         case "mirrorFace":
            if (this.building.size() == 3) {
               Shape.Vertex v = this.building.get(0);
               this.building.set(0, this.building.get(2));
               this.building.set(2, v);
            } else if (this.building.size() > 2) {
               Shape.Vertex v = this.building.get(0);
               this.building.set(0, this.building.get(this.building.size() - 2));
               this.building.set(this.building.size() - 2, v);
            }

            return this;
         case "setRotationPoint":
            this.rpX = FiskVM.f(a[0]);
            this.rpY = FiskVM.f(a[1]);
            this.rpZ = FiskVM.f(a[2]);
            break;
         case "setTextureSize":
            this.texW = (float)FiskVM.i(a[0]);
            this.texH = (float)FiskVM.i(a[1]);
            return this;
         case "addChild":
            if (a[0] instanceof Shape s) {
               this.children.add(s);
            }
            break;
         case "render":
         case "renderWithRotation":
            if (canvas != null) {
               canvas.renderShape(this, FiskVM.f(a[0]));
            }
            break;
         case "postRender":
            if (canvas != null && !this.isHidden && this.showModel) {
               canvas.translate(this.rpX * FiskVM.f(a[0]), this.rpY * FiskVM.f(a[0]), this.rpZ * FiskVM.f(a[0]));
               if (this.rotZ != 0.0F) {
                  canvas.rotate((float)Math.toDegrees((double)this.rotZ), 0.0F, 0.0F, 1.0F);
               }

               if (this.rotY != 0.0F) {
                  canvas.rotate((float)Math.toDegrees((double)this.rotY), 0.0F, 1.0F, 0.0F);
               }

               if (this.rotX != 0.0F) {
                  canvas.rotate((float)Math.toDegrees((double)this.rotX), 1.0F, 0.0F, 0.0F);
               }
            }
      }

      return null;
   }

   public static record Poly(int mode, List<Shape.Vertex> vertices) {
   }

   public static record Vertex(float x, float y, float z, float u, float v) {
   }
}
