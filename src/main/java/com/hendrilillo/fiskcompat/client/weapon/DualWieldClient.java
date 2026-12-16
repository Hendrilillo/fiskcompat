package com.hendrilillo.fiskcompat.client.weapon;

import com.hendrilillo.fiskcompat.content.weapon.Weapons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered;

@EventBusSubscriber(
   modid = "fiskcompat",
   value = {Dist.CLIENT}
)
public final class DualWieldClient {
   private static boolean nextLeft;

   private DualWieldClient() {
   }

   @SubscribeEvent
   public static void onAttack(InteractionKeyMappingTriggered event) {
      if (event.isAttack() && event.getHand() == InteractionHand.MAIN_HAND) {
         LocalPlayer p = Minecraft.getInstance().player;
         if (p != null && p.getOffhandItem().isEmpty() && Weapons.isDual(p.getMainHandItem())) {
            if (!p.swinging || p.swingTime < 0 || p.swingTime >= p.getCurrentSwingDuration() / 2) {
               if (nextLeft) {
                  event.setSwingHand(false);
                  p.swing(InteractionHand.OFF_HAND);
               }

               nextLeft = !nextLeft;
            }
         }
      }
   }
}
