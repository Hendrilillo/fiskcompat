package com.hendrilillo.fiskcompat.client.weapon;

import com.hendrilillo.fiskcompat.api.JSEntity;
import com.hendrilillo.fiskcompat.client.fiskmodel.FiskVM;
import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.content.weapon.archery.CompoundBowItem;
import com.hendrilillo.fiskcompat.content.weapon.archery.QuiverItem;
import com.hendrilillo.fiskcompat.content.weapon.archery.QuiverMenu;
import com.hendrilillo.fiskcompat.content.weapon.archery.Quivers;
import com.hendrilillo.fiskcompat.content.weapon.archery.TrickArrowEntity;
import com.hendrilillo.fiskcompat.content.weapon.archery.TrickArrowItem;
import com.hendrilillo.fiskcompat.data.DataStore;
import com.hendrilillo.fiskcompat.data.Sync;
import com.hendrilillo.fiskcompat.hero.ActiveHero;
import com.hendrilillo.fiskcompat.hero.HeroTicker;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;

public final class ArcheryClient {
   private static final String ARROW_RENDERER = "com/fiskmods/heroes/client/render/arrow/ArrowRenderer";
   private static FiskVM.Obj renderTrickArrow;

   private ArcheryClient() {
   }

   public static void setup() {
      ItemProperties.register(
         (Item)FiskContent.TRICK_ARROW_ITEM.get(),
         ResourceLocation.fromNamespaceAndPath("fiskcompat", "arrow_type"),
         (s, l, e, seed) -> (float)TrickArrowItem.type(s).id
      );
      ItemProperties.register(
         (Item)FiskContent.QUIVER.get(), ResourceLocation.fromNamespaceAndPath("fiskcompat", "auto"), (s, l, e, seed) -> QuiverItem.isAuto(s) ? 1.0F : 0.0F
      );
   }

   public static int arrowColor(ItemStack s, int layer) {
      if (layer != 1) {
         return -1;
      } else {
         RegistryAccess reg = Minecraft.getInstance().level == null ? null : Minecraft.getInstance().level.registryAccess();
         ItemStack pot = TrickArrowItem.attached(s, reg);
         PotionContents pc = (PotionContents)pot.get(DataComponents.POTION_CONTENTS);
         return pc == null ? -13083194 : 0xFF000000 | pc.getColor();
      }
   }

   static void ensureArrowRenderers(FiskHost h) {
      if (FiskVM.getStatic("com/fiskmods/heroes/client/render/arrow/ArrowRenderer", "REGISTRY") instanceof FiskVM.Registry r && r.map.size() > 3) {
         return;
      }

      FiskVM.callOn(null, "com/fiskmods/heroes/client/render/arrow/ArrowRendererManager", "register", "()V", h);
   }

   public static void renderQuiver(LivingEntity e, HumanoidModel<?> model, PoseStack pose, MultiBufferSource buffers, int light) {
      if (e instanceof Player p) {
         ItemStack q = Quivers.equipped(p);
         if (!q.isEmpty() && !(p.getMainHandItem().getItem() instanceof QuiverItem)) {
            FiskHost h = new FiskHost(pose, buffers, light, q, p);
            h.biped = model;
            pose.pushPose();

            try {
               ensureArrowRenderers(h);
               if (FiskVM.getStatic("com/fiskmods/heroes/client/render/equipment/QuiverRenderer", "INSTANCE") instanceof FiskVM.Obj o) {
                  Object iter = ActiveHero.of(p) == null ? FiskVM.NULL : FiskVM.Token.of("ITER");
                  FiskVM.callOn(
                     o,
                     null,
                     "render",
                     "(Lnet/minecraft/entity/player/EntityPlayer;Lcom/fiskmods/heroes/common/hero/HeroIteration;Lnet/minecraft/client/model/ModelBiped;Lcom/fiskmods/heroes/client/render/equipment/RenderEquipmentEvent;F)V",
                     h,
                     p,
                     iter,
                     FiskVM.Token.of("BIPED"),
                     FiskVM.NULL,
                     h.pt
                  );
               }
            } catch (Throwable var14) {
               FiskVM.report("carcaj", var14);
            } finally {
               h.popAll(0);
               pose.popPose();
            }
         }
      }
   }

   public static boolean scroll(Player p, int dir) {
      if (p.getMainHandItem().getItem() instanceof CompoundBowItem && !Quivers.equipped(p).isEmpty()) {
         ActiveHero hero = ActiveHero.of(p);
         if (hero == null || hero.enabledModifier(JSEntity.of(p), "fiskheroes:archery") == null) {
            return false;
         } else if (!hero.isKeyPressed(JSEntity.of(p), p, "QUIVER_CYCLE", HeroTicker.localKeys.getAsInt())) {
            return false;
         } else {
            byte v = (byte)Math.floorMod(Quivers.selected(p) - dir, 5);
            DataStore.set(p, "fiskheroes:selected_arrow", v);
            Sync.setLocal(p, "fiskheroes:selected_arrow", v);
            return true;
         }
      } else {
         return false;
      }
   }

   public static final class QuiverScreen extends AbstractContainerScreen<QuiverMenu> {
      private static final ResourceLocation BG = ResourceLocation.withDefaultNamespace("textures/gui/container/hopper.png");

      public QuiverScreen(QuiverMenu menu, Inventory inv, Component title) {
         super(menu, inv, title);
         this.imageHeight = 133;
         this.inventoryLabelY = this.imageHeight - 94;
      }

      public void render(GuiGraphics g, int mx, int my, float pt) {
         super.render(g, mx, my, pt);
         this.renderTooltip(g, mx, my);
      }

      protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
         g.blit(BG, (this.width - this.imageWidth) / 2, (this.height - this.imageHeight) / 2, 0, 0, this.imageWidth, this.imageHeight);
      }
   }

   public static final class TrickArrowRenderer extends EntityRenderer<TrickArrowEntity> {
      public TrickArrowRenderer(Context ctx) {
         super(ctx);
      }

      public void render(TrickArrowEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
         FiskHost h = new FiskHost(pose, buffers, light, ItemStack.EMPTY, e.getOwner() instanceof LivingEntity le ? le : null);

         try {
            ArcheryClient.ensureArrowRenderers(h);
            if (ArcheryClient.renderTrickArrow == null
               || ArcheryClient.renderTrickArrow.cls != FiskVM.classNode("com/fiskmods/heroes/client/render/entity/projectile/RenderTrickArrow")) {
               ArcheryClient.renderTrickArrow = FiskVM.instantiate("com/fiskmods/heroes/client/render/entity/projectile/RenderTrickArrow");
            }

            if (ArcheryClient.renderTrickArrow == null) {
               return;
            }

            pose.pushPose();
            FiskVM.callOn(
               ArcheryClient.renderTrickArrow,
               null,
               "renderArrow",
               "(Lcom/fiskmods/heroes/common/entity/arrow/EntityTrickArrow;DDDFF)V",
               h,
               e,
               0.0,
               0.0,
               0.0,
               yaw,
               pt
            );
            h.popAll(0);
            pose.popPose();
         } catch (Throwable var10) {
            FiskVM.report("flecha", var10);
         }

         super.render(e, yaw, pt, pose, buffers, light);
      }

      public ResourceLocation getTextureLocation(TrickArrowEntity e) {
         return ResourceLocation.fromNamespaceAndPath("fiskheroes", "textures/heroes/arrow/arrow.png");
      }
   }
}
