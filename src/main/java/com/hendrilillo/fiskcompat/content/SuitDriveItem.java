package com.hendrilillo.fiskcompat.content;

import com.hendrilillo.fiskcompat.hero.HeroDefinition;
import com.hendrilillo.fiskcompat.hero.HeroRegistry;
import com.hendrilillo.fiskcompat.item.ModItems;
import com.hendrilillo.fiskcompat.pack.PackLang;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;

public class SuitDriveItem extends Item {
   public static final String[] COLORS = new String[]{
      "black", "red", "green", "brown", "blue", "purple", "cyan", "silver", "gray", "pink", "lime", "yellow", "light_blue", "magenta", "orange", "white"
   };
   public static BooleanSupplier SHIFT_DOWN = () -> false;

   public SuitDriveItem(Properties properties) {
      super(properties);
   }

   public static List<String> suits(ItemStack stack) {
      List<String> l = (List<String>)stack.get((DataComponentType)ModItems.DRIVE_SUITS.get());
      return l == null ? List.of() : l;
   }

   public static List<HeroDefinition> heroes(ItemStack stack) {
      List<HeroDefinition> out = new ArrayList<>();

      for (String s : suits(stack)) {
         HeroDefinition h = HeroRegistry.get(s);
         if (h != null) {
            out.add(h);
         }
      }

      return out;
   }

   public static int index(ItemStack stack) {
      Integer i = (Integer)stack.get((DataComponentType)ModItems.DRIVE_INDEX.get());
      return i == null ? 0 : i;
   }

   public static void setIndex(ItemStack stack, int i) {
      stack.set((DataComponentType)ModItems.DRIVE_INDEX.get(), i);
   }

   public static void setSuits(ItemStack stack, List<String> suits) {
      stack.set((DataComponentType)ModItems.DRIVE_SUITS.get(), List.copyOf(suits));
      int sel = index(stack);
      if (!suits.isEmpty() && (sel < 0 || sel >= suits.size())) {
         setIndex(stack, Math.abs(sel) % suits.size());
      }
   }

   public static HeroDefinition selected(ItemStack stack) {
      List<HeroDefinition> h = heroes(stack);
      return h.isEmpty() ? null : h.get(Math.abs(index(stack)) % h.size());
   }

   public static int color(ItemStack stack) {
      Integer c = (Integer)stack.get((DataComponentType)ModItems.DRIVE_COLOR.get());
      return c == null ? 0 : Math.floorMod(c, 16);
   }

   public static ItemStack withColor(ItemStack stack, int color) {
      stack.set((DataComponentType)ModItems.DRIVE_COLOR.get(), color);
      return stack;
   }

   public Component getName(ItemStack stack) {
      return Component.translatable("item.fiskheroes.suit_data_drive." + COLORS[color(stack)]);
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
      List<HeroDefinition> heroes = heroes(stack);
      boolean shift = SHIFT_DOWN.getAsBoolean();
      if (heroes.isEmpty()) {
         if (shift) {
            tooltip.add(Component.translatable("tooltip.fiskcompat.drive.empty"));
            tooltip.add(
               Component.translatable("tooltip.fiskcompat.drive.help").withStyle(new ChatFormatting[]{ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC})
            );
         } else {
            tooltip.add(
               Component.translatable("tooltip.fiskcompat.drive.info").withStyle(new ChatFormatting[]{ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC})
            );
         }
      } else if (!shift) {
         tooltip.add(Component.translatable("tooltip.fiskcompat.drive.info").withStyle(new ChatFormatting[]{ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC}));
      } else {
         tooltip.add(Component.translatable("tooltip.fiskcompat.drive.stored"));
         int sel = Math.abs(index(stack)) % heroes.size();

         for (int i = 0; i < heroes.size(); i++) {
            String name = PackLang.get(heroes.get(i).name());
            tooltip.add(Component.literal(i == sel ? "> \u00a7e" + name : "  " + name));
         }
      }
   }
}
