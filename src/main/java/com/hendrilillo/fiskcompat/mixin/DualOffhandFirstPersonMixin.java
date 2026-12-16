package com.hendrilillo.fiskcompat.mixin;

import com.hendrilillo.fiskcompat.content.weapon.Weapons;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({ItemInHandRenderer.class})
public abstract class DualOffhandFirstPersonMixin {
   public DualOffhandFirstPersonMixin() {
   }

   @Redirect(
      method = {"tick"},
      require = 0,
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/player/LocalPlayer;getOffhandItem()Lnet/minecraft/world/item/ItemStack;"
      )
   )
   private ItemStack fiskcompat$dualOffhand(LocalPlayer p) {
      return Weapons.visualOffhand(p);
   }
}
