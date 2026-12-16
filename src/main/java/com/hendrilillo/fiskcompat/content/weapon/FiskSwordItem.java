package com.hendrilillo.fiskcompat.content.weapon;

import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.SimpleTier;

public class FiskSwordItem extends SwordItem {
   final boolean dualOptional;

   public FiskSwordItem(float damage, int durability, boolean dualOptional) {
      this(damage, durability, dualOptional, -2.4F);
   }

   public FiskSwordItem(float damage, int durability, boolean dualOptional, float speed) {
      super(tier(durability), new Properties().attributes(createAttributes(tier(durability), damage, speed)));
      this.dualOptional = dualOptional;
   }

   public static Tier tier(int durability) {
      return new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, durability, 6.0F, 0.0F, 14, () -> Ingredient.EMPTY);
   }

   public boolean isDualOptional() {
      return this.dualOptional;
   }

   public Component getName(ItemStack stack) {
      return (Component)(this.dualOptional && Weapons.flag(stack, "Dual")
         ? Component.translatable(this.getDescriptionId(stack) + ".dual")
         : super.getName(stack));
   }

   public boolean onEntitySwing(ItemStack stack, LivingEntity entity, InteractionHand hand) {
      return false;
   }

   public static class Dual extends FiskSwordItem implements Weapons.DualOptional {
      public Dual(float damage, int durability) {
         super(damage, durability, true);
      }

      public Dual(float damage, int durability, float speed) {
         super(damage, durability, true, speed);
      }
   }
}
