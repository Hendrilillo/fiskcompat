package com.hendrilillo.fiskcompat.content;

import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class AlloySmelteryBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
   public static final int INPUT1 = 0;
   public static final int INPUT2 = 1;
   public static final int OUTPUT = 2;
   public static final int FUEL = 3;
   public static final int MAX_FUEL = 8;
   public static final int MAX_BURN_TIME = 200;
   private static final int[] SLOTS_TOP = new int[]{3};
   private static final int[] SLOTS_BOTTOM = new int[]{2, 3};
   private static final int[] SLOTS_SIDES = new int[]{0, 1};
   public static final List<AlloySmelteryBlockEntity.Alloy> ALLOYS = List.of(
      new AlloySmelteryBlockEntity.Alloy(() -> Items.GOLD_INGOT, 1, FiskContent.TITANIUM_INGOT::get, 1, FiskContent.GOLD_TITANIUM_INGOT::get, 1, 1.0F),
      new AlloySmelteryBlockEntity.Alloy(FiskContent.RAW_VIBRANIUM::get, 1, () -> Items.IRON_INGOT, 1, FiskContent.VIBRANIUM_INGOT::get, 1, 1.0F),
      new AlloySmelteryBlockEntity.Alloy(FiskContent.RAW_DWARF_STAR::get, 2, () -> Items.GOLD_INGOT, 1, FiskContent.DWARF_STAR_ALLOY::get, 2, 1.0F)
   );
   private NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
   public int fuelAmount;
   public int burnTime;
   public final ContainerData data = new ContainerData() {
      public int get(int i) {
         return i == 0 ? AlloySmelteryBlockEntity.this.fuelAmount : AlloySmelteryBlockEntity.this.burnTime;
      }

      public void set(int i, int v) {
         if (i == 0) {
            AlloySmelteryBlockEntity.this.fuelAmount = v;
         } else {
            AlloySmelteryBlockEntity.this.burnTime = v;
         }
      }

      public int getCount() {
         return 2;
      }
   };

   public AlloySmelteryBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)FiskContent.ALLOY_SMELTERY_BE.get(), pos, state);
   }

   @Nullable
   public static AlloySmelteryBlockEntity.Alloy find(ItemStack a, ItemStack b) {
      for (AlloySmelteryBlockEntity.Alloy al : ALLOYS) {
         if (a.is(al.in1.get()) && a.getCount() >= al.n1 && b.is(al.in2.get()) && b.getCount() >= al.n2) {
            return al;
         }

         if (b.is(al.in1.get()) && b.getCount() >= al.n1 && a.is(al.in2.get()) && a.getCount() >= al.n2) {
            return al;
         }
      }

      return null;
   }

   public static float experience(ItemStack out) {
      for (AlloySmelteryBlockEntity.Alloy al : ALLOYS) {
         if (out.is(al.out.get())) {
            return al.xp;
         }
      }

      return 0.0F;
   }

   public boolean isBurning() {
      return this.burnTime > 0;
   }

   public static void tick(Level level, BlockPos pos, BlockState state, AlloySmelteryBlockEntity be) {
      ItemStack in1 = (ItemStack)be.items.get(0);
      ItemStack in2 = (ItemStack)be.items.get(1);
      ItemStack fuel = (ItemStack)be.items.get(3);
      if (be.fuelAmount == 0 && fuel.is(Items.BLAZE_POWDER)) {
         fuel.shrink(1);
         be.fuelAmount = 8;
         be.setChanged();
      }

      boolean wasBurning = be.isBurning();
      boolean dirty = false;
      if (be.burnTime >= 200) {
         be.burnTime = 0;
      }

      AlloySmelteryBlockEntity.Alloy alloy = be.fuelAmount > 0 && !in1.isEmpty() && !in2.isEmpty() ? find(in1, in2) : null;
      if (alloy != null) {
         ItemStack out = (ItemStack)be.items.get(2);
         boolean fits = out.isEmpty() || out.is(alloy.out.get()) && out.getCount() + alloy.nOut <= out.getMaxStackSize();
         if (fits && ++be.burnTime >= 200) {
            if (in1.is(alloy.in1.get())) {
               in1.shrink(alloy.n1);
               in2.shrink(alloy.n2);
            } else {
               in1.shrink(alloy.n2);
               in2.shrink(alloy.n1);
            }

            if (out.isEmpty()) {
               be.items.set(2, new ItemStack((ItemLike)alloy.out.get(), alloy.nOut));
            } else {
               out.grow(alloy.nOut);
            }

            be.fuelAmount--;
            dirty = true;
         } else if (!fits) {
            be.burnTime = 0;
         }
      } else {
         be.burnTime = 0;
      }

      if (wasBurning != be.isBurning()) {
         dirty = true;
         level.setBlock(pos, (BlockState)state.setValue(AlloySmelteryBlock.LIT, be.isBurning()), 3);
      }

      if (dirty) {
         be.setChanged();
      }
   }

   protected void loadAdditional(CompoundTag tag, Provider registries) {
      super.loadAdditional(tag, registries);
      this.items = NonNullList.withSize(this.getContainerSize(), ItemStack.EMPTY);
      ContainerHelper.loadAllItems(tag, this.items, registries);
      this.fuelAmount = tag.getInt("FuelAmount");
      this.burnTime = tag.getInt("BurnTime");
   }

   protected void saveAdditional(CompoundTag tag, Provider registries) {
      super.saveAdditional(tag, registries);
      ContainerHelper.saveAllItems(tag, this.items, registries);
      tag.putInt("FuelAmount", this.fuelAmount);
      tag.putInt("BurnTime", this.burnTime);
   }

   protected Component getDefaultName() {
      return Component.translatable("gui.fiskcompat.alloy_smeltery");
   }

   protected NonNullList<ItemStack> getItems() {
      return this.items;
   }

   protected void setItems(NonNullList<ItemStack> list) {
      this.items = list;
   }

   protected AbstractContainerMenu createMenu(int id, Inventory inv) {
      return new AlloySmelteryMenu(id, inv, this, this.data);
   }

   public int getContainerSize() {
      return 4;
   }

   public boolean canPlaceItem(int slot, ItemStack stack) {
      return slot != 2;
   }

   public int[] getSlotsForFace(Direction side) {
      return side == Direction.DOWN ? SLOTS_BOTTOM : (side == Direction.UP ? SLOTS_TOP : SLOTS_SIDES);
   }

   public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
      return this.canPlaceItem(slot, stack);
   }

   public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
      return side != Direction.DOWN || slot != 3;
   }

   public static record Alloy(Supplier<Item> in1, int n1, Supplier<Item> in2, int n2, Supplier<Item> out, int nOut, float xp) {
   }
}
