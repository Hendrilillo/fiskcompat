package com.hendrilillo.fiskcompat.api;

import net.minecraft.nbt.CompoundTag;

public final class JSNbt {
   final CompoundTag tag;
   Runnable writeBack;

   public JSNbt(CompoundTag tag) {
      this.tag = tag == null ? new CompoundTag() : tag;
   }

   public JSNbt(CompoundTag tag, Runnable writeBack) {
      this(tag);
      this.writeBack = writeBack;
   }

   public void changed() {
      if (this.writeBack != null) {
         this.writeBack.run();
      }
   }

   public CompoundTag tag() {
      return this.tag;
   }

   public boolean isEmpty() {
      return this.tag.isEmpty();
   }

   public boolean hasKey(String k) {
      return this.tag.contains(k);
   }

   public byte getByte(String k) {
      return this.tag.getByte(k);
   }

   public short getShort(String k) {
      return this.tag.getShort(k);
   }

   public int getInteger(String k) {
      return this.tag.getInt(k);
   }

   public long getLong(String k) {
      return this.tag.getLong(k);
   }

   public float getFloat(String k) {
      return this.tag.getFloat(k);
   }

   public double getDouble(String k) {
      return this.tag.getDouble(k);
   }

   public String getString(String k) {
      return this.tag.getString(k);
   }

   public byte[] getByteArray(String k) {
      return this.tag.getByteArray(k);
   }

   public int[] getIntArray(String k) {
      return this.tag.getIntArray(k);
   }

   public boolean getBoolean(String k) {
      return this.tag.getBoolean(k);
   }

   public JSNbt getCompoundTag(String k) {
      return new JSNbt(this.tag.getCompound(k), this.writeBack);
   }

   public JSNbtList getTagList(String k) {
      return new JSNbtList(this.tag.getList(k, 10), this.writeBack);
   }

   public JSNbtList getStringList(String k) {
      return new JSNbtList(this.tag.getList(k, 8));
   }

   public JSNbtList getIntArrayList(String k) {
      return new JSNbtList(this.tag.getList(k, 11));
   }

   public JSNbtList getDoubleList(String k) {
      return new JSNbtList(this.tag.getList(k, 6));
   }

   public JSNbtList getFloatList(String k) {
      return new JSNbtList(this.tag.getList(k, 5));
   }

   @Override
   public String toString() {
      return this.tag.toString();
   }
}
