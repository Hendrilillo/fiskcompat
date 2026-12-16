package com.hendrilillo.fiskcompat.content.weapon.gun;

import com.hendrilillo.fiskcompat.content.FiskContent;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

public class BulletPressMenu extends AbstractContainerMenu {
   public static final int TIP = 0;
   public static final int CASING = 1;
   public static final int PROPELLANT = 2;
   public static final int OUTPUT = 3;
   public final SimpleContainer matrix = new SimpleContainer(3);
   private final ResultContainer result = new ResultContainer();
   private final ContainerLevelAccess access;
   private final Player player;

   public BulletPressMenu(int id, Inventory inv) {
      this(id, inv, ContainerLevelAccess.NULL);
   }

   public BulletPressMenu(int id, Inventory inv, ContainerLevelAccess access) {
      super((MenuType)FiskContent.BULLET_PRESS_MENU.get(), id);
      this.access = access;
      this.player = inv.player;
      this.matrix.addListener(this::slotsChanged);
      this.addSlot(this.input(0, 18));
      this.addSlot(this.input(1, 36));
      this.addSlot(this.input(2, 54));
      this.addSlot(new Slot(this.result, 0, 112, 22) {
         public boolean mayPlace(ItemStack s) {
            return false;
         }

         public void onTake(Player p, ItemStack s) {
            for (int i = 0; i < 3; i++) {
               BulletPressMenu.this.matrix.removeItem(i, 1);
            }

            BulletPressMenu.this.access.execute((level, pos) -> {
               if (level.getBlockEntity(pos) instanceof BulletPressBlockEntity be) {
                  be.press();
               }
            });
            super.onTake(p, s);
         }
      });

      for (int r = 0; r < 3; r++) {
         for (int c = 0; c < 9; c++) {
            this.addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
         }
      }

      for (int c = 0; c < 9; c++) {
         this.addSlot(new Slot(inv, c, 8 + c * 18, 142));
      }
   }

   private Slot input(int index, int y) {
      return new Slot(this.matrix, index, 52, y) {
         public boolean mayPlace(ItemStack s) {
            return switch (this.index) {
               case 0 -> Bullets.tipFor(s) != null;
               case 1 -> Bullets.casingFor(s) != null;
               default -> Bullets.propellantFor(s) != null;
            };
         }
      };
   }

   public int bulletHash() {
      Bullets.Tip t = Bullets.tipFor(this.matrix.getItem(0));
      Bullets.Casing c = Bullets.casingFor(this.matrix.getItem(1));
      Bullets.Propellant p = Bullets.propellantFor(this.matrix.getItem(2));
      return t != null && c != null && p != null && p.power() <= c.tolerance() ? Bullets.hash(t.id(), c.id(), p.id()) : -1;
   }

   public void slotsChanged(Container c) {
      int h = this.bulletHash();
      this.result.setItem(0, h < 0 ? ItemStack.EMPTY : Bullets.create(h, 8));
      super.slotsChanged(c);
   }

   public void removed(Player p) {
      super.removed(p);
      if (!p.level().isClientSide) {
         this.clearContainer(p, this.matrix);
      }
   }

   public boolean stillValid(Player p) {
      return stillValid(this.access, p, (Block)FiskContent.BULLET_PRESS.get());
   }

   public ItemStack quickMoveStack(Player p, int index) {
      Slot slot = (Slot)this.slots.get(index);
      if (!slot.hasItem()) {
         return ItemStack.EMPTY;
      } else {
         ItemStack s = slot.getItem();
         ItemStack copy = s.copy();
         if (index == 3) {
            if (!this.moveItemStackTo(s, 4, this.slots.size(), true)) {
               return ItemStack.EMPTY;
            }

            slot.onQuickCraft(s, copy);
         } else if (index < 3) {
            if (!this.moveItemStackTo(s, 4, this.slots.size(), true)) {
               return ItemStack.EMPTY;
            }
         } else {
            boolean moved = false;

            for (int i = 0; i < 3 && !moved; i++) {
               if (((Slot)this.slots.get(i)).mayPlace(s)) {
                  moved = this.moveItemStackTo(s, i, i + 1, false);
               }
            }

            if (!moved) {
               return ItemStack.EMPTY;
            }
         }

         if (s.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
         } else {
            slot.setChanged();
         }

         if (s.getCount() == copy.getCount()) {
            return ItemStack.EMPTY;
         } else {
            slot.onTake(p, s);
            return copy;
         }
      }
   }
}
