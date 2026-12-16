package com.hendrilillo.fiskcompat.client.fab;

import com.hendrilillo.fiskcompat.client.LightsRender;
import com.hendrilillo.fiskcompat.client.fiskmodel.FiskModel;
import com.hendrilillo.fiskcompat.content.SuitFabricatorBlock;
import com.hendrilillo.fiskcompat.content.SuitFabricatorBlockEntity;
import com.hendrilillo.fiskcompat.hero.HeroDefinition;
import com.hendrilillo.fiskcompat.item.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.Direction;
import net.minecraft.core.Rotations;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

public class SuitFabricatorRenderer implements BlockEntityRenderer<SuitFabricatorBlockEntity> {
   private static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   private static ArmorStand stand;

   private static ResourceLocation tex(boolean cosmic, String suffix) {
      return ResourceLocation.fromNamespaceAndPath("fiskheroes", "textures/models/tiles/" + (cosmic ? "cosmic_" : "") + "suit_fabricator" + suffix + ".png");
   }

   public SuitFabricatorRenderer(Context ctx) {
   }

   public boolean shouldRenderOffScreen(SuitFabricatorBlockEntity be) {
      return true;
   }

   public AABB getRenderBoundingBox(SuitFabricatorBlockEntity be) {
      return new AABB(be.getBlockPos()).inflate(1.5);
   }

   public void render(SuitFabricatorBlockEntity be, float pt, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
      int dir = be.getBlockState().hasProperty(SuitFabricatorBlock.FACING)
         ? ((Direction)be.getBlockState().getValue(SuitFabricatorBlock.FACING)).get2DDataValue()
         : 0;
      pose.pushPose();
      pose.translate(0.5, 0.5, 0.5);
      pose.scale(1.0F, -1.0F, -1.0F);
      pose.mulPose(Axis.YP.rotationDegrees((float)(dir * 90 + 180)));
      renderModel(be.isCosmic(), pose, buffers, light);
      renderSuit(be, pt, pose, buffers, light);
      pose.popPose();
   }

   public static void renderModel(boolean cosmic, PoseStack pose, MultiBufferSource buffers, int light) {
      FiskModel model = FiskModel.get("com/fiskmods/heroes/client/model/tile/ModelSuitFabricator");
      if (model != null) {
         pose.pushPose();
         pose.translate(0.0F, -1.0F, 0.0F);
         model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(tex(cosmic, ""))), light, -1, "render", 0.0625F);
         model.render(pose, buffers.getBuffer(LightsRender.type(tex(cosmic, "_lights"))), 15728880, -1, "render", 0.0625F);
         pose.popPose();
      }
   }

   private static ArmorStand stand() {
      Minecraft mc = Minecraft.getInstance();
      if (stand == null || stand.level() != mc.level) {
         stand = new ArmorStand(mc.level, 0.0, 0.0, 0.0);
         stand.setInvisible(true);
         stand.addTag("fiskcompat_preview");
         stand.setNoBasePlate(true);
         stand.setShowArms(true);
         Rotations zero = new Rotations(0.0F, 0.0F, 0.0F);
         stand.setHeadPose(zero);
         stand.setBodyPose(zero);
         stand.setLeftArmPose(zero);
         stand.setRightArmPose(zero);
         stand.setLeftLegPose(zero);
         stand.setRightLegPose(zero);
      }

      return stand;
   }

   private static void renderSuit(SuitFabricatorBlockEntity be, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         ArmorStand s = stand();
         float warm = Mth.lerp(pt, be.prevWarmup, be.warmup);
         float progress = 1.0F;
         boolean any = false;
         HeroDefinition hero = be.printing ? be.result() : null;
         if (hero != null) {
            progress = Mth.clamp(((float)be.printTime + pt) / 1200.0F, 0.0F, 1.0F);
            float[] from = new float[]{0.8F, 0.45F, 0.2F, 0.0F};

            for (int i = 0; i < 4; i++) {
               ItemStack piece = progress >= from[i] ? ModItems.suitItems()[i].create(hero.id()) : ItemStack.EMPTY;
               s.setItemSlot(SLOTS[i], piece);
               any |= !piece.isEmpty();
            }
         } else {
            for (int i = 0; i < 4; i++) {
               ItemStack piece = be.getItem(12 + i);
               s.setItemSlot(SLOTS[i], piece);
               any |= !piece.isEmpty();
            }
         }

         boolean printing = be.printing || (double)warm > 1.0E-4;
         if (any || printing) {
            float scale = 0.875F;
            double maxY = 1.75;
            double minX = -0.4375;
            double maxX = 0.4375;
            double minZ = -0.1875;
            double maxZ = 0.25;
            pose.pushPose();
            pose.translate(0.0, 0.05, -0.375);
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            if (any) {
               pose.pushPose();
               pose.scale(scale, scale, scale);
               pose.translate(0.0, 0.029296875, 0.0);
               s.setYRot(0.0F);
               s.yRotO = 0.0F;
               s.yBodyRot = 0.0F;
               s.yBodyRotO = 0.0F;
               s.yHeadRot = 0.0F;
               s.yHeadRotO = 0.0F;
               mc.getEntityRenderDispatcher().render(s, 0.0, 0.0, 0.0, 0.0F, pt, pose, buffers, light);
               pose.popPose();
            }

            if (printing) {
               float t = !be.printing ? 1.0F : progress;
               int color = be.isCosmic() ? 15428607 : 7851263;
               int a0 = 127;
               int a1 = 64;
               int a2 = 32;
               int a3 = 127;
               if (warm < 1.0F) {
                  a2 = (int)((float)a2 * warm);
                  a3 = (int)((float)a3 * warm * warm);
               }

               double prog = Mth.clamp(maxY * (double)t, 0.01, maxY) - 0.01;
               VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
               Matrix4f m = pose.last().pose();
               quad(vc, m, minX, prog, maxZ, 0.0, prog, maxZ, 0.0, prog, minZ, minX, prog, minZ, color, a3, a2, a2, a3);
               quad(vc, m, 0.0, prog, maxZ, maxX, prog, maxZ, maxX, prog, minZ, 0.0, prog, minZ, color, a2, a3, a3, a2);
               if (warm > 0.0F) {
                  float w = Math.min(warm * 2.0F, 1.0F);
                  double ticks = (double)((float)(mc.player == null ? 0 : mc.player.tickCount) + pt);
                  double srcX = 0.0;
                  double srcZ = 0.08125;
                  double top = maxY + 0.03125;
                  double dstX = Mth.lerp((1.0 + Math.sin(ticks / 0.25 * Math.PI) * (double)w) / 2.0, minX, maxX);
                  double dstZ = Mth.lerp((1.0 + Math.sin((ticks / 0.25 + 0.5) * Math.PI) * (double)w) / 2.0, minZ, maxZ);
                  double y = Mth.lerp((double)w, top, prog);
                  tri(vc, m, srcX, top, srcZ, Mth.lerp((double)w, srcX, minX), y, dstZ, Mth.lerp((double)w, srcX, maxX), y, dstZ, color, a0, a1);
                  tri(vc, m, srcX, top, srcZ, dstX, y, Mth.lerp((double)w, srcZ, minZ), dstX, y, Mth.lerp((double)w, srcZ, maxZ), color, a0, a1);
               }
            }

            pose.popPose();
         }
      }
   }

   private static void v(VertexConsumer vc, Matrix4f m, double x, double y, double z, int color, int a) {
      vc.addVertex(m, (float)x, (float)y, (float)z).setColor(a << 24 | color);
   }

   private static void quad(
      VertexConsumer vc,
      Matrix4f m,
      double x0,
      double y0,
      double z0,
      double x1,
      double y1,
      double z1,
      double x2,
      double y2,
      double z2,
      double x3,
      double y3,
      double z3,
      int color,
      int a0,
      int a1,
      int a2,
      int a3
   ) {
      v(vc, m, x0, y0, z0, color, a0);
      v(vc, m, x1, y1, z1, color, a1);
      v(vc, m, x2, y2, z2, color, a2);
      v(vc, m, x3, y3, z3, color, a3);
      v(vc, m, x3, y3, z3, color, a3);
      v(vc, m, x2, y2, z2, color, a2);
      v(vc, m, x1, y1, z1, color, a1);
      v(vc, m, x0, y0, z0, color, a0);
   }

   private static void tri(
      VertexConsumer vc,
      Matrix4f m,
      double x0,
      double y0,
      double z0,
      double x1,
      double y1,
      double z1,
      double x2,
      double y2,
      double z2,
      int color,
      int a0,
      int a1
   ) {
      quad(vc, m, x0, y0, z0, x0, y0, z0, x1, y1, z1, x2, y2, z2, color, a0, a0, a1, a1);
   }
}
