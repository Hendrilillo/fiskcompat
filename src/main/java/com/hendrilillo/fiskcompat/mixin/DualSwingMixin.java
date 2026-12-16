package com.hendrilillo.fiskcompat.mixin;

import com.hendrilillo.fiskcompat.content.weapon.Weapons;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LivingEntity.class})
public abstract class DualSwingMixin {
   public DualSwingMixin() {
   }

   @Inject(
      method = {"swing(Lnet/minecraft/world/InteractionHand;Z)V"},
      at = {@At("HEAD")},
      require = 0
   )
   private void fiskcompat$dualSwing(InteractionHand hand, boolean updateSelf, CallbackInfo ci) {
      LivingEntity self = (LivingEntity)(Object)this;
      if (hand == InteractionHand.OFF_HAND && self.getOffhandItem().isEmpty()) {
         ItemStack main = self.getMainHandItem();
         if (Weapons.isDual(main)) {
            main.getItem().onEntitySwing(main, self, InteractionHand.OFF_HAND);
         }
      }
   }
}
