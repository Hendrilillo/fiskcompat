package com.hendrilillo.fiskcompat.api;

public final class JSVector {
   private JSVector() {
   }

   public static final class Vec2 {
      private final double x;
      private final double y;

      public Vec2(double x, double y) {
         this.x = x;
         this.y = y;
      }

      public double x() {
         return this.x;
      }

      public double y() {
         return this.y;
      }

      public boolean equals(double x, double y) {
         return this.x == x && this.y == y;
      }

      public boolean equals(JSVector.Vec2 v) {
         return v != null && this.equals(v.x, v.y);
      }

      public JSVector.Vec2 add(double x, double y) {
         return new JSVector.Vec2(this.x + x, this.y + y);
      }

      public JSVector.Vec2 add(JSVector.Vec2 v) {
         return this.add(v.x, v.y);
      }

      public JSVector.Vec2 multiply(double x, double y) {
         return new JSVector.Vec2(this.x * x, this.y * y);
      }

      public JSVector.Vec2 multiply(double d) {
         return this.multiply(d, d);
      }

      public JSVector.Vec2 multiply(JSVector.Vec2 v) {
         return this.multiply(v.x, v.y);
      }

      public double squareDistanceTo(double x, double y) {
         double a = this.x - x;
         double b = this.y - y;
         return a * a + b * b;
      }

      public double squareDistanceTo(JSVector.Vec2 v) {
         return this.squareDistanceTo(v.x, v.y);
      }

      public double distanceTo(double x, double y) {
         return Math.sqrt(this.squareDistanceTo(x, y));
      }

      public double distanceTo(JSVector.Vec2 v) {
         return this.distanceTo(v.x, v.y);
      }

      public double angleTo(double x, double y) {
         return Math.toDegrees(Math.atan2(y - this.y, x - this.x));
      }

      public double angleTo(JSVector.Vec2 v) {
         return this.angleTo(v.x, v.y);
      }

      public double length() {
         return Math.sqrt(this.x * this.x + this.y * this.y);
      }

      @Override
      public String toString() {
         return "(" + this.x + ", " + this.y + ")";
      }
   }

   public static final class Vec3 {
      private final double x;
      private final double y;
      private final double z;

      public Vec3(double x, double y, double z) {
         this.x = x;
         this.y = y;
         this.z = z;
      }

      public double x() {
         return this.x;
      }

      public double y() {
         return this.y;
      }

      public double z() {
         return this.z;
      }

      public JSVector.Vec2 xy() {
         return new JSVector.Vec2(this.x, this.y);
      }

      public JSVector.Vec2 xz() {
         return new JSVector.Vec2(this.x, this.z);
      }

      public JSVector.Vec2 yx() {
         return new JSVector.Vec2(this.y, this.x);
      }

      public JSVector.Vec2 yz() {
         return new JSVector.Vec2(this.y, this.z);
      }

      public JSVector.Vec2 zx() {
         return new JSVector.Vec2(this.z, this.x);
      }

      public JSVector.Vec2 zy() {
         return new JSVector.Vec2(this.z, this.y);
      }

      public boolean equals(double x, double y, double z) {
         return this.x == x && this.y == y && this.z == z;
      }

      public boolean equals(JSVector.Vec3 v) {
         return v != null && this.equals(v.x, v.y, v.z);
      }

      public JSVector.Vec3 add(double x, double y, double z) {
         return new JSVector.Vec3(this.x + x, this.y + y, this.z + z);
      }

      public JSVector.Vec3 add(JSVector.Vec3 v) {
         return this.add(v.x, v.y, v.z);
      }

      public JSVector.Vec3 subtract(double x, double y, double z) {
         return new JSVector.Vec3(this.x - x, this.y - y, this.z - z);
      }

      public JSVector.Vec3 subtract(JSVector.Vec3 v) {
         return this.subtract(v.x, v.y, v.z);
      }

      public JSVector.Vec3 multiply(double x, double y, double z) {
         return new JSVector.Vec3(this.x * x, this.y * y, this.z * z);
      }

      public JSVector.Vec3 multiply(double d) {
         return this.multiply(d, d, d);
      }

      public JSVector.Vec3 multiply(JSVector.Vec3 v) {
         return this.multiply(v.x, v.y, v.z);
      }

      public double dot(JSVector.Vec3 v) {
         return this.x * v.x + this.y * v.y + this.z * v.z;
      }

      public double length() {
         return Math.sqrt(this.x * this.x + this.y * this.y + this.z * this.z);
      }

      public JSVector.Vec3 normalized() {
         double l = this.length();
         return l < 1.0E-4 ? new JSVector.Vec3(0.0, 0.0, 0.0) : this.multiply(1.0 / l);
      }

      public double squareDistanceTo(double x, double y, double z) {
         double a = this.x - x;
         double b = this.y - y;
         double c = this.z - z;
         return a * a + b * b + c * c;
      }

      public double squareDistanceTo(JSVector.Vec3 v) {
         return this.squareDistanceTo(v.x, v.y, v.z);
      }

      public double distanceTo(double x, double y, double z) {
         return Math.sqrt(this.squareDistanceTo(x, y, z));
      }

      public double distanceTo(JSVector.Vec3 v) {
         return this.distanceTo(v.x, v.y, v.z);
      }

      @Override
      public String toString() {
         return "(" + this.x + ", " + this.y + ", " + this.z + ")";
      }
   }
}
