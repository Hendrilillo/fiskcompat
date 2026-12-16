package com.hendrilillo.fiskcompat.content.weapon.archery;

import com.hendrilillo.fiskcompat.content.weapon.Weapons;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

public class QuiverItem extends Item {
   public static final int SLOTS = 5;

   public QuiverItem() {
      super(new Properties().stacksTo(1).component(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
   }

   public static boolean isAuto(ItemStack s) {
      return Weapons.flag(s, "Auto");
   }

   public Component getName(ItemStack stack) {
      return Component.translatable(this.getDescriptionId() + (isAuto(stack) ? ".auto" : ""));
   }

   public int getEnchantmentValue() {
      return 10;
   }

   public static NonNullList<ItemStack> contents(ItemStack quiver) {
      NonNullList<ItemStack> list = NonNullList.withSize(5, ItemStack.EMPTY);
      ItemContainerContents c = (ItemContainerContents)quiver.get(DataComponents.CONTAINER);
      if (c != null) {
         c.copyInto(list);
      }

      return list;
   }

   public static void setContents(ItemStack quiver, NonNullList<ItemStack> list) {
      quiver.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(list));
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player instanceof ServerPlayer sp) {
         int slot = hand == InteractionHand.MAIN_HAND ? sp.getInventory().selected : 40;
         sp.openMenu(
            new SimpleMenuProvider((id, inv, p) -> new QuiverMenu(id, inv, slot), Component.translatable("gui.fiskheroes.quiver")),
            buf -> buf.writeVarInt(slot)
         );
      }

      return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
   }

   public void inventoryTick(ItemStack stack, Level level, Entity e, int slot, boolean selected) {
      if (level.isClientSide || !isAuto(stack) || !(e instanceof Player p) || p.tickCount % 8 != 0) {
         return;
      }

      if (!(p.containerMenu instanceof QuiverMenu)) {
         NonNullList<ItemStack> list = contents(stack);
         boolean changed = false;
         Inventory inv = p.getInventory();

         for (int i = 0; i < inv.items.size(); i++) {
            ItemStack s = (ItemStack)inv.items.get(i);
            if (!s.isEmpty() && s.getItem() instanceof TrickArrowItem && insert(list, s.copyWithCount(1))) {
               s.shrink(1);
               changed = true;
               break;
            }
         }

         if (changed) {
            setContents(stack, list);
         }
      }
   }

   public static boolean insert(NonNullList<ItemStack> list, ItemStack arrow) {
      for (ItemStack s : list) {
         if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, arrow) && s.getCount() < s.getMaxStackSize()) {
            s.grow(arrow.getCount());
            return true;
         }
      }

      for (int i = 0; i < list.size(); i++) {
         if (((ItemStack)list.get(i)).isEmpty()) {
            list.set(i, arrow.copy());
            return true;
         }
      }

      return false;
   }
}
