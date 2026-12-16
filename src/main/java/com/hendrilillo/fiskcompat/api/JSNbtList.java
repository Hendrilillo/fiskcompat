package com.hendrilillo.fiskcompat.api;

import net.minecraft.nbt.ListTag;

public final class JSNbtList {
   final ListTag list;
   Runnable writeBack;

   public JSNbtList(ListTag list) {
      this.list = list == null ? new ListTag() : list;
   }

   public JSNbtList(ListTag list, Runnable writeBack) {
      this(list);
      this.writeBack = writeBack;
   }

   public void changed() {
      if (this.writeBack != null) {
         this.writeBack.run();
      }
   }

   public ListTag tag() {
      return this.list;
   }

   public String type() {
      return 10 == this.list.getElementType() ? "COMPOUND" : String.valueOf(this.list.getElementType());
   }

   public int tagCount() {
      return this.list.size();
   }

   public JSNbt getCompoundTag(int i) {
      return new JSNbt(this.list.getCompound(i), this.writeBack);
   }

   public String getString(int i) {
      return this.list.getString(i);
   }

   public int[] getIntArray(int i) {
      return this.list.getIntArray(i);
   }

   public double getDouble(int i) {
      return this.list.getDouble(i);
   }

   public float getFloat(int i) {
      return this.list.getFloat(i);
   }

   @Override
   public String toString() {
      return this.list.toString();
   }
}
