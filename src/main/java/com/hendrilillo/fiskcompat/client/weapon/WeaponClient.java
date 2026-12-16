package com.hendrilillo.fiskcompat.client.weapon;

import com.hendrilillo.fiskcompat.client.fab.SuitFabricatorRenderer;
import com.hendrilillo.fiskcompat.content.FiskContent;
import com.hendrilillo.fiskcompat.content.SuitFabricatorBlock;
import com.hendrilillo.fiskcompat.content.weapon.gun.BulletPressBlock;
import com.hendrilillo.fiskcompat.entity.ModEntities;
import com.hendrilillo.fiskcompat.entity.ThrownShieldEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

public final class WeaponClient {
   private static BlockEntityWithoutLevelRenderer bewlr;

   private WeaponClient() {
   }

   public static List<Supplier<? extends Item>> items() {
      return List.of(
         FiskContent.CAPTAIN_AMERICAS_SHIELD,
         FiskContent.KATANA,
         FiskContent.CHOKUTO,
         FiskContent.SCIMITAR,
         FiskContent.TACTICAL_TONFA,
         FiskContent.BO_STAFF,
         FiskContent.RUPTURES_SCYTHE,
         FiskContent.COMPOUND_BOW,
         FiskContent.DESERT_EAGLE,
         FiskContent.BERETTA_93R,
         FiskContent.RIP_HUNTERS_GUN,
         FiskContent.CHRONOS_RIFLE,
         FiskContent.COLD_GUN,
         FiskContent.HEAT_GUN,
         FiskContent.GRAPPLING_GUN
      );
   }

   public static void registerExtensions(RegisterClientExtensionsEvent event) {
      IClientItemExtensions ext = new IClientItemExtensions() {
         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (WeaponClient.bewlr == null) {
               Minecraft mc = Minecraft.getInstance();
               WeaponClient.bewlr = new BlockEntityWithoutLevelRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels()) {
                  public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
                     FiskItemRenderer.render(stack, ctx, pose, buffers, light, overlay);
                  }
               };
            }

            return WeaponClient.bewlr;
         }

         public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack, float pt, float equip, float swing) {
            return FiskItemRenderer.firstPersonTransform(pose, player, arm, stack, pt, equip, swing);
         }
      };
      event.registerItem(ext, items().stream().map(Supplier::get).toArray(Item[]::new));
      event.registerItem(new IClientItemExtensions() {
         private BlockEntityWithoutLevelRenderer press;

         public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            if (this.press == null) {
               Minecraft mc = Minecraft.getInstance();
               this.press = new BlockEntityWithoutLevelRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels()) {
                  public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
                     GunClient.renderPressItem(pose, buffers, light, overlay);
                  }
               };
            }

            return this.press;
         }
      }, new Item[]{((BulletPressBlock)FiskContent.BULLET_PRESS.get()).asItem()});

      for (final boolean cosmic : new boolean[]{false, true}) {
         event.registerItem(
            new IClientItemExtensions() {
               private BlockEntityWithoutLevelRenderer r;

               public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                  if (this.r == null) {
                     Minecraft mc = Minecraft.getInstance();
                     this.r = new BlockEntityWithoutLevelRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels()) {
                        public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
                           pose.pushPose();
                           pose.translate(0.5, 0.5, 0.5);
                           float s = 0.65F;
                           pose.scale(s, s, s);
                           if (ctx != ItemDisplayContext.GUI
                              && ctx != ItemDisplayContext.GROUND
                              && ctx != ItemDisplayContext.FIXED
                              && ctx != ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                              && ctx != ItemDisplayContext.FIRST_PERSON_LEFT_HAND) {
                              pose.mulPose(Axis.YP.rotationDegrees(180.0F));
                           } else {
                              pose.translate(0.5, 0.0, 0.0);
                              pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
                           }

                           pose.scale(1.0F, -1.0F, -1.0F);
                           pose.mulPose(Axis.YP.rotationDegrees(180.0F));
                           SuitFabricatorRenderer.renderModel(cosmic, pose, buffers, light);
                           pose.popPose();
                        }
                     };
                  }

                  return this.r;
               }
            },
            new Item[]{((SuitFabricatorBlock)(cosmic ? FiskContent.COSMIC_SUIT_FABRICATOR : FiskContent.SUIT_FABRICATOR).get()).asItem()}
         );
      }
   }

   public static void registerRenderers(RegisterRenderers event) {
      event.registerEntityRenderer((EntityType)ModEntities.THROWN_SHIELD.get(), WeaponClient.ThrownShieldRenderer::new);
      event.registerBlockEntityRenderer((BlockEntityType)FiskContent.BULLET_PRESS_BE.get(), GunClient.BulletPressRenderer::new);
      event.registerBlockEntityRenderer((BlockEntityType)FiskContent.SUIT_FABRICATOR_BE.get(), SuitFabricatorRenderer::new);
      event.registerEntityRenderer((EntityType)FiskContent.GRAPPLING_HOOK.get(), GunClient.GrapplingHookRenderer::new);
      event.registerEntityRenderer((EntityType)FiskContent.BLADE.get(), GadgetRenderers.Blade::new);
      event.registerEntityRenderer((EntityType)FiskContent.THROWN_GADGET.get(), GadgetRenderers.Thrown::new);
   }

   static final class FiskItemRendererTextures {
      static final ResourceLocation SHIELD = ResourceLocation.fromNamespaceAndPath("fiskheroes", "textures/models/captain_americas_shield.png");

      FiskItemRendererTextures() {
      }
   }

   static final class ThrownShieldRenderer extends EntityRenderer<ThrownShieldEntity> {
      ThrownShieldRenderer(Context ctx) {
         super(ctx);
      }

      public void render(ThrownShieldEntity e, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
         pose.pushPose();
         pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(pt, e.yRotO, e.getYRot()) - 90.0F));
         pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(pt, e.xRotO, e.getXRot())));
         pose.mulPose(Axis.XP.rotationDegrees(180.0F));
         pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(pt, e.prevSpinTime, e.spinTime) * 32.0F));
         FiskItemRenderer.renderThrownShield(e, pose, buffers, light);
         pose.popPose();
         super.render(e, yaw, pt, pose, buffers, light);
      }

      public ResourceLocation getTextureLocation(ThrownShieldEntity e) {
         return WeaponClient.FiskItemRendererTextures.SHIELD;
      }
   }
}
