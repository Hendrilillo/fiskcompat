package com.hendrilillo.fiskcompat.content;

import com.hendrilillo.fiskcompat.fab.Fab;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class AlloySmelteryMenu extends AbstractContainerMenu {
   private final Container container;
   public final ContainerData data;

   public AlloySmelteryMenu(int id, Inventory inv) {
      this(id, inv, new SimpleContainer(4), new SimpleContainerData(2));
   }

   public AlloySmelteryMenu(int id, Inventory inv, Container container, ContainerData data) {
      super((MenuType)FiskContent.ALLOY_SMELTERY_MENU.get(), id);
      this.container = container;
      this.data = data;
      this.addSlot(new Slot(container, 0, 67, 19));
      this.addSlot(new Slot(container, 1, 85, 19));
      this.addSlot(new AlloySmelteryMenu.OutputSlot(inv.player, container, 2, 116, 34));
      this.addSlot(new Slot(container, 3, 39, 39) {
         public boolean mayPlace(ItemStack stack) {
            return stack.is(Items.BLAZE_POWDER);
         }
      });

      for (int r = 0; r < 3; r++) {
         for (int c = 0; c < 9; c++) {
            this.addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 79 + r * 18));
         }
      }

      for (int c = 0; c < 9; c++) {
         this.addSlot(new Slot(inv, c, 8 + c * 18, 137));
      }

      this.addDataSlots(data);
   }

   public int fuelAmount() {
      return this.data.get(0);
   }

   public int burnTime() {
      return this.data.get(1);
   }

   public ItemStack quickMoveStack(Player player, int index) {
      Slot slot = (Slot)this.slots.get(index);
      if (!slot.hasItem()) {
         return ItemStack.EMPTY;
      } else {
         ItemStack stack = slot.getItem();
         ItemStack copy = stack.copy();
         if (index < 4) {
            if (!this.moveItemStackTo(stack, 4, this.slots.size(), true)) {
               return ItemStack.EMPTY;
            }

            if (index == 2) {
               slot.onQuickCraft(stack, copy);
            }
         } else if (stack.is(Items.BLAZE_POWDER)) {
            if (!this.moveItemStackTo(stack, 3, 4, false)) {
               return ItemStack.EMPTY;
            }
         } else if (!this.moveItemStackTo(stack, 0, 2, false)) {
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

   static class OutputSlot extends Slot {
      private final Player player;
      private int removeCount;

      OutputSlot(Player player, Container container, int index, int x, int y) {
         super(container, index, x, y);
         this.player = player;
      }

      public boolean mayPlace(ItemStack stack) {
         return false;
      }

      public ItemStack remove(int amount) {
         if (this.hasItem()) {
            this.removeCount = this.removeCount + Math.min(amount, this.getItem().getCount());
         }

         return super.remove(amount);
      }

      public void onTake(Player player, ItemStack stack) {
         this.checkTakeAchievements(stack);
         super.onTake(player, stack);
      }

      protected void onQuickCraft(ItemStack stack, int amount) {
         this.removeCount += amount;
         this.checkTakeAchievements(stack);
      }

      protected void checkTakeAchievements(ItemStack stack) {
         if (this.removeCount > 0 && this.player.level() instanceof ServerLevel level) {
            float xp = AlloySmelteryBlockEntity.experience(stack) * (float)this.removeCount;
            int orbs = Mth.floor(xp);
            if (Math.random() < (double)(xp - (float)orbs)) {
               orbs++;
            }

            if (orbs > 0) {
               ExperienceOrb.award(level, this.player.position(), orbs);
            }

            Fab.smelted(this.player, stack);
         }

         this.removeCount = 0;
      }
   }
}
