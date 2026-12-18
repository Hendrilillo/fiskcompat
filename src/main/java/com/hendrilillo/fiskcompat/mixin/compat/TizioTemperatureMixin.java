package com.hendrilillo.fiskcompat.mixin.compat;

import com.hendrilillo.fiskcompat.compat.SpaceSuits;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tizio's Space Project (opcional): marca cuándo Tizio está calculando la temperatura, para que los trajes que solo
 * protegen del frío (o un Iron Man con el casco abierto) no se congelen, aunque no den oxígeno.
 */
@Pseudo
@Mixin(targets = "tizio.dev.tsp.core.handlers.temperature.TemperatureManager", remap = false)
public abstract class TizioTemperatureMixin {
   @Inject(method = "tickTemperature", at = @At("HEAD"), require = 0)
   private static void fiskcompat$enter(CallbackInfo ci) {
      SpaceSuits.enterTemperature(true);
   }

   @Inject(method = "tickTemperature", at = @At("RETURN"), require = 0)
   private static void fiskcompat$exit(CallbackInfo ci) {
      SpaceSuits.enterTemperature(false);
   }
}
