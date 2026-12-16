package com.hendrilillo.fiskcompat.mixin;

import com.hendrilillo.fiskcompat.content.weapon.Weapons;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({ItemInHandLayer.class})
public abstract class DualOffhandLayerMixin {
   public DualOffhandLayerMixin() {
   }

   @Redirect(
      method = {"render"},
      require = 0,
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/LivingEntity;getOffhandItem()Lnet/minecraft/world/item/ItemStack;"
      )
   )
   private ItemStack fiskcompat$dualOffhand(LivingEntity e) {
      return Weapons.visualOffhand(e);
   }
}
