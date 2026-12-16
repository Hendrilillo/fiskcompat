package com.hendrilillo.fiskcompat.content.weapon.gun;

import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

final class GunAmmo {
   private GunAmmo() {
   }

   static ItemStack find(Player p, int type) {
      ItemStack bag = AmmoBagItem.equipped(p);
      if (!bag.isEmpty()) {
         for (ItemStack s : AmmoBagItem.contents(bag)) {
            if (matches(s, type)) {
               return s;
            }
         }
      }

      for (ItemStack sx : p.getInventory().items) {
         if (matches(sx, type)) {
            return sx;
         }
      }

      return null;
   }

   private static boolean matches(ItemStack s, int type) {
      return Bullets.isBullet(s) && (type < 0 || Bullets.get(s) == type);
   }

   static void take(Player p, ItemStack found, int n) {
      ItemStack bag = AmmoBagItem.equipped(p);
      if (!bag.isEmpty()) {
         NonNullList<ItemStack> list = AmmoBagItem.contents(bag);

         for (int i = 0; i < list.size(); i++) {
            ItemStack s = (ItemStack)list.get(i);
            if (ItemStack.isSameItemSameComponents(s, found) && s.getCount() == found.getCount()) {
               s.shrink(n);
               AmmoBagItem.setContents(bag, list);
               return;
            }
         }
      }

      found.shrink(n);
   }
}
