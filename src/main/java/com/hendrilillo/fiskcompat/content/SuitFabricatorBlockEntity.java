package com.hendrilillo.fiskcompat.content;

import com.hendrilillo.fiskcompat.fab.FabRegistry;
import com.hendrilillo.fiskcompat.hero.HeroDefinition;
import com.hendrilillo.fiskcompat.item.ModItems;
import com.hendrilillo.fiskcompat.item.SuitItem;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class SuitFabricatorBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
   public static final int SLOT_DRIVE = 10;
   public static final int SLOT_CORE = 11;
   public static final int SLOTS_OUTPUT = 12;
   public static final int MAX_PRINT_TIME = 1200;
   private static final int[] SLOTS_TOP = IntStream.range(0, 10).toArray();
   private static final int[] SLOTS_SIDES = IntStream.rangeClosed(0, 11).toArray();
   private static final int[] SLOTS_BOTTOM = new int[]{12, 13, 14, 15};
   private final NonNullList<ItemStack> items = NonNullList.withSize(16, ItemStack.EMPTY);
   public boolean printing;
   public int printTime;
   private int redstonePower;
   public float warmup;
   public float prevWarmup;
   public final ContainerData data = new ContainerData() {
      public int get(int i) {
         return i == 0 ? SuitFabricatorBlockEntity.this.printTime : (SuitFabricatorBlockEntity.this.printing ? 1 : 0);
      }

      public void set(int i, int v) {
         if (i == 0) {
            SuitFabricatorBlockEntity.this.printTime = v;
         } else {
            SuitFabricatorBlockEntity.this.printing = v != 0;
         }
      }

      public int getCount() {
         return 2;
      }
   };

   public SuitFabricatorBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)FiskContent.SUIT_FABRICATOR_BE.get(), pos, state);
   }

   public boolean isCosmic() {
      if (this.getBlockState().getBlock() instanceof SuitFabricatorBlock b && b.cosmic) {
         return true;
      }

      return false;
   }

   @Nullable
   public HeroDefinition result() {
      ItemStack drive = (ItemStack)this.items.get(10);
      return drive.is((Item)FiskContent.SUIT_DATA_DRIVE.get()) ? SuitDriveItem.selected(drive) : null;
   }

   public boolean hasFinishedOutput() {
      for (int i = 0; i < 4; i++) {
         if (!((ItemStack)this.items.get(12 + i)).isEmpty()) {
            return true;
         }
      }

      return false;
   }

   public int[] missing(FabRegistry.Recipe recipe) {
      int[] need = new int[recipe.items().size()];
      int[] have = new int[this.items.size()];

      for (int i = 0; i < 10; i++) {
         have[i] = ((ItemStack)this.items.get(i)).getCount();
      }

      for (int k = 0; k < need.length; k++) {
         FabRegistry.Entry e = recipe.items().get(k);
         int n = e.count();

         for (int i = 0; i < 10 && n > 0; i++) {
            if (have[i] > 0 && e.ref().matches((ItemStack)this.items.get(i))) {
               int j = Math.min(n, have[i]);
               n -= j;
               have[i] -= j;
            }
         }

         need[k] = n;
      }

      return need;
   }

   public boolean canPrint() {
      HeroDefinition hero = this.result();
      if (hero != null && !this.hasFinishedOutput()) {
         FabRegistry.Recipe recipe = FabRegistry.recipe(hero.id());
         if (recipe != null && (!recipe.cosmic() || this.isCosmic())) {
            if (!((ItemStack)this.items.get(11)).is((Item)FiskContent.SUIT_CORE.get())) {
               return false;
            } else {
               for (int n : this.missing(recipe)) {
                  if (n > 0) {
                     return false;
                  }
               }

               return true;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public void startPrint() {
      if (!this.printing && this.canPrint()) {
         this.printing = true;
         this.printTime = 0;
         this.changed();
      }
   }

   public void cycleIndex() {
      if (!this.printing) {
         ItemStack drive = (ItemStack)this.items.get(10);
         if (drive.is((Item)FiskContent.SUIT_DATA_DRIVE.get())) {
            int n = SuitDriveItem.heroes(drive).size();
            if (n > 0) {
               SuitDriveItem.setIndex(drive, (Math.abs(SuitDriveItem.index(drive)) + 1) % n);
               this.changed();
            }
         }
      }
   }

   public void onRedstone(int power) {
      if (power != this.redstonePower) {
         if (power > 1 && this.redstonePower <= 1) {
            this.startPrint();
         } else if (power == 1) {
            this.cycleIndex();
         }

         this.redstonePower = power;
         this.setChanged();
      }
   }

   public int redstoneProgress() {
      return this.printing ? Mth.ceil(15.0F * (float)this.printTime / 1200.0F) : 0;
   }

   public boolean takeOutput(Player player) {
      for (int i = 0; i < 4; i++) {
         ItemStack s = (ItemStack)this.items.get(12 + i);
         if (!s.isEmpty()) {
            if (!player.getInventory().add(s)) {
               player.drop(s, false);
            }

            this.items.set(12 + i, ItemStack.EMPTY);
            this.changed();
            return true;
         }
      }

      return false;
   }

   private void finish() {
      HeroDefinition hero = this.result();
      FabRegistry.Recipe recipe = hero == null ? null : FabRegistry.recipe(hero.id());
      if (recipe != null) {
         SuitItem[] pieces = ModItems.suitItems();

         for (int i = 0; i < 4; i++) {
            ItemStack s = pieces[i].create(hero.id());
            if (!s.isEmpty()) {
               s.set((DataComponentType)ModItems.SURVIVAL.get(), true);
            }

            this.items.set(12 + i, s);
         }

         for (FabRegistry.Entry e : recipe.items()) {
            int n = e.count();

            for (int i = 9; i >= 0 && n > 0; i--) {
               ItemStack s = (ItemStack)this.items.get(i);
               if (e.ref().matches(s)) {
                  int j = Math.min(n, s.getCount());
                  s.shrink(j);
                  n -= j;
               }
            }
         }

         ((ItemStack)this.items.get(11)).shrink(1);
      }
   }

   public static void tick(Level level, BlockPos pos, BlockState state, SuitFabricatorBlockEntity be) {
      be.prevWarmup = be.warmup;
      be.warmup = be.warmup + ((float)(be.printing ? 1 : 0) - be.warmup) / 3.0F;
      if (level.isClientSide) {
         if (be.printing) {
            be.printTime++;
         }
      } else {
         int prevSignal = be.redstoneProgress();
         boolean was = be.printing;
         if (be.printing) {
            if (!be.canPrint()) {
               be.printing = false;
            } else if (++be.printTime > 1200) {
               be.finish();
               be.printing = false;
            }
         }

         if (!be.printing) {
            be.printTime = 0;
         }

         if (was != be.printing) {
            be.changed();
         }

         if (prevSignal != be.redstoneProgress()) {
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
         }
      }
   }

   private void changed() {
      this.setChanged();
      if (this.level != null) {
         this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
      }
   }

   protected void loadAdditional(CompoundTag tag, Provider registries) {
      super.loadAdditional(tag, registries);
      this.items.replaceAll(s -> ItemStack.EMPTY);
      ContainerHelper.loadAllItems(tag, this.items, registries);
      this.printTime = tag.getShort("PrintTime");
      this.printing = tag.getBoolean("Printing");
      this.redstonePower = tag.getByte("Powered");
   }

   protected void saveAdditional(CompoundTag tag, Provider registries) {
      super.saveAdditional(tag, registries);
      ContainerHelper.saveAllItems(tag, this.items, true, registries);
      tag.putShort("PrintTime", (short)this.printTime);
      tag.putBoolean("Printing", this.printing);
      tag.putByte("Powered", (byte)this.redstonePower);
   }

   public CompoundTag getUpdateTag(Provider registries) {
      return this.saveWithoutMetadata(registries);
   }

   public Packet<ClientGamePacketListener> getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   public int getContainerSize() {
      return this.items.size();
   }

   public boolean isEmpty() {
      return this.items.stream().allMatch(ItemStack::isEmpty);
   }

   public ItemStack getItem(int slot) {
      return (ItemStack)this.items.get(slot);
   }

   public ItemStack removeItem(int slot, int amount) {
      ItemStack s = ContainerHelper.removeItem(this.items, slot, amount);
      if (!s.isEmpty()) {
         this.changed();
      }

      return s;
   }

   public ItemStack removeItemNoUpdate(int slot) {
      return ContainerHelper.takeItem(this.items, slot);
   }

   public void setItem(int slot, ItemStack stack) {
      this.items.set(slot, stack);
      stack.limitSize(this.getMaxStackSize(stack));
      this.changed();
   }

   public boolean stillValid(Player player) {
      return Container.stillValidBlockEntity(this, player);
   }

   public void clearContent() {
      this.items.clear();
   }

   public boolean canPlaceItem(int slot, ItemStack stack) {
      if (this.printing || slot >= 12) {
         return false;
      } else if (slot == 10) {
         return stack.is((Item)FiskContent.SUIT_DATA_DRIVE.get());
      } else {
         return slot == 11
            ? stack.is((Item)FiskContent.SUIT_CORE.get())
            : !stack.is((Item)FiskContent.SUIT_DATA_DRIVE.get()) && !stack.is((Item)FiskContent.SUIT_CORE.get());
      }
   }

   public int[] getSlotsForFace(Direction side) {
      return side == Direction.DOWN ? SLOTS_BOTTOM : (side == Direction.UP ? SLOTS_TOP : SLOTS_SIDES);
   }

   public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
      return this.canPlaceItem(slot, stack);
   }

   public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
      return !this.printing;
   }

   public Component getDisplayName() {
      return Component.translatable(this.isCosmic() ? "gui.fiskcompat.cosmic_suit_fabricator" : "gui.fiskcompat.suit_fabricator");
   }

   @Nullable
   public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
      return new SuitFabricatorMenu(id, inv, this, this.data);
   }
}
