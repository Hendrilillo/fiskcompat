package com.hendrilillo.fiskcompat.client;

import com.hendrilillo.fiskcompat.anim.AnimState;
import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.sound.HeroSounds;
import com.hendrilillo.fiskcompat.client.weapon.ArcheryClient;
import com.hendrilillo.fiskcompat.client.weapon.GunClient;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.hero.HeroTicker;
import com.hendrilillo.fiskcompat.net.Net;
import com.hendrilillo.fiskcompat.power.Attacks;
import com.hendrilillo.fiskcompat.power.Cosmic;
import com.hendrilillo.fiskcompat.power.Equipment;
import com.hendrilillo.fiskcompat.power.ModifierEntry;
import com.hendrilillo.fiskcompat.power.Size;
import com.hendrilillo.fiskcompat.power.SuperSpeed;
import com.hendrilillo.fiskcompat.power.Tentacles;
import com.hendrilillo.fiskcompat.power.WallCrawling;
import com.hendrilillo.fiskcompat.power.WebSwinging;
import com.hendrilillo.fiskcompat.power.modifier.ControlledFlight;
import com.hendrilillo.fiskcompat.power.modifier.LightningCast;
import com.hendrilillo.fiskcompat.power.modifier.Repulsor;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent.Post;
import net.neoforged.neoforge.client.event.ClientTickEvent.Pre;
import net.neoforged.neoforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.neoforged.neoforge.client.event.InputEvent.MouseScrollingEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ClientKeys {
   public static final String CATEGORY = "key.categories.fiskcompat";
   public static final KeyMapping[] ABILITIES = new KeyMapping[]{
      new KeyMapping("key.fiskcompat.ability1", Type.KEYSYM, 67, "key.categories.fiskcompat"),
      new KeyMapping("key.fiskcompat.ability2", Type.KEYSYM, 86, "key.categories.fiskcompat"),
      new KeyMapping("key.fiskcompat.ability3", Type.KEYSYM, 66, "key.categories.fiskcompat"),
      new KeyMapping("key.fiskcompat.ability4", Type.KEYSYM, 78, "key.categories.fiskcompat"),
      new KeyMapping("key.fiskcompat.ability5", Type.KEYSYM, 71, "key.categories.fiskcompat")
   };
   public static final KeyMapping MASK = new KeyMapping("key.fiskcompat.mask", Type.KEYSYM, 77, "key.categories.fiskcompat");
   public static final KeyMapping EQUIP = new KeyMapping("key.fiskcompat.equip", Type.KEYSYM, 342, "key.categories.fiskcompat");
   private static int held;
   private static int lastSent = -1;
   private static boolean prevJump;
   private static boolean prevAttack;
   private static long lastRepulsor = -1000L;
   private static long lastLightning = -1000L;

   private ClientKeys() {
   }

   public static void init() {
      HeroTicker.isLocalPlayer = p -> p == Minecraft.getInstance().player;
      HeroTicker.localKeys = () -> held;
      AnimState.isLocalPlayer = e -> e == Minecraft.getInstance().player;
      WallCrawling.sound = (e, m, t) -> HeroSounds.fireModifier(e, m, t);
   }

   @EventBusSubscriber(
      modid = "fiskcompat",
      bus = Bus.MOD,
      value = {Dist.CLIENT}
   )
   public static final class Registration {
      public Registration() {
      }

      @SubscribeEvent
      public static void register(RegisterKeyMappingsEvent event) {
         for (KeyMapping k : ClientKeys.ABILITIES) {
            event.register(k);
         }

         event.register(ClientKeys.MASK);
         event.register(ClientKeys.EQUIP);
         ClientKeys.init();
      }
   }

   @EventBusSubscriber(
      modid = "fiskcompat",
      value = {Dist.CLIENT}
   )
   public static final class Ticks {
      public Ticks() {
      }

      @SubscribeEvent
      public static void pre(Pre event) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            DataStore.snapshotAll(mc.level);
            if (!mc.isPaused()) {
               for (AbstractClientPlayer pl : mc.level.players()) {
                  WallCrawling.tick(pl);
               }

               AnimState.tickAll(mc.level);
            }

            LocalPlayer p = mc.player;
            if (p != null) {
               int now = 0;
               int pressed = 0;
               boolean gui = mc.screen != null;

               for (int i = 0; i < 5; i++) {
                  if (!gui && ClientKeys.ABILITIES[i].isDown()) {
                     now |= 1 << i;
                  }

                  while (ClientKeys.ABILITIES[i].consumeClick()) {
                     if (!gui) {
                        pressed |= 1 << i;
                     }
                  }
               }

               if (!gui && mc.options.keyUse.isDown()) {
                  now |= 32;
               }

               boolean attack = !gui && mc.options.keyAttack.isDown();
               if (attack) {
                  now |= 64;
               }

               if (attack && !ClientKeys.prevAttack) {
                  pressed |= 64;
               }

               ClientKeys.prevAttack = attack;
               boolean jump = !gui && mc.options.keyJump.isDown();
               if (jump) {
                  now |= 128;
               }

               if (!gui && ClientKeys.MASK.isDown()) {
                  now |= 256;
               }

               while (ClientKeys.MASK.consumeClick()) {
                  if (!gui) {
                     pressed |= 256;
                  }
               }

               while (ClientKeys.EQUIP.consumeClick()) {
                  if (!gui) {
                     // El servidor contesta siempre qué ha pasado (guardado, no cabe, falta el traje...)
                     PacketDistributor.sendToServer(new Net.Fire(2), new CustomPacketPayload[0]);
                  }
               }

               ClientKeys.held = now;
               ControlledFlight.setInput(
                  p, new ControlledFlight.Input(p.input.forwardImpulse, p.input.leftImpulse, jump, p.input.shiftKeyDown, jump && !ClientKeys.prevJump)
               );
               ClientKeys.prevJump = jump;
               if (pressed != 0) {
                  HeroTicker.onLocalKeysPressed(p, pressed);
               }

               if ((now & 32) != 0 && !tryRepulsor(p)) {
                  tryLightning(p);
               }

               if (now != ClientKeys.lastSent || pressed != 0) {
                  PacketDistributor.sendToServer(new Net.Keys(now, pressed), new CustomPacketPayload[0]);
                  ClientKeys.lastSent = now;
               }
            }
         }
      }

      private static boolean tryRepulsor(LocalPlayer p) {
         if (DataStore.get(p, "fiskheroes:aiming") instanceof Boolean b && b) {
            ActiveHero hero = ActiveHero.of(p);
            if (hero == null) {
               return false;
            }

            ModifierEntry m = hero.enabledModifier(JSEntity.of(p), "fiskheroes:repulsor_blast");
            if (m == null) {
               return false;
            }

            long now = p.level().getGameTime();
            if (now - ClientKeys.lastRepulsor < (long)Repulsor.cooldown(m)) {
               return true;
            }

            ClientKeys.lastRepulsor = now;
            PacketDistributor.sendToServer(new Net.Fire(0), new CustomPacketPayload[0]);
            return true;
         }

         return false;
      }

      private static void tryLightning(LocalPlayer p) {
         ModifierEntry m = LightningCast.usable(p);
         if (m != null) {
            long now = p.level().getGameTime();
            if (now - ClientKeys.lastLightning >= (long)LightningCast.cooldown(m)) {
               ClientKeys.lastLightning = now;
               PacketDistributor.sendToServer(new Net.Fire(1), new CustomPacketPayload[0]);
            }
         }
      }

      @SubscribeEvent
      public static void interaction(InteractionKeyMappingTriggered event) {
         LocalPlayer p = Minecraft.getInstance().player;
         if (p != null) {
            ActiveHero hero = ActiveHero.of(p);
            if (hero != null) {
               if (event.isUseItem() && event.getHand() == InteractionHand.MAIN_HAND && Equipment.active(p) != null && p.getMainHandItem().isEmpty()) {
                  if (Equipment.tryUseClient(p)) {
                     PacketDistributor.sendToServer(new Net.Fire(6), new CustomPacketPayload[0]);
                  }

                  event.setCanceled(true);
                  event.setSwingHand(false);
               } else if (event.isUseItem() && event.getHand() == InteractionHand.MAIN_HAND && WebSwinging.tryShootClient(p)) {
                  PacketDistributor.sendToServer(new Net.Fire(3), new CustomPacketPayload[0]);
                  if (!(Minecraft.getInstance().hitResult instanceof BlockHitResult bh) || bh.getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
                     event.setCanceled(true);
                     event.setSwingHand(false);
                  }
               } else {
                  if (event.isUseItem() && event.getHand() == InteractionHand.MAIN_HAND) {
                     HitResult hit;
                     boolean var10000;
                     label87: {
                        hit = Minecraft.getInstance().hitResult;
                        if (hit instanceof BlockHitResult bh && bh.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
                           var10000 = true;
                           break label87;
                        }

                        var10000 = false;
                     }

                     boolean onBlock = var10000;
                     if (Attacks.wantsRightClick(p, onBlock)) {
                        PacketDistributor.sendToServer(
                           new Attacks.Use(onBlock, onBlock ? ((BlockHitResult)hit).getBlockPos() : BlockPos.ZERO), new CustomPacketPayload[0]
                        );
                        event.setCanceled(true);
                        event.setSwingHand(true);
                        return;
                     }
                  }

                  boolean gun = event.getHand() == InteractionHand.MAIN_HAND && GunClient.firesWhileAiming(p.getMainHandItem());
                  if (!event.isUseItem() || gun || (!(DataStore.get(p, "fiskheroes:aiming") instanceof Boolean b) || !b) && LightningCast.usable(p) == null) {
                     if (event.isAttack() && hero.usesAttackKey(JSEntity.of(p))) {
                        event.setCanceled(true);
                        event.setSwingHand(false);
                     }
                  } else {
                     event.setCanceled(true);
                     event.setSwingHand(false);
                  }
               }
            }
         }
      }

      @SubscribeEvent
      public static void scroll(MouseScrollingEvent event) {
         LocalPlayer p = Minecraft.getInstance().player;
         if (p != null && Minecraft.getInstance().screen == null && event.getScrollDeltaY() != 0.0) {
            int dir = event.getScrollDeltaY() > 0.0 ? 1 : -1;
            if (ArcheryClient.scroll(p, dir)
               || GunClient.scroll(p, dir)
               || SuperSpeed.scroll(p, dir)
               || Size.scroll(p, dir)
               || Equipment.scroll(p, -dir)
               || Tentacles.scroll(p, dir)
               || WebSwinging.scroll(p, dir)
               || Cosmic.scrollGravity(p, dir)
               || Cosmic.scrollTelekinesis(p, dir)) {
               event.setCanceled(true);
            }
         }
      }

      @SubscribeEvent
      public static void post(Post event) {
         if (Minecraft.getInstance().getConnection() != null) {
            Map<String, Object> changes = Sync.drain();
            if (!changes.isEmpty()) {
               PacketDistributor.sendToServer(new Net.ClientData(changes), new CustomPacketPayload[0]);
            }
         }
      }
   }
}
