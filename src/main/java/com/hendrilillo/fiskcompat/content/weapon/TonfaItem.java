package com.hendrilillo.fiskcompat.content.weapon;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public class TonfaItem extends FiskSwordItem.Dual {
   public TonfaItem() {
      super(5.0F, 600, -2.0F);
   }

   @Override
   public boolean onEntitySwing(ItemStack stack, LivingEntity entity, InteractionHand hand) {
      if (!entity.level().isClientSide) {
         Weapons.flipTonfa(entity, hand == InteractionHand.OFF_HAND);
      }

      return false;
   }
}
