package com.hendrilillo.fiskcompat.content.weapon.gun;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

public class AmmoBagItem extends Item {
   public static final int SLOTS = 5;

   public AmmoBagItem() {
      super(new Properties().stacksTo(1).component(DataComponents.CONTAINER, ItemContainerContents.EMPTY));
   }

   public static NonNullList<ItemStack> contents(ItemStack bag) {
      NonNullList<ItemStack> list = NonNullList.withSize(5, ItemStack.EMPTY);
      ItemContainerContents c = (ItemContainerContents)bag.get(DataComponents.CONTAINER);
      if (c != null) {
         c.copyInto(list);
      }

      return list;
   }

   public static void setContents(ItemStack bag, NonNullList<ItemStack> list) {
      bag.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(list));
   }

   public static int locate(Player p) {
      Inventory inv = p.getInventory();

      for (int i = 0; i < inv.items.size(); i++) {
         if (((ItemStack)inv.items.get(i)).getItem() instanceof AmmoBagItem) {
            return i;
         }
      }

      return -1;
   }

   public static ItemStack equipped(Player p) {
      int i = locate(p);
      return i < 0 ? ItemStack.EMPTY : (ItemStack)p.getInventory().items.get(i);
   }

   public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.getItemInHand(hand);
      if (player instanceof ServerPlayer sp) {
         int slot = hand == InteractionHand.MAIN_HAND ? sp.getInventory().selected : 40;
         sp.openMenu(
            new SimpleMenuProvider((id, inv, p) -> new AmmoBagMenu(id, inv, slot), Component.translatable("gui.fiskheroes.ammo_bag")),
            buf -> buf.writeVarInt(slot)
         );
      }

      return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
   }

   public boolean isBarVisible(ItemStack stack) {
      return contents(stack).stream().anyMatch(s -> !s.isEmpty());
   }

   public int getBarWidth(ItemStack stack) {
      float f = 0.0F;

      for (ItemStack s : contents(stack)) {
         f += (float)s.getCount() / (float)s.getMaxStackSize();
      }

      return Math.round(13.0F * f / 5.0F);
   }

   public int getBarColor(ItemStack stack) {
      return 13148256;
   }

   public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
      for (ItemStack s : contents(stack)) {
         if (!s.isEmpty()) {
            tip.add(Component.literal(s.getCount() + "x ").append(s.getHoverName()).withStyle(ChatFormatting.GRAY));
         }
      }
   }
}
