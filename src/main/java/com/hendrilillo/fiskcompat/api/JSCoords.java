package com.hendrilillo.fiskcompat.api;

/** Coordenadas con dimensión (manager.newCoords): destino de teletransporte. */
public final class JSCoords {
   public static final JSCoords EMPTY = new JSCoords(0, 0, 0, 0);
   private final int x;
   private final int y;
   private final int z;
   private final int dim;

   public JSCoords(int x, int y, int z, int dim) {
      this.x = x;
      this.y = y;
      this.z = z;
      this.dim = dim;
   }

   public int xCoord() {
      return this.x;
   }

   public int yCoord() {
      return this.y;
   }

   public int zCoord() {
      return this.z;
   }

   public int dimension() {
      return this.dim;
   }

   public boolean isZero() {
      return this.x == 0 && this.y == 0 && this.z == 0 && this.dim == 0;
   }

   @Override
   public String toString() {
      return this.x + "," + this.y + "," + this.z + "," + this.dim;
   }

   @Override
   public boolean equals(Object o) {
      return this == o || this.toString().equals(String.valueOf(o));
   }

   @Override
   public int hashCode() {
      return this.toString().hashCode();
   }
}
