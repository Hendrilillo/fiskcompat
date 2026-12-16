package com.hendrilillo.fiskcompat.mixin;

import com.hendrilillo.fiskcompat.power.SpiderEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({FoodData.class})
public abstract class FoodRegenMixin {
   @Unique
   private Player fiskcompat$player;

   public FoodRegenMixin() {
   }

   @Inject(
      method = {"tick"},
      at = {@At("HEAD")}
   )
   private void fiskcompat$head(Player player, CallbackInfo ci) {
      this.fiskcompat$player = player;
   }

   @ModifyConstant(
      method = {"tick"},
      constant = {@Constant(
         intValue = 10
      )}
   )
   private int fiskcompat$fast(int rate) {
      return SpiderEvents.healRate(this.fiskcompat$player, rate);
   }

   @ModifyConstant(
      method = {"tick"},
      constant = {@Constant(
         intValue = 80,
         ordinal = 0
      )}
   )
   private int fiskcompat$slow(int rate) {
      return SpiderEvents.healRate(this.fiskcompat$player, rate);
   }
}
