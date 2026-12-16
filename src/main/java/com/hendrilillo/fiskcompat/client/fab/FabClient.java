package com.hendrilillo.fiskcompat.client.fab;

import com.hendrilillo.fiskcompat.client.weapon.ArcheryClient;
import com.hendrilillo.fiskcompat.client.weapon.GunClient;
import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.content.SuitDatabaseBlock;
import com.hendrilillo.fiskcompat.content.SuitDriveItem;
import com.hendrilillo.fiskcompat.fab.Fab;
import com.hendrilillo.fiskcompat.fab.FabCondition;
import com.hendrilillo.fiskcompat.fab.FabData;
import com.hendrilillo.fiskcompat.fab.FabNode;
import com.hendrilillo.fiskcompat.fab.FabRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.ItemLike;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.EventBusSubscriber.Bus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterLayerDefinitions;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item;
import net.neoforged.neoforge.common.NeoForge;

@EventBusSubscriber(
   modid = "fiskcompat",
   bus = Bus.MOD,
   value = {Dist.CLIENT}
)
public final class FabClient {
   private FabClient() {
   }

   @SubscribeEvent
   public static void screens(RegisterMenuScreensEvent event) {
      event.register((MenuType)FiskContent.SUIT_FABRICATOR_MENU.get(), SuitFabricatorScreen::new);
      event.register((MenuType)FiskContent.ALLOY_SMELTERY_MENU.get(), AlloySmelteryScreen::new);
      event.register((MenuType)FiskContent.QUIVER_MENU.get(), ArcheryClient.QuiverScreen::new);
      event.register((MenuType)FiskContent.AMMO_BAG_MENU.get(), GunClient.AmmoBagScreen::new);
      event.register((MenuType)FiskContent.BULLET_PRESS_MENU.get(), GunClient.BulletPressScreen::new);
   }

   @SubscribeEvent
   public static void colors(Item event) {
      event.register(ArcheryClient::arrowColor, new ItemLike[]{(ItemLike)FiskContent.TRICK_ARROW_ITEM.get()});
   }

   @SubscribeEvent
   public static void renderers(RegisterRenderers event) {
      event.registerEntityRenderer((EntityType)FiskContent.CREETLE.get(), CreetleRenderer::new);
      event.registerEntityRenderer((EntityType)FiskContent.TRICK_ARROW.get(), ArcheryClient.TrickArrowRenderer::new);
   }

   @SubscribeEvent
   public static void layers(RegisterLayerDefinitions event) {
      event.registerLayerDefinition(CreetleRenderer.LAYER, CreetleRenderer::createLayer);
   }

   @SubscribeEvent
   public static void setup(FMLClientSetupEvent event) {
      event.enqueueWork(
         () -> {
            ItemProperties.register(
               (net.minecraft.world.item.Item)FiskContent.SUIT_DATA_DRIVE.get(),
               ResourceLocation.fromNamespaceAndPath("fiskcompat", "drive_color"),
               (stack, level, entity, seed) -> (float)SuitDriveItem.color(stack)
            );
            ItemProperties.register(
               (net.minecraft.world.item.Item)FiskContent.SUIT_DATA_DRIVE.get(),
               ResourceLocation.fromNamespaceAndPath("fiskcompat", "drive_active"),
               (stack, level, entity, seed) -> SuitDriveItem.suits(stack).isEmpty() ? 0.0F : 1.0F
            );
            ArcheryClient.setup();
            GunClient.setup();
         }
      );
      SuitDriveItem.SHIFT_DOWN = Screen::hasShiftDown;
      SuitDatabaseBlock.OPEN = (drive, pos) -> {
         SuitDatabaseOpen.open(pos);
         Minecraft.getInstance().setScreen((Screen)(drive ? new SuitDownloadScreen() : new SuitDatabaseScreen()));
      };
      Fab.onSync = () -> {
         if (Minecraft.getInstance().screen instanceof SuitDatabaseScreen s) {
            s.refresh();
         }
      };
      Fab.onObjective = (nodeId, key) -> {
         Minecraft mc = Minecraft.getInstance();
         FabNode node = FabRegistry.node(nodeId);
         if (node != null && mc.player != null) {
            FabCondition c = node.condition(key);
            mc.player
               .displayClientMessage(
                  Component.translatable("gui.fiskcompat.objective_complete", new Object[]{c == null ? key : c.displayDescription(), node.displayName()})
                     .withStyle(ChatFormatting.GREEN),
                  false
               );
            mc.player.playSound(SoundEvents.PLAYER_LEVELUP, 0.5F, 1.5F);
         }
      };
      NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> Fab.client = new FabData());
   }
}
