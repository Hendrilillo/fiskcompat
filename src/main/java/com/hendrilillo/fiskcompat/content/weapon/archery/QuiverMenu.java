package com.hendrilillo.fiskcompat.content.weapon.archery;

import com.hendrilillo.fiskcompat.content.FiskContent;
import net.minecraft.core.NonNullList;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class QuiverMenu extends AbstractContainerMenu {
   private final SimpleContainer container = new SimpleContainer(5);
   private final Inventory inv;
   private final int quiverSlot;

   public QuiverMenu(int id, Inventory inv, int quiverSlot) {
      super((MenuType)FiskContent.QUIVER_MENU.get(), id);
      this.inv = inv;
      this.quiverSlot = quiverSlot;
      ItemStack q = this.quiver();
      if (q.getItem() instanceof QuiverItem) {
         NonNullList<ItemStack> list = QuiverItem.contents(q);

         for (int i = 0; i < list.size(); i++) {
            this.container.setItem(i, (ItemStack)list.get(i));
         }
      }

      this.container.addListener(cx -> this.save());

      for (int i = 0; i < 5; i++) {
         this.addSlot(new Slot(this.container, i, 44 + i * 18, 20) {
            public boolean mayPlace(ItemStack s) {
               return s.getItem() instanceof TrickArrowItem;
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
            return this.index != QuiverMenu.this.quiverSlot && super.mayPickup(p);
         }
      };
   }

   private ItemStack quiver() {
      return this.quiverSlot >= 0 && this.quiverSlot < this.inv.getContainerSize() ? this.inv.getItem(this.quiverSlot) : ItemStack.EMPTY;
   }

   private void save() {
      ItemStack q = this.quiver();
      if (q.getItem() instanceof QuiverItem) {
         NonNullList<ItemStack> list = NonNullList.withSize(5, ItemStack.EMPTY);

         for (int i = 0; i < list.size(); i++) {
            list.set(i, this.container.getItem(i).copy());
         }

         QuiverItem.setContents(q, list);
      }
   }

   public boolean stillValid(Player p) {
      return this.quiver().getItem() instanceof QuiverItem;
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
         } else if (!(s.getItem() instanceof TrickArrowItem) || !this.moveItemStackTo(s, 0, 5, false)) {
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
