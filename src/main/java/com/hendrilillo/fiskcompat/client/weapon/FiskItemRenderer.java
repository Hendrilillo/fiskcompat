package com.hendrilillo.fiskcompat.client.weapon;

import com.hendrilillo.fiskcompat.client.fiskmodel.FiskVM;
import com.hendrilillo.fiskcompat.entity.ThrownShieldEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;

public final class FiskItemRenderer {
   public static LivingEntity holder;
   private static final String W = "com/fiskmods/heroes/client/render/item/weapon/";
   private static final String I = "com/fiskmods/heroes/client/render/item/";
   private static final Map<String, FiskItemRenderer.Spec> SPECS = new HashMap<>();
   private static final String TYPE_DESC = "Lnet/minecraftforge/client/IItemRenderer$ItemRenderType;";
   private static final String RENDER_DESC = "(Lnet/minecraftforge/client/IItemRenderer$ItemRenderType;Lnet/minecraft/item/ItemStack;[Ljava/lang/Object;)V";
   private static final String HELPER_DESC = "(Lnet/minecraftforge/client/IItemRenderer$ItemRenderType;Lnet/minecraft/item/ItemStack;Lnet/minecraftforge/client/IItemRenderer$ItemRendererHelper;)Z";
   public static final ModelResourceLocation BOW_ICON = ModelResourceLocation.standalone(
      ResourceLocation.fromNamespaceAndPath("fiskheroes", "item/compound_bow_icon")
   );

   private FiskItemRenderer() {
   }

   public static FiskItemRenderer.Spec spec(Item item) {
      ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
      return id.getNamespace().equals("fiskheroes") ? SPECS.get(id.getPath()) : null;
   }

   public static boolean handles(Item item) {
      return spec(item) != null;
   }

   private static FiskVM.Obj renderer(FiskItemRenderer.Spec s) {
      return FiskVM.getStatic(s.owner(), s.field()) instanceof FiskVM.Obj o ? o : null;
   }

   static FiskVM.Token type(String name) {
      return FiskVM.Token.of("TYPE." + name);
   }

   static FiskVM.Token helper(String name) {
      return FiskVM.Token.of("HELPER." + name);
   }

   static float partialTick() {
      return Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
   }

   public static boolean firstPersonTransform(PoseStack pose, LivingEntity player, HumanoidArm arm, ItemStack stack, float pt, float equip, float swing) {
      int i = arm == HumanoidArm.RIGHT ? 1 : -1;
      float f6 = Mth.sin(swing * (float) Math.PI);
      float f7 = Mth.sin(Mth.sqrt(swing) * (float) Math.PI);
      boolean using = player.isUsingItem() && player.getUseItemRemainingTicks() > 0 && player.getUsedItemHand() == handOf(player, arm);
      if (!using) {
         pose.translate((float)i * -f7 * 0.4F, Mth.sin(Mth.sqrt(swing) * (float) Math.PI * 2.0F) * 0.2F, -f6 * 0.2F);
      }

      pose.translate((float)i * 0.56F, -0.52F - equip * 0.6F, -0.72F);
      pose.mulPose(Axis.YP.rotationDegrees((float)(i * 45)));
      float g6 = Mth.sin(swing * swing * (float) Math.PI);
      pose.mulPose(Axis.YP.rotationDegrees((float)i * -g6 * 20.0F));
      pose.mulPose(Axis.ZP.rotationDegrees((float)i * -f7 * 20.0F));
      pose.mulPose(Axis.XP.rotationDegrees(-f7 * 80.0F));
      pose.scale(0.4F, 0.4F, 0.4F);
      if (using && stack.getUseAnimation() == UseAnim.BOW) {
         pose.mulPose(Axis.ZP.rotationDegrees((float)(i * -18)));
         pose.mulPose(Axis.YP.rotationDegrees((float)(i * -12)));
         pose.mulPose(Axis.XP.rotationDegrees(-8.0F));
         pose.translate((float)i * -0.9F, 0.2F, 0.0F);
         float f10 = (float)stack.getUseDuration(player) - ((float)player.getUseItemRemainingTicks() - pt + 1.0F);
         float f11 = f10 / 20.0F;
         f11 = Math.min((f11 * f11 + f11 * 2.0F) / 3.0F, 1.0F);
         if (f11 > 0.1F) {
            pose.translate(0.0F, Mth.sin((f10 - 0.1F) * 1.3F) * 0.01F * (f11 - 0.1F), 0.0F);
         }

         pose.translate(0.0F, 0.0F, f11 * 0.1F);
         pose.mulPose(Axis.ZP.rotationDegrees((float)(i * -335)));
         pose.mulPose(Axis.YP.rotationDegrees((float)(i * -50)));
         pose.translate(0.0F, 0.5F, 0.0F);
         pose.scale(1.0F, 1.0F, 1.0F + f11 * 0.2F);
         pose.translate(0.0F, -0.5F, 0.0F);
         pose.mulPose(Axis.YP.rotationDegrees((float)(i * 50)));
         pose.mulPose(Axis.ZP.rotationDegrees((float)(i * 335)));
      }

      if (using && stack.getUseAnimation() == UseAnim.BLOCK) {
         pose.translate((float)i * -0.5F, 0.2F, 0.0F);
         pose.mulPose(Axis.YP.rotationDegrees((float)(i * 30)));
         pose.mulPose(Axis.XP.rotationDegrees(-80.0F));
         pose.mulPose(Axis.YP.rotationDegrees((float)(i * 60)));
      }

      return true;
   }

   private static InteractionHand handOf(LivingEntity e, HumanoidArm arm) {
      return arm == e.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
   }

   private static boolean inHand(ItemDisplayContext ctx) {
      return ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
         || ctx == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
         || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
         || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
   }

   public static void render(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
      FiskItemRenderer.Spec spec = spec(stack.getItem());
      if (spec != null && spec.owner().endsWith("RenderItemCompoundBow") && !inHand(ctx)) {
         BakedModel model = Minecraft.getInstance().getModelManager().getModel(BOW_ICON);
         pose.pushPose();
         pose.translate(0.5F, 0.5F, 0.5F);
         Minecraft.getInstance().getItemRenderer().render(stack, ctx, false, pose, buffers, light, overlay, model);
         pose.popPose();
      } else {
         FiskVM.Obj r = spec == null ? null : renderer(spec);
         if (r != null) {
            Minecraft mc = Minecraft.getInstance();
            LivingEntity entity = holder;
            boolean left = ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
            if (entity != null
               && (
                  ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                     || ctx == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                     || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
                     || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
               )) {
               left = ctx == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
            }

            FiskHost h = new FiskHost(pose, buffers, light, stack, entity);
            h.overlay = overlay;
            pose.pushPose();

            try {
               pose.translate(0.5F, 0.5F, 0.5F);
               switch (ctx) {
                  case GUI:
                     h.entity = mc.player;
                     pose.translate(-0.5F, 0.5F, 0.0F);
                     pose.scale(0.0625F, -0.0625F, 0.0625F);
                     FiskVM.Token tx = type("INVENTORY");
                     if (helper(h, r, tx, stack, "INVENTORY_BLOCK")) {
                        pose.translate(-2.0F, 3.0F, 0.0F);
                        pose.scale(10.0F, 10.0F, 10.0F);
                        pose.translate(1.0F, 0.5F, 1.0F);
                        pose.scale(1.0F, 1.0F, -1.0F);
                        pose.mulPose(Axis.XP.rotationDegrees(210.0F));
                        pose.mulPose(Axis.YP.rotationDegrees(45.0F));
                        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
                     } else {
                        h.lighting = false;
                     }

                     call(h, r, tx, stack, FiskVM.NULL);
                     break;
                  case FIRST_PERSON_RIGHT_HAND:
                  case FIRST_PERSON_LEFT_HAND:
                     FiskVM.Token tx_175 = type(left ? "EQUIPPED_FIRST_PERSON_OFFHAND" : "EQUIPPED_FIRST_PERSON");
                     if (left) {
                        h.offhand = true;
                     }

                     forgeEquipped(h, r, tx_175, stack);
                     call(h, r, tx_175, stack, FiskVM.NULL, entity == null ? FiskVM.NULL : entity);
                     break;
                  case THIRD_PERSON_RIGHT_HAND:
                  case THIRD_PERSON_LEFT_HAND:
                     pose.translate(left ? 0.0625F : -0.0625F, -0.125F, 0.625F);
                     pose.mulPose(Axis.YP.rotationDegrees(-180.0F));
                     pose.mulPose(Axis.XP.rotationDegrees(90.0F));
                     if (left) {
                        h.offhand = true;
                        pose.translate(0.0625F, 0.4375F, 0.0625F);
                        if (helper(h, r, type("EQUIPPED"), stack, "BLOCK_3D")) {
                           pose.translate(0.0F, 0.1875F, -0.3125F);
                           pose.mulPose(Axis.XP.rotationDegrees(20.0F));
                           pose.mulPose(Axis.YP.rotationDegrees(-45.0F));
                           pose.scale(-0.375F, -0.375F, 0.375F);
                        } else if (spec.full3D()) {
                           pose.translate(0.0F, 0.1875F, 0.0F);
                           pose.scale(0.625F, -0.625F, 0.625F);
                           pose.mulPose(Axis.XP.rotationDegrees(-100.0F));
                           pose.mulPose(Axis.YP.rotationDegrees(-45.0F));
                        } else {
                           pose.translate(-0.25F, 0.1875F, -0.1875F);
                           pose.scale(0.375F, 0.375F, 0.375F);
                           pose.mulPose(Axis.ZP.rotationDegrees(-60.0F));
                           pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
                           pose.mulPose(Axis.ZP.rotationDegrees(-20.0F));
                        }

                        FiskVM.Token tx_209 = type("EQUIPPED_OFFHAND");
                        forgeEquipped(h, r, tx_209, stack);
                        call(h, r, tx_209, stack, FiskVM.NULL, entity == null ? FiskVM.NULL : entity);
                     } else {
                        pose.translate(-0.0625F, 0.4375F, 0.0625F);
                        if (spec.full3D()) {
                           if (entity != null && entity.isUsingItem() && stack.getUseAnimation() == UseAnim.BLOCK) {
                              pose.translate(0.05F, 0.0F, -0.1F);
                              pose.mulPose(Axis.YP.rotationDegrees(-50.0F));
                              pose.mulPose(Axis.XP.rotationDegrees(-10.0F));
                              pose.mulPose(Axis.ZP.rotationDegrees(-60.0F));
                           }

                           pose.translate(0.0F, 0.1875F, 0.0F);
                           pose.scale(0.625F, -0.625F, 0.625F);
                           pose.mulPose(Axis.XP.rotationDegrees(-100.0F));
                           pose.mulPose(Axis.YP.rotationDegrees(45.0F));
                        } else {
                           pose.translate(0.25F, 0.1875F, -0.1875F);
                           pose.scale(0.375F, 0.375F, 0.375F);
                           pose.mulPose(Axis.ZP.rotationDegrees(60.0F));
                           pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
                           pose.mulPose(Axis.ZP.rotationDegrees(20.0F));
                        }

                        FiskVM.Token tx_234 = type("EQUIPPED");
                        forgeEquipped(h, r, tx_234, stack);
                        call(h, r, tx_234, stack, FiskVM.NULL, entity == null ? FiskVM.NULL : entity);
                     }
                     break;
                  case GROUND:
                  case FIXED:
                  case HEAD:
                     FiskVM.Token t = type("ENTITY");
                     if (ctx == ItemDisplayContext.FIXED) {
                        pose.scale(2.0F, 2.0F, 2.0F);
                        pose.scale(1.25F, 1.25F, 1.25F);
                        pose.translate(0.0F, 0.05F, 0.0F);
                        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
                     } else {
                        pose.translate(0.0F, -0.25F, 0.0F);
                     }

                     if (helper(h, r, t, stack, "BLOCK_3D")) {
                        pose.scale(0.25F, 0.25F, 0.25F);
                     }

                     call(h, r, t, stack, FiskVM.NULL, FiskVM.NULL);
               }
            } catch (Throwable var16) {
               FiskVM.report("render " + spec.owner(), var16);
            } finally {
               h.popAll(0);
               pose.popPose();
            }
         }
      }
   }

   public static void renderOnSuit(LivingEntity entity, ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light) {
      FiskItemRenderer.Spec spec = spec(stack.getItem());
      FiskVM.Obj r = spec == null ? null : renderer(spec);
      if (r != null) {
         FiskHost h = new FiskHost(pose, buffers, light, stack, entity);
         pose.pushPose();

         try {
            FiskVM.Token t = type("EQUIPPED_SUIT");
            call(h, r, t, stack, FiskVM.NULL, entity);
         } catch (Throwable var12) {
            FiskVM.report("suit " + spec.owner(), var12);
         } finally {
            h.popAll(0);
            pose.popPose();
         }
      }
   }

   public static void renderThrownShield(ThrownShieldEntity e, PoseStack pose, MultiBufferSource buffers, int light) {
      ItemStack stack = e.getShieldItem();
      LivingEntity owner = e.getOwner() instanceof LivingEntity le ? le : null;
      FiskHost h = new FiskHost(pose, buffers, light, stack, owner);
      FiskItemRenderer.TexPair pair = WeaponLivery.find(owner, "SHIELD");
      if (pair == null) {
         pair = new FiskItemRenderer.TexPair(ResourceLocation.fromNamespaceAndPath("fiskheroes", "textures/models/captain_americas_shield.png"), null);
      }

      pose.pushPose();

      try {
         FiskVM.callOn(
            null,
            "com/fiskmods/heroes/client/render/item/weapon/RenderItemCapsShield",
            "render",
            "(Lnet/minecraft/item/ItemStack;Lcom/fiskmods/heroes/client/render/TexturePair;Z)V",
            h,
            stack,
            pair,
            0
         );
      } finally {
         h.popAll(0);
         pose.popPose();
      }
   }

   private static boolean helper(FiskHost h, FiskVM.Obj r, FiskVM.Token type, ItemStack stack, String helper) {
      Object v = FiskVM.callOn(
         r,
         null,
         "shouldUseRenderHelper",
         "(Lnet/minecraftforge/client/IItemRenderer$ItemRenderType;Lnet/minecraft/item/ItemStack;Lnet/minecraftforge/client/IItemRenderer$ItemRendererHelper;)Z",
         h,
         type,
         stack,
         helper(helper)
      );
      if (FiskVM.NULL != v && v instanceof Number n && n.intValue() != 0) {
         return true;
      }

      return false;
   }

   private static void forgeEquipped(FiskHost h, FiskVM.Obj r, FiskVM.Token type, ItemStack stack) {
      PoseStack pose = h.pose;
      if (helper(h, r, type, stack, "EQUIPPED_BLOCK")) {
         pose.translate(-0.5F, -0.5F, -0.5F);
      } else {
         pose.translate(0.0F, -0.3F, 0.0F);
         pose.scale(1.5F, 1.5F, 1.5F);
         pose.mulPose(Axis.YP.rotationDegrees(50.0F));
         pose.mulPose(Axis.ZP.rotationDegrees(335.0F));
         pose.translate(-0.9375F, -0.0625F, 0.0F);
      }
   }

   private static void call(FiskHost h, FiskVM.Obj r, FiskVM.Token type, ItemStack stack, Object... data) {
      FiskVM.callOn(
         r,
         null,
         "renderItem",
         "(Lnet/minecraftforge/client/IItemRenderer$ItemRenderType;Lnet/minecraft/item/ItemStack;[Ljava/lang/Object;)V",
         h,
         type,
         stack,
         data
      );
   }

   static {
      SPECS.put("captain_americas_shield", new FiskItemRenderer.Spec("com/fiskmods/heroes/client/render/item/weapon/RenderItemCapsShield", "INSTANCE", false));
      SPECS.put("katana", new FiskItemRenderer.Spec("com/fiskmods/heroes/client/render/item/weapon/RenderItemSword", "KATANA", true));
      SPECS.put("chokuto", new FiskItemRenderer.Spec("com/fiskmods/heroes/client/render/item/weapon/RenderItemSword", "CHOKUTO", true));
      SPECS.put("scimitar", new FiskItemRenderer.Spec("com/fiskmods/heroes/client/render/item/weapon/RenderItemScimitar", "INSTANCE", true));
      SPECS.put("tactical_tonfa", new FiskItemRenderer.Spec("com/fiskmods/heroes/client/render/item/weapon/RenderItemTonfa", "INSTANCE", false));
      SPECS.put("bo_staff", new FiskItemRenderer.Spec("com/fiskmods/heroes/client/render/item/weapon/RenderItemBoStaff", "INSTANCE", true));
      SPECS.put("ruptures_scythe", new FiskItemRenderer.Spec("com/fiskmods/heroes/client/render/item/weapon/RenderItemRuptureScythe", "INSTANCE", true));
      SPECS.put("cold_gun", new FiskItemRenderer.Spec("com/fiskmods/heroes/client/render/item/weapon/RenderItemColdGun", "INSTANCE", false));
      SPECS.put("heat_gun", new FiskItemRenderer.Spec("com/fiskmods/heroes/client/render/item/weapon/RenderItemHeatGun", "INSTANCE", false));
      SPECS.put("rip_hunters_gun", new FiskItemRenderer.Spec("com/fiskmods/heroes/client/render/item/weapon/RenderItemRipHuntersGun", "INSTANCE", false));
      SPECS.put("chronos_rifle", new FiskItemRenderer.Spec("com/fiskmods/heroes/client/render/item/weapon/RenderItemChronosRifle", "INSTANCE", false));
      SPECS.put("grappling_gun", new FiskItemRenderer.Spec("com/fiskmods/heroes/client/render/item/weapon/RenderItemGrapplingGun", "INSTANCE", false));
      SPECS.put("desert_eagle", new FiskItemRenderer.Spec("com/fiskmods/heroes/client/render/item/weapon/RenderItemDesertEagle", "INSTANCE", false));
      SPECS.put("beretta_93r", new FiskItemRenderer.Spec("com/fiskmods/heroes/client/render/item/weapon/RenderItemBeretta93R", "INSTANCE", false));
      SPECS.put("compound_bow", new FiskItemRenderer.Spec("com/fiskmods/heroes/client/render/item/weapon/RenderItemCompoundBow", "INSTANCE", false));
      SPECS.put("bullet", new FiskItemRenderer.Spec("com/fiskmods/heroes/client/render/item/RenderItemSmall", "BULLET", false));
   }

   public static record Spec(String owner, String field, boolean full3D) {
   }

   public static record TexPair(ResourceLocation tex, ResourceLocation lights, int lightColor) {
      public TexPair(ResourceLocation tex, ResourceLocation lights) {
         this(tex, lights, -1);
      }
   }
}
