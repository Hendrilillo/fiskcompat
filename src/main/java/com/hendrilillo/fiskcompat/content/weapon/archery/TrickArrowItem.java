package com.hendrilillo.fiskcompat.content.weapon.archery;

import com.hendrilillo.fiskcompat.content.weapon.Weapons;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties.Builder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

public class TrickArrowItem extends Item {
   public TrickArrowItem() {
      super(new Properties().stacksTo(64));
   }

   public static ArrowType type(ItemStack s) {
      CustomData d = (CustomData)s.get(DataComponents.CUSTOM_DATA);
      return d == null ? ArrowType.NORMAL : ArrowType.byId(d.copyTag().getInt("ArrowType"));
   }

   public static ItemStack make(Item item, ArrowType type, int count) {
      ItemStack s = new ItemStack(item, count);
      setType(s, type);
      return s;
   }

   public static ItemStack setType(ItemStack s, ArrowType type) {
      CompoundTag t = Weapons.tag(s);
      t.putInt("ArrowType", type.id);
      s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
      if (type == ArrowType.CARROT) {
         s.set(DataComponents.FOOD, new Builder().nutrition(4).saturationModifier(0.6F).build());
      } else {
         s.remove(DataComponents.FOOD);
      }

      return s;
   }

   public static ItemStack attached(ItemStack s, Provider reg) {
      CompoundTag t = Weapons.tag(s);
      return t.contains("AttachedItem") && reg != null ? ItemStack.parseOptional(reg, t.getCompound("AttachedItem")) : ItemStack.EMPTY;
   }

   public static void setAttached(ItemStack s, ItemStack item, Provider reg) {
      CompoundTag t = Weapons.tag(s);
      if (item != null && !item.isEmpty()) {
         t.put("AttachedItem", item.save(reg));
      } else {
         t.remove("AttachedItem");
      }

      s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
   }

   public static boolean noEntity(ItemStack s) {
      return Weapons.flag(s, "NoEntity");
   }

   public Component getName(ItemStack stack) {
      return Component.translatable("item.fiskheroes.arrow_" + type(stack).name);
   }

   public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity e) {
      boolean carrot = type(stack) == ArrowType.CARROT;
      ItemStack r = super.finishUsingItem(stack, level, e);
      if (carrot && e instanceof Player p && !p.getAbilities().instabuild) {
         ItemStack normal = make(this, ArrowType.NORMAL, 1);
         if (r.isEmpty()) {
            return normal;
         }

         if (!p.getInventory().add(normal)) {
            p.drop(normal, false);
         }
      }

      return r;
   }

   public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
      if (noEntity(stack)) {
         tooltip.add(Component.translatable("tooltip.fiskheroes.trick_arrow.no_entity").withStyle(ChatFormatting.GRAY));
      }

      ItemStack att = attached(stack, ctx.registries());
      if (!att.isEmpty()) {
         att.getItem().appendHoverText(att, ctx, tooltip, flag);
      }
   }
}
