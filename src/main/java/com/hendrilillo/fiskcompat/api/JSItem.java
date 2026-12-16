package com.hendrilillo.fiskcompat.api;

import com.hendrilillo.fiskcompat.content.weapon.Weapons;
import com.hendrilillo.fiskcompat.content.weapon.gun.GunItem;
import com.hendrilillo.fiskcompat.hero.HeroAttributes;
import com.hendrilillo.fiskcompat.item.SuitItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class JSItem {
   private final ItemStack stack;

   public JSItem(ItemStack stack) {
      this.stack = stack == null ? ItemStack.EMPTY : stack;
   }

   public ItemStack stack() {
      return this.stack;
   }

   public boolean matches(JSItem o) {
      return o != null && ItemStack.isSameItemSameComponents(this.stack, o.stack);
   }

   public boolean isEmpty() {
      return this.stack.isEmpty();
   }

   public String name() {
      return this.stack.isEmpty() ? "minecraft:air" : com.hendrilillo.fiskcompat.hero.SuitEquipment.fiskName(this.stack);
   }

   public int stackSize() {
      return this.stack.getCount();
   }

   public int maxStackSize() {
      return this.stack.getMaxStackSize();
   }

   public int damage() {
      return this.stack.getDamageValue();
   }

   public int maxDamage() {
      return this.stack.getMaxDamage();
   }

   public String displayName() {
      return this.stack.getHoverName().getString();
   }

   public boolean isWeapon() {
      return HeroAttributes.isWeapon(this.stack);
   }

   public boolean isRifle() {
      return false;
   }

   public boolean isGun() {
      return this.stack.getItem() instanceof GunItem;
   }

   public boolean isLaserGun() {
      String n = this.name();
      return n.equals("fiskheroes:rip_hunters_gun") || n.equals("fiskheroes:chronos_rifle");
   }

   public boolean doesNeedTwoHands() {
      return Weapons.isDual(this.stack);
   }

   public boolean isRenamed() {
      return this.stack.has(DataComponents.CUSTOM_NAME);
   }

   public boolean isEnchanted() {
      return this.stack.isEnchanted();
   }

   public int getEnchantmentLevel(int id) {
      return 0;
   }

   public boolean hasEnchantment(int id) {
      return false;
   }

   public String suitType() {
      String id = SuitItem.heroId(this.stack);
      return id == null ? "null" : id;
   }

   public JSNbt nbt() {
      CustomData data = (CustomData)this.stack.get(DataComponents.CUSTOM_DATA);
      CompoundTag tag = data == null ? new CompoundTag() : data.copyTag();
      // Para los heropacks el traje de una pieza va en la etiqueta "HeroType": cambiarla transforma la pieza en otro traje
      String hero = SuitItem.heroId(this.stack);
      if (hero != null) {
         tag.putString("HeroType", hero);
      }

      return new JSNbt(tag, () -> {
         if (!this.stack.isEmpty()) {
            if (this.stack.getItem() instanceof SuitItem) {
               String now = tag.getString("HeroType");
               if (!now.isEmpty() && !now.equals(SuitItem.heroId(this.stack))) {
                  this.stack.set((net.minecraft.core.component.DataComponentType)com.hendrilillo.fiskcompat.item.ModItems.HERO.get(), now);
               }

               CompoundTag store = tag.copy();
               store.remove("HeroType");
               this.stack.set(DataComponents.CUSTOM_DATA, CustomData.of(store));
            } else {
               this.stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            }
         }
      });
   }

   @Override
   public String toString() {
      return this.stack.toString();
   }
}
