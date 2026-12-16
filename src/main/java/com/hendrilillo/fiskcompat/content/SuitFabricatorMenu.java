package com.hendrilillo.fiskcompat.content;

import javax.annotation.Nullable;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class SuitFabricatorMenu extends AbstractContainerMenu {
   public static final int BUTTON_PRINT = 0;
   public static final int BUTTON_CYCLE = 1;
   @Nullable
   public final SuitFabricatorBlockEntity be;
   private final Container container;
   public final ContainerData data;

   public SuitFabricatorMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
      this(id, inv, inv.player.level().getBlockEntity(buf.readBlockPos()) instanceof SuitFabricatorBlockEntity b ? b : null, new SimpleContainerData(2));
   }

   public SuitFabricatorMenu(int id, Inventory inv, @Nullable SuitFabricatorBlockEntity be, ContainerData data) {
      super((MenuType)FiskContent.SUIT_FABRICATOR_MENU.get(), id);
      this.be = be;
      this.container = (Container)(be != null ? be : new SimpleContainer(16));
      this.data = data;

      for (int i = 0; i < 10; i++) {
         this.addSlot(new Slot(this.container, i, 53 + i % 5 * 18, 18 + i / 5 * 18) {
            public boolean mayPlace(ItemStack stack) {
               return this.container.canPlaceItem(this.getContainerSlot(), stack);
            }
         });
      }

      this.addSlot(new Slot(this.container, 10, 13, 66) {
         public int getMaxStackSize() {
            return 1;
         }

         public boolean mayPlace(ItemStack stack) {
            return stack.is((Item)FiskContent.SUIT_DATA_DRIVE.get()) && !SuitFabricatorMenu.this.printing();
         }

         public boolean mayPickup(Player player) {
            return !SuitFabricatorMenu.this.printing();
         }
      });
      this.addSlot(new Slot(this.container, 11, 147, 18) {
         public boolean mayPlace(ItemStack stack) {
            return stack.is((Item)FiskContent.SUIT_CORE.get()) && !SuitFabricatorMenu.this.printing();
         }
      });

      for (int r = 0; r < 3; r++) {
         for (int c = 0; c < 9; c++) {
            this.addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 100 + r * 18));
         }
      }

      for (int c = 0; c < 9; c++) {
         this.addSlot(new Slot(inv, c, 8 + c * 18, 158));
      }

      this.addDataSlots(data);
   }

   public boolean printing() {
      return this.data.get(1) != 0;
   }

   public int printTime() {
      return this.data.get(0);
   }

   public boolean clickMenuButton(Player player, int id) {
      if (this.be == null) {
         return false;
      } else {
         if (id == 0) {
            this.be.startPrint();
         } else if (id == 1) {
            this.be.cycleIndex();
         }

         return true;
      }
   }

   public ItemStack quickMoveStack(Player player, int index) {
      Slot slot = (Slot)this.slots.get(index);
      if (!slot.hasItem()) {
         return ItemStack.EMPTY;
      } else {
         ItemStack stack = slot.getItem();
         ItemStack copy = stack.copy();
         int machine = 12;
         int end = this.slots.size();
         if (index < machine) {
            if (!this.moveItemStackTo(stack, machine, end, true)) {
               return ItemStack.EMPTY;
            }
         } else if (stack.is((Item)FiskContent.SUIT_DATA_DRIVE.get())) {
            if (!this.moveItemStackTo(stack, 10, 11, false)) {
               return ItemStack.EMPTY;
            }
         } else if (stack.is((Item)FiskContent.SUIT_CORE.get())) {
            if (!this.moveItemStackTo(stack, 11, 12, false)) {
               return ItemStack.EMPTY;
            }
         } else if (this.printing() || !this.moveItemStackTo(stack, 0, 10, false)) {
            return ItemStack.EMPTY;
         }

         if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
         } else {
            slot.setChanged();
         }

         if (stack.getCount() == copy.getCount()) {
            return ItemStack.EMPTY;
         } else {
            slot.onTake(player, stack);
            return copy;
         }
      }
   }

   public boolean stillValid(Player player) {
      return this.container.stillValid(player);
   }
}
