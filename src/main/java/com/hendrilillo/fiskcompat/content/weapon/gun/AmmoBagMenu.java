package com.hendrilillo.fiskcompat.content.weapon.gun;

import com.hendrilillo.fiskcompat.content.FiskContent;
import net.minecraft.core.NonNullList;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class AmmoBagMenu extends AbstractContainerMenu {
   private final SimpleContainer container = new SimpleContainer(5);
   private final Inventory inv;
   private final int bagSlot;

   public AmmoBagMenu(int id, Inventory inv, int bagSlot) {
      super((MenuType)FiskContent.AMMO_BAG_MENU.get(), id);
      this.inv = inv;
      this.bagSlot = bagSlot;
      ItemStack q = this.bag();
      if (q.getItem() instanceof AmmoBagItem) {
         NonNullList<ItemStack> list = AmmoBagItem.contents(q);

         for (int i = 0; i < list.size(); i++) {
            this.container.setItem(i, (ItemStack)list.get(i));
         }
      }

      this.container.addListener(cx -> this.save());

      for (int i = 0; i < 5; i++) {
         this.addSlot(new Slot(this.container, i, 44 + i * 18, 20) {
            public boolean mayPlace(ItemStack s) {
               return s.getItem() instanceof BulletItem;
            }
         });
      }

      for (int r = 0; r < 3; r++) {
         for (int c = 0; c < 9; c++) {
            this.addSlot(this.lockable(inv, c + r * 9 + 9, 8 + c * 18, r * 18 + 51));
         }
      }

      for (int c = 0; c < 9; c++) {
         this.addSlot(this.lockable(inv, c, 8 + c * 18, 109));
      }
   }

   private Slot lockable(Inventory inv, int index, int x, int y) {
      return new Slot(inv, index, x, y) {
         public boolean mayPickup(Player p) {
            return this.index != AmmoBagMenu.this.bagSlot && super.mayPickup(p);
         }
      };
   }

   private ItemStack bag() {
      return this.bagSlot >= 0 && this.bagSlot < this.inv.getContainerSize() ? this.inv.getItem(this.bagSlot) : ItemStack.EMPTY;
   }

   private void save() {
      ItemStack q = this.bag();
      if (q.getItem() instanceof AmmoBagItem) {
         NonNullList<ItemStack> list = NonNullList.withSize(5, ItemStack.EMPTY);

         for (int i = 0; i < list.size(); i++) {
            list.set(i, this.container.getItem(i).copy());
         }

         AmmoBagItem.setContents(q, list);
      }
   }

   public boolean stillValid(Player p) {
      return this.bag().getItem() instanceof AmmoBagItem;
   }

   public ItemStack quickMoveStack(Player p, int index) {
      Slot slot = (Slot)this.slots.get(index);
      if (!slot.hasItem()) {
         return ItemStack.EMPTY;
      } else {
         ItemStack s = slot.getItem();
         ItemStack copy = s.copy();
         if (index < 5) {
            if (!this.moveItemStackTo(s, 5, this.slots.size(), true)) {
               return ItemStack.EMPTY;
            }
         } else if (!(s.getItem() instanceof BulletItem) || !this.moveItemStackTo(s, 0, 5, false)) {
            return ItemStack.EMPTY;
         }

         if (s.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
         } else {
            slot.setChanged();
         }

         return copy;
      }
   }
}
