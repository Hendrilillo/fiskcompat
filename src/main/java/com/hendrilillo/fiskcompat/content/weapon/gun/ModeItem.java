package com.hendrilillo.fiskcompat.content.weapon.gun;

import com.hendrilillo.fiskcompat.content.weapon.Weapons;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public interface ModeItem {
   int modes();

   String modeKey(int var1);

   int modeColor();

   default String modePermission() {
      return "USE_GUN";
   }

   void onChangeMode(Player var1, ItemStack var2, int var3, int var4);

   static int mode(ItemStack s, int count) {
      return Math.max(0, Math.min(count - 1, Weapons.tag(s).getByte("Mode")));
   }

   static void setMode(ItemStack s, int mode) {
      CompoundTag t = Weapons.tag(s);
      t.putByte("Mode", (byte)mode);
      s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
   }

   static boolean canScroll(Player p, ItemStack s) {
      if (!(s.getItem() instanceof ModeItem m) || !p.isShiftKeyDown()) {
         return false;
      }

      if (DataStore.get(p, "fiskheroes:aiming") instanceof Boolean b && b) {
         return false;
      }

      if (DataStore.get(p, "fiskheroes:recoil") instanceof Number n && n.floatValue() != 0.0F) {
         return false;
      }

      return ActiveHero.hasPermission(p, m.modePermission());
   }

   static void receive(Player p, int mode) {
      ItemStack s = p.getMainHandItem();
      if (s.getItem() instanceof ModeItem m && canScroll(p, s)) {
         int from = mode(s, m.modes());
         int to = Math.max(0, Math.min(m.modes() - 1, mode));
         if (from == to) {
            return;
         }

         setMode(s, to);
         m.onChangeMode(p, s, from, to);
         return;
      }
   }
}
