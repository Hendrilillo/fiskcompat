package com.hendrilillo.fiskcompat.item;

import com.hendrilillo.fiskcompat.fab.Fab;
import com.hendrilillo.fiskcompat.hero.HeroDefinition;
import com.hendrilillo.fiskcompat.hero.HeroRegistry;
import com.hendrilillo.fiskcompat.hero.SuitEquipment;
import com.hendrilillo.fiskcompat.pack.PackLang;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.ArmorMaterial.Layer;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;

public class SuitItem extends ArmorItem {
   public SuitItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
      super(material, type, properties);
   }

   public int pieceIndex() {
      return switch (this.getType()) {
         case HELMET -> 0;
         case CHESTPLATE -> 1;
         case LEGGINGS -> 2;
         default -> 3;
      };
   }

   public static String heroId(ItemStack stack) {
      return !stack.isEmpty() && stack.getItem() instanceof SuitItem ? (String)stack.get((DataComponentType)ModItems.HERO.get()) : null;
   }

   public static boolean isSurvival(ItemStack stack) {
      return !stack.isEmpty() && stack.getItem() instanceof SuitItem && Boolean.TRUE.equals(stack.get((DataComponentType)ModItems.SURVIVAL.get()));
   }

   public static String baseHeroId(String suitId) {
      if (suitId == null) {
         return null;
      } else {
         int c = suitId.indexOf(58);
         int s = suitId.indexOf(47, c + 1);
         return s < 0 ? suitId : suitId.substring(0, s);
      }
   }

   public static HeroDefinition hero(ItemStack stack) {
      String id = baseHeroId(heroId(stack));
      return id == null ? null : HeroRegistry.get(id);
   }

   public ItemStack create(String suitId) {
      HeroDefinition hero = HeroRegistry.get(baseHeroId(suitId));
      if (hero != null && hero.piece(this.pieceIndex()) != null) {
         ItemStack stack = new ItemStack(this);
         stack.set((DataComponentType)ModItems.HERO.get(), suitId);
         if (this.pieceIndex() == 1) {
            SuitEquipment.preload(stack, hero);
         }

         return stack;
      } else {
         return ItemStack.EMPTY;
      }
   }

   public Component getName(ItemStack stack) {
      String suitId = heroId(stack);
      HeroDefinition hero = hero(stack);
      if (hero == null) {
         return super.getName(stack);
      } else {
         String name = hero.name();
         String alt = suitId.equals(hero.id()) ? null : suitId.substring(hero.id().length() + 1);
         if (alt != null) {
            String altName = ModItems.alts(hero.id()).get(alt);
            if (altName != null) {
               name = name + " \u00a7r(" + PackLang.get(altName) + "\u00a7r)";
            }
         }

         return Component.literal(name + "\u00a7r " + hero.pieceDisplayName(this.pieceIndex()));
      }
   }

   public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, Layer layer, boolean innerModel) {
      return ResourceLocation.withDefaultNamespace("textures/models/armor/iron_layer_1.png");
   }

   public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
      String id = heroId(stack);
      if (id != null) {
         tooltip.add(Component.literal("\u00a78" + id));
      }

      HeroDefinition hero = hero(stack);
      if (hero == null && id != null) {
         tooltip.add(Component.literal("\u00a7cH\u00e9roe no cargado"));
      }

      if (hero != null) {
         tooltip.add(Component.translatable("tooltip.fiskcompat.tier", new Object[]{hero.tier()}).withStyle(ChatFormatting.GRAY));
      }

      if (hero != null && isSurvival(stack) && !Fab.client.isSuitUnlocked(hero.id())) {
         tooltip.add(Component.translatable("tooltip.fiskcompat.suit_locked").withStyle(ChatFormatting.RED));
      }
   }
}
